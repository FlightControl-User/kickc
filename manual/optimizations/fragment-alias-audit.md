# Aliasing and the 1,044 KickC fragment differences

The audit keys cases by original ID, CPU, directory and signature from `src/test/.target/20261221-205539`. A self-modifying template can have the same signature as a regular template. The same original rows remain in the comparison after their assembly changes or becomes an exact match.

## What was measured

The counts below describe the original audit, which included unscaled offsets in word tests. Current standalone word and pointer tests use even byte offsets through `$fe`. Dword tests use multiples of four through `$fc`. The base address can still be odd. Compiler instances use the range of the actual byte offset, including raw offsets introduced by casts.

| Group | Cases | Standard checks per side in the final run | What was checked |
| --- | ---: | ---: | --- |
| Common MOS 6502 data and branches | 909 | 287,136 | Independent signature evaluation, memory, result register or branch destination, balanced stack |
| Stack, calls, interrupts and self-modifying code | 55 | 4,400 | Frame contents, stack pointer, return, indirect targets, dispatch payloads and paired interrupt masks |
| Other CPU variants | 80 | 98,876 | CPU-specific logical execution, result expectations, declared generated clobbers and opcode effects |
| **Total** | **1,044** | **390,412** | |
| Additional overlap checks on a subset | 272 | 70,464 | Move a runtime pointer onto or one byte either side of an input, output or pointer binding |

All 460,876 generated executions passed. The original generated bodies passed the standard checks but failed 194 overlap checks across cases 835, 836 and 837. A separate, more concentrated regression recorded 580 failures in 1,440 inputs before the fix. Its inputs overlap the audit and are excluded from the total.

The handwritten side originally had 687 passing cases across the combined checks. Three bodies failed to assemble across nine parameter profiles. The final handwritten side assembled for every profile, and 696 cases passed. The table gives mutually exclusive results. A case that fails both ordinary and overlapping inputs is counted once in the standard column.

| Family | Cases | Manual pass | Standard failure | Only on overlap | Only on stack stress |
| --- | ---: | ---: | ---: | ---: | ---: |
| Arithmetic | 357 | 258 | 64 | 35 | 0 |
| Comparisons | 205 | 166 | 39 | 0 | 0 |
| Indirect transfers | 187 | 70 | 80 | 37 | 0 |
| Shifts | 134 | 113 | 17 | 4 | 0 |
| Stack | 48 | 15 | 2 | 0 | 31 |
| Bitwise | 42 | 30 | 8 | 4 | 0 |
| Fields | 24 | 19 | 5 | 0 | 0 |
| Block transfers | 20 | 1 | 19 | 0 | 0 |
| Direct transfers and casts | 17 | 17 | 0 | 0 | 0 |
| Calls | 8 | 5 | 3 | 0 | 0 |
| Interrupts | 2 | 2 | 0 | 0 | 0 |
| **Total** | **1,044** | **696** | **237** | **80** | **31** |

The 31 stack stress cases failed only on zero-length or modulo-256 frame boundaries. Determine which of those frames the ABI permits before classifying them as defects. The reference failures include test timeouts. First failing inputs and individual counts are in the CSV outputs.

## Scheduling rules

`WideSchedule` checks whether a proposed store could overwrite a later input. A captured register, immediate or prepared sign fill has no outstanding memory read. For the same symbolic storage, compare the actual source and destination byte offsets. For two whole words, opposite bytes cannot clash even through indirect addresses. Preserve any index or pointer that a later read still needs. For other unknown indirect accesses, assume overlap. Distinct direct bindings retain the compiler's existing separate-storage assumption.

| Producer | Ordering rule | Reason |
| --- | --- | --- |
| Addition and subtraction | Low to high | Preserve carry or borrow between consecutive bytes. |
| Independent indexed bitwise operations | Offer either direction when both operands are indexed | Y may already be at the next required displacement. |
| Composition | Compare forward and reverse placement when reversing saves a temporary | A move may need no temporary while a swap still has a cycle. |
| Whole-byte shift | Compare displacement with the source projection offset | The direction of a shift alone cannot determine safe copy order. |
| Projected indexed read | Advance Y when the projected byte fits, otherwise adjust a private base | A read can point back into the caller's pointer storage. |

The schedule delays the prefix through the last hazardous store. `WideAccess` can hold a delayed result on the stack or in an available register. The existing producer registry and A* solver compare legal candidates by emitted byte count, then cycle cost. The graph tests compare the selected solution with competing edges and prohibit reversed carry chains.

### Two examples

For `vdum1=(_word1_vdum1)_rol_8`, the input bytes start at offset two. Moving them to offsets one and two goes toward lower addresses. The previous code could clear byte three before reading it. A separate 90-signature projection and overlap probe went from 1,168 bad results in 22 signatures to zero in 8,640 executions. The 68 already correct signatures saved 42 bytes in aggregate and 13,056 measured cycles across their test inputs.

For `vbuaa=_byte1_pwuz1_derefidx_vbuyy`, put the pointer at `$28`, set it to `$ff2a` and set Y to `$fe`. The requested byte is at `$29`, the pointer's own high byte. Incrementing Y to `$ff` reads that byte without modifying the pointer.

## Cost comparison

The comparison excludes the 348 cases where a handwritten result failed a check. Of the 696 passing pairs, 80 favor generated code, 419 favor handwritten code, 151 tie and 46 trade size against cycles. A win means at least one cost is lower and neither is higher. Byte counts use the largest assembled body over the sampled profiles. MOS 6502 cycle counts sum measured standard runs. Extended CPU costs sum static instruction metadata, so never add these cycle figures across harnesses.

Among 906 common MOS 6502 cases whose generated versions passed both before and after the edit, 35 became smaller and faster. The other 871 kept the same maximum size and total measured cycles. The improvements total 74 bytes across the signatures and 39,360 cycles across the test inputs. Each of the three corrected upper-byte loads grew by two bytes. These measurements do not predict whole-program speed.

## Handwritten corrections

| Original IDs | Failure and correction |
| --- | --- |
| 80 and 86 | Sign-extend a byte read through Z. For indexed addition, propagate carry into the copied high byte and preserve the source. |
| 112 and 113 | Bind the missing constant or memory placeholders, copy the pointer and advance Y. In 113, copy the low byte and then the high byte directly. |
| 333 | Remove an invalid leading comma from the indexed load. |
| 835 to 837 | Use the scaled offset plus one for the high byte, leaving the pointer untouched. |
| 1904 | Subtract the direct word operand. Keep the two-byte source address stable across the subtraction. |

The original audit tried one-byte displacements as stress inputs. The current relocation test uses two-byte steps when both operands are words. The programmer respects [word boundaries](../../design/fragment-generator.html#word-boundaries), so the words can coincide or be separate. Case 113 needs no stack save because a low-byte store cannot overwrite the source high byte.

These repairs leave manual selection opt-in. The pointer templates rely on the MOS 6502 scratch convention and some use a transient hardware-stack byte.

## Whole-word follow-up

The shared address check now applies the word boundary rule to copies, arithmetic and shifts.
It still protects a pointer slot or byte index that the next instruction must read.
When both sides need Y, the solver can keep a byte in X to avoid reloading the index twice.

The follow-up compared 1,926 active templates with the generator immediately before the
shared rule. All 203 changed templates were in `mos6502-common`. On the standard inputs
195 improved in size or cycles without losing on the other measure and eight tied.
The sum of their maximum assembled sizes fell from 4,650 to 4,352 bytes.
The emulator ran 44,256 standard inputs and 25,344 additional alias inputs without a failure.
These are fragment measurements. A program's savings depend on which templates it uses.

[TestWordBoundaries](../../src/test/java/dk/camelot64/kickc/fragment/synthesis/TestWordBoundaries.java)
checks the four handwritten changes against the same evaluator as generated code.
The indexed subtraction writes each byte directly. Both right shifts by eight read the
source high byte before clearing the destination high byte. The indexed pointer assignment
copies the pointer value and preserves the destination address in scratch.

## Reproducing the original measurements

Build the Java 17 test classes and put them, the compiler classes and test dependencies on the classpath. Run from the repository root with a strict reproduction archive that includes both assembly sections. The commands assume the Maven test dependency classpath is saved in `target/test.classpath.txt`. They use the original run and an output path under `target`. The two snapshot commands deliberately preserve the original defects. The alias snapshot reports a failing exit code after writing its CSV.

```powershell
$archive = 'src/test/.target/20261221-205539'
$output = 'target/fragment-verification/alias-audit'
$cp = 'target/test-classes;target/classes;' + (Get-Content 'target/test.classpath.txt' -Raw).Trim()
$pkg = 'dk.camelot64.kickc.fragment.synthesis'
java -cp $cp "$pkg.Mos6502MismatchAudit" snapshot $archive "$output/snapshot"
java -cp $cp "$pkg.Mos6502MismatchAudit" snapshot-alias $archive "$output/snapshot-alias"
java -cp $cp "$pkg.Mos6502MismatchAudit" current $archive "$output/current"
java -cp $cp "$pkg.Mos6502MismatchAudit" current-alias $archive "$output/final-alias"
java -cp $cp "$pkg.Mos6502AbiAudit" "$archive/summary.md" "$output/special.csv"
java -cp $cp "$pkg.Mos6502AbiAudit" "$archive/summary.md" "$output/current-special.csv" current
java -cp $cp "$pkg.ExtendedFragmentAudit" $archive $output
```

The tests use sampled inputs and ordinary RAM semantics. The overlap matrix covers simple relocatable runtime pointers. It excludes partial overlap of memcpy ranges, arbitrary physical aliases between differently named direct operands, and volatile hardware effects. Nested accesses, stack traffic and comparisons have their own tests. The interrupt harness exercises entry and exit together without nesting. The far-call tests check the dispatch address, return frame and embedded bank and target values without executing CX16 firmware.

The full strict rerun in `20261221-212423` generated all 1,926 active files. It recorded 815 passes, 78 ordering warnings and 1,033 textual mismatches. Thirteen original mismatches became passes and one became an ordering warning. Cases 826 to 828 moved from a pass to a textual difference because the immediate operand changed from `#1` to `#$01`. The strict test still exits with failures for assembly differences.

## Integration check

The figures above use one frozen comparison, including the assembly listings for every original case. The three newly different immediate spellings also passed a replay of all 906 ordinary MOS 6502 mismatches in the later strict run. Each spelling assembled to four bytes and took the same number of cycles.

A subsequent integration build picked up parallel changes to native instructions and flag handling. Compared with the audited build, all 909 ordinary cases and all 55 specialized cases kept their generated instruction sequences. Eighteen extended CPU cases changed. The extended harness reran all 80 cases on that build, passing 98,876 generated executions. Use the separate integration results when comparing those newer native instructions. The size and cycle table above remains tied to the frozen audit.
