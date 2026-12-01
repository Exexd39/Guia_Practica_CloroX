package cloroapp.medicion.controller;

import cloroapp.medicion.dto.ResumenGranja;
import cloroapp.medicion.model.Granja;
import cloroapp.medicion.repository.GranjaRepository;
import cloroapp.medicion.service.ResumenService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class GranjaController {

    private final GranjaRepository granjas;
    private final ResumenService resumenService;

    public GranjaController(GranjaRepository granjas, ResumenService resumenService) {
        this.granjas = granjas;
        this.resumenService = resumenService;
    }

    @GetMapping("/granjas")
    public List<Granja> listar() {
        return granjas.findAll();
    }

    @GetMapping("/granjas/resumen")
    public List<ResumenGranja> resumen() {
        return resumenService.resumen();
    }
}