package com.banglang.compiler;

import com.banglang.api.dto.CompileResponse;

/**
 * Standalone CLI runner to test the BangLang compiler pipeline without Spring Boot.
 */
public class CliRunner {
    public static void main(String[] args) {
        String sample = """
                purno a = 10;
                purno b = 20;
                purno c = a + b * 2;
                mudron(c);
                """;

        CompilerService compiler = new CompilerService();
        CompileResponse res = compiler.compile(sample);

        System.out.println("Success: " + res.success());
        System.out.println("Tokens: " + res.tokens().size());
        System.out.println("Symbols: " + res.symbolTable());
        System.out.println("TAC:");
        res.intermediateCode().forEach(line -> System.out.println("  " + line));
        System.out.println("Output: " + res.executionOutput());
        if (!res.diagnostics().isEmpty()) {
            System.out.println("Diagnostics: " + res.diagnostics());
        }
    }
}
