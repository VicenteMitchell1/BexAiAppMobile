package com.bexai.movimientos.dto;

public record ProductoDto(
    Integer id,
    String codigoBarras,
    String codigoInterno,
    String nombre,
    String categoria,
    String descripcion,
    Double precio,
    Integer stockActual,
    Integer stockMinimo,
    Integer tiendaId
) {}
