package com.banglang.compiler;

import com.banglang.compiler.lexer.Lexer;
import com.banglang.compiler.lexer.TokenType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LexerTest {

    @Test
    void tokenizesDeclarationAndExpression() {
        Lexer.LexResult result = new Lexer("purno age = 20;").tokenize();
        assertFalse(result.hasErrors());
        assertEquals(6, result.tokens().size()); // purno, age, =, 20, ;, EOF
        assertEquals(TokenType.INT, result.tokens().get(0).type());
        assertEquals(TokenType.IDENTIFIER, result.tokens().get(1).type());
        assertEquals(TokenType.ASSIGN, result.tokens().get(2).type());
        assertEquals(TokenType.INT_LITERAL, result.tokens().get(3).type());
        assertEquals(TokenType.SEMICOLON, result.tokens().get(4).type());
        assertEquals(TokenType.EOF, result.tokens().get(5).type());
    }

    @Test
    void skipsSingleLineComments() {
        String code = "// comment line\npurno x = 5;";
        Lexer.LexResult result = new Lexer(code).tokenize();
        assertFalse(result.hasErrors());
        assertEquals(TokenType.INT, result.tokens().get(0).type());
        assertEquals(2, result.tokens().get(0).line());
    }

    @Test
    void recognizesBanglaKeywords() {
        Lexer.LexResult result = new Lexer(
                "purno doshomik shotto-mittha jodi noyto jokhon jonno").tokenize();
        assertFalse(result.hasErrors());
        TokenType[] expected = {
                TokenType.INT, TokenType.FLOAT, TokenType.BOOL, TokenType.IF,
                TokenType.ELSE, TokenType.WHILE, TokenType.FOR, TokenType.EOF
        };
        assertEquals(expected.length, result.tokens().size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], result.tokens().get(i).type());
        }
        assertEquals("shotto-mittha", result.tokens().get(2).lexeme());
    }

    @Test
    void oldEnglishKeywordsAreNowIdentifiers() {
        Lexer.LexResult result = new Lexer("int while shotto-mitthaX").tokenize();
        assertEquals(TokenType.IDENTIFIER, result.tokens().get(0).type());
        assertEquals(TokenType.IDENTIFIER, result.tokens().get(1).type());
        // 'shotto-mitthaX' is not the keyword: it lexes as shotto, '-', mitthaX
        assertEquals(TokenType.IDENTIFIER, result.tokens().get(2).type());
        assertEquals(TokenType.MINUS, result.tokens().get(3).type());
        assertEquals(TokenType.IDENTIFIER, result.tokens().get(4).type());
    }

    @Test
    void tokenizesStringLiteralWithSpaces() {
        Lexer.LexResult result = new Lexer("borno s = \"a b c\";").tokenize();
        assertFalse(result.hasErrors());
        assertEquals(TokenType.STRING, result.tokens().get(0).type());
        assertEquals(TokenType.STRING_LITERAL, result.tokens().get(3).type());
        assertEquals("\"a b c\"", result.tokens().get(3).lexeme());
    }

    @Test
    void reportsUnterminatedString() {
        Lexer.LexResult result = new Lexer("mudron(\"oops);").tokenize();
        assertTrue(result.hasErrors());
        assertEquals("Unterminated string literal", result.diagnostics().get(0).message());
    }

    @Test
    void tokenizesIncrementAndDecrement() {
        Lexer.LexResult result = new Lexer("i++ j-- a + b").tokenize();
        assertFalse(result.hasErrors());
        assertEquals(TokenType.PLUSPLUS, result.tokens().get(1).type());
        assertEquals(TokenType.MINUSMINUS, result.tokens().get(3).type());
        assertEquals(TokenType.PLUS, result.tokens().get(5).type());
    }

    @Test
    void reportsUnexpectedCharacter() {
        Lexer.LexResult result = new Lexer("purno a = @;").tokenize();
        assertTrue(result.hasErrors());
        assertEquals("LEXER", result.diagnostics().get(0).phase());
    }
}
