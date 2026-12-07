package com.banglang.api.dto;

import java.util.List;

public record AstJsonNode(
        String id,
        String kind,
        String label,
        String value,
        int line,
        int column,
        List<AstJsonNode> children
) {
}
