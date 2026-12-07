package com.banglang.compiler.parser;

import com.banglang.api.dto.Diagnostic;
import com.banglang.compiler.lexer.Token;
import com.banglang.compiler.lexer.TokenType;
import com.banglang.compiler.parser.ast.AstNode;

import java.util.ArrayList;
import java.util.List;

public class Parser {

    public record ParseResult(AstNode.ProgramNode program, List<Diagnostic> diagnostics) {
        public boolean hasErrors() {
            return diagnostics.stream().anyMatch(d -> "ERROR".equals(d.severity()));
        }
    }

    private static class ParseException extends RuntimeException {
    }

    private final List<Token> tokens;
    private final List<Diagnostic> diagnostics = new ArrayList<>();
    private int current = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public ParseResult parse() {
        List<AstNode> statements = new ArrayList<>();
        while (!isAtEnd()) {
            try {
                statements.add(statement());
            } catch (ParseException ex) {
                synchronize();
            }
        }
        return new ParseResult(new AstNode.ProgramNode(statements, 1, 1), diagnostics);
    }

    private AstNode statement() {
        if (check(TokenType.INT) || check(TokenType.FLOAT) || check(TokenType.BOOL) || check(TokenType.STRING)) {
            return declaration();
        }
        if (check(TokenType.IF)) {
            return ifStatement();
        }
        if (check(TokenType.WHILE)) {
            return whileStatement();
        }
        if (check(TokenType.FOR)) {
            return forStatement();
        }
        if (check(TokenType.PRINT)) {
            return printStatement();
        }
        if (check(TokenType.IDENTIFIER)) {
            return assignment();
        }
        throw error(peek(), "Expected a statement (declaration, assignment, mudron, jodi, jokhon, or jonno), found '" + peek().lexeme() + "'");
    }

    private AstNode.VarDeclNode declaration() {
        Token typeToken = advance();
        Token nameToken = consume(TokenType.IDENTIFIER, "Expected variable name after type '" + typeToken.lexeme() + "'");
        AstNode initializer = null;
        if (match(TokenType.ASSIGN)) {
            initializer = expression();
        }
        consume(TokenType.SEMICOLON, "Expected ';' after variable declaration");
        return new AstNode.VarDeclNode(typeToken.lexeme(), nameToken.lexeme(), initializer, typeToken.line(), typeToken.column());
    }

    private AstNode.AssignNode assignment() {
        AstNode.AssignNode assign = assignmentClause();
        consume(TokenType.SEMICOLON, "Expected ';' after assignment");
        return assign;
    }

    /**
     * An assignment without its trailing ';' (so it can also be used inside a for-loop header):
     * {@code x = expr}, {@code x++} or {@code x--}. The increment forms are desugared to {@code x = x + 1} / {@code x = x - 1}.
     */
    private AstNode.AssignNode assignmentClause() {
        Token nameToken = consume(TokenType.IDENTIFIER, "Expected identifier");
        if (match(TokenType.PLUSPLUS, TokenType.MINUSMINUS)) {
            Token op = previous();
            String binaryOp = op.type() == TokenType.PLUSPLUS ? "+" : "-";
            AstNode value = new AstNode.BinaryExprNode(
                    binaryOp,
                    new AstNode.IdentifierNode(nameToken.lexeme(), nameToken.line(), nameToken.column()),
                    new AstNode.LiteralNode("purno", "1", op.line(), op.column()),
                    op.line(), op.column());
            return new AstNode.AssignNode(nameToken.lexeme(), value, nameToken.line(), nameToken.column());
        }
        consume(TokenType.ASSIGN, "Expected '=', '++' or '--' after identifier '" + nameToken.lexeme() + "'");
        AstNode value = expression();
        return new AstNode.AssignNode(nameToken.lexeme(), value, nameToken.line(), nameToken.column());
    }

    private AstNode.PrintNode printStatement() {
        Token printToken = consume(TokenType.PRINT, "Expected 'mudron'");
        consume(TokenType.LPAREN, "Expected '(' after 'mudron'");
        AstNode expr = expression();
        consume(TokenType.RPAREN, "Expected ')' after mudron expression");
        consume(TokenType.SEMICOLON, "Expected ';' after mudron statement");
        return new AstNode.PrintNode(expr, printToken.line(), printToken.column());
    }

    private AstNode.IfNode ifStatement() {
        Token ifToken = consume(TokenType.IF, "Expected 'jodi'");
        consume(TokenType.LPAREN, "Expected '(' after 'jodi'");
        AstNode condition = expression();
        consume(TokenType.RPAREN, "Expected ')' after if condition");
        AstNode.BlockNode thenBranch = block();
        AstNode.BlockNode elseBranch = null;
        if (match(TokenType.ELSE)) {
            if (check(TokenType.IF)) {
                // 'noyto jodi (...)': else-if. The nested if becomes the only statement of the else block.
                Token nestedIf = peek();
                AstNode.IfNode nested = ifStatement();
                elseBranch = new AstNode.BlockNode(List.of(nested), nestedIf.line(), nestedIf.column());
            } else {
                elseBranch = block();
            }
        }
        return new AstNode.IfNode(condition, thenBranch, elseBranch, ifToken.line(), ifToken.column());
    }

    private AstNode.WhileNode whileStatement() {
        Token whileToken = consume(TokenType.WHILE, "Expected 'jokhon'");
        consume(TokenType.LPAREN, "Expected '(' after 'jokhon'");
        AstNode condition = expression();
        consume(TokenType.RPAREN, "Expected ')' after while condition");
        AstNode.BlockNode body = block();
        return new AstNode.WhileNode(condition, body, whileToken.line(), whileToken.column());
    }

    private AstNode.ForNode forStatement() {
        Token forToken = consume(TokenType.FOR, "Expected 'jonno'");
        consume(TokenType.LPAREN, "Expected '(' after 'jonno'");

        // initializer: a declaration, an assignment, or empty. Each form consumes its own ';'.
        AstNode init = null;
        if (!match(TokenType.SEMICOLON)) {
            if (check(TokenType.INT) || check(TokenType.FLOAT) || check(TokenType.BOOL) || check(TokenType.STRING)) {
                init = declaration();
            } else if (check(TokenType.IDENTIFIER)) {
                init = assignmentClause();
                consume(TokenType.SEMICOLON, "Expected ';' after for-loop initializer");
            } else {
                throw error(peek(), "Expected a declaration or assignment in for-loop initializer, found '" + peek().lexeme() + "'");
            }
        }

        AstNode condition = null;
        if (!check(TokenType.SEMICOLON)) {
            condition = expression();
        }
        consume(TokenType.SEMICOLON, "Expected ';' after for-loop condition");

        AstNode update = null;
        if (!check(TokenType.RPAREN)) {
            if (!check(TokenType.IDENTIFIER)) {
                throw error(peek(), "Expected an assignment, '++' or '--' in for-loop update, found '" + peek().lexeme() + "'");
            }
            update = assignmentClause();
        }
        consume(TokenType.RPAREN, "Expected ')' after for-loop clauses");

        AstNode.BlockNode body = block();
        return new AstNode.ForNode(init, condition, update, body, forToken.line(), forToken.column());
    }

    private AstNode.BlockNode block() {
        Token lbrace = consume(TokenType.LBRACE, "Expected '{' to start block");
        List<AstNode> statements = new ArrayList<>();
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            try {
                statements.add(statement());
            } catch (ParseException ex) {
                synchronize();
            }
        }
        consume(TokenType.RBRACE, "Expected '}' after block");
        return new AstNode.BlockNode(statements, lbrace.line(), lbrace.column());
    }

    private AstNode expression() {
        return equality();
    }

    private AstNode equality() {
        AstNode expr = comparison();
        while (match(TokenType.EQ, TokenType.NEQ)) {
            Token op = previous();
            AstNode right = comparison();
            expr = new AstNode.BinaryExprNode(op.lexeme(), expr, right, op.line(), op.column());
        }
        return expr;
    }

    private AstNode comparison() {
        AstNode expr = term();
        while (match(TokenType.GT, TokenType.GTE, TokenType.LT, TokenType.LTE)) {
            Token op = previous();
            AstNode right = term();
            expr = new AstNode.BinaryExprNode(op.lexeme(), expr, right, op.line(), op.column());
        }
        return expr;
    }

    private AstNode term() {
        AstNode expr = factor();
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            Token op = previous();
            AstNode right = factor();
            expr = new AstNode.BinaryExprNode(op.lexeme(), expr, right, op.line(), op.column());
        }
        return expr;
    }

    private AstNode factor() {
        AstNode expr = unary();
        while (match(TokenType.STAR, TokenType.SLASH, TokenType.PERCENT)) {
            Token op = previous();
            AstNode right = unary();
            expr = new AstNode.BinaryExprNode(op.lexeme(), expr, right, op.line(), op.column());
        }
        return expr;
    }

    private AstNode unary() {
        if (match(TokenType.BANG, TokenType.MINUS)) {
            Token op = previous();
            AstNode operand = unary();
            return new AstNode.UnaryExprNode(op.lexeme(), operand, op.line(), op.column());
        }
        return primary();
    }

    private AstNode primary() {
        if (match(TokenType.INT_LITERAL)) {
            Token t = previous();
            return new AstNode.LiteralNode("purno", t.lexeme(), t.line(), t.column());
        }
        if (match(TokenType.FLOAT_LITERAL)) {
            Token t = previous();
            return new AstNode.LiteralNode("doshomik", t.lexeme(), t.line(), t.column());
        }
        if (match(TokenType.STRING_LITERAL)) {
            Token t = previous();
            return new AstNode.LiteralNode("borno", t.lexeme(), t.line(), t.column());
        }
        if (match(TokenType.TRUE, TokenType.FALSE)) {
            Token t = previous();
            return new AstNode.LiteralNode("shotto-mittha", t.lexeme(), t.line(), t.column());
        }
        if (match(TokenType.IDENTIFIER)) {
            Token t = previous();
            return new AstNode.IdentifierNode(t.lexeme(), t.line(), t.column());
        }
        if (match(TokenType.LPAREN)) {
            AstNode expr = expression();
            consume(TokenType.RPAREN, "Expected ')' after parenthesized expression");
            return expr;
        }
        throw error(peek(), "Expected expression, found '" + peek().lexeme() + "'");
    }

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) {
            return advance();
        }
        throw error(peek(), message);
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) {
            return false;
        }
        return peek().type() == type;
    }

    private Token advance() {
        if (!isAtEnd()) {
            current++;
        }
        return previous();
    }

    private boolean isAtEnd() {
        return peek().type() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(current);
    }

    private Token previous() {
        return tokens.get(current - 1);
    }

    private ParseException error(Token token, String message) {
        diagnostics.add(Diagnostic.error("PARSER", message, token.line(), token.column()));
        return new ParseException();
    }

    private void synchronize() {
        advance();
        while (!isAtEnd()) {
            if (previous().type() == TokenType.SEMICOLON) {
                return;
            }
            switch (peek().type()) {
                case INT, FLOAT, BOOL, STRING, IF, WHILE, FOR, PRINT, RBRACE -> {
                    return;
                }
                default -> advance();
            }
        }
    }
}
