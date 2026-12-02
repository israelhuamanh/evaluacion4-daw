package com.tecsup.mantenimiento.orden;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tecsup.mantenimiento.orden.client.EquipoFeignClient;
import com.tecsup.mantenimiento.orden.dto.CambiarEstadoOrdenRequestDto;
import com.tecsup.mantenimiento.orden.dto.EquipoResumenDto;
import com.tecsup.mantenimiento.orden.dto.OrdenServicioRequestDto;
import com.tecsup.mantenimiento.orden.model.EstadoOrden;
import com.tecsup.mantenimiento.orden.repository.OrdenServicioRepository;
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

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrdenServicioControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrdenServicioRepository ordenRepository;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @MockitoBean
    private EquipoFeignClient equipoFeignClient;

    @BeforeEach
    void setUp() {
        ordenRepository.deleteAll();
        circuitBreakerRegistry.circuitBreaker("equipoServiceCB").reset();
    }

    @Test
    void debeCrearOrdenConOpenFeignYCambiarEstadosCorrectamente() throws Exception {
        when(equipoFeignClient.obtenerEquipoPorId(1L))
                .thenReturn(new EquipoResumenDto(1L, "EQ-001", "Laptop", "Lenovo", "ThinkPad T14", 1L));

        OrdenServicioRequestDto request = new OrdenServicioRequestDto(
                1L,
                LocalDateTime.of(2026, 12, 2, 10, 0, 0),
                "El equipo no enciende",
                new BigDecimal("150.00"),
                null
        );

        // 1. Crear orden -> 201 Created, estado RECIBIDO y datos del equipo via OpenFeign
        String responseJson = mockMvc.perform(post("/api/ordenes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.idEquipo", is(1)))
                .andExpect(jsonPath("$.estado", is("RECIBIDO")))
                .andExpect(jsonPath("$.fallbackActivo", is(false)))
                .andExpect(jsonPath("$.equipo.codigo", is("EQ-001")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long idOrden = objectMapper.readTree(responseJson).get("id").asLong();

        // 2. Cambiar estado a EN_REPARACION -> 200 OK
        mockMvc.perform(put("/api/ordenes/{id}/estado", idOrden)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CambiarEstadoOrdenRequestDto(EstadoOrden.EN_REPARACION))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("EN_REPARACION")));

        // 3. Consultar detalle con equipo via OpenFeign -> 200 OK
        mockMvc.perform(get("/api/ordenes/{id}/detalle", idOrden))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("EN_REPARACION")))
                .andExpect(jsonPath("$.equipo.marca", is("Lenovo")))
                .andExpect(jsonPath("$.fallbackActivo", is(false)));
    }

    @Test
    void debeEjecutarFallbackYCortarCircuitoCuandoEquipoServiceNoEstaDisponible() throws Exception {
        when(equipoFeignClient.obtenerEquipoPorId(1L))
                .thenThrow(new RuntimeException("Connection refused: equipo-service down"));

        OrdenServicioRequestDto request = new OrdenServicioRequestDto(
                1L,
                LocalDateTime.of(2026, 12, 2, 11, 0, 0),
                "Pantalla parpadea",
                new BigDecimal("180.00"),
                null
        );

        // Llamada 1 con fallo -> ejecuta Fallback sin interrumpir la operacion
        String responseJson = mockMvc.perform(post("/api/ordenes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fallbackActivo", is(true)))
                .andExpect(jsonPath("$.equipo.codigo", is("EQ-FALLBACK-1")))
                .andExpect(jsonPath("$.mensajeResiliencia", containsString("FALLBACK ACTIVO")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long idOrden = objectMapper.readTree(responseJson).get("id").asLong();

        // Llamada 2 con fallo -> supera failureRateThreshold (50% con min 2 llamadas) y abre el Circuit Breaker (OPEN)
        mockMvc.perform(get("/api/ordenes/{id}/detalle", idOrden))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fallbackActivo", is(true)));

        // Verificar que equipoServiceCB pase a estado OPEN en Actuator
        mockMvc.perform(get("/actuator/circuitbreakers"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("OPEN")));
    }

    @Test
    void debeRechazarEquipoInexistenteCon404YDatosInvalidosCon400() throws Exception {
        Request dummyReq = Request.create(Request.HttpMethod.GET, "/api/equipos/999",
                Collections.emptyMap(), null, StandardCharsets.UTF_8, new RequestTemplate());
        when(equipoFeignClient.obtenerEquipoPorId(999L))
                .thenThrow(new FeignException.NotFound("Not Found", dummyReq, null, Collections.emptyMap()));

        OrdenServicioRequestDto request = new OrdenServicioRequestDto(
                999L,
                LocalDateTime.of(2026, 12, 2, 10, 0, 0),
                "Falla de placa madre",
                new BigDecimal("250.00"),
                null
        );

        mockMvc.perform(post("/api/ordenes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));

        mockMvc.perform(put("/api/ordenes/1/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CANCELADO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));
    }
}