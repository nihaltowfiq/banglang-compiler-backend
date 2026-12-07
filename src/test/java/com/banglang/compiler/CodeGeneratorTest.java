package com.banglang.compiler;

import com.banglang.api.dto.CompileResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CodeGeneratorTest {

    @Test
    void generatesExpectedTacAndOutputForDemoProgram() {
        String code = """
                purno a = 10;
                purno b = 20;
                purno c = a + b * 2;
                mudron(c);
                """;
        CompilerService service = new CompilerService();
        CompileResponse res = service.compile(code);

        assertTrue(res.success());
        assertEquals(List.of(
                "a = 10",
                "b = 20",
                "t1 = b * 2",
                "t2 = a + t1",
                "c = t2",
                "print c"
        ), res.intermediateCode());
        assertEquals(List.of("50"), res.executionOutput());
    }

    @Test
    void printsAndConcatenatesStringsWithSpaces() {
        String code = "mudron(\"KAZI NIHAL TOWFIQ\"); borno a = \"Hello, \"; borno b = a + \"World = 1\"; mudron(b);";
        CompileResponse res = new CompilerService().compile(code);

        assertTrue(res.success(), () -> String.valueOf(res.diagnostics()));
        assertEquals(List.of("KAZI NIHAL TOWFIQ", "Hello, World = 1"), res.executionOutput());
    }

    private List<String> run(String code) {
        CompileResponse res = new CompilerService().compile(code);
        assertTrue(res.success(), () -> String.valueOf(res.diagnostics()));
        return res.executionOutput();
    }

    @Test
    void jonnoLoopWorksLikeForLoop() {
        // the exact snippet from the feature request
        assertEquals(List.of("0", "1", "2", "3", "4"),
                run("jonno(purno i = 0; i < 5; i++) {\n    mudron(i);\n}"));
    }

    @Test
    void jonnoSupportsDecrementAssignmentUpdateAndOmittedParts() {
        assertEquals(List.of("3", "2", "1"), run("jonno (purno i = 3; i > 0; i--) { mudron(i); }"));
        assertEquals(List.of("0", "2", "4"), run("jonno (purno i = 0; i < 6; i = i + 2) { mudron(i); }"));
        // empty initializer: the variable is declared before the loop
        assertEquals(List.of("0", "1", "2"),
                run("purno n = 0; jonno (; n < 3; n++) { mudron(n); }"));
        // empty update: the body advances the counter itself
        assertEquals(List.of("0", "1", "2"),
                run("jonno (purno n = 0; n < 3;) { mudron(n); n++; }"));
    }

    @Test
    void nestedJonnoLoops() {
        assertEquals(List.of("0", "0", "0", "1", "1", "0", "1", "1"),
                run("jonno (purno i = 0; i < 2; i++) { jonno (purno j = 0; j < 2; j++) { mudron(i); mudron(j); } }"));
    }

    @Test
    void noytoJodiActsAsElseIf() {
        String template = "purno m = %d; jodi (m >= 80) { mudron(\"A\"); } noyto jodi (m >= 60) { mudron(\"B\"); } noyto jodi (m >= 40) { mudron(\"C\"); } noyto { mudron(\"F\"); }";
        assertEquals(List.of("A"), run(String.format(template, 90)));
        assertEquals(List.of("B"), run(String.format(template, 70)));
        assertEquals(List.of("C"), run(String.format(template, 50)));
        assertEquals(List.of("F"), run(String.format(template, 10)));
    }

    @Test
    void jonnoLoopVariableIsScopedToTheLoop() {
        CompileResponse res = new CompilerService().compile("jonno (purno i = 0; i < 2; i++) { } mudron(i);");
        assertFalse(res.success());
        assertEquals("SEMANTIC", res.failedPhase());
        assertTrue(res.diagnostics().stream().anyMatch(d -> d.message().contains("Undeclared variable 'i'")));
    }

    @Test
    void jonnoConditionMustBeBoolean() {
        CompileResponse res = new CompilerService().compile("jonno (purno i = 0; i + 1; i++) { }");
        assertFalse(res.success());
        assertTrue(res.diagnostics().stream().anyMatch(d -> d.message().contains("'jonno' statement must be of type")));
    }

    @Test
    void generatesConditionalTac() {
        String code = "purno x = 10; jodi (x > 5) { mudron(x); }";
        CompilerService service = new CompilerService();
        CompileResponse res = service.compile(code);

        assertTrue(res.success());
        assertTrue(res.intermediateCode().stream().anyMatch(s -> s.startsWith("ifFalse")));
        assertEquals(List.of("10"), res.executionOutput());
    }
}
