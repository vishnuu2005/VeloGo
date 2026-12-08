package com.velogo;

import com.velogo.controller.GeoController;
import com.velogo.exception.GlobalExceptionHandler;
import com.velogo.service.GeocodingService;
import com.velogo.service.RoutingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class GeoControllerTest {

    @Mock
    private GeocodingService geocodingService;
    @Mock
    private RoutingService routingService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new GeoController(geocodingService, routingService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void reverseGeocodeRejectsOutOfRangeLatitude() throws Exception {
        mockMvc.perform(get("/api/v1/geo/reverse").param("lat", "120.5").param("lng", "77.59"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchRejectsBlankQuery() throws Exception {
        mockMvc.perform(get("/api/v1/geo/search").param("q", "   "))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reverseGeocodeRejectsNaNAndInfinityCoordinates() throws Exception {
        mockMvc.perform(get("/api/v1/geo/reverse").param("lat", "NaN").param("lng", "77.59"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/geo/reverse").param("lat", "12.97").param("lng", "Infinity"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/geo/reverse").param("lat", "-Infinity").param("lng", "77.59"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(geocodingService);
    }

    @Test
    void searchRejectsNaNCoordinatesUnpairedParamsAndOversizedQuery() throws Exception {
        mockMvc.perform(get("/api/v1/geo/search").param("q", "MG Road").param("lat", "NaN").param("lng", "77.59"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/geo/search").param("q", "MG Road").param("lat", "12.97"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/geo/search").param("q", "a".repeat(201)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(geocodingService);
    }

    @Test
    void routeRejectsOutOfRangeOrInfiniteCoordinates() throws Exception {
        mockMvc.perform(get("/api/v1/geo/route")
                        .param("fromLat", "1e500")
                        .param("fromLng", "77.59")
                        .param("toLat", "12.93")
                        .param("toLng", "77.62"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/geo/route")
                        .param("fromLat", "12.97")
                        .param("fromLng", "77.59")
                        .param("toLat", "12.93")
                        .param("toLng", "181.0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(routingService);
    }

    @Test
    void routeReturnsRouteInfoForValidCoordinates() throws Exception {
        RoutingService.RouteInfo info = new RoutingService.RouteInfo(
                new BigDecimal("4.20"), 12, List.of(List.of(12.97, 77.59), List.of(12.93, 77.62))
        );
        when(routingService.getRoute(
                new BigDecimal("12.97"), new BigDecimal("77.59"),
                new BigDecimal("12.93"), new BigDecimal("77.62")
        )).thenReturn(info);

        mockMvc.perform(get("/api/v1/geo/route")
                        .param("fromLat", "12.97")
                        .param("fromLng", "77.59")
                        .param("toLat", "12.93")
                        .param("toLng", "77.62"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distanceKm").value(4.20))
                .andExpect(jsonPath("$.durationMinutes").value(12));
    }
}
