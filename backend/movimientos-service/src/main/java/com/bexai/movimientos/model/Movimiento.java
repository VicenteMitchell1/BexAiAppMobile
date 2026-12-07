package com.bexai.movimientos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Entity
@Table(name = "movimientos")
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotNull(message = "El ID de producto es obligatorio")
    @Positive(message = "El ID de producto debe ser valido")
    @Column(name = "producto_id", nullable = false)
    private Integer productoId;

    @NotNull(message = "El ID de tienda es obligatorio")
    @Positive(message = "El ID de tienda debe ser valido")
    @Column(name = "tienda_id", nullable = false)
    private Integer tiendaId;

    @NotBlank(message = "El tipo de movimiento es obligatorio")
    @Pattern(regexp = "ENTRADA|SALIDA|AJUSTE|CONTEO", message = "Tipo debe ser ENTRADA, SALIDA, AJUSTE o CONTEO")
    @Column(name = "tipo_movimiento", nullable = false, length = 20)
    private String tipoMovimiento;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 0, message = "La cantidad no puede ser negativa")
    @Max(value = 5000, message = "La cantidad excede el limite maximo de 5000")
    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "fecha_hora_utc", nullable = false, length = 60)
    private String fechaHoraUtc = "";

    @NotBlank(message = "El identificador del operador es obligatorio")
    @Column(name = "operador_anonimo_id", nullable = false, length = 40)
    private String operadorAnonimoId;

    @Column(nullable = false, length = 500)
    private String observaciones = "";

    public Movimiento() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getProductoId() { return productoId; }
    public void setProductoId(Integer productoId) { this.productoId = productoId; }

    public Integer getTiendaId() { return tiendaId; }
    public void setTiendaId(Integer tiendaId) { this.tiendaId = tiendaId; }

    public String getTipoMovimiento() { return tipoMovimiento; }
    public void setTipoMovimiento(String tipoMovimiento) { this.tipoMovimiento = tipoMovimiento; }

    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer cantidad) { this.cantidad = cantidad; }

    public String getFechaHoraUtc() { return fechaHoraUtc; }
    public void setFechaHoraUtc(String fechaHoraUtc) { this.fechaHoraUtc = fechaHoraUtc; }

    public String getOperadorAnonimoId() { return operadorAnonimoId; }
    public void setOperadorAnonimoId(String operadorAnonimoId) { this.operadorAnonimoId = operadorAnonimoId; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones != null ? observaciones : ""; }
}
