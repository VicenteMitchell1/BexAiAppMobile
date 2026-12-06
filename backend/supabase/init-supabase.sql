-- =============================================================================
-- Script de inicializacion para Supabase (PostgreSQL) - BexAI Microservicios
-- Ejecutar en Supabase -> SQL Editor -> New Query
-- =============================================================================

CREATE SCHEMA IF NOT EXISTS catalogo;
CREATE SCHEMA IF NOT EXISTS movimientos;
CREATE SCHEMA IF NOT EXISTS alertas;

-- -----------------------------------------------------------------------------
-- Esquema catalogo (catalogo-service)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS catalogo.tiendas (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    direccion VARCHAR(250) NOT NULL,
    latitud DOUBLE PRECISION NOT NULL,
    longitud DOUBLE PRECISION NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS catalogo.productos (
    id SERIAL PRIMARY KEY,
    codigo_barras VARCHAR(50) NOT NULL,
    codigo_interno VARCHAR(50) NOT NULL,
    nombre VARCHAR(180) NOT NULL,
    categoria VARCHAR(80) NOT NULL,
    descripcion VARCHAR(500) NOT NULL DEFAULT '',
    precio DOUBLE PRECISION NOT NULL,
    stock_actual INTEGER NOT NULL,
    stock_minimo INTEGER NOT NULL,
    tienda_id INTEGER NOT NULL REFERENCES catalogo.tiendas(id) ON DELETE CASCADE
);

-- -----------------------------------------------------------------------------
-- Esquema movimientos (movimientos-service)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS movimientos.movimientos (
    id SERIAL PRIMARY KEY,
    producto_id INTEGER NOT NULL,
    tienda_id INTEGER NOT NULL,
    tipo_movimiento VARCHAR(20) NOT NULL,
    cantidad INTEGER NOT NULL,
    fecha_hora_utc VARCHAR(60) NOT NULL,
    operador_anonimo_id VARCHAR(40) NOT NULL,
    observaciones VARCHAR(500) NOT NULL DEFAULT ''
);

-- -----------------------------------------------------------------------------
-- Esquema alertas (alertas-service)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS alertas.alertas (
    id SERIAL PRIMARY KEY,
    producto_id INTEGER NOT NULL,
    nombre_producto VARCHAR(180) NOT NULL,
    tienda_id INTEGER NOT NULL,
    stock_actual INTEGER NOT NULL,
    stock_minimo INTEGER NOT NULL,
    fecha_alerta VARCHAR(60) NOT NULL,
    resuelta BOOLEAN NOT NULL DEFAULT FALSE
);

-- -----------------------------------------------------------------------------
-- Datos iniciales (Tiendas)
-- -----------------------------------------------------------------------------
INSERT INTO catalogo.tiendas (id, nombre, tipo, direccion, latitud, longitud, activa) VALUES
(1, 'Tienda Central Santiago', 'TIENDA', 'Av. Libertador Bernardo O''Higgins 1234', -33.4489, -70.6693, TRUE),
(2, 'Sucursal Providencia', 'SUCURSAL', 'Av. Providencia 2140', -33.4265, -70.6108, TRUE),
(3, 'Bodega Maipú', 'BODEGA', 'Camino a Melipilla 8900', -33.5105, -70.7575, TRUE),
(4, 'Sucursal Viña del Mar', 'SUCURSAL', 'Av. Valparaíso 456', -33.0153, -71.5509, TRUE)
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('catalogo.tiendas', 'id'), COALESCE((SELECT MAX(id) FROM catalogo.tiendas), 1));
