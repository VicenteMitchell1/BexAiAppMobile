package com.bexai.movimientos;

import com.bexai.movimientos.client.AlertasClient;
import com.bexai.movimientos.client.CatalogoClient;
import com.bexai.movimientos.dto.ProductoDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:movimientos_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;INIT=CREATE SCHEMA IF NOT EXISTS movimientos",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.properties.hibernate.default_schema=movimientos"
})
@AutoConfigureMockMvc
class MovimientoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CatalogoClient catalogoClient;

    @MockitoBean
    private AlertasClient alertasClient;

    @Test
    void registrarMovimientoUpdatesStockAndNotifiesAlertas() throws Exception {
        ProductoDto productoMock = new ProductoDto(
            1, "7801234567890", "ELEC-001", "Parlante", "Electronica", "", 29990.0, 12, 10, 1
        );
        Mockito.when(catalogoClient.obtenerProducto(1)).thenReturn(productoMock);
        Mockito.when(catalogoClient.actualizarStock(1, 7)).thenReturn(
            new ProductoDto(1, "7801234567890", "ELEC-001", "Parlante", "Electronica", "", 29990.0, 7, 10, 1)
        );

        String body = """
            {
              "productoId": 1,
              "tiendaId": 1,
              "tipoMovimiento": "SALIDA",
              "cantidad": 5,
              "operadorAnonimoId": "OP-01",
              "observaciones": "Venta en caja"
            }
            """;

        String resp = mockMvc.perform(post("/api/movimientos/registrar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.tipoMovimiento").value("SALIDA"))
            .andReturn()
            .getResponse()
            .getContentAsString();

        Integer movId = objectMapper.readTree(resp).get("id").asInt();

        Mockito.verify(catalogoClient).actualizarStock(1, 7);
        Mockito.verify(alertasClient).notificarAlerta(any());

        mockMvc.perform(patch("/api/movimientos/{id}/observaciones", movId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"observaciones\":\"Venta actualizada\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.observaciones").value("Venta actualizada"));

        mockMvc.perform(get("/api/movimientos/auditoria/1"))
            .andExpect(status().isOk());

        mockMvc.perform(delete("/api/movimientos/{id}", movId))
            .andExpect(status().isNoContent());
    }

    @Test
    void ajustePorOperadorSinPrivilegiosRetornaForbidden() throws Exception {
        String body = """
            {
              "productoId": 1,
              "tiendaId": 1,
              "tipoMovimiento": "AJUSTE",
              "cantidad": 10,
              "operadorAnonimoId": "OP-01",
              "observaciones": "Ajuste no autorizado por rol"
            }
            """;

        mockMvc.perform(post("/api/movimientos/registrar")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isForbidden());
    }
}
