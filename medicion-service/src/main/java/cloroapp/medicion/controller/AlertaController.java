package cloroapp.medicion.controller;

import cloroapp.medicion.dto.CierreRequest;
import cloroapp.medicion.model.Alerta;
import cloroapp.medicion.service.AlertaService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AlertaController {

    private final AlertaService service;

    public AlertaController(AlertaService service) {
        this.service = service;
    }

    @GetMapping("/alertas")
    public List<Alerta> listar(@RequestParam(required = false) String estado,
                               @RequestParam(required = false) String idGranja,
                               @RequestParam(required = false) String idPunto) {
        return service.listar(estado, idGranja, idPunto);
    }

    @GetMapping("/alertas/{id}")
    public Alerta obtener(@PathVariable String id) {
        return service.obtener(id);
    }

    @PostMapping("/alertas/{id}/cerrar")
    public Alerta cerrar(@PathVariable String id, @RequestBody CierreRequest req) {
        return service.cerrar(id, req.idUsuario());
    }
}