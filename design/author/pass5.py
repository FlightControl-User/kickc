"""Pass 5 chapters for the compiler design guide."""

intro = """
Pass 4 has already selected instructions and placed variables. Pass 5 sees those choices together, in emission order. A copy left behind by a phi transition may be followed by a load from the very byte already in A. A jump to a successor may now point to the following line. The final addresses may also put a relative target out of reach.

## What actually changes

[[Compiler]] runs `pass5GenerateAndOptimizeAsm()` on the existing [[AsmProgram]]. A chunk groups assembly lines with a scope and, where available, an ICL statement index. The optimizers walk these lines, mutate operands or opcodes, and remove or insert lines. They leave the source SSA and the register allocation in place. A statement can still have a chunk even if no instruction survives.

## Repeated sweep

The driver constructs these eight [[Pass5AsmOptimization]] instances once. Each runs once per sweep, in this order. A change from **any** of them schedules another complete sweep.

| Order | Implementation | Decision |
|---|---|---|
| 1 | [[Pass5NextJumpElimination]] | Can execution fall through to the same label? |
| 2 | [[Pass5UnnecesaryLoadElimination]] | Is a register value or carry state already available? |
| 3 | [[Pass5RedundantLabelElimination]] | Do adjacent labels name one position? |
| 4 | [[Pass5UnusedLabelElimination]] | Is a removable label still referenced? |
| 5 | [[Pass5DoubleJumpElimination]] | Can a jump bypass an intermediate jump or return directly? |
| 6 | [[Pass5UnreachableCodeElimination]] | Is there another instruction after an unconditional exit? |
| 7 | [[Pass5RelabelLongLabels]] | Can a generated edge name be shortened within its scope? |
| 8 | [[Pass5AddMainRts]] | Does the root call to main have a return? |

For example, step 5 can redirect the last reference to a label. Step 4 has already run, so that label survives until the next sweep. Termination depends on each optimizer reporting its changes accurately. The loop has no iteration budget.

## After convergence

[[Pass5ReindexAsmLines]] restores source line positions. Unless disabled, [[Pass5FixLongBranches]] uses the assembler to check actual distances and retries after each repair. The eight optimizers do not run again on repaired branches. The final symbol and zero-page tables describe the allocations passed down from Pass 4.

Use the `ASSEMBLER BEFORE OPTIMIZATION` and `FINAL ASSEMBLER` log sections with assembly logging enabled. `-vasmoptimize` requests intermediate dumps on changes when assembly logging is also active. The final score uses the same loop-weighted estimate as uplift. Compare the runtime report for actual executed cycles and linked payload size.
"""

chapters = [
    ("flow", "Jumps, labels and returns", """
## Follow one edge

Pass 4 can emit an explicit jump to a successor even when the block planner placed that successor next. This preserves the graph until the physical line order is known. Consider this hand trace inside a single assembly scope, assuming no additional incoming references.

```asm
    jmp loop_from_entry
loop_from_entry:
    lda count
    beq finished
    dec count
    jmp finished
finished:
    rts
```

[[Pass5NextJumpElimination]] can remove both unconditional jumps. The first targets the following entry label and the second targets the following return label. The conditional branch must still skip `dec count`. [[Pass5UnusedLabelElimination]] can now drop the unreferenced entry label. The resulting lines are equivalent for both outcomes of the branch.

```asm
    lda count
    beq finished
    dec count
finished:
    rts
```

The next-jump scan carries one candidate across chunk boundaries. It considers jump opcodes except `jsr`, whose return address has observable effects. A new instruction replaces the candidate. A scope boundary, string, numeric or zero-fill data, or inline KickAsm clears it. Comments can lie between the instruction and its matching label.

## Three different label operations

| Transformation | What the pass knows | What to watch |
|---|---|---|
| Merge | [[Pass5RedundantLabelElimination]] collects consecutive ordinary labels in a scope and retargets jumps and BASIC upstart references. | Shorter names generally win. The code treats `__bbegin` specially. A label containing `!` breaks the group. |
| Remove | [[Pass5UnusedLabelElimination]] builds a scoped set from jump targets, BASIC upstart and the program start procedure. | The removal scan spares anonymous labels, labels marked `isNoOptimize()` and chunks belonging to a `StatementAsm`. |
| Rename | [[Pass5RelabelLongLabels]] gathers known names per scope and assigns available `__b1`, `__b2` and subsequent names to labels containing `_from_`. | It updates structured jump operands. Shortening a spelling saves no machine bytes. |

These are structured scans. They do not parse arbitrary embedded assembler strings for references. When adding a new kind of label operand, review both the reference collection and the retargeting code. The exemptions for inline assembly differ by pass.

## Threading and reachability

[[Pass5DoubleJumpElimination]] first records scoped labels whose first instruction is an absolute `jmp` or `rts`. Comments, constants and label declarations may intervene. It then redirects incoming jumps through the map. A plain jump to a return can become a return. A conditional branch to a return still needs its condition. Further sweeps can expose longer chains.

[[Pass5UnreachableCodeElimination]] scans linearly from `jmp` or `rts`. It discards following instructions, carries the state across comments and chunks, and resumes at another kind of line such as a label. It has no graph of all possible machine-code entry points. An interrupt return has a different mnemonic and does not trigger this rule.

## The root return

[[Pass5AddMainRts]] looks only at root-scope chunks and the exact operand for `main` on a `jsr`. It inspects the next line in the same chunk. The usual end-of-chunk case appends an `rts` using the target CPU's opcode table. If there is a following line, the iterator has already consumed it when testing for an existing return. Preserve this line-order assumption when modifying startup generation.

Inspect the [control-flow tests](../compiler/src/test/kc/compiler/control-flow/) for jumps and branches. A useful additional regression pairs a branch through a forwarding label with a fall-through path that has a visible store. Check both outcomes after the final sweep.
"""),
    ("registers", "Register values, flags and memory aliases", """
## A register fact belongs to a program point

[[AsmProgramStaticRegisterValues]] walks the assembly in emission order. For each instruction it saves the incoming facts, copies the state, invalidates the opcode's clobbers and applies known effects. A label or scope boundary starts a fresh state. A chunk boundary alone leaves the state intact. This is how a choice in one ICL statement can save work in the next.

A `jsr` is treated as clobbering all tracked resources. Inline KickAsm applies its declared effects. A known transfer can carry a memory association to the destination register. Immediate matching accepts equal operand text and some numerically equivalent decimal and byte-extraction expressions.

## When a reload disappears

[[Pass5UnnecesaryLoadElimination]] builds a new fact map at the start of each invocation. It skips instructions marked `isNoOptimize()`. For a known clear or set carry, a repeated `clc` or `sec` can disappear. The load table handles A, X, Y and Z for immediate, zero-page and absolute modes.

```asm
    sta temp
    ldx index
    lda temp
    sta output,x
    lda #0
```

Assume ordinary direct storage and no intervening write. After `sta temp`, A still equals the byte at `temp`. The X load changes N and Z but leaves A intact. The store to `output,x` does not read those flags and the last load replaces them. Removing `lda temp` preserves this sequence's effect. **The store to temp remains.** This optimization performs no general dead-store analysis.

If only X holds the requested byte and the destination is A, the pass can substitute `txa`. It asks `MicroOp.Transfer` for an opcode legal on the selected CPU. Unsupported pairs retain the load. A native transfer also sets flags, which matters when a later instruction tests them.

## When a reload must survive

```asm
    sta temp
    ldx index
    lda temp
    beq zero
```

Here the branch must test the stored byte. Removing the second load would test X. The helper `readsLoadFlags` scans subsequent instructions **inside the current chunk** for Z users (`beq`, `bne` and long forms), N users (`bmi`, `bpl` and long forms) and `php`. It tracks redefinitions of N and Z separately. Any new fragment that consumes flags across a chunk boundary deserves particular scrutiny.

## Stores can invalidate the address itself

Suppose Y holds `idx`, initially zero, and `ptr` points to the byte `idx`. A store through `(ptr),y` can overwrite that byte. Y still equals zero, so a later `lda idx` cannot safely become `tya`. This remains true even if the pointer and index have different source-level names.

- A tracked direct byte write drops facts for its matching operand. Direct loads and stores can then establish a new memory equality.
- Indexed, indirect and wider writes can invalidate multiple equalities. A compiler-private byte can retain its allocation proof.
- For the supported indirect Y store, [[FragmentGlobalAliases]] can prove the pointer stays outside zero page. A remembered global zero-page equality carried across that store is marked as reused. Removing the matching reload then requires the immediately following instruction in the chunk to overwrite **both** N and Z.

Read [TestGlobalStoreAliases](../compiler/src/test/java/kickc/fragment/synthesis/TestGlobalStoreAliases.java) for the page crossing, pointer wraparound and address-taken cases. These tests exercise why a memory alias proof and a register-value proof are separate concerns.
"""),
    ("branches", "Line indexing and long branches", """
## From an assembler diagnostic to an instruction

Branch distance depends on physical layout. Earlier passes can remove instructions, change addressing modes or insert data. [[Pass5ReindexAsmLines]] walks every chunk from line index zero. Ordinary lines contribute one. Comments, inline KickAsm and data KickAsm contribute their reported line counts. The program records the next unused line index.

Keep three different coordinates separate when debugging.

| Coordinate | Meaning |
|---|---|
| ICL statement index | Associates generated chunks with a statement and its liveness information. |
| Assembly line index | Identifies a line in the compiler's rendered assembly. |
| Machine address | Determines the distance encoded by the assembled branch. |

[[Pass5FixLongBranches]] reindexes on every attempt, writes temporary assembly without interleaved diagnostic annotations, copies resource files and invokes `KickAssembler65CE02.main2`. It captures assembler output and restores standard output in a `finally` block. With `-vfixlongbranch` the compiler logs status and location details.

## The retry loop

1. If assembly succeeds, the current layout passes the check.
2. On the recognized illegal-relative-address diagnostic, parse the following `at line ...` context. Subtract one from the assembler line number.
3. Use the zero-based index to locate the owning chunk and assembly line. Repair one recognized conditional branch.
4. Start again. Every added jump can move another branch beyond its previous reach.

The manual switch `-Onolongbranchfix` skips this assembler-based step. The class availability probe logs a warning if KickAssembler is absent. Its catch block falls through to the assembly attempt, so the warning alone does not provide an alternative assembler.

## Hand trace of the rewrite

Suppose `beq distant` cannot reach its target. The pass uses the opposite condition to jump over an absolute jump. The local name below illustrates the label derived from the destination.

```asm
    bne !distant+
    jmp distant
!distant:
```

When Z is set, the inverse branch falls through to the absolute jump. When Z is clear, the short branch skips that jump. Neither path changes Z. The extra bytes are the price of reaching a distant destination.

| Original pair | Flag tested |
|---|---|
| `bcc` and `bcs` | Carry |
| `beq` and `bne` | Zero |
| `bpl` and `bmi` | Negative |
| `bvc` and `bvs` | Overflow |

Those are the inverse pairs implemented by `invertBranch`. An unsupported opcode, an unrecognized line context or a branch hidden inside an opaque assembler block can prevent repair. Other assembler errors are surfaced as compilation failures. Inspect [longjump.c](../compiler/src/test/kc/compiler/control-flow/longjump.c), [longjump2.c](../compiler/src/test/kc/compiler/control-flow/longjump2.c) and the [interrupt reproducer](../compiler/src/test/kc/compiler/interrupts/longbranch-interrupt-problem.c) when changing layout or diagnostics.
"""),
]
