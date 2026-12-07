package com.banglang.api.dto;

import com.banglang.compiler.lexer.Token;

import java.util.List;
import java.util.Map;

public record CompileResponse(
        boolean success,
        String failedPhase,
        Map<String, String> phaseStatus,
        List<Token> tokens,
        AstJsonNode ast,
        List<SymbolEntry> symbolTable,
        List<String> intermediateCode,
        List<String> executionOutput,
        List<Diagnostic> diagnostics
) {
}
