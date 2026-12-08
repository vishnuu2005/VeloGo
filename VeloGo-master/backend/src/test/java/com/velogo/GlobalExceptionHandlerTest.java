package com.velogo;

import com.velogo.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void malformedJsonReturns400InsteadOf500() {
        var ex = new HttpMessageNotReadableException("bad json", new MockHttpInputMessage("{}".getBytes(StandardCharsets.UTF_8)));
        var res = handler.handleMalformedJson(ex);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals("Malformed JSON", res.getBody().error());
    }

    @RestController
    private static class TestTypeMismatchController {
        @GetMapping("/test-type-mismatch")
        public String test(@RequestParam Double lat) {
            return String.valueOf(lat);
        }
    }

    @Test
    void typeMismatchReturns400WithParameterName() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new TestTypeMismatchController())
                .setControllerAdvice(handler)
                .build();

        mockMvc.perform(get("/test-type-mismatch").param("lat", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid Parameter"))
                .andExpect(jsonPath("$.message").value("Parameter 'lat' has an invalid value."));
    }

    @Test
    void missingRequestParamReturns400WithParameterName() {
        var ex = new MissingServletRequestParameterException("lat", "Double");
        var res = handler.handleMissingParam(ex);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().message().contains("lat"));
    }
}
