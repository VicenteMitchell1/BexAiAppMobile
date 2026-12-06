package com.bexai.catalogo.service;

import com.bexai.catalogo.exception.ApiException;
import com.bexai.catalogo.model.Producto;
import com.bexai.catalogo.model.Tienda;
import com.bexai.catalogo.repository.ProductoRepository;
import com.bexai.catalogo.repository.TiendaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CatalogoService {

    private final TiendaRepository tiendaRepository;
    private final ProductoRepository productoRepository;

    public CatalogoService(TiendaRepository tiendaRepository, ProductoRepository productoRepository) {
        this.tiendaRepository = tiendaRepository;
        this.productoRepository = productoRepository;
    }

    public List<Tienda> listarTiendasActivas() {
        return tiendaRepository.findByActivaTrueOrderByNombreAsc();
    }

    public Tienda obtenerTienda(Integer id) {
        return tiendaRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Tienda no encontrada con id " + id));
    }

    @Transactional
    public Tienda crearTienda(Tienda tienda) {
        tienda.setId(null);
        if (tienda.getActiva() == null) {
            tienda.setActiva(true);
        }
        return tiendaRepository.save(tienda);
    }

    @Transactional
    public Tienda actualizarTienda(Integer id, Tienda datos) {
        Tienda actual = obtenerTienda(id);
        actual.setNombre(datos.getNombre().trim());
        actual.setTipo(datos.getTipo().trim().toUpperCase());
        actual.setDireccion(datos.getDireccion().trim());
        actual.setLatitud(datos.getLatitud());
        actual.setLongitud(datos.getLongitud());
        if (datos.getActiva() != null) {
            actual.setActiva(datos.getActiva());
        }
        return tiendaRepository.save(actual);
    }

    @Transactional
    public void eliminarTienda(Integer id) {
        Tienda actual = obtenerTienda(id);
        tiendaRepository.delete(actual);
    }

    public List<Producto> listarTodosProductos() {
        return productoRepository.findAllByOrderByNombreAsc();
    }

    public List<Producto> listarProductosPorTienda(Integer tiendaId) {
        return productoRepository.findByTiendaIdOrderByNombreAsc(tiendaId);
    }

    public List<Producto> listarProductosConQuiebre() {
        return productoRepository.findProductosConQuiebre();
    }

    public Producto obtenerProducto(Integer id) {
        return productoRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Producto no encontrado con id " + id));
    }

    public Producto buscarPorCodigo(String codigoBarras, Integer tiendaId) {
        if (tiendaId != null && tiendaId > 0) {
            return productoRepository.findFirstByCodigoBarrasAndTiendaId(codigoBarras, tiendaId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Producto no encontrado para el codigo " + codigoBarras));
        }
        return productoRepository.findByCodigoBarras(codigoBarras).stream()
            .findFirst()
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Producto no encontrado para el codigo " + codigoBarras));
    }

    @Transactional
    public Producto crearProducto(Producto producto) {
        obtenerTienda(producto.getTiendaId());
        producto.setId(null);
        producto.setCodigoBarras(producto.getCodigoBarras().trim());
        producto.setCodigoInterno(producto.getCodigoInterno().trim().toUpperCase());
        producto.setNombre(producto.getNombre().trim());
        producto.setCategoria(producto.getCategoria().trim());
        return productoRepository.save(producto);
    }

    @Transactional
    public Producto actualizarProducto(Integer id, Producto datos) {
        Producto actual = obtenerProducto(id);
        obtenerTienda(datos.getTiendaId());
        actual.setCodigoBarras(datos.getCodigoBarras().trim());
        actual.setCodigoInterno(datos.getCodigoInterno().trim().toUpperCase());
        actual.setNombre(datos.getNombre().trim());
        actual.setCategoria(datos.getCategoria().trim());
        actual.setDescripcion(datos.getDescripcion());
        actual.setPrecio(datos.getPrecio());
        actual.setStockActual(datos.getStockActual());
        actual.setStockMinimo(datos.getStockMinimo());
        actual.setTiendaId(datos.getTiendaId());
        return productoRepository.save(actual);
    }

    @Transactional
    public Producto actualizarStock(Integer id, Integer nuevoStock) {
        if (nuevoStock == null || nuevoStock < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }
        Producto actual = obtenerProducto(id);
        actual.setStockActual(nuevoStock);
        return productoRepository.save(actual);
    }

    @Transactional
    public void eliminarProducto(Integer id) {
        Producto actual = obtenerProducto(id);
        productoRepository.delete(actual);
    }
}
