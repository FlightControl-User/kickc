"""Front end and Pass 0 of the KickC design guide."""

intro = """
[[Compiler]] uses ANTLR to parse a translation unit, then dispatches [[Pass0GenerateStatementSequence]]. Its visitor turns declarations into symbols and executable expressions into the first statements of the **Intermediate Compiler Language (ICL)**. Each [[ProcedureCompilation]] has a linear [[StatementSequence]]. Generated labels and jumps already encode loops, choices and exits. Pass 1 connects them into a graph and versions eligible variables.

## Follow one source file

```text
C source and command-line definitions
    → lexers and the token-source queue
    → preprocessor and buffered tokens
    → parse tree for one translation unit
    → scoped symbols and procedure statement sequences
    → startup procedure and calls to initialization code
```

| Decision | Owner | Downstream effect |
| --- | --- | --- |
| Which files and tokens enter this unit? | [[CParser]] and [[CPreprocessor]] | Target macros, conditional declarations and included library code determine the input tree. |
| What does a declaration mean? | [[Pass0GenerateStatementSequence]] and [[VariableBuilder]] | The symbol records a type, scope, storage constraints and eligibility for SSA. |
| When does an expression execute? | Expression and statement visitors | Temporaries, explicit side effects and labelled transfers establish the order for graph construction. |
| What runs at entry? | The visitor's `generate()` method | Initialization, library startup and user entry become ordinary calls that later passes can analyze. |

## Inspect the right artifact

Use `-vinclude` for file discovery and `-vparse` for the text entering the front end. Preprocessing alone exposes the expanded tokens. Use `-vcreate` to see the first graph once Pass 1 has consumed the sequences. In generated assembly, `-Sc`, `-Sl` and `-Si` request C text, source locations and ICL with fragment names respectively. Those comments describe later code generation and may omit an operation removed by optimization.

[[Compiler]] starts the `compile.total` timer after parsing when it decides to rebuild. That interval includes the statement visitor but excludes parsing. The first individually timed step in this method is `pass1GenerateSSA`. Account for this boundary when comparing the front end with later passes.
"""

chapters = [
    ("sources", "Source discovery and parsing", """
## The unit of work

[[Compiler]] rejects an empty input list in `compile()`. It takes the first path, normalizes its extension to `.c` and uses [[SourceLoader]] to locate it. Each invocation parses one translation unit. Other source files can still enter through an include or be processed by the build driver as separate modules.

`initializeParser()` creates [[CParser]] for this [[Program]]. It schedules command-line definitions as synthetic `#define` input, looks for a matching `.o` by file name on the library search path and records its modification time. The primary file goes to the back of the token queue.

## Two different decisions about files

1. **Should the file enter the stream?** `CParser.loadCFile()` resolves the path, normalizes its absolute spelling and consults the program's loaded-file list. A repeated path yields no new token source. A required missing file produces a compile error. An optional library source can be absent.
2. **Should code generation run?** A loaded file with a timestamp strictly newer than the object sets `cFilesModified`. The default timestamp when the object is absent is `Instant.MIN`. The parser consumes the complete file grammar before `compile()` checks this flag. An unchanged unit returns `false` and skips the visitor and optimization passes.

This is a file modification check. A change to a command-line definition alone has no timestamp in this comparison. When investigating an unexpected reused object, compare the actual object path and the included paths in the trace before examining the optimizer.

## Queue semantics

[[CTokenSource]] holds a deque of ANTLR token sources. At the end of one source, it removes that source and resumes the next one. Only the last source's end token reaches the consumer. Its peek operation reads a token and puts a single-token source back at the front.

For a quoted `#include "math.h"`, [[CParser]] starts with the including file's directory. An angle-bracket include omits that local directory. Both use the include paths. For a header ending in `.h`, the parser also tries the corresponding `.c` using the library paths. It pushes the implementation first, then the header at the front, yielding this order if both are new.

```text
caller before include
math.h declarations
math.c implementation
caller after include
```

This automatic inclusion puts the implementation in the same translation unit. A precompiled library goes through a separate import and ABI path. Compare the [include cases](../compiler/src/test/kc/compiler/preprocessor/includes/) and [library reuse example](../compiler/src/test/kc/library/test5-library-reuse/).

## From tokens to a file tree

The [lexer grammar](../compiler/src/main/antlr4/kickc/parser/KickCLexer.g4) classifies tokens and preserves whitespace and comments on separate channels. [[CPreprocessor]] supplies a buffered `CommonTokenStream`. The [parser grammar](../compiler/src/main/antlr4/kickc/parser/KickCParser.g4) accepts declarations through its `file` rule and requires end of input. There is also a separate `asmFile` entry for assembly lines.

The grammar actions register a typedef name with [[CParser]] as its declarator is recognized. Later lexer matches of that name can become `TYPEDEFNAME`. This feedback explains why token classification and parser state must stay synchronized. Parser errors carry the source name, line and character position of the offending token through [[StatementSource]] and [[CompileError]].
"""),
    ("preprocessor", "Macro expansion and target selection", """
## One stream, two consumers

[[CPreprocessor]] implements ANTLR's `TokenSource`. The parser requests the next token, and the preprocessor can consume an entire directive, schedule a replacement stream or return a token. The preprocessing-only path in [[Compiler]] repeatedly prints the token text to end of input. It never needs a statement sequence.

The macro table holds names, optional parameters and replacement tokens. A function-like expansion collects arguments, preprocesses argument tokens with a copy of the definition map and substitutes them into the replacement. The replacement re-enters the front of the token queue. An `ExpansionToken` records the macro names involved so a name already present on that expansion path does not recursively expand forever.

## A conditional include by hand

```c
#define LIMIT 4
#if defined(LIMIT) && LIMIT > 2
#include "table.h"
#endif
```

1. The definition enters the macro table.
2. `readAndEvaluateCondition()` handles `defined` before expanding its operand. The first term becomes 1. The second use of `LIMIT` expands to 4.
3. The condition parser and evaluator use the integer literal parser and KickC operators. Unresolved identifiers evaluate to zero. A nonzero result admits the include.
4. An inactive branch is scanned with nesting depth until a matching `#elif`, `#else` or `#endif`. A later branch after an already selected one skips to the end of that conditional.

The preprocessing evaluator is distinct from Pass 2 constant folding. A malformed active directive can fail before the compiler constructs any ICL. Compare the [preprocessor examples](../compiler/src/test/kc/compiler/preprocessor/) with the expanded token stream.

## Why target selection runs early

The preprocessor consumes `#pragma target(...)` because following source can depend on macros defined by the platform. [[CParser]] checks the ignore-target-pragmas setting, locates the platform file and delegates its interpretation to [[CTargetPlatformParser]]. On a target change it removes the former platform's macros and zero-page reservations, installs the new target, schedules its definitions, adds its reservations and updates the output extension. Unknown platforms report available names.

A later target selection cannot change a conditional branch already consumed. Put the intended target before includes that depend on platform definitions. The [platform define case](../compiler/src/test/kc/compiler/preprocessor/platform-default-define.c) is a useful starting point.

Other pragmas travel through the grammar to the statement visitor. The preprocessor rewrites space-separated arguments into parenthesized arguments when needed and remembers forwarded pragma tokens so the preprocessor does not consume them again. Compare [pragma-noparenthesis.c](../compiler/src/test/kc/compiler/preprocessor/pragma-noparenthesis.c).
"""),
    ("declarations", "Declarations, storage and pragmas", """
## The state behind a declaration

[[Pass0GenerateStatementSequence]] walks declarations in source order. The scope stack identifies the program, current procedure and nested blocks. The declaration state combines a base type with a declarator, directives and comments. Nested declaration state allows type names and parameter declarators inside a larger declaration. Pointer, array and procedure declarators build distinct type objects. A declaration with procedure type follows the procedure path even if it has no body.

For data objects, `visitDeclVariableInitExpr()` passes the effective type, scope, directives, data segment and active configuration to [[VariableBuilder]]. Keep three separate questions in mind.

| Question | Decision |
| --- | --- |
| What kind of symbol is it? | `getKind()` prioritizes an intermediate, then a constant, then the choice between `PHI_MASTER` and `LOAD_STORE`. |
| May later passes version it? | `isSingleStaticAssignment()` checks explicit form directives first. Fixed addresses, volatility, classic structures and unions ordinarily select multiple assignment. Scope and type settings supply defaults. Pass 1 can further restrict eligibility. |
| Where should it live? | `getMemoryArea()` considers constants, explicit memory directives, a fixed address relative to `$100`, optimization settings and configuration. This preference is distinct from the final allocation in Pass 4. |

A mutable byte can start as a phi master with a zero-page preference. If the program later takes its address, the address-use analysis can turn it into a load/store object. The memory area alone does not establish whether the variable has SSA versions.

## Initial data versus executable assignment

[[Initializers]] tries to represent the initializer using the effective type. Constants keep their initial value on the symbol. A permanent or global load/store object can also keep a constant initializer as data when it is in main memory, has no fixed register and is outside a structure member declaration. Other mutable initializations become executable statements.

A declaration such as `char x = a + b;` can reuse the immediately preceding temporary-producing statement. If the initializer refers to its result, the visitor can retarget that statement to `x` and mark it as an initial assignment. This explains why a dedicated copy need not appear in the first graph. Initializers on extern declarations and direct member declarations inside a struct are rejected here.

## Compiler state changed by pragmas

| Family | What the visitor updates |
| --- | --- |
| `cpu`, `var_model`, `struct_model` | CPU selection and variable construction policy. The earlier `target` directive belongs to preprocessing. |
| `code_seg`, `data_seg`, `bank`, `nobank` | Active segments and current bank. Returning to the common bank affects subsequent declarations. |
| `calling`, `interrupt`, `encoding` | Procedure defaults and string interpretation. |
| `zp_reserve`, `start_address`, `link`, `extension`, `emulator`, `resource` | Reserved addresses, platform settings and files needed by later stages. |
| `constructor_for`, `lib_configure`, `lib_import`, `lib_export` | Constructor dependencies and library identity, imports and exports. |

**Implementation caveat.** In `visitPragma()`, the branches for `struct_model(classic)` and `struct_model(unwind)` currently both call `setStructModelClassic(true)`. Inspect the actual variable kind and unwind flag when diagnosing a structure layout. Do not infer the result solely from the spelling of this pragma.

Use the [declaration fixtures](../compiler/src/test/kc/compiler/declarations/) and [struct directives fixture](../compiler/src/test/kc/compiler/structs/struct-directives.c) to correlate source directives with the symbol table.
"""),
    ("expressions", "Expressions, side effects and assembly", """
## When does an expression become a statement?

The expression visitors in [[Pass0GenerateStatementSequence]] return a value to the enclosing visitor. They can also append statements to the current sequence. [[Operators]] maps the parsed token to the operation object carried by the ICL.

| Expression | Result of the visit |
| --- | --- |
| `2 + 3` | Both operands are constants. A [[ConstantBinary]] holds the expression for later evaluation. |
| `-7` | The unary visitor constructs a negative integer literal preserving the operand's type. |
| `a + b` for mutable variables | Emit an assignment to an intermediate and return a reference to it. |
| `*p` or `p[i]` | Keep the memory reference as an operand that an assignment can read or write. Scaling the index happens later. |
| `flag ? a : b` | Create true and false paths with intermediates, then a [[StatementPhiBlock]] at the join. The inputs refer to the actual exit label of each arm, which may contain a nested conditional. |

The ternary case is an important exception to the usual order of SSA construction. A phi node for intermediate values can already exist when Pass 1 starts.

## Sequencing side effects

`PrePostModifierHandler` visits expressions for prefix and postfix changes. For an expression statement the visitor adds the prefix work, tracks consumption while visiting the expression, materializes a remaining tracked value in a temporary if necessary and then emits the postfix work. This gives a standalone memory read a statement even if the C source does not name a destination.

For a loop condition such as `while (i--)`, `addCondition()` must keep the original value long enough to make the branch decision. If the condition has a postfix modifier and the result is not already an intermediate, the visitor first copies the result. The subsequent decrement can then change `i` while the test uses the saved value.

## Which calls are represented as calls?

The call visitor collects and consumes arguments. It recognizes operations such as `BYTE0`, `BYTE1`, `WORD0` and `MAKEWORD` with the expected arity and emits operator expressions. The four-byte constructor has a separate intrinsic procedure path. A direct procedure reference or a forward name produces [[StatementCall]] with a temporary result. A computed callee produces [[StatementCallPointer]] followed by a fresh label. Pass 1 resolves the signature and removes a needless result when the callee returns void.

## Assembly has effects on ICL

Inline assembly and KickAssembler blocks use different statement classes. For [[StatementAsm]] the visitor finds local assembly labels, gathers references to program symbols, accepts a declared clobber and preserves the parsed lines. Other directive types on this inline assembly path cause a compile error. [[StatementKickAsm]] can describe raw assembler content with declared dependencies and cost information. Resource paths need the source location of the declaration.

The list of referenced symbols influences which variables must remain addressable in Pass 1. Compare [scoped inline references](../compiler/src/test/kc/compiler/assembly/inline-asm-ref-scoped.c) and [KickAssembler uses](../compiler/src/test/kc/compiler/assembly/inline-kickasm-uses-problem.c). A source-level reference or declared effect must survive if an ICL module is ever serialized.
"""),
    ("control", "Lowering branches and loops", """
[[Pass0GenerateStatementSequence]] emits straight-line sequences with control markers. It pushes a block scope for a nested declaration context and maintains a separate stack for loop and switch targets. Scope answers which symbol a name refers to. The loop stack answers where a `break` or `continue` should transfer control.

## Trace a while loop

The [minimal while loop](../compiler/src/test/kc/compiler/loops/variants/loop-while-min.c) writes the value of its counter to a corresponding screen cell. The following hand trace uses descriptive labels and omits the procedure wrapper.

```text
i = 0
test:
    condition = i != $64
    if (condition) goto body
    goto done
body:
    SCREEN[i] = i
    i = ++ i
    goto test
done:
```

The counter still has one source name. The begin label doubles as the continue target. The test jumps forward into the body or falls through to the exit jump. Pass 1 turns those transfers into graph edges and discovers that the test receives two different definitions of `i`. That is the reason for the loop-header phi in the SSA trace.

## Other source constructs

| Construct | Sequence to inspect |
| --- | --- |
| `if` and `else` | Conditional transfer, labelled alternatives and a path past the other arm. |
| `do ... while` | Body first and a test at the end. A continue path must pass through the condition. |
| Classic `for` | Initialization, conditional entry, body, continue point, update and back edge. Variables declared by the initializer belong to the loop scope. |
| Range `for` | Initialize to the first value, execute the body, apply [[RangeNext]] and compare with [[RangeComparison]]. [[Pass2RangeResolving]] handles these symbolic operations. |
| `switch` | Evaluate the selector, emit comparisons and jumps to case labels, then emit the labelled bodies. Adjacent bodies can fall through. A switch nested in a loop uses the enclosing continue target. |
| `goto` | Keep the target as a label reference. Pass 1 checks and connects the corresponding labels. |

For a descending range from 3 through 1, the intended step is minus one. The loop body sees 3, 2 and 1 and exits when the updated counter reaches 0. Keeping both endpoints lets later passes resolve the step and the one-past comparison together. Check the counter width at an endpoint where that comparison wraps.

Loop directives travel on the conditional jump. When investigating unrolling, look for the jump annotation and follow its condition into Pass 1 before inspecting the Pass 2 graph copies. The [loop fixtures](../compiler/src/test/kc/compiler/loops/) cover loop forms and edge cases.
"""),
    ("procedures", "Procedures, imports and startup", """
## Declarations and definitions

`declareProcedure()` in [[Pass0GenerateStatementSequence]] creates a [[Procedure]] with the effective function type, active segments, default calling convention and bank. A previous declaration must match under [[SymbolTypeConversion]]. The visitor rejects an incompatible declaration, a second body or redefinition of an intrinsic. Parameter names, the position of a variable-length argument marker and void parameters are checked when the procedure variables are built.

When visiting a prototype the front end consults [[AbiRegistry]] by local procedure name. A matching [[ProcedureAbi]] can establish extern status, calling convention and import library. After the variables exist, the visitor applies known parameter and result bindings. These bindings can refer to CPU registers, a zero-page range or main memory. Imported procedures therefore affect allocation constraints even though this unit supplies no body for them. The separately defined [[Pass1LinkerExternResolution]] is absent from the step list in `Compiler.pass1GenerateSSA()`.

The function visitor skips bodies already supplied through an assembly library import or a prior extern declaration. For an ordinary definition it pushes the procedure scope, emits a begin marker, visits the body and closes the shared exit. The source statement `return x;` assigns the procedure's result variable and jumps to the exit label. The exit emits the return statement and procedure-end marker. A phi-call result that is a phi master also gets a self-assignment there to establish a final version.

## Startup is program code

Executable work encountered outside a procedure causes the visitor to create an inline `__init` procedure on demand. After it visits the file, `generate()` resolves the saved `constructor_for` declarations. It records the named dependencies, skips imported constructors and emits one call per distinct local constructor. A missing constructor or named dependent procedure is diagnosed at the pragma.

| Ordinary program | Export library |
| --- | --- |
| Create `__start`. | Create and export `__<library-label>_start`. |
| Call `__init` if present. | Call the library's `__init` if present. |
| Call the imported library start procedures that are declared in scope. | Mark local constructors for export when required. |
| Call `main`, then return. | Return without requiring a user `main`. |

For an ordinary program, the accepted return types of `main` are void and signed word. The visitor permits no parameters or the pair `int, char **`. For that pair the generated caller passes zero and a null pointer. Later inlining and empty-start elimination can remove synthetic procedures. When startup disappears from a later trace, inspect those transformations before concluding the visitor omitted it.

## Follow an import

In [the reusable calculator library](../compiler/src/test/kc/library/test5-library-reuse/calc-lib.c), identify the exported procedures and the private helper. In [the caller](../compiler/src/test/kc/library/test5-library-reuse/test5-reuse1.c), follow the generated interface include and the calls. The compiler must know the imported names and transfer conventions before compiling the caller. A future linkable ICL object would also have to preserve which procedures are entry points, which definitions are private and which constructor dependencies survive when modules are combined.
"""),
]
