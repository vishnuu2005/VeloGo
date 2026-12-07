package com.velogo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.velogo.controller.ScheduledRideController;
import com.velogo.domain.enums.ScheduledRideStatus;
import com.velogo.dto.ScheduledRideDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.GlobalExceptionHandler;
import com.velogo.service.ScheduledRideService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ScheduledRideControllerTest {

    @Mock
    private ScheduledRideService scheduledRideService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders.standaloneSetup(new ScheduledRideController(scheduledRideService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void postCreatesScheduledRide() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusHours(2).withNano(0);
        var response = new ScheduledRideDtos.ScheduledRideResponse(
                "sr-101", "u-cust-001", "Indiranagar Metro", "Kempegowda Airport",
                future, ScheduledRideStatus.SCHEDULED, LocalDateTime.now().withNano(0)
        );
        when(scheduledRideService.create(any())).thenReturn(response);

        var request = new ScheduledRideDtos.CreateRequest(
                "u-cust-001", "Indiranagar Metro", "Kempegowda Airport", future
        );

        mockMvc.perform(post("/api/scheduled-rides")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("sr-101"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }

    @Test
    void postReturns400OnPastOrConflictingSlot() throws Exception {
        LocalDateTime past = LocalDateTime.now().minusMinutes(5).withNano(0);
        when(scheduledRideService.create(any()))
                .thenThrow(new BadRequestException("Scheduled time must be in the future."));

        var request = new ScheduledRideDtos.CreateRequest(
                "u-cust-001", "MG Road", "Whitefield", past
        );

        mockMvc.perform(post("/api/scheduled-rides")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Scheduled time must be in the future."));
    }

    @Test
    void getByUserIdReturnsScheduledRides() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusHours(4).withNano(0);
        var response = new ScheduledRideDtos.ScheduledRideResponse(
                "sr-101", "u-cust-001", "HSR Layout", "Electronic City",
                future, ScheduledRideStatus.SCHEDULED, LocalDateTime.now().withNano(0)
        );
        when(scheduledRideService.getByUserId("u-cust-001")).thenReturn(List.of(response));

        mockMvc.perform(get("/api/scheduled-rides/user/u-cust-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("sr-101"))
                .andExpect(jsonPath("$[0].userId").value("u-cust-001"));
    }

    @Test
    void patchCancelUpdatesStatus() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusHours(4).withNano(0);
        var response = new ScheduledRideDtos.ScheduledRideResponse(
                "sr-101", "u-cust-001", "HSR Layout", "Electronic City",
                future, ScheduledRideStatus.CANCELLED, LocalDateTime.now().withNano(0)
        );
        when(scheduledRideService.cancel("sr-101")).thenReturn(response);

        mockMvc.perform(patch("/api/scheduled-rides/sr-101/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void deleteRemovesScheduledRide() throws Exception {
        doNothing().when(scheduledRideService).delete("sr-101");

        mockMvc.perform(delete("/api/scheduled-rides/sr-101"))
                .andExpect(status().isNoContent());
    }
}

