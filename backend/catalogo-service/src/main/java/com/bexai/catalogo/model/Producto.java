package com.bexai.catalogo.model;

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
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "productos")
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotBlank(message = "El codigo de barras es obligatorio")
    @Size(min = 4, max = 50, message = "El codigo de barras debe tener entre 4 y 50 caracteres")
    @Column(name = "codigo_barras", nullable = false, length = 50)
    private String codigoBarras;

    @NotBlank(message = "El codigo interno es obligatorio")
    @Size(min = 2, max = 50, message = "El codigo interno debe tener entre 2 y 50 caracteres")
    @Column(name = "codigo_interno", nullable = false, length = 50)
    private String codigoInterno;

    @NotBlank(message = "El nombre del producto es obligatorio")
    @Size(min = 3, max = 180, message = "El nombre debe tener al menos 3 caracteres")
    @Column(nullable = false, length = 180)
    private String nombre;

    @NotBlank(message = "La categoria es obligatoria")
    @Column(nullable = false, length = 80)
    private String categoria;

    @Column(nullable = false, length = 500)
    private String descripcion = "";

    @NotNull(message = "El precio es obligatorio")
    @Positive(message = "El precio debe ser mayor a 0")
    @Column(nullable = false)
    private Double precio;

    @NotNull(message = "El stock actual es obligatorio")
    @Min(value = 0, message = "El stock actual no puede ser negativo")
    @Column(name = "stock_actual", nullable = false)
    private Integer stockActual;

    @NotNull(message = "El stock minimo es obligatorio")
    @Min(value = 0, message = "El stock minimo no puede ser negativo")
    @Column(name = "stock_minimo", nullable = false)
    private Integer stockMinimo;

    @NotNull(message = "El ID de tienda es obligatorio")
    @Positive(message = "El ID de tienda debe ser valido")
    @Column(name = "tienda_id", nullable = false)
    private Integer tiendaId;

    public Producto() {}

    public Producto(
        String codigoBarras,
        String codigoInterno,
        String nombre,
        String categoria,
        String descripcion,
        Double precio,
        Integer stockActual,
        Integer stockMinimo,
        Integer tiendaId
    ) {
        this.codigoBarras = codigoBarras;
        this.codigoInterno = codigoInterno;
        this.nombre = nombre;
        this.categoria = categoria;
        this.descripcion = descripcion != null ? descripcion : "";
        this.precio = precio;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
        this.tiendaId = tiendaId;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }

    public String getCodigoInterno() { return codigoInterno; }
    public void setCodigoInterno(String codigoInterno) { this.codigoInterno = codigoInterno; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion != null ? descripcion : ""; }

    public Double getPrecio() { return precio; }
    public void setPrecio(Double precio) { this.precio = precio; }

    public Integer getStockActual() { return stockActual; }
    public void setStockActual(Integer stockActual) { this.stockActual = stockActual; }

    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }

    public Integer getTiendaId() { return tiendaId; }
    public void setTiendaId(Integer tiendaId) { this.tiendaId = tiendaId; }
}
