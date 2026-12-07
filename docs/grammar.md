# BangLang Language Specification

This is the authoritative definition of BangLang as implemented by this compiler. The parser in `compiler/parser/Parser.java` mirrors the grammar below rule for rule.

## 1. Lexical structure

| Element | Rule |
|---|---|
| Whitespace | Spaces, tabs, carriage returns and newlines separate tokens and are otherwise ignored |
| Comment | `//` to the end of the line |
| Identifier | A letter or `_`, followed by letters, digits or `_` |
| Integer literal | One or more digits: `0`, `42` |
| Decimal literal | Digits, a `.`, then digits: `3.14`. A `.` must be followed by a digit |
| String literal | Text between double quotes on a single line: `"Hello world"`. The lexeme keeps its quotes. There are no escape sequences, so a `"` cannot appear inside a string |
| Boolean literal | `true`, `false` |

### Keywords

| Keyword | Token | Meaning |
|---|---|---|
| `purno` | `INT` | whole-number type |
| `doshomik` | `FLOAT` | decimal type |
| `shotto-mittha` | `BOOL` | true/false type (the hyphen is part of the keyword) |
| `borno` | `STRING` | text type |
| `jodi` | `IF` | conditional |
| `noyto` | `ELSE` | alternative branch; `noyto jodi` chains conditions |
| `jokhon` | `WHILE` | loop while a condition holds |
| `jonno` | `FOR` | counted loop |
| `mudron` | `PRINT` | print a value |
| `true`, `false` | `TRUE`, `FALSE` | boolean literals |

`shotto-mittha` is recognised only when it is exactly that word. `shotto-mitthaX` lexes as `shotto`, `-`, `mitthaX`. The English words `int`, `float`, `bool`, `if`, `else`, `while`, `for` and `print` are **not** keywords; they are ordinary identifiers.

### Operators and delimiters

```text
+  -  *  /  %        arithmetic
++ --                increment / decrement (statement form only)
== != < <= > >=      comparison
!                    logical not
=                    assignment
( ) { } ;            delimiters
```

`++` and `--` are matched greedily, so `a--b` lexes as `a`, `--`, `b`. Write `a - -b` for a subtraction of a negation. Any other character is a lexical error.

## 2. Syntax (EBNF)

```ebnf
program       ::= statement*

statement     ::= declaration ";"
                | assignment ";"
                | printStmt ";"
                | ifStmt
                | whileStmt
                | forStmt

declaration   ::= type IDENTIFIER ("=" expression)?
assignment    ::= IDENTIFIER ( "=" expression | "++" | "--" )
printStmt     ::= "mudron" "(" expression ")"

ifStmt        ::= "jodi" "(" expression ")" block ( "noyto" ( ifStmt | block ) )?
whileStmt     ::= "jokhon" "(" expression ")" block
forStmt       ::= "jonno" "(" forInit expression? ";" assignment? ")" block
forInit       ::= declaration ";" | assignment ";" | ";"

block         ::= "{" statement* "}"
type          ::= "purno" | "doshomik" | "shotto-mittha" | "borno"

expression    ::= equality
equality      ::= comparison ( ( "==" | "!=" ) comparison )*
comparison    ::= term ( ( ">" | "<" | ">=" | "<=" ) term )*
term          ::= factor ( ( "+" | "-" ) factor )*
factor        ::= unary ( ( "*" | "/" | "%" ) unary )*
unary         ::= ( "!" | "-" ) unary | primary
primary       ::= INT_LITERAL | FLOAT_LITERAL | STRING_LITERAL
                | "true" | "false" | IDENTIFIER | "(" expression ")"
```

Notes:
- `x++` and `x--` are **statements** (and for-loop updates), not expressions, so `y = x++;` is a syntax error. The parser rewrites them to `x = x + 1` and `x = x - 1`, so later phases never see a separate increment node.
- `noyto jodi` is an `ifStmt` nested directly after `noyto`. In the AST it appears as an `If` node inside the `else` block.
- In `forStmt`, the initializer consumes its own `;`. The condition and update may each be omitted; the semicolons may not.
- Blocks are mandatory for `jodi`, `noyto`, `jokhon` and `jonno`.

### Operator precedence (highest to lowest)

| Level | Operators | Associativity |
|---|---|---|
| 1 | `( )`, literals, identifiers | n/a |
| 2 | unary `!`, `-` | right |
| 3 | `*` `/` `%` | left |
| 4 | `+` `-` | left |
| 5 | `>` `<` `>=` `<=` | left |
| 6 | `==` `!=` | left |

## 3. Static semantics

### Types
`purno`, `doshomik`, `shotto-mittha` and `borno`. Every variable has one type, fixed at declaration. Literal types follow their spelling: `10` is `purno`, `3.5` is `doshomik`, `true` is `shotto-mittha`, `"hi"` is `borno`.

### Assignment compatibility
A value is assignable when its type equals the variable's type, with one exception: a `purno` value may be assigned to a `doshomik` variable. Everything else is a *Type mismatch* error.

### Operator typing

| Operator | Operand types | Result |
|---|---|---|
| `+` `-` `*` `/` | both numeric (`purno` or `doshomik`) | `doshomik` if either side is `doshomik`, else `purno` |
| `+` | both `borno` | `borno` (concatenation) |
| `%` | both `purno` | `purno` |
| `<` `<=` `>` `>=` | both numeric | `shotto-mittha` |
| `==` `!=` | the same type, or both numeric | `shotto-mittha` |
| unary `-` | numeric | the operand's type |
| `!` | `shotto-mittha` | `shotto-mittha` |

### Conditions
The condition of `jodi`, `jokhon` and `jonno` must be `shotto-mittha`. An omitted `jonno` condition means "always true".

### Declarations and scope
- A variable must be declared before it is used.
- A name can be declared once per scope; redeclaring it in the same scope is an error.
- The program body is the `global` scope. Each `jodi`, `noyto` and `jokhon` block opens a nested scope. A `jonno` loop opens a scope for its header (named `for_block_N`) with the body in a second scope inside it (`for_body_N`), so a variable declared in the header is visible only inside the loop.
- Inner scopes can read and assign variables from outer scopes. Declaring the same name in an inner scope shadows the outer one at compile time.
- Reading a variable that was declared without a value is **not** detected statically.

A type error in a sub-expression suppresses further errors that depend on it, so one mistake produces one diagnostic.

## 4. Runtime semantics

The program is lowered to TAC and executed by `TacInterpreter`.

- `purno` arithmetic is integer arithmetic: `7 / 2` is `3`.
- If either operand is `doshomik`, arithmetic is floating-point: `7 / 2.0` is `3.5`.
- Division by zero is reported as a `RUNTIME` warning and produces no output.
- `mudron` prints strings without quotes, numbers and booleans in their usual form.
- Execution stops after **10,000** TAC steps and appends a halt message to the output, so an infinite loop cannot hang the service.

### Known limitations
- The interpreter uses one flat variable store. A variable that shadows an outer one with the same name overwrites it at runtime, although the compiler accepts it.
- Unknown or unassigned names evaluate to `0` at runtime.
- No logical operators (`&&`, `||`), functions, arrays, input, `+=`/`-=`, prefix `++i`, or string escapes.
