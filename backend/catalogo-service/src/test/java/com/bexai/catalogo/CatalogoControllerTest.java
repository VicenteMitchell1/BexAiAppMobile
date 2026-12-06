package com.bexai.catalogo;

import com.bexai.catalogo.model.Producto;
import com.bexai.catalogo.model.Tienda;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:catalogo_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;INIT=CREATE SCHEMA IF NOT EXISTS catalogo",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.properties.hibernate.default_schema=catalogo"
})
@AutoConfigureMockMvc
class CatalogoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthAndSeededDataAreAvailable() throws Exception {
        mockMvc.perform(get("/api/catalogo/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/api/tiendas"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].nombre").exists());
    }

    @Test
    void fullCrudProductoWorks() throws Exception {
        Producto nuevo = new Producto(
            "7809999888777",
            "TEST-001",
            "Producto Prueba",
            "Electronica",
            "Descripcion de prueba",
            19990.0,
            20,
            5,
            1
        );

        String createdJson = mockMvc.perform(post("/api/productos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(nuevo)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nombre").value("Producto Prueba"))
            .andReturn()
            .getResponse()
            .getContentAsString();

        Producto creado = objectMapper.readValue(createdJson, Producto.class);
        creado.setNombre("Producto Editado");
        creado.setPrecio(24990.0);

        mockMvc.perform(put("/api/productos/{id}", creado.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(creado)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nombre").value("Producto Editado"));

        mockMvc.perform(patch("/api/productos/{id}/stock", creado.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"stockActual\": 12}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.stockActual").value(12));

        mockMvc.perform(delete("/api/productos/{id}", creado.getId()))
            .andExpect(status().isNoContent());
    }
}
