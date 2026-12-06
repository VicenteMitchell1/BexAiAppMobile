package com.bexai.alertas;

import com.bexai.alertas.model.Alerta;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:alertas_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;INIT=CREATE SCHEMA IF NOT EXISTS alertas",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.properties.hibernate.default_schema=alertas"
})
@AutoConfigureMockMvc
class AlertaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullCrudAlertaWorks() throws Exception {
        mockMvc.perform(get("/api/alertas/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));

        Alerta alerta = new Alerta(99, "Router WiFi", 1, 1, 5, null, false);
        String createdJson = mockMvc.perform(post("/api/alertas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(alerta)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.nombreProducto").value("Router WiFi"))
            .andReturn()
            .getResponse()
            .getContentAsString();

        Alerta creada = objectMapper.readValue(createdJson, Alerta.class);

        mockMvc.perform(patch("/api/alertas/{id}/resolver", creada.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"resuelta\": true}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.resuelta").value(true));

        mockMvc.perform(delete("/api/alertas/{id}", creada.getId()))
            .andExpect(status().isNoContent());
    }
}
