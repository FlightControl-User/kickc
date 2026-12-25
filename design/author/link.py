intro = """
The ahead-of-time (AOT) linker combines procedure assembly that has already gone through Passes 4 and 5. It selects bodies, places zero-page variables, checks external names and rebuilds the output in assembly order. Kick Assembler resolves the resulting labels and encodes the binary when requested.

## The link in order

1. [[Build]] supplies object paths with the entry object first. [[Linker]] searches for each requested path and then its filename via [[SourceLoader]]. A missing object reports its name and search paths.
2. `linkFiles` reads all JSON objects through [[LinkObjectFile]]. The first supplies the link platform record, export-library status and startup assembly.
3. The first traversal registers libraries, globals, procedures, zero-page reservations and resources. The second resolves procedure-call records against the now populated procedure collection. Forward references can span the input order.
4. [[LinkGraph]] discovers roots, marks visited procedures and builds levels for placement. The linker handles reservations, fixed addresses and globals before procedure slots.
5. The linker checks unresolved externs against exports, copies resources, emits startup and library bodies and installs the combined [[AsmProgram]] on the program.
6. [[KickC]] writes the linked assembler listing. Depending on the requested outputs it invokes Kick Assembler, emits additional metadata or starts an emulator.

## Two points at which addresses matter

An instruction that Pass 4 chose for a zero-page operand must still address zero page after linking. The object therefore carries symbolic labels and binding information alongside instruction text. The linker can relocate that storage, but it does not rerun fragment search on the combined source program. See [ICL and future link-time optimization](icl-boundary.html) for the distinction.
"""

chapters = [
("objects", "Assembly objects and exported interfaces", """
A KickC `.o` is a JSON document. The writer in [[LinkObjectFile]] divides generated assembly into sections and attaches records that the linker can inspect without parsing the assembly language.

## Read the sections in context

| Record | Written from | Used for |
| --- | --- | --- |
| `target_platform` | Platform name and CPU name | Identify the build target. The first object supplies the linker's platform record. |
| Library and startup | Export library label and upstart chunks | Namespace, library mode and the entry assembly. |
| Reserved zero page | [[FragmentScratchAvailability]] reservations | Keep the relocation domain consistent with compile-time restrictions. |
| `call_graph` | [[PassNCalcCallGraph]] | Record outgoing named callees with library qualification. Imported procedures have no locally compiled bodies. |
| Globals and procedures | [[AsmChunks]] and scope bindings | Retain assembly while allowing labels to be assigned by the linker. |
| `unresolved_externs` | Declared external procedures that are not exports | Carry a local name and a type signature to the final name check. |
| Resources | Files referred to by the program | Copy dependent files for assembly. |

## How a procedure is partitioned

`addProcedure` selects chunks by scope and looks for the `constants`, `variables` and `variables-zero-page` markers. It stores available sections as `asm_begin`, `asm_constants`, `asm_variables` and `asm_end`. The linker can insert relocated label declarations between the variables and the body. Renaming a section marker in code generation changes the contract with the object writer.

The procedure record includes `calling_convention` at its root, an export flag, an interrupt marker when applicable and a `local` section for field bindings. Exported procedures can additionally carry an `abi` descriptor for their parameters and return. A client's declared type and a producer's physical binding answer distinct questions. For example, a byte parameter needs both an agreed width and a way to move its value to the expected location.

## From prototype to implementation

[[AsmExportLibrary]] writes plain prototypes for the caller. [[AbiRegistry]] can read bindings from prebuilt inputs and from objects just compiled by this build. While processing a prototype, [[Pass0GenerateStatementSequence]] looks up the procedure name. A match can mark it external, supply its calling convention and register the import library. Inspect the active driver before assuming a similarly named pass also ran. [[Pass1LinkerExternResolution]] contains a separate validator path, but the current numbered pass sequence in [[Compiler]] does not construct it directly.

The final `validateUnresolvedExternsImpl` counts exported names across loaded libraries. Zero definitions produces a missing-export diagnostic, with the expected signature when available. Multiple definitions produce an ambiguity diagnostic. This final check counts names. It does not compare the serialized type signature with the definition.

Compare the [AOT design notes](../manual/optimizations/aot_linker.md) with [[TestLinkerObjectSchema]], [[TestLinkerHeaderGeneration]], [[TestLinkerExternResolution]] and [[TestLinkerAbiValidator]]. A validator's isolated test describes its behavior when invoked. A build-level test establishes which paths the driver actually takes.
"""),
("placement", "Call graphs and zero-page relocation", """
[[LinkGraph]] constructs its graph from object call records. This is a new graph over [[LinkProcedure]] objects. The source-level SSA live ranges are no longer available.

## Select roots and mark procedures

`getRootProcedures` starts with the caller collection and removes procedures observed as callees. `buildCallGraphRecursive` memoizes nodes, marks a visited procedure called, and follows its outgoing records using the library-qualified name. A shared callee can have multiple parents. A traversal from each root produces levels for placement.

At emission time `isEmitted` accepts a procedure when producing an export library, when the procedure was marked called, or when it is an interrupt. This last condition matters for a routine reached through a hardware vector. When investigating an unexpected inclusion, check the root set as well as the outgoing edges. The linker's roots need not coincide with a single C `main`.

## Place storage in a defined order

1. Reserve addresses requested by objects and process hardcoded global and procedure locations. These are constraints on the free pool.
2. Allocate movable globals. Each library has its own old-to-new address map. For a multi-byte allocation, register each byte of the range so another label for the same byte can reuse it.
3. For each rooted graph, reverse the levels and seed each library's procedure map from that library's relocated globals. Start a level with the already occupied bytes.
4. For each unplaced procedure in the matching library, reuse known old addresses or allocate space for new ones. Record the allocation level and carry the occupied bytes forward.

`findFreeZeroPage` scans from `$02` through `$ff` for a contiguous fit, checking both permanent and current temporary use. Two isolated free bytes cannot satisfy a two-byte request. Exhaustion produces a compile error at link time.

## A relocation example

Suppose an object's two-byte global originally occupied `$08–$09`. If the linker places it at `$14–$15`, the corresponding map contains both byte mappings. A local alias for old `$09` must continue to refer to the high byte at `$15`. Giving it a distinct fresh byte could invalidate an earlier coalescing decision that removed a copy. An unrelated library can also have used `$09` in its own object, which explains the per-library maps.

## Reassemble the sections

[[Linker]] starts a root chunk and adds the first object's upstart. For each library it opens a namespace if named, emits global opening text, constants, variables and relocated label declarations, then emits included procedure sections and their own labels. Global trailing data follows the bodies. A named namespace closes before the next library starts.

For a placement bug, compare the pre-link `local` fields, the allocated labels and the final machine accesses. [[TestLinkerCoalesceGuard]] and [[TestLinkerPass4Accommodation]] exercise adjacent compiler/linker contracts. See [Pass 4](pass4.html) for the earlier constraints on spilling and scratch.
"""),
("outputs", "Assembly, debug metadata and execution", """
The final listing still contains assembler directives, named labels and references to resources. The assembler determines executable bytes and resolved addresses. Source-level debugging needs facts from both sides of that boundary.

## Before the ICL is cleared

With `-g`, [[Build]] calls [[DebugInfoEmitter]] before writing the object. The emitter combines each eligible chunk's statement index, live sets, variable references and source information. It adds source locations and structured `@kickc` comments to assembly. Variable locations at a breakpoint describe the inputs to the statement. The compiler's ordinary live set describes the exit.

The emitter starts from live values, removes definitions and accounts for uses, including incoming phi values. For argument moves and the call attributed to a callee entry phi, the active frame is still the caller. The call-site mapping preserves that distinction. These annotations carry debugger information across the loss of the per-unit graph. They are insufficient to reconstruct all statements.

## Assemble the linked file

`KickC.call` prints the combined [[AsmProgram]] and constructs the Kick Assembler invocation when assembly or an emulator is requested. In a normal program the CLI supplies an explicit binary output path when the platform script does not already specify `.file` or `.disk`. A library build takes a separate path without requesting an executable PRG.

The command requests VICE symbols, memory information and a debug dump. Extra assembler options follow. The driver invokes `KickAssembler65CE02.main2`, captures standard output unless verbose assembler output is requested, restores the stream and reports assembler failure separately from source diagnostics.

## After addresses resolve

`--runtime-meta` invokes [[RuntimeMetaEmitter]] with a VICE symbol path and a `.runtime.meta` output path. When the symbol file is present the emitter can filter names using assembled addresses. The driver treats metadata emission failure as a warning. This optional data is separate from the inline C debug annotations and the assembler's debug dump.

For execution, the CLI can take a supplied emulator command or use platform and fallback settings. [[Emulator]] constructs the command for the produced binary. The [runtime test harness](reference-tests.html) can instead run fixture checks headlessly. Verify the selected CPU, load range, entry point and expected return convention before comparing an emulator result with the compiler log.
""")]
