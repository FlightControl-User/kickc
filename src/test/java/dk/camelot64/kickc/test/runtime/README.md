# In-Process 6502 Runtime (MVP)

This package contains a lightweight, test-only execution runtime used to validate compiler output without launching VICE.

## Included pieces

- `InProcess6502Runtime`: minimal MOS 6502 stepper with a small opcode subset.
- `PrgLoader`: loads a C64-style `.prg` into 64K memory.
- `C64MemoryMap`: C64 memory layout constants (zero-page, stack, screen RAM, color RAM).
- `C64Charset`: chargen table provider for 8x8 glyph rendering.
- `C64ScreenViewer`: interactive 40x25 C64 char-mode viewer.
- `TestInProcess6502Runtime`: smoke tests assembling tiny programs and executing them in-process.

## Current stop conditions

- `BRK` opcode reached
- instruction budget timeout
- unsupported opcode encountered

## Implemented opcodes

- `LDA #imm` (`$A9`)
- `LDX #imm` (`$A2`)
- `LDY #imm` (`$A0`)
- `LDA abs,X` (`$BD`)
- `STA abs` (`$8D`)
- `STA abs,X` (`$9D`)
- `INX` (`$E8`)
- `INY` (`$C8`)
- `CPX #imm` (`$E0`)
- `CPY #imm` (`$C0`)
- `SEC` (`$38`)
- `SBC #imm` (`$E9`)
- `BNE rel` (`$D0`)
- `JSR abs` (`$20`)
- `RTS` (`$60`)
- `JMP abs` (`$4C`)
- `BRK` (`$00`)

## Charset/chargen behavior

- By default, chargen loading priority is:
  1. JVM property path `kickc.runtime.chargen`
     - supports `.bin` (2048-byte table)
  2. classpath resource `dk/camelot64/kickc/test/runtime/custom-chargen.bin`
  3. workspace file `src/test/java/dk/camelot64/kickc/test/runtime/custom-chargen.bin`
  4. embedded C64 uppercase/graphics charset fallback (`256 chars * 8 rows`)

- PNG charset import is intentionally removed.
- The built-in default comes from `C64UppercaseCharsetData` (C64 ROM 901225-01 uppercase half).

- You can force a custom chargen table at runtime via JVM property:

```text
-Dkickc.runtime.chargen=<path-to-2048-byte-table>
```

- You can inspect which source is currently active via `C64Charset.getActiveCharsetSource()`.

## Interactive viewer behavior

- Interactive window tests are opt-in and require:

```text
-Dkickc.runtime.interactive=true -Djava.awt.headless=false
```

- After CPU execution completes, the viewer now stays open by default until you close the window.
- To auto-close after N milliseconds, set:

```text
-Dkickc.runtime.interactive.autoclose.ms=<milliseconds>
```

## PNG output artifacts

- Runtime tests now export the final emulated screen as a 320x200 PNG bitmap.
- Output location:

```text
target/surefire-reports/runtime-screens/<test-name>.png
```

- These images are written before assertions, so they are available for debugging when tests fail.

- Programmatic loader APIs:
  - `C64Charset.loadChargenTable(Path)`
  - `C64Charset.loadChargenTable(InputStream)`
  - `C64Charset.resetToDefault()`

## Notes

This is intentionally small to keep startup cost low and to make failures deterministic in unit tests.
Further opcode coverage and device behavior can be added incrementally as tests require it.






