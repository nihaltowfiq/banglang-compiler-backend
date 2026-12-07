package com.banglang.api;

import com.banglang.api.dto.CompileResponse;
import com.banglang.api.dto.Diagnostic;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<CompileResponse> handleInvalidJson(HttpMessageNotReadableException ex) {
        CompileResponse body = new CompileResponse(
                false,
                "API",
                Map.of("lexer", "SKIPPED", "parser", "SKIPPED", "semantic", "SKIPPED", "codegen", "SKIPPED"),
                List.of(),
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(Diagnostic.error("API", "Malformed JSON request body", 0, 0))
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<CompileResponse> handleUnexpected(Exception ex) {
        CompileResponse body = new CompileResponse(
                false,
                "INTERNAL",
                Map.of("lexer", "SKIPPED", "parser", "SKIPPED", "semantic", "SKIPPED", "codegen", "SKIPPED"),
                List.of(),
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(Diagnostic.error("INTERNAL", "Unexpected compiler error: " + ex.getMessage(), 0, 0))
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}
