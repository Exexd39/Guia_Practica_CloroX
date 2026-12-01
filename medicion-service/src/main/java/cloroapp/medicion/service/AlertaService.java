package cloroapp.medicion.service;

import cloroapp.medicion.cliente.UsuarioClient;
import cloroapp.medicion.excepcion.ApiException;
import cloroapp.medicion.model.Accion;
import cloroapp.medicion.model.Alerta;
import cloroapp.medicion.model.EstadoAlerta;
import cloroapp.medicion.model.EstadoCloro;
import cloroapp.medicion.model.Medicion;
import cloroapp.medicion.repository.AccionRepository;
import cloroapp.medicion.repository.AlertaRepository;
import cloroapp.medicion.repository.MedicionRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AlertaService {

    private static final ZoneId CHILE = ZoneId.of("America/Santiago");

    private final AlertaRepository alertas;
    private final AccionRepository acciones;
    private final MedicionRepository mediciones;
    private final UsuarioClient usuarioClient;

    public AlertaService(AlertaRepository alertas, AccionRepository acciones,
                         MedicionRepository mediciones, UsuarioClient usuarioClient) {
        this.alertas = alertas;
        this.acciones = acciones;
        this.mediciones = mediciones;
        this.usuarioClient = usuarioClient;
    }

    public List<Alerta> listar(String estado, String idGranja, String idPunto) {
        return alertas.findAll().stream()
                .filter(a -> estado == null || estado.isBlank()
                        || a.getEstado().name().equals(estado.toUpperCase(Locale.ROOT)))
                .filter(a -> idGranja == null || idGranja.isBlank()
                        || idGranja.equals(a.getIdGranja()))
                .filter(a -> idPunto == null || idPunto.isBlank()
                        || idPunto.equals(a.getIdPunto()))
                .sorted(Comparator.comparing(Alerta::getFechaHora).reversed())
                .toList();
    }

    public Alerta obtener(String id) {
        return alertas.findById(id)
                .orElseThrow(() -> new ApiException(404, "La alerta no existe"));
    }

    public Alerta cerrar(String id, String idUsuario) {
        Alerta alerta = obtener(id);
        Map usuario = usuarioClient.exigirSupervisor(idUsuario);
        if (alerta.getEstado() != EstadoAlerta.ABIERTA) {
            throw new ApiException(409, "La alerta ya esta cerrada");
        }
        List<Accion> relacionadas = acciones.findAll().stream()
                .filter(a -> id.equals(a.getIdAlerta()))
                .toList();
        if (relacionadas.isEmpty()) {
            throw new ApiException(409, "Falta registrar una acción correctiva");
        }
        List<Medicion> propias = mediciones.findByIdPuntoOrderByFechaHoraDesc(alerta.getIdPunto());
        Medicion ultima = propias.isEmpty() ? null : propias.get(0);
        if (ultima == null || ultima.getEstado() != EstadoCloro.NORMAL
                || !ultima.getFechaHora().isAfter(alerta.getFechaHora())) {
            throw new ApiException(409, "Se necesita una nueva medición dentro del rango normal");
        }
        alerta.setEstado(EstadoAlerta.CERRADA);
        alerta.setCerradaPor((String) usuario.get("nombre"));
        alerta.setFechaCierre(LocalDateTime.now(CHILE).withNano(0));
        alertas.save(alerta);
        for (Accion a : relacionadas) {
            a.setEstadoResolucion("RESUELTA");
            acciones.save(a);
        }
        return alerta;
    }
}