package cloroapp.medicion.config;

import cloroapp.medicion.dto.MedicionRequest;
import cloroapp.medicion.model.Granja;
import cloroapp.medicion.model.Medicion;
import cloroapp.medicion.model.Punto;
import cloroapp.medicion.model.TipoPunto;
import cloroapp.medicion.repository.GranjaRepository;
import cloroapp.medicion.repository.MedicionRepository;
import cloroapp.medicion.repository.PuntoRepository;
import cloroapp.medicion.service.MedicionService;
import cloroapp.medicion.service.RangosService;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DatosSemilla implements CommandLineRunner {

    private static final ZoneId CHILE = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Los 12 puntos de main.py (id y cloro base de cada uno)
    private static final String[] IDS = {
            "p1", "p2", "p3", "p4", "p5", "p6", "p7", "p8", "p9", "p10", "p11", "p12"};
    private static final double[] CLORO_BASE = {
            4.20, 3.60, 2.50, 5.40, 4.80, 3.10, 4.00, 1.80, 6.30, 4.50, 3.80, 2.10};

    private final GranjaRepository granjas;
    private final PuntoRepository puntos;
    private final MedicionRepository mediciones;
    private final RangosService rangos;
    private final MedicionService medicionService;

    public DatosSemilla(GranjaRepository granjas, PuntoRepository puntos,
                        MedicionRepository mediciones, RangosService rangos,
                        MedicionService medicionService) {
        this.granjas = granjas;
        this.puntos = puntos;
        this.mediciones = mediciones;
        this.rangos = rangos;
        this.medicionService = medicionService;
    }

    @Override
    public void run(String... args) {
        if (granjas.count() == 0) {
            granjas.save(new Granja("g1", "Granja Norte"));
            granjas.save(new Granja("g2", "Granja Sur"));
            granjas.save(new Granja("g3", "Granja Melipilla"));
            System.out.println(">> Semilla: 3 granjas creadas");
        }
        if (puntos.count() == 0) {
            guardar("p1", "g1", "N-TQ-01", "Tanque principal", TipoPunto.TANQUE, "Sala de bombas");
            guardar("p2", "g1", "N-LI-01", "Línea galpón 1", TipoPunto.LINEA, "Galpón 1");
            guardar("p3", "g1", "N-BE-02", "Bebedero galpón 2", TipoPunto.BEBEDERO, "Galpón 2");
            guardar("p4", "g1", "N-BE-03", "Bebedero galpón 3", TipoPunto.BEBEDERO, "Galpón 3");
            guardar("p5", "g2", "S-TQ-01", "Tanque principal", TipoPunto.TANQUE, "Sala de bombas");
            guardar("p6", "g2", "S-LI-01", "Línea galpón 1", TipoPunto.LINEA, "Galpón 1");
            guardar("p7", "g2", "S-BE-02", "Bebedero galpón 2", TipoPunto.BEBEDERO, "Galpón 2");
            guardar("p8", "g2", "S-BE-03", "Bebedero galpón 3", TipoPunto.BEBEDERO, "Galpón 3");
            guardar("p9", "g3", "M-TQ-01", "Tanque principal", TipoPunto.TANQUE, "Sala de bombas");
            guardar("p10", "g3", "M-LI-01", "Línea galpón 1", TipoPunto.LINEA, "Galpón 1");
            guardar("p11", "g3", "M-BE-02", "Bebedero galpón 2", TipoPunto.BEBEDERO, "Galpón 2");
            guardar("p12", "g3", "M-BE-03", "Bebedero galpón 3", TipoPunto.BEBEDERO, "Galpón 3");
            System.out.println(">> Semilla: 12 puntos creados");
        }
        if (mediciones.count() == 0) {
            sembrarHistorial();
        }
    }

    // 30 días de historial (cada 6 horas) + 1 medición actual por punto
    private void sembrarHistorial() {
        Random azar = new Random(42);
        LocalDateTime ahora = LocalDateTime.now(CHILE).withNano(0);
        List<Medicion> historial = new ArrayList<>();
        for (int i = 0; i < IDS.length; i++) {
            Punto p = puntos.findById(IDS[i]).orElseThrow();
            for (long horas = 30 * 24; horas > 0; horas -= 6) {
                double valor = Math.max(0.0, CLORO_BASE[i] + azar.nextGaussian() * 0.6);
                historial.add(crearMedicion(p, Math.round(valor * 100.0) / 100.0,
                        ahora.minusHours(horas)));
            }
        }
        mediciones.saveAll(historial);
        System.out.println(">> Semilla: 30 días de historial creados (" + historial.size() + " mediciones)");
        // Medición actual por punto (con alerta automática si sale de rango)
        for (int i = 0; i < IDS.length; i++) {
            try {
                medicionService.crear(new MedicionRequest(
                        IDS[i], CLORO_BASE[i], ahora.minusMinutes(i).format(FORMATO)));
            } catch (Exception e) {
                System.out.println(">> Semilla: no se pudo crear la medición actual de " + IDS[i]);
            }
        }
        System.out.println(">> Semilla: mediciones actuales creadas (5 alertas abiertas: p3, p4, p8, p9, p12)");
    }

    private Medicion crearMedicion(Punto p, double valor, LocalDateTime fecha) {
        Medicion m = new Medicion();
        m.setId(UUID.randomUUID().toString());
        m.setIdPunto(p.getId());
        m.setIdGranja(p.getIdGranja());
        m.setNivelCloro(valor);
        m.setEstado(rangos.clasificar(valor));
        m.setDesviacion(rangos.desviacion(valor));
        m.setFechaHora(fecha);
        return m;
    }

    private void guardar(String id, String idGranja, String codigo, String nombre,
                         TipoPunto tipo, String ubicacion) {
        Punto p = new Punto();
        p.setId(id);
        p.setIdGranja(idGranja);
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setTipo(tipo);
        p.setUbicacion(ubicacion);
        puntos.save(p);
    }
}