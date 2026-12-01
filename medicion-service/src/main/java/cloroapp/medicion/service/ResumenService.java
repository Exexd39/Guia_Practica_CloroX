package cloroapp.medicion.service;

import cloroapp.medicion.dto.PuntoResumen;
import cloroapp.medicion.dto.ResumenGranja;
import cloroapp.medicion.model.Granja;
import cloroapp.medicion.model.Medicion;
import cloroapp.medicion.model.Punto;
import cloroapp.medicion.repository.GranjaRepository;
import cloroapp.medicion.repository.MedicionRepository;
import cloroapp.medicion.repository.PuntoRepository;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ResumenService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final GranjaRepository granjas;
    private final PuntoRepository puntos;
    private final MedicionRepository mediciones;

    public ResumenService(GranjaRepository granjas, PuntoRepository puntos,
                          MedicionRepository mediciones) {
        this.granjas = granjas;
        this.puntos = puntos;
        this.mediciones = mediciones;
    }

    public List<ResumenGranja> resumen() {
        List<ResumenGranja> resultado = new ArrayList<>();
        for (Granja g : granjas.findAll()) {
            List<PuntoResumen> lista = new ArrayList<>();
            for (Punto p : puntos.findByIdGranja(g.getId())) {
                List<Medicion> propias = mediciones.findByIdPuntoOrderByFechaHoraDesc(p.getId());
                if (propias.isEmpty()) continue;
                Medicion ultima = propias.get(0);
                lista.add(new PuntoResumen(
                        p.getId(), p.getCodigo(), p.getNombre(), p.getTipo(), p.getUbicacion(),
                        ultima.getNivelCloro(),
                        ultima.getFechaHora().format(FECHA),
                        ultima.getFechaHora().format(HORA),
                        ultima.getEstado(), ultima.getDesviacion()));
            }
            resultado.add(new ResumenGranja(g.getId(), g.getNombre(), lista));
        }
        return resultado;
    }
}