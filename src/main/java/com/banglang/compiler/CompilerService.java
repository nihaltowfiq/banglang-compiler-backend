package com.banglang.compiler;

import com.banglang.api.dto.AstJsonNode;
import com.banglang.api.dto.CompileResponse;
import com.banglang.api.dto.Diagnostic;
import com.banglang.api.dto.SymbolEntry;
import com.banglang.compiler.codegen.CodeGenerator;
import com.banglang.compiler.codegen.TacInterpreter;
import com.banglang.compiler.lexer.Lexer;
import com.banglang.compiler.lexer.Token;
import com.banglang.compiler.parser.Parser;
import com.banglang.compiler.parser.ast.AstSerializer;
import com.banglang.compiler.semantic.SemanticAnalyzer;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CompilerService {

    public CompileResponse compile(String source) {
        Map<String, String> phaseStatus = new LinkedHashMap<>();
        phaseStatus.put("lexer", "PENDING");
        phaseStatus.put("parser", "SKIPPED");
        phaseStatus.put("semantic", "SKIPPED");
        phaseStatus.put("codegen", "SKIPPED");

        List<Diagnostic> allDiagnostics = new ArrayList<>();

        // Phase 1: Lexical Analysis
        Lexer lexer = new Lexer(source);
        Lexer.LexResult lexResult = lexer.tokenize();
        List<Token> tokens = lexResult.tokens();
        allDiagnostics.addAll(lexResult.diagnostics());

        if (lexResult.hasErrors()) {
            phaseStatus.put("lexer", "FAILED");
            return new CompileResponse(
                    false, "LEXER", phaseStatus, tokens, null,
                    List.of(), List.of(), List.of(), allDiagnostics
            );
        }
        phaseStatus.put("lexer", "PASSED");

        // Phase 2: Syntax Analysis & AST Construction
        Parser parser = new Parser(tokens);
        Parser.ParseResult parseResult = parser.parse();
        allDiagnostics.addAll(parseResult.diagnostics());

        if (parseResult.hasErrors()) {
            phaseStatus.put("parser", "FAILED");
            return new CompileResponse(
                    false, "PARSER", phaseStatus, tokens, null,
                    List.of(), List.of(), List.of(), allDiagnostics
            );
        }
        phaseStatus.put("parser", "PASSED");
        AstJsonNode astJson = new AstSerializer().serialize(parseResult.program());

        // Phase 3: Semantic Analysis & Symbol Table
        SemanticAnalyzer semanticAnalyzer = new SemanticAnalyzer();
        SemanticAnalyzer.SemanticResult semanticResult = semanticAnalyzer.analyze(parseResult.program());
        List<SymbolEntry> symbolTable = semanticResult.symbolTable();
        allDiagnostics.addAll(semanticResult.diagnostics());

        if (semanticResult.hasErrors()) {
            phaseStatus.put("semantic", "FAILED");
            return new CompileResponse(
                    false, "SEMANTIC", phaseStatus, tokens, astJson,
                    symbolTable, List.of(), List.of(), allDiagnostics
            );
        }
        phaseStatus.put("semantic", "PASSED");

        // Phase 4: Intermediate Code Generation (TAC)
        CodeGenerator codeGenerator = new CodeGenerator();
        List<String> tac = codeGenerator.generate(parseResult.program());
        phaseStatus.put("codegen", "PASSED");

        // Optional TAC Interpreter execution
        List<String> executionOutput;
        try {
            executionOutput = new TacInterpreter().execute(tac);
        } catch (ArithmeticException ex) {
            allDiagnostics.add(Diagnostic.warning("RUNTIME", ex.getMessage(), 0, 0));
            executionOutput = List.of();
        }

        return new CompileResponse(
                true, null, phaseStatus, tokens, astJson,
                symbolTable, tac, executionOutput, allDiagnostics
        );
    }
}
