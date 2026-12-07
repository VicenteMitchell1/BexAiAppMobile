package com.bexai.catalogo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "tiendas")
public class Tienda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @NotBlank(message = "El nombre de la tienda es obligatorio")
    @Column(nullable = false, length = 150)
    private String nombre;

    @NotBlank(message = "El tipo de ubicacion es obligatorio")
    @Pattern(regexp = "TIENDA|SUCURSAL|BODEGA", message = "El tipo debe ser TIENDA, SUCURSAL o BODEGA")
    @Column(nullable = false, length = 30)
    private String tipo;

    @NotBlank(message = "La direccion es obligatoria")
    @Column(nullable = false, length = 250)
    private String direccion;

    @NotNull(message = "La latitud es obligatoria")
    @DecimalMin(value = "-90.0", message = "Latitud fuera de rango (-90 a 90)")
    @DecimalMax(value = "90.0", message = "Latitud fuera de rango (-90 a 90)")
    @Column(nullable = false)
    private Double latitud;

    @NotNull(message = "La longitud es obligatoria")
    @DecimalMin(value = "-180.0", message = "Longitud fuera de rango (-180 a 180)")
    @DecimalMax(value = "180.0", message = "Longitud fuera de rango (-180 a 180)")
    @Column(nullable = false)
    private Double longitud;

    @Column(nullable = false)
    private Boolean activa = true;

    public Tienda() {}

    public Tienda(String nombre, String tipo, String direccion, Double latitud, Double longitud, Boolean activa) {
        this.nombre = nombre;
        this.tipo = tipo;
        this.direccion = direccion;
        this.latitud = latitud;
        this.longitud = longitud;
        this.activa = activa != null ? activa : true;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }

    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }

    public Boolean getActiva() { return activa; }
    public void setActiva(Boolean activa) { this.activa = activa; }
}
