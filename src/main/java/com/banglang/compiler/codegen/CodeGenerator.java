package com.banglang.compiler.codegen;

import com.banglang.compiler.parser.ast.AstNode;

import java.util.ArrayList;
import java.util.List;

public class CodeGenerator {

    private final List<String> instructions = new ArrayList<>();
    private int tempCount = 0;
    private int labelCount = 0;

    public List<String> generate(AstNode.ProgramNode program) {
        for (AstNode stmt : program.statements()) {
            genStatement(stmt);
        }
        return List.copyOf(instructions);
    }

    private void genStatement(AstNode node) {
        if (node instanceof AstNode.VarDeclNode decl) {
            if (decl.initializer() != null) {
                String valueAddr = genExpression(decl.initializer());
                instructions.add(decl.name() + " = " + valueAddr);
            }
        } else if (node instanceof AstNode.AssignNode assign) {
            String valueAddr = genExpression(assign.value());
            instructions.add(assign.name() + " = " + valueAddr);
        } else if (node instanceof AstNode.PrintNode printNode) {
            String valueAddr = genExpression(printNode.expression());
            instructions.add("print " + valueAddr);
        } else if (node instanceof AstNode.IfNode ifNode) {
            String condAddr = genExpression(ifNode.condition());
            if (ifNode.elseBranch() == null) {
                String endLabel = nextLabel();
                instructions.add("ifFalse " + condAddr + " goto " + endLabel);
                genBlock(ifNode.thenBranch());
                instructions.add(endLabel + ":");
            } else {
                String elseLabel = nextLabel();
                String endLabel = nextLabel();
                instructions.add("ifFalse " + condAddr + " goto " + elseLabel);
                genBlock(ifNode.thenBranch());
                instructions.add("goto " + endLabel);
                instructions.add(elseLabel + ":");
                genBlock(ifNode.elseBranch());
                instructions.add(endLabel + ":");
            }
        } else if (node instanceof AstNode.WhileNode whileNode) {
            String startLabel = nextLabel();
            String endLabel = nextLabel();
            instructions.add(startLabel + ":");
            String condAddr = genExpression(whileNode.condition());
            instructions.add("ifFalse " + condAddr + " goto " + endLabel);
            genBlock(whileNode.body());
            instructions.add("goto " + startLabel);
            instructions.add(endLabel + ":");
        } else if (node instanceof AstNode.ForNode forNode) {
            if (forNode.init() != null) {
                genStatement(forNode.init());
            }
            String startLabel = nextLabel();
            String endLabel = nextLabel();
            instructions.add(startLabel + ":");
            if (forNode.condition() != null) {
                String condAddr = genExpression(forNode.condition());
                instructions.add("ifFalse " + condAddr + " goto " + endLabel);
            }
            genBlock(forNode.body());
            if (forNode.update() != null) {
                genStatement(forNode.update());
            }
            instructions.add("goto " + startLabel);
            instructions.add(endLabel + ":");
        }
    }

    private void genBlock(AstNode.BlockNode block) {
        for (AstNode stmt : block.statements()) {
            genStatement(stmt);
        }
    }

    private String genExpression(AstNode expr) {
        if (expr instanceof AstNode.LiteralNode lit) {
            return lit.rawValue();
        }
        if (expr instanceof AstNode.IdentifierNode ident) {
            return ident.name();
        }
        if (expr instanceof AstNode.UnaryExprNode unary) {
            String operand = genExpression(unary.operand());
            String temp = nextTemp();
            instructions.add(temp + " = " + unary.operator() + operand);
            return temp;
        }
        if (expr instanceof AstNode.BinaryExprNode bin) {
            String left = genExpression(bin.left());
            String right = genExpression(bin.right());
            String temp = nextTemp();
            instructions.add(temp + " = " + left + " " + bin.operator() + " " + right);
            return temp;
        }
        throw new IllegalArgumentException("Unsupported expression node: " + expr.getClass().getName());
    }

    private String nextTemp() {
        return "t" + (++tempCount);
    }

    private String nextLabel() {
        return "L" + (++labelCount);
    }
}
