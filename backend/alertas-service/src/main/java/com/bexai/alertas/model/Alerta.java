package com.bexai.alertas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Entity
@Table(name = "alertas")
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotNull(message = "El ID del producto es obligatorio")
    @Positive(message = "El ID del producto debe ser positivo")
    @Column(name = "producto_id", nullable = false)
    private Integer productoId;

    @NotBlank(message = "El nombre del producto es obligatorio")
    @Column(name = "nombre_producto", nullable = false, length = 180)
    private String nombreProducto;

    @NotNull(message = "El ID de la tienda es obligatorio")
    @Positive(message = "El ID de la tienda debe ser positivo")
    @Column(name = "tienda_id", nullable = false)
    private Integer tiendaId;

    @NotNull(message = "El stock actual es obligatorio")
    @Min(value = 0, message = "El stock actual no puede ser negativo")
    @Column(name = "stock_actual", nullable = false)
    private Integer stockActual;

    @NotNull(message = "El stock minimo es obligatorio")
    @Min(value = 0, message = "El stock minimo no puede ser negativo")
    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo;

    @Column(name = "fecha_alerta", nullable = false, length = 60)
    private String fechaAlerta = "";

    @Column(nullable = false)
    private Boolean resuelta = false;

    public Alerta() {}

    public Alerta(
        Integer productoId,
        String nombreProducto,
        Integer tiendaId,
        Integer stockActual,
        Integer stockMinimo,
        String fechaAlerta,
        Boolean resuelta
    ) {
        this.productoId = productoId;
        this.nombreProducto = nombreProducto;
        this.tiendaId = tiendaId;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
        this.fechaAlerta = fechaAlerta;
        this.resuelta = resuelta != null ? resuelta : false;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getProductoId() { return productoId; }
    public void setProductoId(Integer productoId) { this.productoId = productoId; }

    public String getNombreProducto() { return nombreProducto; }
    public void setNombreProducto(String nombreProducto) { this.nombreProducto = nombreProducto; }

    public Integer getTiendaId() { return tiendaId; }
    public void setTiendaId(Integer tiendaId) { this.tiendaId = tiendaId; }

    public Integer getStockActual() { return stockActual; }
    public void setStockActual(Integer stockActual) { this.stockActual = stockActual; }

    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }

    public String getFechaAlerta() { return fechaAlerta; }
    public void setFechaAlerta(String fechaAlerta) { this.fechaAlerta = fechaAlerta; }

    public Boolean getResuelta() { return resuelta; }
    public void setResuelta(Boolean resuelta) { this.resuelta = resuelta; }
}
