package com.banglang.compiler.lexer;

public record Token(
        TokenType type,
        String category,
        String lexeme,
        int line,
        int column
) {
}
