package cloroapp.medicion.controller;

import cloroapp.medicion.dto.AccionRequest;
import cloroapp.medicion.model.Accion;
import cloroapp.medicion.service.AccionService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AccionController {

    private final AccionService service;

    public AccionController(AccionService service) {
        this.service = service;
    }

    @PostMapping("/acciones")
    @ResponseStatus(HttpStatus.CREATED)
    public Accion crear(@RequestBody AccionRequest req) {
        return service.crear(req);
    }

    @GetMapping("/acciones")
    public List<Accion> listar(@RequestParam(required = false) String idPunto,
                               @RequestParam(required = false) String idAlerta) {
        return service.listar(idPunto, idAlerta);
    }
}