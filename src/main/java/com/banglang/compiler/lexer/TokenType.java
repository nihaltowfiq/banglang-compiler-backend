package com.banglang.compiler.lexer;

public enum TokenType {
    // Keywords
    INT,
    FLOAT,
    BOOL,
    STRING,
    IF,
    ELSE,
    WHILE,
    FOR,
    PRINT,
    TRUE,
    FALSE,

    // Identifiers and Literals
    IDENTIFIER,
    INT_LITERAL,
    FLOAT_LITERAL,
    STRING_LITERAL,

    // Arithmetic Operators
    PLUS,
    MINUS,
    STAR,
    SLASH,
    PERCENT,
    PLUSPLUS,
    MINUSMINUS,

    // Assignment & Relational Operators
    ASSIGN,
    EQ,
    NEQ,
    LT,
    LTE,
    GT,
    GTE,
    BANG,

    // Delimiters
    LPAREN,
    RPAREN,
    LBRACE,
    RBRACE,
    SEMICOLON,

    // End of File
    EOF
}
