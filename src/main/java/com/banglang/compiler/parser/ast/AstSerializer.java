package com.banglang.compiler.parser.ast;

import com.banglang.api.dto.AstJsonNode;

import java.util.ArrayList;
import java.util.List;

public class AstSerializer {

    private int counter = 0;

    public AstJsonNode serialize(AstNode node) {
        if (node == null) {
            return null;
        }
        String id = "node_" + (++counter);

        if (node instanceof AstNode.ProgramNode p) {
            List<AstJsonNode> children = p.statements().stream().map(this::serialize).toList();
            return new AstJsonNode(id, "Program", "Program", null, p.line(), p.column(), children);
        }
        if (node instanceof AstNode.BlockNode b) {
            List<AstJsonNode> children = b.statements().stream().map(this::serialize).toList();
            return new AstJsonNode(id, "Block", "Block", null, b.line(), b.column(), children);
        }
        if (node instanceof AstNode.VarDeclNode v) {
            List<AstJsonNode> children = new ArrayList<>();
            if (v.initializer() != null) {
                children.add(serialize(v.initializer()));
            }
            return new AstJsonNode(
                    id, "VarDecl", "VarDecl: " + v.dataType() + " " + v.name(),
                    v.dataType() + " " + v.name(), v.line(), v.column(), children
            );
        }
        if (node instanceof AstNode.AssignNode a) {
            return new AstJsonNode(
                    id, "Assign", "Assign: " + a.name() + " =",
                    a.name(), a.line(), a.column(), List.of(serialize(a.value()))
            );
        }
        if (node instanceof AstNode.PrintNode pr) {
            return new AstJsonNode(
                    id, "Print", "Print", null, pr.line(), pr.column(), List.of(serialize(pr.expression()))
            );
        }
        if (node instanceof AstNode.IfNode iff) {
            List<AstJsonNode> children = new ArrayList<>();
            children.add(serialize(iff.condition()));
            children.add(serialize(iff.thenBranch()));
            if (iff.elseBranch() != null) {
                children.add(serialize(iff.elseBranch()));
            }
            return new AstJsonNode(id, "If", "If", null, iff.line(), iff.column(), children);
        }
        if (node instanceof AstNode.WhileNode w) {
            return new AstJsonNode(
                    id, "While", "While", null, w.line(), w.column(),
                    List.of(serialize(w.condition()), serialize(w.body()))
            );
        }
        if (node instanceof AstNode.ForNode f) {
            List<AstJsonNode> children = new ArrayList<>();
            if (f.init() != null) {
                children.add(serialize(f.init()));
            }
            if (f.condition() != null) {
                children.add(serialize(f.condition()));
            }
            if (f.update() != null) {
                children.add(serialize(f.update()));
            }
            children.add(serialize(f.body()));
            return new AstJsonNode(id, "For", "For", null, f.line(), f.column(), children);
        }
        if (node instanceof AstNode.BinaryExprNode bin) {
            return new AstJsonNode(
                    id, "BinaryExpr", "Op: " + bin.operator(), bin.operator(),
                    bin.line(), bin.column(), List.of(serialize(bin.left()), serialize(bin.right()))
            );
        }
        if (node instanceof AstNode.UnaryExprNode un) {
            return new AstJsonNode(
                    id, "UnaryExpr", "Unary: " + un.operator(), un.operator(),
                    un.line(), un.column(), List.of(serialize(un.operand()))
            );
        }
        if (node instanceof AstNode.LiteralNode lit) {
            return new AstJsonNode(
                    id, "Literal", lit.literalType() + ": " + lit.rawValue(), lit.rawValue(),
                    lit.line(), lit.column(), List.of()
            );
        }
        if (node instanceof AstNode.IdentifierNode ident) {
            return new AstJsonNode(
                    id, "Identifier", "Id: " + ident.name(), ident.name(),
                    ident.line(), ident.column(), List.of()
            );
        }

        throw new IllegalArgumentException("Unsupported AST node: " + node.getClass().getName());
    }
}
