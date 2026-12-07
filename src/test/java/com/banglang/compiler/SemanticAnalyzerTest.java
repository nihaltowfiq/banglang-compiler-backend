package com.banglang.compiler;

import com.banglang.compiler.lexer.Lexer;
import com.banglang.compiler.parser.Parser;
import com.banglang.compiler.semantic.SemanticAnalyzer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SemanticAnalyzerTest {

    private SemanticAnalyzer.SemanticResult analyze(String code) {
        var lex = new Lexer(code).tokenize();
        var parse = new Parser(lex.tokens()).parse();
        assertFalse(parse.hasErrors());
        return new SemanticAnalyzer().analyze(parse.program());
    }

    @Test
    void detectsUndeclaredVariable() {
        var res = analyze("x = 10;");
        assertTrue(res.hasErrors());
        assertTrue(res.diagnostics().get(0).message().contains("Undeclared variable"));
    }

    @Test
    void detectsDuplicateDeclaration() {
        var res = analyze("purno x = 1; purno x = 2;");
        assertTrue(res.hasErrors());
        assertTrue(res.diagnostics().get(0).message().contains("Duplicate declaration"));
    }

    @Test
    void detectsTypeMismatch() {
        var res = analyze("purno x = true;");
        assertTrue(res.hasErrors());
        assertTrue(res.diagnostics().get(0).message().contains("Type mismatch"));
    }
}
