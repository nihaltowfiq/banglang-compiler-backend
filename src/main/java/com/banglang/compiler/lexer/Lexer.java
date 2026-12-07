package com.banglang.compiler.lexer;

import com.banglang.api.dto.Diagnostic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Lexer {

    private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
            Map.entry("purno", TokenType.INT),
            Map.entry("doshomik", TokenType.FLOAT),
            Map.entry("shotto-mittha", TokenType.BOOL),
            Map.entry("borno", TokenType.STRING),
            Map.entry("jodi", TokenType.IF),
            Map.entry("noyto", TokenType.ELSE),
            Map.entry("jokhon", TokenType.WHILE),
            Map.entry("jonno", TokenType.FOR),
            Map.entry("mudron", TokenType.PRINT),
            Map.entry("true", TokenType.TRUE),
            Map.entry("false", TokenType.FALSE)
    );

    public record LexResult(List<Token> tokens, List<Diagnostic> diagnostics) {
        public boolean hasErrors() {
            return diagnostics.stream().anyMatch(d -> "ERROR".equals(d.severity()));
        }
    }

    private final String source;
    private final int length;
    private int pos = 0;
    private int line = 1;
    private int column = 1;

    private final List<Token> tokens = new ArrayList<>();
    private final List<Diagnostic> diagnostics = new ArrayList<>();

    public Lexer(String source) {
        this.source = source == null ? "" : source;
        this.length = this.source.length();
    }

    public LexResult tokenize() {
        while (!isAtEnd()) {
            char c = peek();

            if (c == ' ' || c == '\t' || c == '\r') {
                advance();
            } else if (c == '\n') {
                advance();
                line++;
                column = 1;
            } else if (c == '/' && peekNext() == '/') {
                skipLineComment();
            } else if (c == '"') {
                scanString();
            } else if (Character.isDigit(c)) {
                scanNumber();
            } else if (Character.isLetter(c) || c == '_') {
                scanIdentifierOrKeyword();
            } else {
                scanOperatorOrDelimiter();
            }
        }

        tokens.add(new Token(TokenType.EOF, "EOF", "", line, column));
        return new LexResult(tokens, diagnostics);
    }

    private void skipLineComment() {
        while (!isAtEnd() && peek() != '\n') {
            advance();
        }
    }

    /** Scans a double-quoted string literal. The lexeme keeps its quotes; no escape sequences. */
    private void scanString() {
        int startCol = column;
        int startLine = line;
        int startPos = pos;
        advance(); // opening quote

        while (!isAtEnd() && peek() != '"' && peek() != '\n') {
            advance();
        }

        if (isAtEnd() || peek() == '\n') {
            diagnostics.add(Diagnostic.error("LEXER", "Unterminated string literal", startLine, startCol));
            return;
        }

        advance(); // closing quote
        tokens.add(new Token(TokenType.STRING_LITERAL, "LITERAL", source.substring(startPos, pos), startLine, startCol));
    }

    private void scanNumber() {
        int startCol = column;
        int startPos = pos;
        boolean isFloat = false;

        while (!isAtEnd() && Character.isDigit(peek())) {
            advance();
        }

        if (!isAtEnd() && peek() == '.' && Character.isDigit(peekNext())) {
            isFloat = true;
            advance(); // consume '.'
            while (!isAtEnd() && Character.isDigit(peek())) {
                advance();
            }
        }

        String lexeme = source.substring(startPos, pos);
        if (isFloat) {
            tokens.add(new Token(TokenType.FLOAT_LITERAL, "LITERAL", lexeme, line, startCol));
        } else {
            tokens.add(new Token(TokenType.INT_LITERAL, "LITERAL", lexeme, line, startCol));
        }
    }

    private void scanIdentifierOrKeyword() {
        int startCol = column;
        int startPos = pos;

        while (!isAtEnd() && (Character.isLetterOrDigit(peek()) || peek() == '_')) {
            advance();
        }

        // 'shotto-mittha' is the only keyword containing a hyphen
        if (source.startsWith("-mittha", pos)
                && source.substring(startPos, pos).equals("shotto")
                && !isIdentifierPart(pos + "-mittha".length())) {
            for (int i = 0; i < "-mittha".length(); i++) {
                advance();
            }
        }

        String lexeme = source.substring(startPos, pos);
        TokenType keywordType = KEYWORDS.get(lexeme);
        if (keywordType != null) {
            String category = (keywordType == TokenType.TRUE || keywordType == TokenType.FALSE)
                    ? "LITERAL"
                    : "KEYWORD";
            tokens.add(new Token(keywordType, category, lexeme, line, startCol));
        } else {
            tokens.add(new Token(TokenType.IDENTIFIER, "IDENTIFIER", lexeme, line, startCol));
        }
    }

    private void scanOperatorOrDelimiter() {
        int startCol = column;
        char c = advance();

        switch (c) {
            case '+' -> {
                if (match('+')) {
                    tokens.add(new Token(TokenType.PLUSPLUS, "OPERATOR", "++", line, startCol));
                } else {
                    tokens.add(new Token(TokenType.PLUS, "OPERATOR", "+", line, startCol));
                }
            }
            case '-' -> {
                if (match('-')) {
                    tokens.add(new Token(TokenType.MINUSMINUS, "OPERATOR", "--", line, startCol));
                } else {
                    tokens.add(new Token(TokenType.MINUS, "OPERATOR", "-", line, startCol));
                }
            }
            case '*' -> tokens.add(new Token(TokenType.STAR, "OPERATOR", "*", line, startCol));
            case '/' -> tokens.add(new Token(TokenType.SLASH, "OPERATOR", "/", line, startCol));
            case '%' -> tokens.add(new Token(TokenType.PERCENT, "OPERATOR", "%", line, startCol));
            case '(' -> tokens.add(new Token(TokenType.LPAREN, "DELIMITER", "(", line, startCol));
            case ')' -> tokens.add(new Token(TokenType.RPAREN, "DELIMITER", ")", line, startCol));
            case '{' -> tokens.add(new Token(TokenType.LBRACE, "DELIMITER", "{", line, startCol));
            case '}' -> tokens.add(new Token(TokenType.RBRACE, "DELIMITER", "}", line, startCol));
            case ';' -> tokens.add(new Token(TokenType.SEMICOLON, "DELIMITER", ";", line, startCol));
            case '=' -> {
                if (match('=')) {
                    tokens.add(new Token(TokenType.EQ, "OPERATOR", "==", line, startCol));
                } else {
                    tokens.add(new Token(TokenType.ASSIGN, "OPERATOR", "=", line, startCol));
                }
            }
            case '!' -> {
                if (match('=')) {
                    tokens.add(new Token(TokenType.NEQ, "OPERATOR", "!=", line, startCol));
                } else {
                    tokens.add(new Token(TokenType.BANG, "OPERATOR", "!", line, startCol));
                }
            }
            case '<' -> {
                if (match('=')) {
                    tokens.add(new Token(TokenType.LTE, "OPERATOR", "<=", line, startCol));
                } else {
                    tokens.add(new Token(TokenType.LT, "OPERATOR", "<", line, startCol));
                }
            }
            case '>' -> {
                if (match('=')) {
                    tokens.add(new Token(TokenType.GTE, "OPERATOR", ">=", line, startCol));
                } else {
                    tokens.add(new Token(TokenType.GT, "OPERATOR", ">", line, startCol));
                }
            }
            default -> diagnostics.add(Diagnostic.error(
                    "LEXER",
                    "Unexpected character '" + c + "'",
                    line,
                    startCol
            ));
        }
    }

    private boolean isIdentifierPart(int index) {
        return index < length
                && (Character.isLetterOrDigit(source.charAt(index)) || source.charAt(index) == '_');
    }

    private boolean isAtEnd() {
        return pos >= length;
    }

    private char peek() {
        return isAtEnd() ? '\0' : source.charAt(pos);
    }

    private char peekNext() {
        return (pos + 1 >= length) ? '\0' : source.charAt(pos + 1);
    }

    private char advance() {
        char c = source.charAt(pos++);
        column++;
        return c;
    }

    private boolean match(char expected) {
        if (isAtEnd() || source.charAt(pos) != expected) {
            return false;
        }
        pos++;
        column++;
        return true;
    }
}
