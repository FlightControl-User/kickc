# KickC In-Process 6502 Runtime

This document describes the in-process NMOS 6502 emulator used by KickC to run and verify
compiled programs without needing a real C64 or an external emulator.

---

## Table of Contents

1. [Overview](#1-overview)
2. [Architecture](#2-architecture)
3. [InProcess6502Runtime](#3-inprocess6502runtime)
   - [Initialization](#31-initialization)
   - [Running programs](#32-running-programs)
   - [Stop reasons](#33-stop-reasons)
   - [Interrupts](#34-interrupts)
   - [Clock throttling](#35-clock-throttling)
4. [Instruction Tracing](#4-instruction-tracing)
   - [Trace line format](#41-trace-line-format)
   - [Memory access recording](#42-memory-access-recording)
   - [What is NOT traced](#43-what-is-not-traced)
   - [Performance notes](#44-performance-notes)
5. [Output Files](#5-output-files)
6. [PrgLoader](#6-prgloader)
7. [C64MemoryMap](#7-c64memorymap)
8. [TestRuntime — JUnit integration](#8-testruntime--junit-integration)
   - [RuntimeOptions](#81-runtimeoptions)
   - [Writing a test](#82-writing-a-test)
   - [Enabling the instruction trace in a test](#83-enabling-the-instruction-trace-in-a-test)
9. [Mos6502Runner — CLI](#9-mos6502runner--cli)
10. [RuntimeOptionsDefaults](#10-runtimeoptionsdefaults)
11. [C64 Memory Map Reference](#11-c64-memory-map-reference)
12. [File-Driven Symbol Watch — Design](#12-file-driven-symbol-watch--design)
    - [Motivation](#121-motivation)
    - [The VICE Symbols File (.vs)](#122-the-vice-symbols-file-vs)
    - [New Class: VsSymbolTable](#123-new-class-vssymboltable)
    - [New Class: RuntimeWatchFile](#124-new-class-runtimewatchfile)
    - [Process Flow](#125-process-flow)
    - [Screen Section in .runtime.state](#126-screen-section-in-runtimestate)
    - [Symbol Sections are NOT in .runtime.state](#127-symbol-sections-are-not-in-runtimestate)
    - [Changes to RuntimeReport](#128-changes-to-runtimereport)
    - [Changes to TestRuntime.compileAndRuntime()](#129-changes-to-testruntime-compileandruntime)
    - [Changes to Mos6502Runner (CLI)](#1210-changes-to-mos6502runner-cli)
    - [Example Walk-Through](#1211-example-walk-through)
    - [Migration Guide](#1212-migration-guide)
    - [Failure Output — Diff Format](#1213-failure-output--diff-format)
    - [Runtime Meta Rollout Plan](#1214-runtime-meta-rollout-plan)

---

## 1. Overview

The in-process runtime is a pure-Java, non-cycle-accurate NMOS 6502 emulator that runs
inside the same JVM as the KickC compiler and test suite.  Its goals are:

* Execute the full official 6502 instruction set, plus the common undocumented (illegal)
  NMOS opcodes used by some programs.
* Model correct flags, stack behaviour, addressing modes, and interrupt vectors.
* Provide a **diffable, text-based record** of each run so regression tests can compare
  screen output, memory state, and (optionally) every instruction the CPU executed.
* Run fast enough for the test suite to complete in a reasonable time even without hardware.

The emulator is **intentionally not cycle-accurate** — cycle counts are based on the
standard table of base cycles per addressing mode and only the well-defined page-cross
penalties are added.

---

## 2. Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│  JUnit / TestRuntime              Mos6502Runner (CLI jar)       │
│         │                                 │                     │
│         ▼                                 ▼                     │
│  TestRuntime.compileAndRuntime()    Mos6502Runner.call()        │
│         │                                 │                     │
│         │   ┌─── ref/<name>.runtime.watch (if exists)           │
│         │   │    (file-driven symbol watch spec + expected vals) │
│         └──────────────┬──────────────────┘                     │
│                        ▼                                        │
│              InProcess6502Runtime          ◄── PrgLoader        │
│                  64 KB memory[]            ◄── VsSymbolTable     │
│                  registers (A X Y SP P PC)                      │
│                  cycle counter                                   │
│                  optional InstructionTracer                      │
│                        │                                        │
│         ┌──────────────┼──────────────┬──────────┐              │
│         ▼              ▼              ▼          ▼              │
│   .runtime.state  .runtime.output  .runtime.trace  .runtime.png │
│   (exec stats +   (symbol memory   (instruction    (screen PNG) │
│    screen text)    hex dumps)       trace)                      │
└─────────────────────────────────────────────────────────────────┘
```

| Class | Package | Role |
|---|---|---|
| `InProcess6502Runtime` | `runtime` | Core 6502 emulator |
| `PrgLoader` | `runtime` | Loads `.prg` files into the 64 KB array |
| `C64MemoryMap` | `runtime` | Address constants and hex/screen dump helpers |
| `C64Charset` | `runtime` | Converts C64 screen codes to printable ASCII |
| `C64ScreenViewer` | `runtime` | Optional live Swing screen window; PNG export |
| `RuntimeReport` | `runtime` | Builds the `.runtime.state` text report (includes screen section) |
| `VsSymbolTable` | `runtime` | Parses KickAssembler `.vs` files; maps symbol name → address |
| `RuntimeWatchFile` | `runtime` | Parses and writes `.runtime.watch` / `.runtime.output` files |
| `RuntimeOptionsDefaults` | `runtime` | Central source-of-truth for all default values |
| `Mos6502Runner` | `runtime` | Standalone CLI wrapper (`mos6502runner.jar`) |
| `TestRuntime` | `test` | JUnit base class for compile-and-run tests |

---

## 3. InProcess6502Runtime

### 3.1 Initialization

```java
InProcess6502Runtime runtime = new InProcess6502Runtime();
```

The constructor allocates a fresh 65 536-byte (`0x0000–0xFFFF`) memory array and sets
the C64 power-on colour defaults:

| Address | Value | Meaning |
|---|---|---|
| `$D020` | 14 | Border colour — light blue |
| `$D021` | 6 | Background colour — blue |
| `$D800–$DBE7` | 14 | Color RAM — light blue foreground |

All other bytes start at `$00`.

Load a `.prg` file into the memory array and point the PC at the load address:

```java
byte[] prg = Files.readAllBytes(prgFile);
PrgLoader.LoadedPrg loaded = PrgLoader.loadToMemory(prg, runtime.getMemory());
runtime.resetTo(loaded.startAddress());
```

`resetTo(addr)` also zeroes A/X/Y, sets SP to `$FF`, clears the status register (bit 5
"unused" always stays set), resets the cycle counter to 0, and clears any pending
interrupts.

### 3.2 Running programs

**`runUntilStop(int maxInstructions)`** — runs until one of the stop conditions is met:

```java
InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(2_000_000);
```

**`step()`** — executes exactly one instruction (including any pending interrupt service
that fires at that instruction boundary):

```java
runtime.step();
```

**`runUntilStopOrCycles(int maxInstructions, long absoluteMaxCycles)`** — like
`runUntilStop` but also returns early with `CYCLE_BUDGET` once the accumulated cycle
counter reaches the given absolute threshold.  Used internally by `C64ScreenViewer` for
frame-paced execution.

#### ExecutionResult

| Field | Type | Meaning |
|---|---|---|
| `stopReason()` | `StopReason` | Why execution ended |
| `executedInstructions()` | `int` | Number of instructions executed |
| `programCounter()` | `int` | PC at the point execution stopped |
| `stackPointer()` | `int` | SP at the point execution stopped |
| `cycles()` | `long` | Total accumulated cycle count |
| `detail()` | `String` | Optional human-readable detail (may be `null`) |

### 3.3 Stop reasons

| `StopReason` | Condition |
|---|---|
| `BRK` | A `BRK` opcode (`$00`) was encountered while `breakStopsExecution` is `true` (the default), **or** an `RTS` instruction unwound the stack back to its initial depth (`SP == $FF`) |
| `TIMEOUT` | The instruction budget (`maxInstructions`) was exhausted |
| `UNSUPPORTED_OPCODE` | An opcode byte has no implementation — check `result.detail()` for the address and byte |
| `CYCLE_BUDGET` | Internal — returned only by `runUntilStopOrCycles`; never returned by `runUntilStop` |

Setting `runtime.setBreakStopsExecution(false)` causes `BRK` to execute the full 6502
interrupt sequence through the `$FFFE/$FFFF` vector instead of stopping immediately.

### 3.4 Interrupts

| Method | Effect |
|---|---|
| `runtime.requestIrq()` | Schedules a maskable IRQ for the next instruction boundary |
| `runtime.requestNmi()` | Schedules a non-maskable NMI for the next instruction boundary |
| `runtime.clearPendingInterrupts()` | Cancels any scheduled IRQ/NMI |

Interrupt service pushes PC and status to the stack and loads the PC from the appropriate
vector (`$FFFA` for NMI, `$FFFE` for IRQ/BRK).  IRQ is suppressed while the I flag is
set; NMI is never suppressed.

### 3.5 Clock throttling

By default the emulator runs as fast as the JVM allows.  To simulate a real C64 PAL
clock:

```java
runtime.setClockSpeedKhz(985);   // ~0.985 MHz PAL
```

`0` (the default) disables throttling.  The throttling uses `Thread.sleep` for waits
≥ 1 ms and a busy-spin for sub-millisecond precision.

---

## 4. Instruction Tracing

The runtime includes an opt-in, per-instruction trace that records — for every
instruction executed:

* Program counter (PC) at the start of the instruction
* Raw instruction bytes (opcode byte + up to two operand bytes)
* Decoded mnemonic and operand string
* All CPU registers **after** execution: A, X, Y, SP, P (with named flags), new PC,
  delta cycles
* Every **data-memory read** that occurred during the instruction
* Every **data-memory write** that occurred during the instruction (with before and
  after values)

Tracing is **disabled by default**.  Enable it before calling `runUntilStop`:

```java
runtime.setTraceEnabled(true);
InProcess6502Runtime.ExecutionResult result = runtime.runUntilStop(maxInstructions);
List<String> trace = runtime.getTraceLog();   // one String per instruction
```

### 4.1 Trace line format

Each instruction produces exactly one line:

```
$PC  HH [HH [HH]]  MNEMONIC operand   |A=xx X=xx Y=xx SP=xx P=$xx[NV-BDIZC] PC=$xxxx +ncyc   |memory accesses
```

Column details:

| Column | Example | Description |
|---|---|---|
| `$PC` | `$1002` | PC at the start of the instruction |
| Raw bytes | `BD 0E 10` | Opcode byte + operand bytes (1–3 bytes, left-justified in 8 chars) |
| Mnemonic+operand | `LDA $100E,X` | Decoded instruction text (left-justified in 16 chars) |
| `A=` … `P=` | `A=48 X=01 Y=00 SP=FF P=$20[nv-bdizc]` | Registers **after** execution |
| `PC=$xxxx` | `PC=$1005` | Program counter **after** the instruction |
| `+ncyc` | `+4cyc` | Cycles consumed by this instruction |
| Memory accesses | `R:$100F=$45` or `W:$0401=$00->$45` | Data reads and writes (see §4.2) |

**Flag string** (`NV-BDIZC`) — each flag is shown as its uppercase letter when **set**,
lowercase when **clear**.  Bit 5 (the "unused" / always-1 bit) is always shown as `-`.

```
N = Negative      V = Overflow    - = unused (always 1)
B = Break         D = Decimal     I = Interrupt disable
Z = Zero          C = Carry
```

**Complete examples:**

```
$1000  A2 00     LDX #$00          |A=00 X=00 Y=00 SP=FF P=$22[nv-bdiZc] PC=$1002 +2cyc  |none
$1002  BD 0E 10  LDA $100E,X       |A=48 X=00 Y=00 SP=FF P=$20[nv-bdizc] PC=$1005 +4cyc  |R:$100E=$48
$1005  9D 00 04  STA $0400,X       |A=48 X=00 Y=00 SP=FF P=$20[nv-bdizc] PC=$1008 +5cyc  |W:$0400=$00->$48
$1008  E8        INX               |A=48 X=01 Y=00 SP=FF P=$20[nv-bdizc] PC=$1009 +2cyc  |none
$1009  E0 05     CPX #$05          |A=48 X=01 Y=00 SP=FF P=$A0[Nv-bdizc] PC=$100B +2cyc  |none
$100B  D0 F5     BNE $1002         |A=48 X=01 Y=00 SP=FF P=$A0[Nv-bdizc] PC=$1002 +3cyc  |none
```

Notice that `BNE $1002` shows the resolved **absolute target address**, not the raw
signed offset byte.  All branch instructions (`BCC`, `BCS`, `BEQ`, `BMI`, `BNE`, `BPL`,
`BVC`, `BVS`) decode the relative offset to an absolute address in the mnemonic column.

A JSR/RTS pair with stack activity:

```
$2000  20 34 12  JSR $1234         |A=00 X=00 Y=00 SP=FD P=$24[nv-bdiZc] PC=$1234 +6cyc  |W:$01FF=$00->$20 W:$01FE=$00->$03
$1234  60        RTS               |A=00 X=00 Y=00 SP=FF P=$24[nv-bdiZc] PC=$2003 +6cyc  |R:$01FE=$03 R:$01FF=$20
```

### 4.2 Memory access recording

The trace distinguishes three classes of memory access:

| Symbol | Example | Meaning |
|---|---|---|
| `R:$addr=$val` | `R:$100E=$48` | Data read from address `$100E`; the value read was `$48` |
| `W:$addr=$before->$after` | `W:$0400=$00->$48` | Data write to `$0400`; memory held `$00` before, `$48` after |
| `none` | `none` | No data-memory accesses for this instruction |

**Stack operations are included.** `PHA`, `PLA`, `PHP`, `PLP`, `JSR`, `RTS`, `BRK`,
`RTI`, and interrupt entry all produce `W:$01xx` / `R:$01xx` entries.

**Indirect addressing pointer reads are included.**  For `LDA ($40,X)` with X=0, the two
zero-page reads that resolve the 16-bit pointer (`R:$0040`, `R:$0041`) appear in the
access list before the final data read.

**Read-modify-write instructions** (`INC`, `DEC`, `ASL`, `LSR`, `ROL`, `ROR` on memory;
`DCP`, `ISC`, `SLO`, `RLA`, `SRE`, `RRA`) produce both an `R:` entry (the value before
modification) and a `W:` entry (the value after modification) for the same address.

### 4.3 What is NOT traced

**Instruction-byte fetches are intentionally excluded.**  The opcode byte itself and all
operand bytes consumed by `fetch8()`/`fetch16()` during execution are already fully
visible in the **raw bytes column** of the trace line.  Duplicating them as `R:` entries
would double every line's memory section without adding information.

Concretely: for `LDA #$48` (opcode `$A9`, operand `$48`), the raw bytes column shows
`A9 48` and the memory column shows `none` — the `$48` at `PC+1` is an instruction byte,
not a RAM read.

### 4.4 Performance notes

Tracing is off by default because:

* Each instruction allocates an `ArrayList` for memory accesses plus a formatted `String`.
* For programs that run millions of instructions the accumulated allocation is significant.
* The `.runtime.trace` file for a 2 000 000-instruction run can be several hundred MB.

For large programs, consider limiting `maxInstructions` when tracing, or enabling tracing
only for a specific code region using `setTraceEnabled(true)` / `setTraceEnabled(false)`
around a single `step()` call.

---

## 5. Output Files

All three test-framework file writers and the CLI runner produce the same file set in the
output directory (temp bin dir for tests, configurable for the CLI):

| Extension | Content | Written by |
|---|---|---|
| `.runtime.state` | Human-readable state report: execution stats + hex+ASCII dump of zero page, live stack, optional extra regions, **and the 25×40 screen decoded as text** | Always |
| `.runtime.output` | Symbol memory dump: one section per watched symbol containing a hex + decimal representation of the bytes at that symbol's address | Always (all non-internal symbols when no watch file; watched symbols when a watch file is present) |
| `.runtime.trace` | One trace line per instruction (see §4) | Only when tracing is enabled |
| `.runtime.png` | 24-bit PNG screenshot of the C64 screen | CLI: opt-in with `--png`; test: always |

> **Note:** The `.runtime.log` file (previously a separate 25-line screen text file) has been
> removed.  Screen content is now embedded at the end of `.runtime.state` as a
> `=== Screen ===` section.

### `.runtime.state` format

```
=== EXECUTION ===
instructions : 165
cycles       : 527
stop         : BRK
pc           : $0C2A
sp           : $FF (stack clean)

=== Zero Page ($0000-$00FF) ===
0010:  10 0E C0 1E ...   ...

=== Stack (sp=$FF) ($0100-$01FF) ===
(empty)

=== Screen ($0400-$07E7) ===
 0: KICKC COMPILER RUNTIME TEST PLATFORM   
 1: 38880 BYTES FREE                       
 2:                                         
...
24:                                         
```

Zero-only lines are omitted from hex dumps.  The screen section is always the last section
and decodes C64 screen codes to printable ASCII via `C64Charset` (unknown codes render
as `.`).

### `.runtime.output` / `.runtime.watch` format

Both files share an identical format.  Each watched symbol is **one line**:

```
ADDR: name (type) = HH[ HH]... (decoded)
```

| Field | Description |
|---|---|
| `ADDR` | 4-digit hex address resolved from the `.vs` file; `????` when not found |
| `name` | symbol name (without the leading `.` from the VICE file) |
| `type` | watch type keyword (see table below); determines size and interpretation |
| `= HH...` | space-separated hex bytes (no `$` prefix); grouping with a mid-space after every 8th byte |
| `(decoded)` | human-readable interpretation of the value |

**Watch types:**

| Type keyword | Bytes | Signedness | Notes |
|---|---|---|---|
| `byte` | 1 | unsigned | default for auto-dump; alias of `uchar` |
| `char` | 1 | unsigned | C `char` |
| `uchar` | 1 | unsigned | |
| `schar` | 1 | signed | |
| `uint` | 2 | unsigned | |
| `int` | 2 | signed | |
| `sint` | 2 | signed | explicit alias for `int` |
| `ulong` | 4 | unsigned | |
| `long` | 4 | signed | |
| `slong` | 4 | signed | explicit alias for `long` |
| `unsigned,N` | N (1–8) | unsigned | generic; N specified in the keyword |
| `signed,N` | N (1–8) | signed | generic; N specified in the keyword |
| `string` | up to 255 | — | null-terminated string, maximum 255 bytes |
| `string,N` | up to N (1–255) | — | null-terminated string, maximum N bytes |
| `mem,N` | N (1–255) | — | raw memory dump, exactly N bytes |

**Value display rules:**

* **Numeric types** (`byte`, `char`, `uchar`, `schar`, `int`, `sint`, `uint`, `long`, `slong`,
  `ulong`, `signed,N`, `unsigned,N`): hex bytes are shown in **MSB-first** (value reading)
  order regardless of how the 6502 stores them in memory (little-endian).  The decoded value
  in brackets is the correct signed or unsigned decimal.

* **`string` / `string,N`**: bytes are shown in memory order (low address first), up to and
  including the null terminator (or N bytes, whichever comes first).  The decoded value in
  brackets is the printable text content; non-printable bytes render as `.`; the null
  terminator is omitted from the text.

* **`mem,N`**: bytes are shown in memory order, all N bytes without any stop condition.  The
  decoded value in brackets is the printable-text rendering of all N bytes, identical to the
  `string` rendering except that zero bytes do **not** stop the scan — the full N bytes are
  always represented.  Non-printable bytes (including null) render as `.`.

* **Symbol not found**: the line ends with `(NOT FOUND)` instead of `= HH... (...)`.

* **Address mismatch warning**: when comparing `runtime.output` against `runtime.watch`, if
  an address field differs the comparison **does not fail** — a warning is printed to stdout
  instead (e.g. `WARNING: address for 'msg' changed: $0813 → $0820`).  Only differences in
  the type, hex bytes, or decoded value cause a test failure.

**Examples:**

```
0813: msg (string,13) = 68 65 6C 6C 6F 20 77 6F  72 6C 64 21 00 (hello world!)
0005: counter (byte) = 06 (6)
0005: delta (schar) = FA (-6)
00C0: timer (sint) = 01 A4 (420)
1234: missing (byte) (NOT FOUND)
0400: buf (mem,16) = 48 45 4C 4C 4F 20 57 6F  52 4C 44 21 0A 0D 00 FF (HELLO WORLD!....)
00C0: bigval (unsigned,3) = 01 23 45 (74565)
```

---

## 6. PrgLoader

`PrgLoader.loadToMemory(byte[] prg, byte[] memory)` interprets the standard C64 PRG
format: the first two bytes are the little-endian load address; the remaining bytes are
copied into `memory` starting at that address.

```java
PrgLoader.LoadedPrg loaded = PrgLoader.loadToMemory(prg, runtime.getMemory());
// loaded.startAddress() — load address (= usual PC entry point)
// loaded.endAddress()   — last byte written
// loaded.payloadSize()  — number of bytes copied (excluding the 2-byte header)
```

The method validates that the PRG is at least 3 bytes long and that the payload fits in
the 64 KB address space.

---

## 7. C64MemoryMap

`C64MemoryMap` is a constants-only utility class.  Key addresses:

| Constant | Address | Description |
|---|---|---|
| `ZERO_PAGE_START` | `$0000` | Start of zero page |
| `ZERO_PAGE_END` | `$00FF` | End of zero page |
| `STACK_START` | `$0100` | Start of hardware stack |
| `STACK_END` | `$01FF` | End of hardware stack |
| `SCREEN_RAM_START` | `$0400` | Default C64 screen RAM |
| `SCREEN_RAM_END` | `$07E7` | Last byte of screen RAM (40×25 = 1000 bytes) |
| `COLOR_RAM_START` | `$D800` | Color RAM |
| `VIC_BORDER_COLOR` | `$D020` | VIC-II border colour register |
| `VIC_BACKGROUND_COLOR_0` | `$D021` | VIC-II background colour 0 |
| `VECTOR_NMI` | `$FFFA` | NMI vector (lo/hi) |
| `VECTOR_RESET` | `$FFFC` | RESET vector |
| `VECTOR_IRQ_BRK` | `$FFFE` | IRQ/BRK vector |

Helper methods:

```java
String[]  C64MemoryMap.screenRows(memory)             // 25-element array, 40 chars each
String    C64MemoryMap.screenLine(memory, row)         // single row as a string
String    C64MemoryMap.hexDump(memory, start, end)     // hex+ASCII dump, zero lines suppressed
String    C64MemoryMap.zeroPageDump(memory)            // shorthand for hexDump(…, $0000, $00FF)
String    C64MemoryMap.stackDump(memory, sp)           // shorthand for the live stack
```

---

## 8. TestRuntime — JUnit integration

`TestRuntime` extends `TestPrograms` and provides `compileAndRuntime(String, RuntimeOptions)`.
Each call:

1. Compiles the `.c` source file with the chosen target platform (`rt.tgt` or `rtx.tgt`).
2. Assembles the result to a `.prg` file via KickAssembler (producing a `.vs` symbol file
   as a side-effect of the `-vicesymbols` flag).
3. Checks whether `src/test/ref/<baseName>.runtime.watch` exists; if so, parses it to
   obtain the list of symbols and their sizes to watch.
4. Loads the `.prg` into a fresh `InProcess6502Runtime` and runs it.
5. Writes `.runtime.state`, `.runtime.output`, `.runtime.png` (and `.runtime.trace` if
   tracing was requested) to the bin output directory.
6. Compares each generated file against the corresponding reference file in
   `src/test/ref/` (if a reference exists).  `.runtime.output` is compared against
   `ref/<baseName>.runtime.watch`.

> **Note:** `.runtime.log` is no longer written.  Screen content is embedded at the end
> of `.runtime.state` as a `=== Screen ===` section (see §12.6).

### 8.1 RuntimeOptions

`RuntimeOptions` is a fluent builder.  All fields default to the values in
`RuntimeOptionsDefaults`.  Symbol watching is **not** configured through `RuntimeOptions`;
it is driven entirely by the `runtime.watch` file in `src/test/ref/` (see §12).

```java
new RuntimeOptions()
    .illegalOpcodes()                      // target MOS6502X (rtx.tgt) — allow undocumented opcodes
    .illegalOpcodes(boolean value)         // explicit true/false
    .clockSpeedKhz(int khz)               // throttle to khz KHz; 0 = unlimited (default)
    .maxInstructions(int max)             // instruction budget (default 2 000 000)
    .addRegion(int start, int end)        // extra hex-dump section in .runtime.state (auto label)
    .addRegion(int start, int end, String label)  // same, with explicit section heading
    .addRegion(MemoryRegion region)       // pre-built MemoryRegion record
    .showScreen()                          // open a live Swing window while the PRG runs
    .screenScale(int scale)               // 1 = single pixel, 2 = double pixel
    .autoCloseMs(int ms)                  // ms to keep window open after stop (0 = wait for user)
    .traceInstructions()                  // enable full per-instruction trace → writes .runtime.trace
```

There is **no** `watchSymbol()` method — symbol watch configuration lives in the external
`runtime.watch` file, not in Java code.

### 8.2 Writing a test

```java
@Test
public void testMyProgram() throws Exception {
    compileAndRuntime("myprogram.c");
}

@Test
public void testMyProgramWithIllegalOpcodes() throws Exception {
    compileAndRuntime("myprogram.c", new RuntimeOptions().illegalOpcodes());
}

@Test
public void testMyProgramWithRegion() throws Exception {
    compileAndRuntime("myprogram.c", new RuntimeOptions()
        .maxInstructions(500_000)
        .addRegion(0x0400, 0x07E7, "Screen RAM"));
}
```

Reference files are looked up automatically:

| Reference file | Compared against |
|---|---|
| `src/test/ref/<baseName>.runtime.state` | Generated `.runtime.state` |
| `src/test/ref/<baseName>.runtime.watch` | Generated `.runtime.output` |
| `src/test/ref/<baseName>.runtime.png` | Generated `.runtime.png` |

If a reference file does not exist the comparison is skipped and a message is printed.
This is the expected behaviour the first time a new test runs — copy the generated files to
`src/test/ref/` to create references, and trim the `runtime.output` file down to the
relevant symbols before saving it as `runtime.watch`.

### 8.2.1 Expected result contract (none/normal/coalesced/uplifted)

For runtime stress programs used to compare allocator/optimizer behavior (for example
coalesce/uplift stress tests), the correctness contract is:

1. The program must run successfully in all runtime suites:
   `TestRuntimeNone`, `TestRuntimeNormal`, `TestRuntimeCoalesced`, `TestRuntimeUplifted`,
   and therefore also in `TestRuntimeAllOnce` / `TestRuntimeAllFive`.
2. The generated runtime result content must be identical for all modes.
   In current runtime tests this means byte-for-byte equal generated `.runtime.result`
   content for the same source program.
3. Differences in compile/runtime metrics are allowed and expected.
   Metrics (`.runtime.metrics`, `*.stats.txt`) are informational and are not a
   correctness failure by themselves.

In short: **same result data across all modes = pass**.  Optimization mode differences are
treated as performance observations, not semantic differences.

### 8.3 Enabling the instruction trace in a test

```java
@Test
public void testMyProgramWithTrace() throws Exception {
    compileAndRuntime("myprogram.c", new RuntimeOptions().traceInstructions());
}
```

This writes a `.runtime.trace` file alongside the other output files.  The trace is **not
compared against a reference** — it is written purely for inspection and debugging.

To use the trace directly in Java:

```java
InProcess6502Runtime runtime = new InProcess6502Runtime();
// … load prg, resetTo …
runtime.setTraceEnabled(true);
runtime.runUntilStop(maxInstructions);

for (String line : runtime.getTraceLog()) {
    System.out.println(line);
}
```

---

## 9. Mos6502Runner — CLI

`mos6502runner.jar` wraps `InProcess6502Runtime` as a standalone command-line tool.

```
java -jar mos6502runner.jar [options] <prg-file>
```

| Option | Default | Description |
|---|---|---|
| `-n` / `--max-instructions` | 2 000 000 | Maximum instructions before TIMEOUT |
| `--clock-speed KHZ` | 0 | Emulated clock speed in KHz (0 = unlimited) |
| `--start ADDRESS` | PRG load address | Override execution start address (hex, `$` or `0x` prefix optional) |
| `-o` / `--out DIR` | PRG file directory | Directory to write output files |
| `--screen` | `true` | Print the 25-line screen to stdout |
| `--state` | `true` | Print the memory-state report to stdout |
| `--log` | `false` | Enable instruction trace, print to stdout, and write `.runtime.trace` |
| `--png` | `false` | Save a PNG screenshot |
| `--dump "TITLE=START:END"` | — | Add a named hex-dump section to `.runtime.state`; may be repeated |
| `--no-default-regions` | `false` | Suppress the automatic zero-page and stack sections |
| `--show-screen` | `false` | Open a live Swing window (auto-closes when stopped) |
| `--screen-scale 1\|2` | 1 | Pixel scale for the live window |
| `--vs FILE` | `<prg-basename>.vs` (same dir as PRG) | Path to the VICE symbols file; used to resolve symbol names in the watch file |
| `--watch-file FILE` | none | Path to a `.runtime.watch` file; if omitted, all non-internal symbols are dumped with size 1 |
| `--defaults` | — | Print all default values and exit |

**Examples:**

```bash
# Run with default settings — writes .runtime.state, .runtime.output to the PRG directory
java -jar mos6502runner.jar build/myprogram.prg

# Watch specific symbols by providing a watch file
java -jar mos6502runner.jar --watch-file ref/myprogram.runtime.watch build/myprogram.prg

# Full trace + extra region dump + PNG
java -jar mos6502runner.jar --log --png \
    --dump "Screen RAM=\$0400:\$07E7" \
    -o output/ build/myprogram.prg

# Simulate PAL C64 speed
java -jar mos6502runner.jar --clock-speed 985 build/myprogram.prg

# Print all defaults
java -jar mos6502runner.jar --defaults
```

When `--log` is set, the runner:
1. Calls `runtime.setTraceEnabled(true)` before execution.
2. Writes the trace to `<baseName>.runtime.trace` in the output directory.
3. Prints the trace to stdout prefixed with a header comment line.

When `--vs` is provided (or the default `.vs` file exists next to the PRG):
* If `--watch-file` is specified: the watch file controls which symbols to dump and their
  sizes; after execution the generated `.runtime.output` is compared against the watch file.
* If no watch file: all symbols whose names do **not** start with `__` are dumped with
  a default size of 1 byte; no comparison is performed.

---

## 10. RuntimeOptionsDefaults

`RuntimeOptionsDefaults` is the single source of truth for all default values.  Both
`Mos6502Runner` and `TestRuntime.RuntimeOptions` read their initial values from this class.

| Constant | Default | Description |
|---|---|---|
| `CLOCK_SPEED_KHZ` | `0` | `0` = unlimited; `985` = PAL C64; `1000` = 1 MHz |
| `MAX_INSTRUCTIONS` | `2_000_000` | Instruction budget before TIMEOUT |
| `ILLEGAL_OPCODES` | `false` | `true` → rtx.tgt (allows undocumented opcodes) |
| `SHOW_SCREEN` | `false` | Open live Swing window |
| `SCREEN_SCALE` | `1` | Pixel scale (1 or 2) |
| `AUTO_CLOSE_MS` | `2000` | ms to keep screen window open after stop |
| `SAVE_PNG` | `false` | Write `.runtime.png` |
| `PRINT_SCREEN` | `true` | Print screen text to stdout (CLI) |
| `PRINT_STATE` | `true` | Print state report to stdout (CLI) |
| `PRINT_LOG` | `false` | Print instruction trace to stdout (CLI) |
| `TRACE_INSTRUCTIONS` | `false` | Enable instruction tracing |
| `NO_DEFAULT_REGIONS` | `false` | Suppress zero-page and stack from state report |

---

## 11. C64 Memory Map Reference

```
$0000–$00FF   Zero page          — 256 bytes, fast ZP addressing
$0100–$01FF   Stack              — hardware stack (grows downward from $01FF)
$0200–$03FF   Free RAM           — (contents to be specified)
$0400–$07FF   Screen RAM         — 40×25 = 1000 bytes ($0400–$07E7 used)
$0800–$CFFF   Free RAM           — KickC programs typically load here
$D000–$D3FF   VIC-II registers   — to be fully implemented later
  $D020        Border colour
  $D021        Background colour 0
$D800–$DBFF   Color RAM          — 1 nibble per screen cell
$DC00–$DCFF   CIA 1              — to be implemented later
$DD00–$DDFF   CIA 2              — to be implemented later
$E000–$FFFF   KERNAL ROM         — to be implemented later
  $FFFA–$FFFB  NMI vector
  $FFFC–$FFFD  RESET vector
  $FFFE–$FFFF  IRQ/BRK vector
```

> **Note:** There is no BASIC ROM in this runtime.  The in-process emulator does not
> bank-switch ROM.  All addresses are treated as flat RAM.  The KERNAL ROM area reads
> back as `$00` unless the program writes to it.  The IRQ/BRK, NMI, and RESET vectors
> must be set up by the program or test fixture if interrupt handling is needed.

---

## 12. File-Driven Symbol Watch — Design

This section specifies the file-driven symbol watch system.  Testers declare which symbols
to verify by placing a `runtime.watch` file in the `ref/` folder; no Java code changes are
needed to add, remove, or resize watched symbols.

---

### 12.1 Motivation

The previous design attempted API-based symbol watching (`watchSymbol()` on
`RuntimeOptions`).  This approach has two critical drawbacks:

1. **Recompile to change** — adding or removing a watched symbol requires recompiling
   `TestRuntime.java` and rerunning the full test suite.
2. **Spec lives in Java** — testers who know what data to verify cannot express it without
   touching Java source code.

The file-driven design decouples the _watch specification_ from the _test code_:

* A plain-text `runtime.watch` file in `src/test/ref/` declares which symbols to check
  and how many bytes each one occupies.
* The format of that file is identical to the generated `runtime.output` file, making
  it trivial to capture a run's actual output and use it directly as the reference.
* The `RuntimeOptions` API has **no `watchSymbol()`** method; test methods do not need
  to be modified when watched symbols change.

---

### 12.2 The VICE Symbols File (`.vs`)

KickAssembler is already invoked with `-vicesymbols`, which produces a `.vs` file alongside
the `.prg`.  Each line maps a label to its assembled address:

```
al C:0813 .msg
al C:0807 .__b1
al C:0400 .SCREEN
al C:0805 .main
```

Format per line: `al C:<HEXADDR> .<LABEL>`

* `al` — VICE monitor command ("add label")
* `C:` — always present for 6502 (flat address space)
* `<HEXADDR>` — 16-bit hex address, no `$` prefix, 1–4 hex digits
* `.<LABEL>` — symbol name, always prefixed with a literal `.`

The file contains **all** labels — code labels (`.__b1`, `.__b2`, `.main`, `.memcpy`, …)
and data labels (`.msg`, `.SCREEN`, `.board`, …).

**KickC-internal code labels** are those whose names begin with `__` (double underscore),
e.g. `.__b1`, `.__b2__0`, `.__breturn__3`, `.__start`.  These are generated automatically
by the KickC compiler for basic blocks, return blocks, and startup stubs.  They are
**excluded** from the auto-dump (no-watch-file mode) because they carry no user-visible
data semantics.

---

### 12.3 New Class: `VsSymbolTable`

`VsSymbolTable` (in the `runtime` package) parses the `.vs` file and resolves symbol names
to addresses:

```java
/** Parsed VICE symbols file: maps symbol name → assembled 16-bit address. */
public final class VsSymbolTable {

    /** Parse a .vs file. Returns an empty table if the file does not exist. */
    public static VsSymbolTable parse(Path vsFile) throws IOException { … }

    /** Parse from a raw string (useful in unit tests). */
    public static VsSymbolTable parseString(String content) { … }

    /**
     * Resolve a symbol name to its address.
     *
     * @param name symbol name WITHOUT the leading dot (e.g. "msg", not ".msg")
     * @return the assembled address (0–0xFFFF), or -1 if not found
     */
    public int address(String name) { … }

    /**
     * Return all symbols whose names do NOT start with "__" (not KickC-internal),
     * sorted by address (ascending).
     */
    public List<Map.Entry<String, Integer>> dataCandidates() { … }
}
```

Parsing rules:
* Skip blank lines and lines that do not start with `al `.
* Strip the leading `.` from the label name.
* Parse the address with `Integer.parseUnsignedInt(hex, 16)`.
* Duplicate names: last entry wins (matches VICE behaviour).

---

### 12.4 New Class: `RuntimeWatchFile`

`RuntimeWatchFile` (in the `runtime` package) handles both reading a watch specification
and building the `runtime.output` text.

#### 12.4.1 Watch types

All types are represented by the `WatchType` enum / value class, which encodes:
* The name as it appears in the file (`byte`, `string,13`, `mem,4`, …)
* Whether it is numeric / string / memory
* The signedness (for numeric types)
* The byte size (for fixed-size types) or the maximum length (for string / mem)

```java
public sealed interface WatchType {

    /** Total bytes to read from memory for this type. */
    int byteSize();

    /** Type keyword as written in the file (e.g. "string,13", "sint", "unsigned,3"). */
    String keyword();

    // ── Numeric types ─────────────────────────────────────────────────
    /** Fixed-size integer type (byte/char/uchar/schar/int/sint/uint/long/slong/ulong/
     *  signed,N/unsigned,N).  N is 1–8. */
    record Numeric(boolean signed, int byteSize) implements WatchType {
        public String keyword() { … }  // e.g. "sint", "unsigned,3"
    }

    // ── String type ───────────────────────────────────────────────────
    /** Null-terminated string, up to maxBytes (1–255).  Stops at NUL. */
    record StringType(int maxBytes) implements WatchType {
        public int byteSize() { return maxBytes; }
        public String keyword() { return maxBytes == 255 ? "string" : "string," + maxBytes; }
    }

    // ── Memory type ───────────────────────────────────────────────────
    /** Raw memory dump, exactly byteSize bytes (1–255).  No stop condition. */
    record MemType(int byteSize) implements WatchType {
        public String keyword() { return "mem," + byteSize; }
    }
}
```

**Parsing a type keyword** — recognised forms:

| Input | Parsed as |
|---|---|
| `byte`, `char`, `uchar` | `Numeric(signed=false, size=1)` |
| `schar` | `Numeric(signed=true,  size=1)` |
| `uint` | `Numeric(signed=false, size=2)` |
| `int`, `sint` | `Numeric(signed=true,  size=2)` |
| `ulong` | `Numeric(signed=false, size=4)` |
| `long`, `slong` | `Numeric(signed=true,  size=4)` |
| `unsigned,N` (N=1–8) | `Numeric(signed=false, size=N)` |
| `signed,N`   (N=1–8) | `Numeric(signed=true,  size=N)` |
| `string` | `StringType(maxBytes=255)` |
| `string,N`   (N=1–255) | `StringType(maxBytes=N)` |
| `mem,N`      (N=1–255) | `MemType(byteSize=N)` |

Unknown keywords → `IllegalArgumentException`.

#### 12.4.2 Entry record and file API

```java
public final class RuntimeWatchFile {

    /**
     * One watched-symbol entry: name, type, and the resolved address.
     * address == -1 when the symbol is not found in the .vs file.
     */
    public record Entry(String name, WatchType type, int address) {}

    /**
     * Parse a runtime.watch / runtime.output file.
     * Each non-blank, non-comment line must match:
     *   ADDR: name (type) = HH... (decoded)
     * OR (not-found form):
     *   ADDR: name (type) (NOT FOUND)
     * Extracts name, type, AND address (stored in Entry for address-change detection).
     * During comparison the address is used for a WARNING only — it never causes a
     * test failure on its own.
     * Returns entries in file order.
     */
    public static List<Entry> parseWatchFile(Path file) throws IOException { … }

    /**
     * Build runtime.output text from a list of resolved entries and the
     * post-execution memory snapshot.
     *
     * @param entries resolved entries (name, type, address); address -1 → NOT FOUND line
     * @param memory  the full 64 KB memory array after execution
     * @return formatted output text (one line per entry, terminated with a newline)
     */
    public static String buildOutput(List<Entry> entries, byte[] memory) { … }
}
```

#### 12.4.3 Line format (reference)

```
ADDR: name (type_keyword) = HH[ HH]... (decoded)
```

Where decoded is:

| Type class | Decoded value |
|---|---|
| `Numeric`, signed | Signed decimal; e.g. `-6`, `420`, `74565` |
| `Numeric`, unsigned | Unsigned decimal; e.g. `6`, `420`, `74565` |
| `StringType` | Printable ASCII text; non-printable bytes → `.`; null omitted |
| `MemType` | Printable ASCII text of all N bytes; non-printable bytes (incl. null) → `.`; no stop |
| Not found | Line ends with `(NOT FOUND)`, no `= ...` part |

Hex bytes are **always** written as:
* **Numeric** types: MSB first (value reading order, big-endian).
* **String / Mem** types: memory order (address-ascending).

A mid-space is inserted after every 8th byte in both cases.

```
# Numeric — MSB first
0005: counter (byte) = 06 (6)
0005: delta (schar) = FA (-6)
00C0: timer (sint) = 01 A4 (420)
00D0: bigval (unsigned,3) = 01 23 45 (74565)

# String — memory order, stops at NUL, text in brackets
0813: msg (string,13) = 68 65 6C 6C 6F 20 77 6F  72 6C 64 21 00 (hello world!)

# Memory — memory order, no stop, readable text values in brackets (full N bytes)
0400: buf (mem,16) = 48 45 4C 4C 4F 20 57 4F  52 4C 44 21 0A 0D 00 FF (HELLO WORLD!....)

# Not found
1234: missing (uint) (NOT FOUND)
```

**Address comparison during test:** when comparing `runtime.output` line-by-line against
`runtime.watch`, the `ADDR` field is compared separately from the data.  An address
difference prints a warning but does **not** fail the test.  Differences in `(type)`,
hex bytes, or `(decoded)` cause a test failure.

---

### 12.5 Process Flow

#### A. When `ref/<baseName>.runtime.watch` EXISTS

```
Before execution:
  1. Read ref/<baseName>.runtime.watch
  2. Parse each line → list of (name, WatchType) pairs

  3. Load .vs file → VsSymbolTable
  4. Resolve each name → address (-1 if missing)

Run the program.

After execution:
  5. For each entry: read type.byteSize() bytes at the resolved address,
     format the line according to the type (numeric / string / mem)
  6. Write runtime.output to the bin dir
  7. Compare runtime.output line-by-line with ref/<baseName>.runtime.watch:
       For each pair of corresponding lines:
         a. Parse ADDR, name, type, hex-bytes, decoded from both sides
         b. If ADDR differs          → print WARNING to stdout (no failure)
                                        e.g. WARNING: address changed for 'msg': ref=$0813 act=$0820
         c. If name/type/hex/decoded differ → mark as data failure
       If any data failure occurred:
         → print complete unified diff to stdout
         → embed the same diff in the test failure message
         → test FAILS
     ✓ All data fields equal (address warnings allowed) → test passes
     ✗ Any data field differs                          → test FAILS with diff
```

#### B. When NO `runtime.watch` file exists in `ref/`

```
Before execution:
  1. Load .vs file → VsSymbolTable
  2. Get all symbols whose names do NOT start with "__"
  3. For each: create Entry(name, WatchType.BYTE, address)

Run the program.

After execution:
  4. Dump 1 byte per symbol using type "byte" (sorted by address)
  5. Write runtime.output to the bin dir
  6. No comparison — test always passes
  7. Print: "No runtime.watch for <name> — all data candidates dumped, no comparison"
```

> **Tester workflow (creating a reference):**
> 1. Run the test without a watch file.  A `runtime.output` with every non-internal
>    symbol at type `byte` is written.
> 2. Open `runtime.output`, delete symbols you don't care about, and update the **type**
>    in the parentheses for each remaining symbol (e.g. `byte` → `string,13`, or
>    `byte` → `sint`).  On the next run the correct value will be filled in.
> 3. Copy the trimmed file to `src/test/ref/<baseName>.runtime.watch`.
> 4. Re-run the test.  The output is compared against the reference.  If it matches,
>    the test passes.  If not, inspect the diff and either fix the program or update
>    the reference.

---

### 12.6 Screen Section in `.runtime.state`

The 25-row × 40-column screen is **always** appended as the last section of `.runtime.state`,
replacing the now-removed `.runtime.log` file:

```
=== Screen ($0400-$07E7) ===
 0: KICKC COMPILER RUNTIME TEST PLATFORM   
 1: 38880 BYTES FREE                       
 2:                                         
...
24:                                         
```

* Row numbers are zero-indexed and left-padded to two characters.
* Screen codes are decoded to printable ASCII via `C64Charset`; unknown codes render as `.`.
* The screen section is **not** suppressed for all-space screens.

The `.runtime.log` file is **no longer written**.  All screen comparisons now happen through
the `=== Screen ===` section in `.runtime.state`.

---

### 12.7 Symbol Sections are NOT in `.runtime.state`

Symbol memory dumps are **exclusively** in `runtime.output`.  The `.runtime.state` file
contains only:

1. `=== EXECUTION ===` — instruction count, cycle count, stop reason, PC, SP
2. `=== Zero Page ===` — $0000–$00FF hex dump (zero-only lines suppressed)
3. `=== Stack ===` — live stack hex dump
4. Any caller-specified `addRegion()` regions (still supported)
5. `=== Screen ===` — decoded screen text (always last)

This separation ensures `.runtime.state` remains a lean, structural health check while
`runtime.output` / `runtime.watch` provides the targeted data assertions.

---

### 12.8 Changes to `RuntimeReport`

`RuntimeReport.buildStateReport()` gains one new parameter:

```java
public static String buildStateReport(
        InProcess6502Runtime.ExecutionResult result,
        byte[] memory,
        List<NamedRegion> regions,      // unchanged (addRegion() results)
        boolean           includeScreen // NEW — true in tests; configurable in CLI
) { … }
```

When `includeScreen` is `true`, a `=== Screen ($0400-$07E7) ===` section is appended after
all memory-region sections.

The symbol dump logic lives entirely in `RuntimeWatchFile`; `RuntimeReport` has no
dependency on it.

---

### 12.9 Changes to `TestRuntime.compileAndRuntime()`

Full step sequence after `testFile()` returns:

```
1. Locate .vs file: getBinFile(baseFileName, ".vs")
2. Parse .vs: VsSymbolTable symbolTable = VsSymbolTable.parse(vsFile.toPath())

3. Locate watch file: new File(REF_PATH + baseFileName + ".runtime.watch")

4a. If watch file exists:
      List<RuntimeWatchFile.Entry> entries = RuntimeWatchFile.parseWatchFile(watchFile)
      → resolve each entry's address from symbolTable (address = -1 if not found)
4b. If watch file absent:
      entries = symbolTable.dataCandidates()
                    .stream()
                    .map(e -> new Entry(e.name(), WatchType.BYTE, e.address()))
                    .toList()   // all non-__ symbols, type "byte" (unsigned 1 byte)

5. Run the program (existing logic)

6. Write .runtime.state:
      String state = buildRuntimeState(result, memory, extraRegions, includeScreen=true)
      write to getBinFile(baseFileName, ".runtime.state")

7. Write .runtime.output:
      String output = RuntimeWatchFile.buildOutput(entries, memory)
      write to getBinFile(baseFileName, ".runtime.output")

8. Write .runtime.png (unchanged)

9.  Compare .runtime.state  against ref/<baseName>.runtime.state:
       → computeDiff() produces a unified diff of the two files
       → if diff is non-empty: print diff to stdout, embed in fail message → test FAILS
       → no Java class or field dumps; only plain text diff lines
10. Compare .runtime.output against ref/<baseName>.runtime.watch  (if watch file exists):
       → compareWatchLines() compares line by line
       → address difference → WARNING printed to stdout, no failure
       → name / type / hex / decoded difference → diff collected
       → if any data diff: print diff to stdout, embed in fail message → test FAILS
11. Compare .runtime.png    against ref/<baseName>.runtime.png    (unchanged logic)

--- REMOVED ---
* Write .runtime.log                  [gone]
* Compare against ref .runtime.log    [gone]
```

The `RuntimeOptions` class **no longer contains** `watchSymbol()` methods or a
`symbolWatches` list.  It retains `addRegion()` for explicit address-range dumps inside
`.runtime.state`.

---

### 12.10 Changes to `Mos6502Runner` (CLI)

The `--vs` and `--watch-file` options described in §9 are the CLI counterparts:

```bash
# Dump all non-internal symbols at 1-byte default (no watch file)
java -jar mos6502runner.jar build/myprogram.prg

# Use a specific watch file
java -jar mos6502runner.jar \
    --vs build/myprogram.vs \
    --watch-file ref/myprogram.runtime.watch \
    build/myprogram.prg
```

When `--watch-file` is given, the runner compares `runtime.output` against the watch file
and exits non-zero if they differ.

---

### 12.11 Example Walk-Through

**Program: `helloworld0.c`**

```c
byte msg[] = "hello world!";
byte* SCREEN = (char*)0x0400;
void main() {
    for(byte i: 0..11) SCREEN[i] = msg[i];
}
```

**Generated `.vs` fragment:**
```
al C:0813 .msg
al C:0400 .SCREEN
al C:0805 .main
al C:0807 .__b1
```

**Step 1 — Run without watch file:**

All non-`__` symbols are dumped at type `byte` (unsigned 1 byte) sorted by address:

```
0400: SCREEN (byte) = 08 (8)
0805: main (byte) = A9 (169)
0813: msg (byte) = 68 (104)
```

**Step 2 — Tester edits `runtime.output`:**

Delete `SCREEN` (pointer, not data) and `main` (code entry point).  Change `msg`'s type
from `byte` to `string,13` to capture the full null-terminated string.  Save as
`src/test/ref/helloworld0.runtime.watch` with deliberately wrong values (the correct values
are filled in on the next run):

```
0813: msg (string,13) = 68 (h)
```

> The values `68 (h)` are placeholders — on the next run they will be overwritten with
> the actual bytes.  In practice the tester typically runs once more to get the correct
> values, then copies THAT output as the watch file.

**Step 3 — Re-run (populates correct values):**

```
0813: msg (string,13) = 68 65 6C 6C 6F 20 77 6F  72 6C 64 21 00 (hello world!)
```

This becomes the final `runtime.watch` reference.

**Step 4 — All subsequent runs:**

The runner resolves `msg` from the `.vs` (address $0813), reads 13 bytes, formats the
line, writes `runtime.output`, and compares it with `runtime.watch`.  They are identical
→ test passes.

---

**Extended example — `coalesce-speed-long-phase.c` with mixed types:**

```
# runtime.watch
0002: count (uint) = 00 0A (10)
0004: mix (schar) = 3C (60)
0A00: result (mem,4) = 53 30 3D 06 (53 30 3D 06)
0A10: label (string,20) = 43 4F 41 4C 45 53 43 45 20 4C 4F 4E 47 20 50 48 41 53 45 00 (COALESCE LONG PHASE)
```

If `count` changes to 11 on the next run, `runtime.output` will contain:

```
0002: count (uint) = 00 0B (11)
```

which differs from the reference → test fails, alerting the tester to the change.

---

### 12.12 Migration Guide

1. **Remove** all `watchSymbol()` calls from `TestRuntime` test methods (if any were added
   under the old API-based design).  Remove `SymbolWatch` record and `watchSymbol` methods
   from `RuntimeOptions`.
2. **Delete** all `src/test/ref/*.runtime.log` files — replaced by the screen section in
   `.runtime.state`.
3. **Delete** all `src/test/ref/*.runtime.state` files — format has changed (screen section
   added).
4. Re-run all runtime tests.  No comparisons are made (no reference files).  A
   `runtime.output` and a new `.runtime.state` are generated for every test.
5. Copy new `.runtime.state` files to `src/test/ref/`.
6. For tests where data correctness matters, review the generated `runtime.output`, trim
   irrelevant symbols, change `byte` to the correct type (`string,N`, `sint`, `mem,N`, …)
   for remaining symbols, and save to `src/test/ref/<baseName>.runtime.watch`.  Re-run
   once more to populate the correct formatted values, then copy that output as the final
   reference.
7. Re-run.  Tests with a watch file now compare; tests without a watch file always pass.
8. `.runtime.png` reference files are **unaffected** by this migration.

---

### 12.13 Failure Output — Diff Format

When a comparison fails, the test framework:

1. **Prints the complete diff to stdout** before calling `Assertions.fail()`.  Maven Surefire
   captures stdout into the per-test `.txt` log file, so the diff is always preserved.
2. **Embeds the same diff in the JUnit failure message**, making it visible in IDE test
   runners and CI reports without opening a separate file.
3. **Never dumps Java class names, field values, or `toString()` representations** of objects.
   The failure message contains only plain text: the diff lines.

#### Unified diff format (`.runtime.state` and `.runtime.watch` comparisons)

```
--- src/test/ref/helloworld0.runtime.state
+++ /tmp/kickc-test/bin/helloworld0.runtime.state
@@ -1,7 +1,7 @@
 === EXECUTION ===
-instructions : 63
+instructions : 65
 cycles       : 205
 stop         : BRK
 pc           : $0804
 sp           : $FF (stack clean)
 detail       : RTS unwound stack to initial position
```

Standard unified-diff conventions apply: `-` lines are from the reference, `+` lines are
from the actual output, and space-prefixed lines are context.  Three lines of context are
shown around each changed region.

#### Watch comparison output (`.runtime.watch` vs `.runtime.output`)

Address-only changes are printed as warnings (never in the diff):

```
WARNING: address changed for 'msg': ref=$0813 act=$0820
```

Data changes produce a simple `-` / `+` diff (no context lines, since each watch line is
independent):

```
--- src/test/ref/helloworld0.runtime.watch
+++ /tmp/kickc-test/bin/helloworld0.runtime.output
-0813: msg (string,13) = 68 65 6C 6C 6F 20 77 6F  72 6C 64 21 00 (hello world!)
+0820: msg (string,13) = 68 65 6C 6C 6F 20 77 6F  72 6C 64 21 FF (hello world?)
```

#### PNG comparison

Binary files cannot be diffed as text.  The failure message contains only the paths of the
two files so the tester can open and compare them visually:

```
PNG screen output does not match reference for helloworld0.c
  ref: src/test/ref/helloworld0.runtime.png
  act: /tmp/kickc-test/bin/helloworld0.runtime.png
```

---

## 12.14 Runtime Meta Rollout Plan

To avoid relying only on `.vs` (which lacks symbol kind/type), KickC now supports
compiler-emitted runtime metadata.

#### 12.14.1 New compiler option

KickC CLI has a new option:

```bash
kickc --runtime-meta -a myprog.c
```

When enabled, KickC writes:

- `<baseName>.runtime.meta`

The file contains top-level data fields only (no procedures/labels), with inferred watch
types (`byte`, `sint`, `string,N`, `mem,N`, etc.) and C declaration context.

#### 12.14.2 TestRuntime option API

`TestRuntime.RuntimeOptions` has a new API:

```java
new RuntimeOptions().runtimeMeta(true);   // default
new RuntimeOptions().runtimeMeta(false);  // disable meta lookup
```

In no-watch mode (`ref/<base>.runtime.watch` missing), the default type source priority is:

1. `<base>.runtime.meta` (if enabled and present)
2. C-source heuristic inference
3. `.vs` fallback (`byte` for all non-internal symbols)

#### 12.14.3 Phased rollout

1. **Phase A (enabled now):** metadata emission exists and can be turned on by CLI.
2. **Phase B (enabled now in tests):** test compile path emits `.runtime.meta` after assembly.
3. **Phase C:** regenerate runtime references and watch files using metadata-typed defaults.
4. **Phase D:** remove/limit heuristics once metadata coverage is complete.

This rollout keeps existing tests running while progressively eliminating incorrect
inference of procedures/labels and pointer/string types.
