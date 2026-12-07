package com.banglang.api.dto;

public record SymbolEntry(
        String name,
        String type,
        String scope,
        int line
) {
}
