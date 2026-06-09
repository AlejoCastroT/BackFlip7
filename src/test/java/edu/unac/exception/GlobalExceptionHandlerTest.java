package edu.unac.exception;

import edu.unac.dto.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.HttpMessageNotReadableException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleMalformedJsonUsesTheMostSpecificCauseMessage() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "Malformed JSON",
                new RuntimeException("boom"),
                null
        );

        ApiErrorResponse response = handler.handleMalformedJson(exception).getBody();

        assertEquals(400, response.status());
        assertEquals("Malformed JSON request", response.message());
        assertTrue(response.errors().contains("boom"));
    }

    @Test
    void handleMalformedJsonFallsBackToTheDefaultMessageWhenTheCauseIsBlank() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "Malformed JSON",
                new RuntimeException(" "),
                null
        );

        ApiErrorResponse response = handler.handleMalformedJson(exception).getBody();

        assertEquals(400, response.status());
        assertEquals("Malformed JSON request", response.message());
        assertTrue(response.errors().contains("Malformed request body."));
    }

    @Test
    void handleMalformedJsonFallsBackToTheDefaultMessageWhenTheCauseIsMissing() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "Malformed JSON",
                new RuntimeException("boom"),
                null
        ) {
            @Override
            public Throwable getMostSpecificCause() {
                return null;
            }
        };

        ApiErrorResponse response = handler.handleMalformedJson(exception).getBody();

        assertEquals(400, response.status());
        assertEquals("Malformed JSON request", response.message());
        assertTrue(response.errors().contains("Malformed request body."));
    }

    @Test
    void handleMalformedJsonFallsBackToTheDefaultMessageWhenTheCauseMessageIsNull() {
        HttpMessageNotReadableException exception = new HttpMessageNotReadableException(
                "Malformed JSON",
                new RuntimeException(),
                null
        );

        ApiErrorResponse response = handler.handleMalformedJson(exception).getBody();

        assertEquals(400, response.status());
        assertEquals("Malformed JSON request", response.message());
        assertTrue(response.errors().contains("Malformed request body."));
    }
}
