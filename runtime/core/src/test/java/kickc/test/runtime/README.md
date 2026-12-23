# Shared 6502 runtime tests

The tests in `kickc.test.runtime` exercise the [shared 6502 runtime](../../../../../../../README.md) in process. Production classes live in [`kickc.runtime`](../../../../../main/java/kickc/runtime/). Run `mvn -pl :KickC-Runtime-Core -am test` from the repository root.

[TestInProcess6502Runtime](TestInProcess6502Runtime.java) assembles small programs and runs them through [InProcess6502Runtime](../../../../../main/java/kickc/runtime/InProcess6502Runtime.java). [TestPrgFiles6502Runtime](TestPrgFiles6502Runtime.java) exercises PRG loading and execution. Both test groups run without VICE.

## Stop conditions

Execution can stop at a BRK instruction, on a top-level RTS, when the instruction budget runs out, on an unsupported opcode or a memory violation, or while waiting for input. A top-level RTS shares the `BRK` stop reason. Use `ExecutionResult.returnedByRts()` to distinguish the two. The interactive runner also uses `CYCLE_BUDGET` internally to end a frame.

## Charset/chargen behavior

- Set `kickc.runtime.chargen` to the path of a 2048-byte binary character table to override the embedded C64 uppercase/graphics charset.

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
