package com.velogo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.velogo.controller.TrustedContactController;
import com.velogo.dto.TrustedContactDtos;
import com.velogo.exception.GlobalExceptionHandler;
import com.velogo.service.TrustedContactService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class TrustedContactControllerTest {

    @Mock
    private TrustedContactService trustedContactService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        mockMvc = MockMvcBuilders.standaloneSetup(new TrustedContactController(trustedContactService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .build();
    }

    @Test
    void postCreatesTrustedContact() throws Exception {
        var res = new TrustedContactDtos.TrustedContactResponse(
                "tc-1", "u-cust-001", "Sunita Sharma", "+919876543299", "Mother", true
        );
        when(trustedContactService.create(any())).thenReturn(res);

        var req = new TrustedContactDtos.CreateRequest(
                "u-cust-001", "Sunita Sharma", "+919876543299", "Mother", true
        );

        mockMvc.perform(post("/api/trusted-contacts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("tc-1"))
                .andExpect(jsonPath("$.isPrimary").value(true));
    }

    @Test
    void getByUserIdReturnsContacts() throws Exception {
        var res = new TrustedContactDtos.TrustedContactResponse(
                "tc-1", "u-cust-001", "Sunita Sharma", "+919876543299", "Mother", true
        );
        when(trustedContactService.getByUserId("u-cust-001")).thenReturn(List.of(res));

        mockMvc.perform(get("/api/trusted-contacts/user/u-cust-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Sunita Sharma"));
    }

    @Test
    void putUpdatesContact() throws Exception {
        var res = new TrustedContactDtos.TrustedContactResponse(
                "tc-1", "u-cust-001", "Sunita S.", "+919876543299", "Parent", true
        );
        when(trustedContactService.update(eq("tc-1"), any())).thenReturn(res);

        var req = new TrustedContactDtos.UpdateRequest("Sunita S.", null, "Parent", true);

        mockMvc.perform(put("/api/trusted-contacts/tc-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sunita S."));
    }

    @Test
    void deleteRemovesContact() throws Exception {
        doNothing().when(trustedContactService).delete("tc-1");

        mockMvc.perform(delete("/api/trusted-contacts/tc-1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void postSosTriggersAlert() throws Exception {
        var contact = new TrustedContactDtos.TrustedContactResponse(
                "tc-1", "u-cust-001", "Sunita Sharma", "+919876543299", "Mother", true
        );
        var sos = new TrustedContactDtos.SosAlertResponse(
                "sos-1", "u-cust-001", "MG Road, Bengaluru", "Need help",
                1, List.of(contact), LocalDateTime.now().withNano(0)
        );
        when(trustedContactService.triggerSos(any())).thenReturn(sos);

        var req = new TrustedContactDtos.SosRequest("u-cust-001", "MG Road, Bengaluru", "Need help");

        mockMvc.perform(post("/api/trusted-contacts/sos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertId").value("sos-1"))
                .andExpect(jsonPath("$.notifiedCount").value(1));
    }
}

