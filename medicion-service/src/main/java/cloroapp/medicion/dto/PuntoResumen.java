package cloroapp.medicion.dto;

import cloroapp.medicion.model.EstadoCloro;
import cloroapp.medicion.model.TipoDesviacion;
import cloroapp.medicion.model.TipoPunto;

public record PuntoResumen(
        String id, String codigo, String nombre, TipoPunto tipo,
        String ubicacion, double cloroLibre, String fecha,
        String hora, EstadoCloro estado, TipoDesviacion desviacion){}