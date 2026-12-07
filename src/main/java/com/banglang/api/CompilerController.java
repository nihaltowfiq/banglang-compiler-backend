package com.banglang.api;

import com.banglang.api.dto.CompileRequest;
import com.banglang.api.dto.CompileResponse;
import com.banglang.compiler.CompilerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class CompilerController {

    private final CompilerService compilerService;

    public CompilerController(CompilerService compilerService) {
        this.compilerService = compilerService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "Running...", "compiler", "BangLang Java Engine"));
    }

    @PostMapping("/compile")
    public ResponseEntity<CompileResponse> compile(@RequestBody(required = false) CompileRequest request) {
        String source = (request == null || request.source() == null) ? "" : request.source();
        CompileResponse response = compilerService.compile(source);
        return ResponseEntity.ok(response);
    }
}
