package cloroapp.medicion.service;

import cloroapp.medicion.cliente.UsuarioClient;
import cloroapp.medicion.dto.AccionRequest;
import cloroapp.medicion.excepcion.ApiException;
import cloroapp.medicion.model.Accion;
import cloroapp.medicion.model.Alerta;
import cloroapp.medicion.model.EstadoAlerta;
import cloroapp.medicion.model.Punto;
import cloroapp.medicion.repository.AccionRepository;
import cloroapp.medicion.repository.AlertaRepository;
import cloroapp.medicion.repository.PuntoRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AccionService {

    private static final ZoneId CHILE = ZoneId.of("America/Santiago");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final AccionRepository acciones;
    private final PuntoRepository puntos;
    private final AlertaRepository alertas;
    private final UsuarioClient usuarioClient;

    public AccionService(AccionRepository acciones, PuntoRepository puntos,
                         AlertaRepository alertas, UsuarioClient usuarioClient) {
        this.acciones = acciones;
        this.puntos = puntos;
        this.alertas = alertas;
        this.usuarioClient = usuarioClient;
    }

    public Accion crear(AccionRequest req) {
        if (req.idPunto() == null || req.idPunto().isBlank()
                || req.idUsuario() == null || req.idUsuario().isBlank()
                || req.tipo() == null || req.tipo().isBlank()
                || req.observaciones() == null || req.observaciones().length() < 3) {
            throw new ApiException(422,
                    "idPunto, idUsuario, tipo y observaciones (mínimo 3 caracteres) son obligatorios");
        }
        Punto punto = puntos.findById(req.idPunto())
                .orElseThrow(() -> new ApiException(404, "El punto de medición no existe"));
        Map usuario = usuarioClient.obtener(req.idUsuario());
        Alerta abierta = alertas.findAll().stream()
                .filter(a -> punto.getId().equals(a.getIdPunto())
                        && a.getEstado() == EstadoAlerta.ABIERTA)
                .max(Comparator.comparing(Alerta::getFechaHora))
                .orElse(null);
        LocalDateTime ahora = LocalDateTime.now(CHILE).withNano(0);
        Accion a = new Accion();
        a.setId(UUID.randomUUID().toString());
        a.setIdPunto(punto.getId());
        a.setIdAlerta(abierta == null ? null : abierta.getId());
        a.setIdMedicion(abierta == null ? null : abierta.getIdMedicion());
        a.setTipo(req.tipo());
        a.setObservaciones(req.observaciones());
        a.setResponsable((String) usuario.get("nombre"));
        a.setRol((String) usuario.get("rol"));
        a.setFecha(ahora.format(FECHA));
        a.setHora(ahora.format(HORA));
        a.setEstadoResolucion("REGISTRADA");
        return acciones.save(a);
    }

    public List<Accion> listar(String idPunto, String idAlerta) {
        return acciones.findAll().stream()
                .filter(a -> idPunto == null || idPunto.isBlank()
                        || idPunto.equals(a.getIdPunto()))
                .filter(a -> idAlerta == null || idAlerta.isBlank()
                        || idAlerta.equals(a.getIdAlerta()))
                .toList();
    }
}