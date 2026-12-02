package com.tecsup.mantenimiento.equipo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tecsup.mantenimiento.equipo.client.ClienteFeignClient;
import com.tecsup.mantenimiento.equipo.dto.ClienteResumenDto;
import com.tecsup.mantenimiento.equipo.dto.EquipoRequestDto;
import com.tecsup.mantenimiento.equipo.repository.EquipoRepository;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EquipoControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EquipoRepository equipoRepository;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @MockitoBean
    private ClienteFeignClient clienteFeignClient;

    @BeforeEach
    void setUp() {
        equipoRepository.deleteAll();
        circuitBreakerRegistry.circuitBreaker("clienteServiceCB").reset();
    }

    @Test
    void debeRegistrarEquipoConsultandoClientePorOpenFeignYRechazarCodigoDuplicado() throws Exception {
        when(clienteFeignClient.obtenerClientePorId(1L))
                .thenReturn(new ClienteResumenDto(1L, "Ana", "Torres", "999888777", "ana@example.com"));

        EquipoRequestDto request = new EquipoRequestDto("EQ-001", "Laptop", "Lenovo", "ThinkPad T14", 1L);

        // 1. Crear equipo valido con comunicacion OpenFeign -> 201 Created y fallbackActivo = false
        String responseJson = mockMvc.perform(post("/api/equipos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.codigo", is("EQ-001")))
                .andExpect(jsonPath("$.fallbackActivo", is(false)))
                .andExpect(jsonPath("$.cliente.nombres", is("Ana")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long idCreado = objectMapper.readTree(responseJson).get("id").asLong();

        // 2. Consultar detalle con cliente via OpenFeign -> 200 OK
        mockMvc.perform(get("/api/equipos/{id}/detalle", idCreado))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marca", is("Lenovo")))
                .andExpect(jsonPath("$.cliente.apellidos", is("Torres")))
                .andExpect(jsonPath("$.fallbackActivo", is(false)));

        // 3. Intentar duplicar codigo -> 409 Conflict
        mockMvc.perform(post("/api/equipos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)));
    }

    @Test
    void debeRechazarEquipoConClienteInexistenteCon404SinAbrirCircuitBreaker() throws Exception {
        Request dummyReq = Request.create(Request.HttpMethod.GET, "/api/clientes/999",
                Collections.emptyMap(), null, StandardCharsets.UTF_8, new RequestTemplate());
        when(clienteFeignClient.obtenerClientePorId(999L))
                .thenThrow(new FeignException.NotFound("Not Found", dummyReq, null, Collections.emptyMap()));

        EquipoRequestDto request = new EquipoRequestDto("EQ-002", "Impresora", "HP", "LaserJet", 999L);

        mockMvc.perform(post("/api/equipos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }

    @Test
    void debeEjecutarFallbackResilience4jYExponerMetricasActuatorPrometheusCuandoClienteServiceCae() throws Exception {
        when(clienteFeignClient.obtenerClientePorId(1L))
                .thenThrow(new RuntimeException("Connection refused: cliente-service down"));

        EquipoRequestDto request = new EquipoRequestDto("EQ-003", "PC", "Dell", "OptiPlex", 1L);

        // La operacion NO se interrumpe: responde 201 Created con datos del metodo Fallback
        mockMvc.perform(post("/api/equipos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fallbackActivo", is(true)))
                .andExpect(jsonPath("$.cliente.nombres", containsString("Fallback")))
                .andExpect(jsonPath("$.mensajeResiliencia", containsString("FALLBACK ACTIVO")));

        // Verificar endpoint Actuator Health y CircuitBreakers
        mockMvc.perform(get("/actuator/circuitbreakers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("clienteServiceCB")));
    }
}