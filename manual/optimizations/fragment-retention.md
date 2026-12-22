# Which handwritten fragments to retain

Keep the source files during migration. The default compiler path uses generated fragments. A target maintainer can explicitly select a reviewed file for one platform, CPU and signature.

## Keep a small, reviewed set for each target

| Keep by hand | Why | Examples |
|---|---|---|
| Interrupt entry and exit | The hardware frame, live registers, return instruction and ROM exit depend on the target. | `isr_hardware_all_entry`, `isr_hardware_all_exit`, `isr_rom_sys_c64_exit` |
| Bank switching and calls across banks | The platform defines the bank register, firmware address, argument layout and return-value preservation. | `call_phi_close_cx16_ram`, `call_phi_far_cx16_rom`, `call_stack_close_cx16_ram` |
| Indirect call trampolines | Pointer placement, page wrapping, executable memory and reentrancy depend on the CPU and runtime. | `call__deref_(qprc1_derefidx_vbuyy)` |
| Special instruction or memory requirements | A processor may have undocumented instructions, writable code, special I/O timing or bus-visible effects. Select these explicitly for a compatible machine. | The `mos6502-selfmod` and `mos6502-undoc` directories |
| Stack frame contract | Keep examples for return-address displacement, stack growth, page wrap, object layout and preservation. Generate ordinary scalar transfers from that contract. | `_stackidxword_vbuc1=vwum1`, `_stackpushword_=vwum1`, `vwum1=_stackpullword_` |

Ordinary same-bank direct calls need only a per-ABI reference. Reusable scalar and wide arithmetic, comparisons, casts, assembly of fields, shifts and address calculations belong in typed rules. Keep fast hand-tuned implementations as comparison targets when they win on cycles or size. Check live registers, flags and scratch usage before preferring one. Preserve any unsupported case as a migration input. If an example writes beyond its destination, disagrees with the evaluator or has a malformed name, investigate it before allowing it to run.

## Porting to a new architecture

1. Define the CPU's legal instructions, addressing modes, register effects, instruction sizes and cycle costs. Gate Z-register instructions separately from store-zero instructions.
2. Define its stack convention, interrupt frame, return mechanism and any bank or ROM service in the platform profile. A firmware address is a machine property. Two targets with the same CPU can use different ROMs.
3. Reuse the operand and operation rules where their assumptions hold. The current byte ordering, carry behavior, status flags, zero-page scratch, page-one stack and register set are specific to the 65xx family. A different ISA may need its own lowering and scheduling rules.
4. Test generation and execution with the target emulator or hardware. Compare register and flag preservation, stack balance, memory writes, both control-flow outcomes and required timing. Keep a manual implementation until the target contract is covered.
5. Register a file only after review. Keep temporary entries ending in `_temp` outside production lookup and coverage.

## Selecting a manual implementation

Create an optional UTF-8 `overrides.txt` in the fragment directory specified by `-F`. Use one row per override with whitespace between the platform name, exact CPU name and feature directory plus filename. Blank lines and lines beginning with `#` are ignored.

```text
# An example for a C64 configured with the mos6502 CPU
c64 mos6502 mos6502-common/isr_hardware_all_entry.asm
```

The example requires that the file exists and has passed target review. The CPU name is exact. A machine configured with `mos6502x` needs a separate row. The feature directory must belong to that CPU. The filename without `.asm` is the exact signature key and includes the calling convention when applicable. Use the same key as the typed request. No wildcard, alternate CPU or automatic fallback search is performed.

`AsmFragmentTemplateMasterSynthesizer` selects a table per platform and CPU. Both production code generation and `-fragment` use the selected template before invoking A*. Missing, empty, duplicate, redirected or incompatible selected files are errors. An absent table or unlisted signature leaves generation unchanged. Generator-only corpus tests intentionally bypass overrides so that a manual selection cannot conceal a coverage gap.

A reviewed file is trusted assembly. The compiler parses it to obtain instruction and register metadata. Target maintainers still need to verify calling conventions, scratch lifetimes, memory effects and timing. Restart compilation after editing the table or a selected file.
