package cloroapp.medicion.dto;

import java.util.List;

public record ResumenGranja(String id, String nombre, List<PuntoResumen> puntos) {}