package com.banglang.api.dto;

public record Diagnostic(
        String phase,
        String severity,
        String message,
        int line,
        int column
) {
    public static Diagnostic error(String phase, String message, int line, int column) {
        return new Diagnostic(phase, "ERROR", message, line, column);
    }

    public static Diagnostic warning(String phase, String message, int line, int column) {
        return new Diagnostic(phase, "WARNING", message, line, column);
    }
}
