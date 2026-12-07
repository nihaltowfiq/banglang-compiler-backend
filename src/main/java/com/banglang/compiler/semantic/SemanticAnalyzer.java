package com.banglang.compiler.semantic;

import com.banglang.api.dto.Diagnostic;
import com.banglang.api.dto.SymbolEntry;
import com.banglang.compiler.parser.ast.AstNode;

import java.util.ArrayList;
import java.util.List;

public class SemanticAnalyzer {

    public record SemanticResult(List<SymbolEntry> symbolTable, List<Diagnostic> diagnostics) {
        public boolean hasErrors() {
            return diagnostics.stream().anyMatch(d -> "ERROR".equals(d.severity()));
        }
    }

    private final SymbolTable symbolTable = new SymbolTable();
    private final List<Diagnostic> diagnostics = new ArrayList<>();
    private int blockCounter = 0;

    public SemanticResult analyze(AstNode.ProgramNode program) {
        for (AstNode stmt : program.statements()) {
            checkStatement(stmt);
        }
        return new SemanticResult(symbolTable.getAllEntries(), diagnostics);
    }

    private void checkStatement(AstNode node) {
        if (node instanceof AstNode.VarDeclNode decl) {
            if (!symbolTable.declare(decl.name(), decl.dataType(), decl.line())) {
                diagnostics.add(Diagnostic.error(
                        "SEMANTIC",
                        "Duplicate declaration of variable '" + decl.name() + "' in scope '" + symbolTable.currentScopeName() + "'",
                        decl.line(), decl.column()
                ));
            }
            if (decl.initializer() != null) {
                String exprType = inferExpressionType(decl.initializer());
                if (exprType != null && !isAssignable(decl.dataType(), exprType)) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Type mismatch: cannot assign '" + exprType + "' to variable '" + decl.name() + "' of type '" + decl.dataType() + "'",
                            decl.line(), decl.column()
                    ));
                }
            }
        } else if (node instanceof AstNode.AssignNode assign) {
            SymbolEntry entry = symbolTable.lookup(assign.name());
            if (entry == null) {
                diagnostics.add(Diagnostic.error(
                        "SEMANTIC",
                        "Undeclared variable '" + assign.name() + "'",
                        assign.line(), assign.column()
                ));
                inferExpressionType(assign.value());
                return;
            }
            String exprType = inferExpressionType(assign.value());
            if (exprType != null && !isAssignable(entry.type(), exprType)) {
                diagnostics.add(Diagnostic.error(
                        "SEMANTIC",
                        "Type mismatch: cannot assign '" + exprType + "' to variable '" + assign.name() + "' of type '" + entry.type() + "'",
                        assign.line(), assign.column()
                ));
            }
        } else if (node instanceof AstNode.PrintNode printNode) {
            inferExpressionType(printNode.expression());
        } else if (node instanceof AstNode.IfNode ifNode) {
            String condType = inferExpressionType(ifNode.condition());
            if (condType != null && !"shotto-mittha".equals(condType)) {
                diagnostics.add(Diagnostic.error(
                        "SEMANTIC",
                        "Condition in 'jodi' statement must be of type 'shotto-mittha', found '" + condType + "'",
                        ifNode.line(), ifNode.column()
                ));
            }
            checkBlock(ifNode.thenBranch(), "if_block_" + (++blockCounter));
            if (ifNode.elseBranch() != null) {
                checkBlock(ifNode.elseBranch(), "else_block_" + blockCounter);
            }
        } else if (node instanceof AstNode.WhileNode whileNode) {
            String condType = inferExpressionType(whileNode.condition());
            if (condType != null && !"shotto-mittha".equals(condType)) {
                diagnostics.add(Diagnostic.error(
                        "SEMANTIC",
                        "Condition in 'jokhon' statement must be of type 'shotto-mittha', found '" + condType + "'",
                        whileNode.line(), whileNode.column()
                ));
            }
            checkBlock(whileNode.body(), "while_block_" + (++blockCounter));
        } else if (node instanceof AstNode.ForNode forNode) {
            // The header variables live in their own scope that wraps the body's scope.
            int id = ++blockCounter;
            symbolTable.enterScope("for_block_" + id);
            if (forNode.init() != null) {
                checkStatement(forNode.init());
            }
            if (forNode.condition() != null) {
                String condType = inferExpressionType(forNode.condition());
                if (condType != null && !"shotto-mittha".equals(condType)) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Condition in 'jonno' statement must be of type 'shotto-mittha', found '" + condType + "'",
                            forNode.line(), forNode.column()
                    ));
                }
            }
            if (forNode.update() != null) {
                checkStatement(forNode.update());
            }
            checkBlock(forNode.body(), "for_body_" + id);
            symbolTable.exitScope();
        }
    }

    private void checkBlock(AstNode.BlockNode block, String scopeName) {
        symbolTable.enterScope(scopeName);
        for (AstNode stmt : block.statements()) {
            checkStatement(stmt);
        }
        symbolTable.exitScope();
    }

    private String inferExpressionType(AstNode expr) {
        if (expr instanceof AstNode.LiteralNode lit) {
            return lit.literalType();
        }
        if (expr instanceof AstNode.IdentifierNode ident) {
            SymbolEntry entry = symbolTable.lookup(ident.name());
            if (entry == null) {
                diagnostics.add(Diagnostic.error(
                        "SEMANTIC",
                        "Undeclared variable '" + ident.name() + "'",
                        ident.line(), ident.column()
                ));
                return null;
            }
            return entry.type();
        }
        if (expr instanceof AstNode.UnaryExprNode unary) {
            String operandType = inferExpressionType(unary.operand());
            if (operandType == null) {
                return null;
            }
            if ("!".equals(unary.operator())) {
                if (!"shotto-mittha".equals(operandType)) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Operator '!' requires 'shotto-mittha' operand, found '" + operandType + "'",
                            unary.line(), unary.column()
                    ));
                    return null;
                }
                return "shotto-mittha";
            }
            if ("-".equals(unary.operator())) {
                if (!isNumeric(operandType)) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Unary '-' requires numeric operand, found '" + operandType + "'",
                            unary.line(), unary.column()
                    ));
                    return null;
                }
                return operandType;
            }
        }
        if (expr instanceof AstNode.BinaryExprNode bin) {
            String leftType = inferExpressionType(bin.left());
            String rightType = inferExpressionType(bin.right());
            if (leftType == null || rightType == null) {
                return null;
            }
            String op = bin.operator();
            if ("+".equals(op) && "borno".equals(leftType) && "borno".equals(rightType)) {
                return "borno"; // string concatenation
            }
            if ("+".equals(op) || "-".equals(op) || "*".equals(op) || "/".equals(op) || "%".equals(op)) {
                if (!isNumeric(leftType) || !isNumeric(rightType)) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Arithmetic operator '" + op + "' requires numeric operands, found '" + leftType + "' and '" + rightType + "'",
                            bin.line(), bin.column()
                    ));
                    return null;
                }
                if ("%".equals(op) && ("doshomik".equals(leftType) || "doshomik".equals(rightType))) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Modulo operator '%' requires 'purno' operands",
                            bin.line(), bin.column()
                    ));
                    return null;
                }
                return ("doshomik".equals(leftType) || "doshomik".equals(rightType)) ? "doshomik" : "purno";
            }
            if (">".equals(op) || "<".equals(op) || ">=".equals(op) || "<=".equals(op)) {
                if (!isNumeric(leftType) || !isNumeric(rightType)) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Relational operator '" + op + "' requires numeric operands, found '" + leftType + "' and '" + rightType + "'",
                            bin.line(), bin.column()
                    ));
                    return null;
                }
                return "shotto-mittha";
            }
            if ("==".equals(op) || "!=".equals(op)) {
                boolean compatible = leftType.equals(rightType) || (isNumeric(leftType) && isNumeric(rightType));
                if (!compatible) {
                    diagnostics.add(Diagnostic.error(
                            "SEMANTIC",
                            "Equality operator '" + op + "' cannot compare '" + leftType + "' and '" + rightType + "'",
                            bin.line(), bin.column()
                    ));
                    return null;
                }
                return "shotto-mittha";
            }
        }
        return null;
    }

    private boolean isNumeric(String type) {
        return "purno".equals(type) || "doshomik".equals(type);
    }

    private boolean isAssignable(String targetType, String sourceType) {
        if (targetType.equals(sourceType)) {
            return true;
        }
        return "doshomik".equals(targetType) && "purno".equals(sourceType);
    }
}
