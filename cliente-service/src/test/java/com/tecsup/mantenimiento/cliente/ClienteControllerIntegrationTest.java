package com.tecsup.mantenimiento.cliente;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tecsup.mantenimiento.cliente.dto.ClienteRequestDto;
import com.tecsup.mantenimiento.cliente.repository.ClienteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ClienteControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClienteRepository clienteRepository;

    @BeforeEach
    void setUp() {
        clienteRepository.deleteAll();
    }

    @Test
    void debeEjecutarCrudCompletoDeCliente() throws Exception {
        ClienteRequestDto request = new ClienteRequestDto("Ana", "Torres", "999888777", "ana@example.com");

        // 1. Crear cliente -> 201 Created
        String responseJson = mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nombres", is("Ana")))
                .andExpect(jsonPath("$.apellidos", is("Torres")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long idCreado = objectMapper.readTree(responseJson).get("id").asLong();

        // 2. Consultar por ID -> 200 OK
        mockMvc.perform(get("/api/clientes/{id}", idCreado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(idCreado.intValue())))
                .andExpect(jsonPath("$.email", is("ana@example.com")));

        // 3. Listar clientes -> 200 OK
        mockMvc.perform(get("/api/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // 4. Actualizar cliente -> 200 OK
        ClienteRequestDto actualizacion = new ClienteRequestDto("Ana Maria", "Torres Perez", "911222333", "anamaria@example.com");
        mockMvc.perform(put("/api/clientes/{id}", idCreado)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(actualizacion)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombres", is("Ana Maria")))
                .andExpect(jsonPath("$.apellidos", is("Torres Perez")));

        // 5. Eliminar cliente -> 204 No Content
        mockMvc.perform(delete("/api/clientes/{id}", idCreado))
                .andExpect(status().isNoContent());

        // 6. Verificar que ya no existe -> 404 Not Found
        mockMvc.perform(get("/api/clientes/{id}", idCreado))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void debeRechazarClienteConDatosInvalidosCon400() throws Exception {
        ClienteRequestDto invalido = new ClienteRequestDto("", "", "999", "correo-invalido");

        mockMvc.perform(post("/api/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.validationErrors.nombres").exists())
                .andExpect(jsonPath("$.validationErrors.apellidos").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists());
    }
}
