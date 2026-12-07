# BangLang Compiler Backend

The compiler engine and REST API for **BangLang**, a small educational programming language whose keywords are written in Bangla (in English letters). It is written in pure Java and exposed through a Spring Boot service, built as a Compiler Design Laboratory project.

Send BangLang source to `POST /api/compile` and get back every compiler phase's output: the **tokens**, the **abstract syntax tree**, the **symbol table**, the **three-address code (TAC)** and the **program output**, plus structured diagnostics for any error.

> The web UI that visualises these results lives in the companion repository **banglang-compiter-frontend**.

## A taste of BangLang

```text
// Print 1 to 5, then a greeting
jonno (purno i = 1; i <= 5; i++) {
    mudron(i);
}

borno naam = "BangLang";
mudron("Hello, " + naam);
```

| BangLang | Meaning | BangLang | Meaning |
|---|---|---|---|
| `purno` | whole number (`int`) | `jodi` | `if` |
| `doshomik` | decimal (`float`) | `noyto` | `else` (`noyto jodi` = `else if`) |
| `shotto-mittha` | true/false (`bool`) | `jokhon` | `while` |
| `borno` | text (`string`) | `jonno` | `for` |
| `mudron` | `print` | `true` / `false` | boolean literals |

The full language definition is in [docs/grammar.md](docs/grammar.md).

## Features

- Hand-written **lexer**, **recursive-descent parser** with error recovery, **semantic analyzer** with scoped symbol table, **TAC generator** and a small **TAC interpreter**.
- Multiple syntax errors reported in one run, each with line and column.
- Static typing with `purno` to `doshomik` widening, string concatenation, `if / else if / else`, `while` and C-style `for` loops.
- The compiler core has no Spring dependency, so it can be used or tested on its own (see [CliRunner](#run-the-compiler-without-spring)).

## Tech stack

- Java 17 or newer (the build targets Java 17; the tests have been run on JDK 21)
- Spring Boot 3.3.5 (`spring-boot-starter-web`)
- Maven 3.9+
- JUnit 5 through `spring-boot-starter-test`

## Getting started

### Prerequisites
- JDK 17 or newer
- Apache Maven 3.9+

### Run the tests
```bash
mvn test
```

### Start the API
```bash
mvn spring-boot:run
```
The server listens on **http://localhost:8080**. Change the port with `server.port` in `src/main/resources/application.properties`, or per run with `--server.port=...`.

```bash
curl http://localhost:8080/api/health
# {"compiler":"BangLang Java Engine","status":"Running..."}
```

### Run the compiler without Spring
Run `com.banglang.compiler.CliRunner` from your IDE. It compiles a sample program and prints the symbols, TAC and output to the console.

## API

CORS is open to all origins so a browser frontend can call the API directly.

### `GET /api/health`
Returns `{"compiler":"BangLang Java Engine","status":"Running..."}`.

### `POST /api/compile`

**Request**
```json
{ "source": "purno a = 10; purno b = 20; purno c = a + b * 2; mudron(c);" }
```

**Response** (`200 OK`, tokens and AST abbreviated)
```json
{
  "success": true,
  "failedPhase": null,
  "phaseStatus": { "lexer": "PASSED", "parser": "PASSED", "semantic": "PASSED", "codegen": "PASSED" },
  "tokens": [
    { "type": "INT", "category": "KEYWORD", "lexeme": "purno", "line": 1, "column": 1 },
    { "type": "IDENTIFIER", "category": "IDENTIFIER", "lexeme": "a", "line": 1, "column": 7 }
  ],
  "ast": {
    "id": "node_1", "kind": "Program", "label": "Program", "value": null,
    "line": 1, "column": 1,
    "children": [ { "kind": "VarDecl", "label": "VarDecl: purno a", "...": "..." } ]
  },
  "symbolTable": [
    { "name": "a", "type": "purno", "scope": "global", "line": 1 },
    { "name": "b", "type": "purno", "scope": "global", "line": 1 },
    { "name": "c", "type": "purno", "scope": "global", "line": 1 }
  ],
  "intermediateCode": ["a = 10", "b = 20", "t1 = b * 2", "t2 = a + t1", "c = t2", "print c"],
  "executionOutput": ["50"],
  "diagnostics": []
}
```

| Field | Description |
|---|---|
| `success` | `true` only if every phase passed |
| `failedPhase` | `LEXER`, `PARSER`, `SEMANTIC`, `API`, `INTERNAL`, or `null` |
| `phaseStatus` | `PASSED`, `FAILED` or `SKIPPED` for `lexer`, `parser`, `semantic`, `codegen` |
| `tokens` | Every token with its type, category, lexeme and position |
| `ast` | The syntax tree as nested `{ id, kind, label, value, line, column, children }`, or `null` |
| `symbolTable` | Declared variables with type, scope name and line |
| `intermediateCode` | The TAC instructions |
| `executionOutput` | Lines printed by `mudron` when the TAC is run |
| `diagnostics` | `{ phase, severity, message, line, column }` entries (`ERROR` or `WARNING`) |

A compile error is **not** an HTTP error: you get `200` with `success: false`. For example, `purno x = true;` returns

```json
{
  "success": false,
  "failedPhase": "SEMANTIC",
  "phaseStatus": { "lexer": "PASSED", "parser": "PASSED", "semantic": "FAILED", "codegen": "SKIPPED" },
  "symbolTable": [ { "name": "x", "type": "purno", "scope": "global", "line": 1 } ],
  "intermediateCode": [],
  "executionOutput": [],
  "diagnostics": [
    { "phase": "SEMANTIC", "severity": "ERROR",
      "message": "Type mismatch: cannot assign 'shotto-mittha' to variable 'x' of type 'purno'",
      "line": 1, "column": 1 }
  ]
}
```

Phases stop at the first failure, and later fields come back empty. A malformed JSON body returns `400` with `failedPhase: "API"`, and an unexpected server error returns `500` with `failedPhase: "INTERNAL"`.

## Project structure

```text
src/main/java/com/banglang/
├── BangLangApplication.java        Spring Boot entry point
├── api/
│   ├── CompilerController.java     GET /api/health, POST /api/compile
│   ├── GlobalExceptionHandler.java 400 / 500 responses in the same shape
│   └── dto/                        CompileRequest, CompileResponse, Diagnostic, SymbolEntry, AstJsonNode
└── compiler/                       Pure Java, no Spring
    ├── CompilerService.java        Runs the phases in order and builds the response
    ├── CliRunner.java              Standalone runner
    ├── lexer/                      Lexer, Token, TokenType
    ├── parser/                     Parser, ast/AstNode, ast/AstSerializer
    ├── semantic/                   SemanticAnalyzer, SymbolTable
    └── codegen/                    CodeGenerator (TAC), TacInterpreter
src/test/java/com/banglang/         Unit and API tests
docs/                               architecture.md, grammar.md
```

## Documentation

- [docs/architecture.md](docs/architecture.md): how the compiler is structured, phase by phase
- [docs/grammar.md](docs/grammar.md): the BangLang language specification (EBNF, types, operators, scoping)

## Troubleshooting

**`WARNING: A restricted method in java.lang.System has been called`** when the server starts is harmless. It comes from Tomcat on JDK 21 and later. To silence it:
```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="--enable-native-access=ALL-UNNAMED"
```

**`Port 8080 was already in use`** means another process holds the port. Stop it, or start on another port with `--server.port=8081`.

**The frontend gets CORS or network errors.** Check that this service is running and that the frontend's `VITE_API_URL` points at it.
