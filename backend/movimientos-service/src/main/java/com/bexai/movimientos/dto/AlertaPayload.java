package com.bexai.movimientos.dto;

public record AlertaPayload(
    Integer productoId,
    String nombreProducto,
    Integer tiendaId,
    Integer stockActual,
    Integer stockMinimo,
    String fechaAlerta,
    Boolean resuelta
) {}
