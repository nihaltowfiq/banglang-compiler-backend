package com.banglang.compiler.parser.ast;

import java.util.List;

public sealed interface AstNode permits
        AstNode.ProgramNode,
        AstNode.BlockNode,
        AstNode.VarDeclNode,
        AstNode.AssignNode,
        AstNode.PrintNode,
        AstNode.IfNode,
        AstNode.WhileNode,
        AstNode.ForNode,
        AstNode.BinaryExprNode,
        AstNode.UnaryExprNode,
        AstNode.LiteralNode,
        AstNode.IdentifierNode {

    int line();
    int column();

    record ProgramNode(List<AstNode> statements, int line, int column) implements AstNode {}

    record BlockNode(List<AstNode> statements, int line, int column) implements AstNode {}

    record VarDeclNode(String dataType, String name, AstNode initializer, int line, int column) implements AstNode {}

    record AssignNode(String name, AstNode value, int line, int column) implements AstNode {}

    record PrintNode(AstNode expression, int line, int column) implements AstNode {}

    record IfNode(AstNode condition, BlockNode thenBranch, BlockNode elseBranch, int line, int column) implements AstNode {}

    record WhileNode(AstNode condition, BlockNode body, int line, int column) implements AstNode {}

    /** C-style loop. init, condition and update are each optional (null when omitted). */
    record ForNode(AstNode init, AstNode condition, AstNode update, BlockNode body, int line, int column) implements AstNode {}

    record BinaryExprNode(String operator, AstNode left, AstNode right, int line, int column) implements AstNode {}

    record UnaryExprNode(String operator, AstNode operand, int line, int column) implements AstNode {}

    record LiteralNode(String literalType, String rawValue, int line, int column) implements AstNode {}

    record IdentifierNode(String name, int line, int column) implements AstNode {}
}
