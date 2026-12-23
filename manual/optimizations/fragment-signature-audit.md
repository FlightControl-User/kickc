# Which fragment names does KickC actually request?

This audit follows the 16 failures in the original 1,936-case handwritten corpus. The numbers refer to the original sorted corpus. Renaming a file changes later row numbers. In the table, `␠` marks a literal space before the file extension or a suffix. All rows are from `mos6502-common`.

## Where the signature comes from

1. `VariableBuilder.getRegister()` resolves a named register. An explicit register used to bypass the one-byte limit that `Pass4RegisterUpliftPotentialInitialize` applies during normal allocation.
2. `Pass1FixLValuesLoHi` rewrites a field assignment into a read, a converted temporary and a field replacement. It now checks the storage width before narrowing. The same six rows in `AssignmentField` supply the read and write operators, byte offsets and widths to this pass and `FragmentGoalBuilder`.
3. `Pass1UnwindStructValues` and `ValueSourceVariable` lower classic struct copies to a `MemcpyValue` with an explicit size. Unwound structs can instead become assignments to individual members.
4. `AsmFragmentInstanceSpecBuilder.assignment()` binds the destination before the operands. `AsmFragmentBindings` combines type and storage names. Memory operands share one counter, constants use a separate counter and registers have fixed names. The assignment printer joins the expressions with `=`. It has no production for spaces or editorial suffixes.
5. The register allocator can try several bindings for a single statement. The counts below are calls to `getFragmentInstance()` in the focused C probes, including speculative allocations. A successful lookup can still lose to a cheaper allocation. The audit counted returns under the same name separately from requests.

## Findings by original file

The 29 initial C probes ran with missing-fragment warnings enabled so the allocator could continue after a failed candidate. An ordinary build can stop at an earlier zero-page candidate such as `vwum1=vwum1_setbyte2_vbuz2`. None of the 113 requests for the eleven invalid names returned a fragment under that name. A separate scan of 26,510 annotations in 981 reference assembly listings found none of the sixteen names. The scan only covers saved output.

| ID | Original filename | Requests before fixes | Resolution |
| ---: | --- | ---: | --- |
| 436 | `pvom1=pvoaa.asm` | 7 | A two-byte `void *` local was pinned to A. Reject the declaration. The old template would have invented a zero high byte. |
| 471 | `pvoz1_derefidx_vbuyy=_deref_pvoz2_memcpy_vbuc2␠temp.asm` | 0 | The body reads `{c1},x` and counts to `{c2}`. It originally duplicated `pvoz1_derefidx_vbuyy=_deref_pvoc1_memcpy_vbuc2`. Two zero-page pointers instead require `vbuc1` for the count. |
| 589 | `pwuc1_derefidx_vbuyy=vbuaa␠.asm` | 0 | The trailing space cannot be emitted. The existing `pwuc1_derefidx_vbuyy=vbuaa` has the same body. Confirmed from a byte-indexed word store. |
| 657 | `qvom1=qvoaa.asm` | 7 | A two-byte `void **` local was pinned to A. The same register-width check applies regardless of indirection depth. |
| 1400 | `vssm1=vssm2.asm` | 0 | Historical two-byte guess. Current classic struct copies carry their actual byte count. Preserve the sized copy path. |
| 1465 | `vwsm1=vwsm1_plus_pbsz2_derefidx_vbuyy␠.asm` | 0 | The trailing space cannot be emitted. The existing `vwsm1=vwsm1_plus_pbsz2_derefidx_vbuyy` originally had the same body. Confirmed with a signed `__mem` accumulator. |
| 1777 | `vwum1=vwum1_setbyte2_vbuaa.asm` | 21 | Reject BYTE2 on a word. Rename the valid `sta {m1}+2` body to `vdum1=vdum1_setbyte2_vbuaa.asm`. |
| 1778 | `vwum1=vwum1_setbyte2_vbuxx.asm` | 6 | Reject BYTE2 on a word. Rename the valid `stx {m1}+2` body to `vdum1=vdum1_setbyte2_vbuxx.asm`. |
| 1779 | `vwum1=vwum1_setbyte2_vbuyy.asm` | 6 | Reject BYTE2 on a word. Rename the valid `sty {m1}+2` body to `vdum1=vdum1_setbyte2_vbuyy.asm`. |
| 1780 | `vwum1=vwum1_setbyte3_vbuaa.asm` | 21 | Reject BYTE3 on a word. Rename the valid `sta {m1}+3` body to `vdum1=vdum1_setbyte3_vbuaa.asm`. |
| 1781 | `vwum1=vwum1_setbyte3_vbuxx.asm` | 6 | Reject BYTE3 on a word. Rename the valid `stx {m1}+3` body to `vdum1=vdum1_setbyte3_vbuxx.asm`. |
| 1782 | `vwum1=vwum1_setbyte3_vbuyy.asm` | 6 | Reject BYTE3 on a word. Rename the valid `sty {m1}+3` body to `vdum1=vdum1_setbyte3_vbuyy.asm`. |
| 1783 | `vwum1=vwum1_setword1_vbuaa.asm` | 21 | Reject WORD1 on a word. `sta {m1}+1` implements BYTE1, already present in `vwum1=vwum1_setbyte1_vbuaa.asm`. |
| 1784 | `vwum1=vwum1_setword1_vbuxx.asm` | 6 | Reject WORD1 on a word. `stx {m1}+1` implements BYTE1, already present in `vwum1=vwum1_setbyte1_vbuxx.asm`. |
| 1785 | `vwum1=vwum1_setword1_vbuyy.asm` | 6 | Reject WORD1 on a word. `sty {m1}+1` implements BYTE1, already present in `vwum1=vwum1_setbyte1_vbuyy.asm`. |
| 1907 | `vwuz1=pwuz1_derefidx_vbuyy_minus_vwum2␠copy.asm` | 0 | The copy suffix cannot be emitted. Confirmed `vwuz1=pwuz1_derefidx_vbuyy_minus_vwum2` from C. The extra file originally moved `sec` across a load. |

## Review of the handwritten counterparts

Case 1465 required a change to the instructions. Cases 471 and 1907 exposed test inputs outside the byte-index contract.

| Related case | Original reference failure | Change to the correctly named file |
| ---: | --- | --- |
| 471 | The initial 380 failures in 672 samples used zero object sizes or ranges extending beyond offset 255. | Keep the 13-byte loop. Exercise positive indexed object sizes with the entire range in offsets 0 through 255. Physical page crossings remain valid. |
| 1465 | 96 of 96 extra alias samples. If the signed source pointed at the low destination byte, the second read saw the just-written sum. Adding `$7f` to `$007f` produced `$fffe` instead of `$00fe`. | Save the original source with `pha` and restore it with `pla` before sign extension. Both instructions preserve carry. |
| 1907 | Four subtraction samples used `$ff` as a scaled word offset. | Retain the original `iny` sequence. A scaled word index reaches at most `$fe`. |

The indexed copy uses X and Y directly. The signed addition uses one stack byte and the subtraction retains its stack temporary. Review these resource requirements before selecting any manual platform override. No override was enabled.

## How to reproduce the distinctions

- **436 and 657.** Use a local `register(A) void *p = (void *)input;` with a volatile 16-bit input and assign it to a volatile main-memory pointer. Repeat with `void **`. The two stars change the type prefix from `pvo` to `qvo`. Both values occupy two bytes. Parameter-only versions in the probes acquired memory allocations and did not reproduce the fault.
- **1777 to 1785.** Declare `__mem __ma volatile unsigned int dest;`. In a function taking a byte, assign that byte to `BYTE2(dest)`, `BYTE3(dest)` or `WORD1(dest)`. The source error names the field, actual width and required width. Change the declaration to `unsigned long` to exercise valid stores. A byte source for `WORD1` must also define the high byte of the replacement.
- **1400.** The historical example in `compiler/src/test/kc/struct-2.c` now requests a sized copy. The regression uses 3-byte and 256-byte structs, producing `_deref_pssc1=_deref_pssc2_memcpy_vbuc3` and `_deref_pssc1=_deref_pssc2_memcpy_vwuc3` respectively. A bare `vss` carries no byte count.
- **471.** For a classic struct assignment `dest[idx] = *src`, the C probe requested `pssz1_derefidx_vbuyy=_deref_pssz2_memcpy_vbuc1`. The test also passes both void-pointer layouts directly through the real assignment builder and checks the bound objects. This separates the C struct example from the two typed void-pointer tests.
- **589, 1465 and 1907.** The corrected spellings each returned a fragment on both attempts. The C expressions were a byte-offset word store, `v = v + source[idx]` with a signed byte pointer and a main-memory signed word, and `p[index] - value` with a word pointer. The raw names with spaces cannot be constructed by these typed expressions.

## Scope of verification

The six renamed files remain in [the production library](../../compiler/src/main/fragment/mos6502-common/). The ten other bodies are preserved in [test resources](../../compiler/src/test/resources/fragment/retired/). No `_temp` file changed. The library lookup rules still require exact names.

The corrected compiler ran 37 C probes with normal missing-fragment handling. Twenty-five compiled and eleven produced the intended early diagnostics. The remaining probe pins a live byte to A before evaluating `words[index]`. The index shift overwrites A and triggers the existing clobber check in both builds. Its store uses `pwuc1_derefidx_vbuz1=vbuaa`, a different request from 589. Two separate exploratory classic-struct examples using forced SSA or a conditional expression failed during alias elimination before any relevant fragment request. These are separate compiler issues.

[Regression tests](../../compiler/src/test/java/kickc/fragment/synthesis/) cover declarations, field bounds, struct copying, binding keys, retired names and MOS 6502 execution. The execution checks cover 12 field signatures and 5 indexed signatures with 2,784 input cases plus 96 alias cases. They also require the 13 corresponding production references to pass every applicable case. They sample behavior and do not prove all alias combinations. The request counts describe the selected compiler runs.

## Final verification

The isolated Java 17 build passed all 597 tests in the fragment synthesis and micro-operation suites. In the targeted execution tests, the generated programs passed 2,880 checks and the handwritten references passed 1,920. No sample was rejected. The generated subtraction used 31 bytes versus 32 for the corrected handwritten version. The corrected handwritten signed addition used 23 bytes versus 28 for the generated version. The alternatives use different registers, stack space and scratch storage.

The final strict corpus run found 1,926 active files, including the six renamed files. All 1,926 parsed and produced code, with zero solver misses or exceptions. The strict comparison still failed on 1,044 assembly differences. There were 805 passes and 77 order warnings. Those counts describe assembly comparisons and do not establish semantic equivalence for the entire corpus.

An earlier run hit the two-second search deadline on the nested-pointer OR at case 110. Two isolated runs solved it in 858 ms and 254 ms with the same budget. The focused tests used the C64 target for compiler probes and the MOS 6502 verifier for execution. The compiler probes stop before the optional long-branch assembler fix.
