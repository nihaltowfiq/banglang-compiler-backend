# BangLang Backend Architecture

The backend is a **compiler pipeline** wrapped in a thin **REST layer**. The compiler (`com.banglang.compiler`) is plain Java with no Spring dependency; Spring Boot only exposes it over HTTP. The companion repository **banglang-compiter-frontend** renders the results.

```text
          POST /api/compile { "source": "..." }
                        │
              ┌─────────▼──────────┐
              │ CompilerController │   api/        thin HTTP layer, CORS open
              └─────────┬──────────┘
              ┌─────────▼──────────┐
              │  CompilerService   │   compiler/   runs the phases, guards the pipeline
              └─────────┬──────────┘
   ┌────────┬───────────┼────────────┬──────────────┐
   ▼        ▼           ▼            ▼              ▼
 Lexer → Parser → SemanticAnalyzer → CodeGenerator → TacInterpreter
 tokens   AST     symbol table        TAC lines       program output
                        │
              ┌─────────▼──────────┐
              │  CompileResponse   │   everything produced so far + diagnostics
              └────────────────────┘
```

## Package layout

| Package | Responsibility |
|---|---|
| `com.banglang` | `BangLangApplication`, the Spring Boot entry point |
| `com.banglang.api` | `CompilerController` (`GET /api/health`, `POST /api/compile`), `GlobalExceptionHandler` |
| `com.banglang.api.dto` | JSON contract: `CompileRequest`, `CompileResponse`, `Diagnostic`, `SymbolEntry`, `AstJsonNode` |
| `com.banglang.compiler` | `CompilerService` (orchestrator) and `CliRunner` (standalone runner) |
| `...compiler.lexer` | `Lexer`, `Token`, `TokenType` |
| `...compiler.parser` | `Parser` |
| `...compiler.parser.ast` | `AstNode` (the tree), `AstSerializer` (tree to JSON) |
| `...compiler.semantic` | `SemanticAnalyzer`, `SymbolTable` |
| `...compiler.codegen` | `CodeGenerator` (AST to TAC), `TacInterpreter` (runs TAC) |

The `compiler` packages import only the `api.dto` records (`Diagnostic`, `SymbolEntry`, `AstJsonNode`, `CompileResponse`). They have no Spring annotations other than `@Service` on `CompilerService`.

## Pipeline and guarding

`CompilerService.compile(source)` runs the phases in order. After each phase it checks for `ERROR` diagnostics; if there are any it **stops and returns what exists so far**. `phaseStatus` records `PASSED`, `FAILED` or `SKIPPED` per phase.

| Stops at | `failedPhase` | Response contains |
|---|---|---|
| Lexer errors | `LEXER` | tokens, diagnostics |
| Parser errors | `PARSER` | tokens, diagnostics |
| Semantic errors | `SEMANTIC` | tokens, AST, symbol table, diagnostics |
| No errors | `null` | everything, plus TAC and execution output |

A compile error is a normal result (`HTTP 200`, `success: false`). Only a malformed request body (`400`, `failedPhase: "API"`) or an unexpected exception (`500`, `INTERNAL`) is an HTTP error, both handled in `GlobalExceptionHandler` in the same JSON shape so the client has one format to parse.

## The phases

### 1. Lexer
A single pass over the characters, tracking line and column. It skips whitespace and `//` comments, and emits `Token(type, category, lexeme, line, column)`. Categories (`KEYWORD`, `IDENTIFIER`, `LITERAL`, `OPERATOR`, `DELIMITER`) exist for display.

- Keywords come from a lookup table, `KEYWORDS` in `Lexer.java`.
- `shotto-mittha` is the one keyword containing a hyphen; the identifier scanner has a special case for it.
- String literals are scanned by `scanString`, which keeps the quotes in the lexeme and reports `Unterminated string literal` at the opening quote.
- `++` and `--` are matched before `+` and `-`.
- An unexpected character adds an error diagnostic and scanning **continues**, so all bad characters are reported together.
- The stream always ends with an `EOF` token.

### 2. Parser
Hand-written **recursive descent**, one method per grammar rule (see [grammar.md](grammar.md)). Expression precedence is encoded in the call chain `equality → comparison → term → factor → unary → primary`, with loops for left associativity.

- **Error recovery:** a syntax error records a diagnostic and throws an internal `ParseException`. The enclosing statement loop catches it and calls `synchronize()`, which skips to just after a `;` or to the next statement keyword or `}`. One run therefore reports several syntax errors.
- **Desugaring:** `x++` and `x--` become `AssignNode(x, x ± 1)` inside `assignmentClause()`. `noyto jodi` becomes an `IfNode` whose else branch is a `BlockNode` containing the nested `IfNode`.
- `forStatement()` parses the header into optional init, condition and update parts.

AST nodes are Java records in a sealed interface, `AstNode`: `ProgramNode`, `BlockNode`, `VarDeclNode`, `AssignNode`, `PrintNode`, `IfNode`, `WhileNode`, `ForNode`, `BinaryExprNode`, `UnaryExprNode`, `LiteralNode`, `IdentifierNode`. Each carries its line and column. Because the interface is sealed, adding a node type makes the compiler point at every place that needs updating.

`AstSerializer` converts the tree to `AstJsonNode { id, kind, label, value, line, column, children }`, which is what the frontend draws.

### 3. Semantic analysis
`SemanticAnalyzer` walks the AST once with a `SymbolTable` that keeps a stack of scopes (`global` at the bottom). It:

- declares variables (one declaration per name per scope) and records each in a flat list that becomes the response's `symbolTable`,
- resolves identifiers by searching from the innermost scope outwards,
- infers the type of every expression with `inferExpressionType`,
- checks assignment compatibility (`purno` widens to `doshomik`), operator operand types, and that conditions are `shotto-mittha`.

Scopes: each `jodi`/`noyto`/`jokhon` block is one scope. `jonno` opens a header scope (`for_block_N`) plus a body scope (`for_body_N`). When a sub-expression is already in error its type is `null`, and checks that depend on it are skipped, which prevents one mistake from cascading into many.

The full typing rules are in [grammar.md](grammar.md#3-static-semantics).

### 4. Code generation (TAC)
`CodeGenerator` lowers the AST to **three-address code**, a list of strings. Temporaries are named `t1, t2, ...` and labels `L1, L2, ...`.

| Instruction | Meaning |
|---|---|
| `x = y` | copy (a declaration without an initializer emits nothing) |
| `t1 = a + b` | binary operation (`+ - * / % == != < <= > >=`) |
| `t1 = !a`, `t1 = -a` | unary operation |
| `print v` | output (the TAC keeps the name `print`; it is internal, not source syntax) |
| `L1:` | label |
| `goto L1` | unconditional jump |
| `ifFalse c goto L1` | jump when `c` is false |

Control flow shapes:

```text
jodi / noyto                      jokhon                       jonno (init; cond; update)
  <cond>                          L1:                            <init>
  ifFalse c goto L1                 <cond>                     L1:
  <then>                            ifFalse c goto L2            <cond>
  goto L2                           <body>                       ifFalse c goto L2
L1:                                 goto L1                      <body>
  <else>                          L2:                            <update>
L2:                                                              goto L1
                                                               L2:
```

For example `a + b * 2` becomes `t1 = b * 2` then `t2 = a + t1`.

### 5. TAC interpreter
`TacInterpreter` is a small virtual machine for the TAC text, used to produce `executionOutput`.

- A first pass maps labels to instruction indexes; execution then follows a program counter.
- Values live in one flat `Map<String, Object>` holding `Integer`, `Double`, `Boolean` or `String`.
- Operands are split on whitespace **outside double quotes**, so string literals containing spaces survive.
- `+` on two strings concatenates; numeric `+ - * /` stay integer unless either side is `Double` (the branches are boxed explicitly, as a bare `double : int` ternary would promote everything to `double`).
- **Safety:** it stops after `MAX_STEPS = 10_000` and appends a halt message. Division by zero throws `ArithmeticException`, which `CompilerService` turns into a `RUNTIME` warning with empty output.

Because the interpreter parses the generator's text format, the two classes are coupled: change the TAC format in one and you must change the other.

## Data contract

`CompileResponse`:

```text
success          boolean
failedPhase      "LEXER" | "PARSER" | "SEMANTIC" | "API" | "INTERNAL" | null
phaseStatus      { lexer, parser, semantic, codegen } each PASSED | FAILED | SKIPPED
tokens           [ { type, category, lexeme, line, column } ]
ast              { id, kind, label, value, line, column, children[] } | null
symbolTable      [ { name, type, scope, line } ]
intermediateCode [ string ]
executionOutput  [ string ]
diagnostics      [ { phase, severity: ERROR|WARNING, message, line, column } ]
```

Examples of real responses are in the [README](../README.md#api). The frontend mirrors these shapes in its `types/compiler.ts`, so a change here must be made there too.

## Testing

JUnit 5 tests in `src/test/java/com/banglang`:

| Test class | Covers |
|---|---|
| `LexerTest` | tokens, comments, keywords, `shotto-mittha`, strings, `++`/`--`, errors |
| `ParserTest` | precedence and syntax-error reporting |
| `SemanticAnalyzerTest` | undeclared variables, duplicate declarations and type mismatches |
| `CodeGeneratorTest` | TAC and end-to-end output: arithmetic, strings, `jodi`/`noyto jodi`, `jokhon`, `jonno` and its scoping |
| `CompilerControllerTest` | the HTTP endpoint through MockMvc |

Run them with `mvn test`.

## Extending the language

A typical new construct touches these places, in order:

1. **`TokenType` and `Lexer`**: add a token and, for a keyword, an entry in `KEYWORDS`.
2. **`AstNode`**: add a record and list it in `permits`.
3. **`Parser`**: add the rule and, if it is a statement, a branch in `statement()` and the keyword in `synchronize()`.
4. **`AstSerializer`**: serialise the new node, or the build fails at runtime on an unsupported node.
5. **`SemanticAnalyzer`**: check types and scopes.
6. **`CodeGenerator`** and, if it adds a new instruction, **`TacInterpreter`**.
7. **Tests**, then [grammar.md](grammar.md), then the frontend (its docs drawer, AST colours and `types/compiler.ts` if the JSON changed).

## Design notes and limitations

- **Single pass per phase, in memory.** Each request compiles from scratch; the service is stateless.
- **Flat runtime store.** The semantic phase understands scopes, the interpreter does not, so a shadowing variable overwrites its outer namesake at runtime.
- **Name coupling.** Type names such as `"purno"` are plain strings shared by `Parser`, `SemanticAnalyzer` and the output. Renaming one means renaming all.
- **No persistence, auth or rate limiting.** CORS is open to every origin, which suits a local teaching tool and should be tightened before any public deployment.
