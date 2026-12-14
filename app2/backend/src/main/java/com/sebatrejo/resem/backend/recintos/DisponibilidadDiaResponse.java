package com.sebatrejo.resem.backend.recintos;

import java.util.Map;

public record DisponibilidadDiaResponse(String fecha, String estado, int capacidad, Map<String, Integer> cuposPorBloque) {
}