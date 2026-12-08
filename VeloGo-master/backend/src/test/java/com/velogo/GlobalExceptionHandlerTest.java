package com.velogo;

import com.velogo.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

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

    @Test
    void missingRequestParamReturns400WithParameterName() {
        var ex = new MissingServletRequestParameterException("lat", "Double");
        var res = handler.handleMissingParam(ex);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().message().contains("lat"));
    }
}
