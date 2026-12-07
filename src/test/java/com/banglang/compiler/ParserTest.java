package com.banglang.compiler;

import com.banglang.compiler.lexer.Lexer;
import com.banglang.compiler.parser.Parser;
import com.banglang.compiler.parser.ast.AstNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParserTest {

    @Test
    void preservesOperatorPrecedence() {
        var lex = new Lexer("purno x = 2 + 3 * 4;").tokenize();
        var parse = new Parser(lex.tokens()).parse();

        assertFalse(parse.hasErrors());
        AstNode.VarDeclNode decl = (AstNode.VarDeclNode) parse.program().statements().get(0);
        AstNode.BinaryExprNode add = (AstNode.BinaryExprNode) decl.initializer();
        assertEquals("+", add.operator());
        assertInstanceOf(AstNode.LiteralNode.class, add.left());
        AstNode.BinaryExprNode mul = (AstNode.BinaryExprNode) add.right();
        assertEquals("*", mul.operator());
    }

    @Test
    void reportsMissingSemicolon() {
        var lex = new Lexer("purno x = 10").tokenize();
        var parse = new Parser(lex.tokens()).parse();

        assertTrue(parse.hasErrors());
        assertEquals("PARSER", parse.diagnostics().get(0).phase());
    }
}
