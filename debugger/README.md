# KickC-Debug

KickC-Debug is a standalone Swing debugger for both [KickC-Runtime](../runtime/README.md) targets, RT and PAL C64. Both use the compiler's source and allocation information when present. Build KickC-Debug with JDK 25 or newer and Maven. The packaged JAR requires a Java 25 or newer desktop runtime.

## Build and run

Run from the root of the KickC checkout.

```sh
mvn -pl :KickC-Debug-C64 -am -DskipTests package
java -jar debugger/c64/target/KickC-Debug.jar
```

The [KickC-Debug parent POM](pom.xml) groups `KickC-Debug-Core` and `KickC-Debug-C64`. Building the C64 module with `-am` includes the shared workbench and both runtimes. Build the compiler separately or run `mvn package` at the repository root for the complete distribution.

Use the `kickc` launcher from the extracted [KickC distribution](../CONTRIBUTING.md#building-kickc) to produce source debugging information.

```sh
kickc -g -target rt -odir debugger/c64/target/example debugger/examples/counter.c
java -jar debugger/c64/target/KickC-Debug.jar debugger/c64/target/example/counter.prg
```

Use **File → Open PRG** or pass the PRG as the first argument. With a matching debug build, Open and Restart run the startup code and pause **before the first executable C line in `main()`**. This preserves initialized RAM, the call stack and recent instruction history. Rebuild older PRGs with the current `-g` option to include source locations for calls and their argument setup.

The RT starts at the load address or a recognized BASIC SYS destination at $0801. If no C entry is mapped, or startup terminates or reaches one million cycles before reaching it, the debugger stays at the original entry. To debug startup explicitly, supply a second argument with a hexadecimal entry address, for example `0801`.

Keep the matching `.asm`, `.dbg`, `.vs` and original C files alongside or accessible to the PRG. The compiler option `-g` enables assembly and carries C file locations and variable bindings through the linker as `// @kickc` comments. The `.dbg` dump maps addresses back to those assembly lines, and the symbol table resolves relocated addresses. Existing `.runtime.meta` files are optional. A plain PRG still supports disassembly, stepping, raw watches and reverse execution.

## Choose a runtime

Select **RT · 6502** or **C64 · 6510** in the toolbar or the **Runtime** menu. Pause before switching. Switching reloads the same PRG from disk, retains its breakpoints, conditions and watches, and starts a fresh execution history. A failed switch leaves the existing session attached. Saved `.kiq` workspaces include the runtime. The command line defaults to RT.

```sh
java -jar debugger/c64/target/KickC-Debug.jar --runtime rt program.prg
java -jar debugger/c64/target/KickC-Debug.jar --runtime c64 program.prg
```

Choose the matching compiler target. Programs built for RT can depend on virtual KERNAL services. Use `-target c64` for programs that access the hardware.

## Debug a C64 program

Install the [BASIC, KERNAL and character ROMs](../runtime/README.md#boot-the-c64) or choose **Runtime → C64 ROM directory…** before opening a PRG. The ROMs are separate from the debugger JAR. The 6510 boots through the reset vector, enters the program through BASIC SYS and stops at the mapped `main()` or the machine-code entry. An explicit hexadecimal entry bypasses the stop at main. Restart restores the machine at SYS and replays startup.

```sh
kickc -g -target c64 -odir debugger/c64/target/monitors debugger/c64/examples/monitors.c
java -jar debugger/c64/target/KickC-Debug.jar --runtime c64 debugger/c64/target/monitors/monitors.prg
```

Press **F5** to run, then **F6** to pause. Open the following dockable views from **Window**. Double-click a tab to give a wide table or image its own window.

| View | What to inspect |
|---|---|
| C64 display | Live VIC-II raster output, including mid-frame changes. Click for keyboard input. Escape is RUN/STOP and F12 is RESTORE. |
| Sprites | All eight pointers, patterns, coordinates, enable bits, expansion, colours and priority. |
| Bitmap | The current VIC bank decoded with the selected bitmap and screen addresses. Choose VIC mode, hi-res or multicolour. |
| Character map | Glyphs or the decoded screen, with address, ink, mode and zoom controls. |
| Sound monitor | Mute and volume controls, SID sample history, three oscillators, envelopes, ADSR, waveform, pitch, pulse width, routing and filter settings. |
| Interrupt monitor | Raster position and compare line, IRQ and NMI vectors and counts, pending and enabled sources, and both CIA timer pairs. |
| Memory banks | The 6510 port, active ROM and I/O mappings, VIC bank, character, bitmap and screen addresses. |

**SID playback** starts automatically on **Continue** (F5) and **Run to Cursor**, even with the sound monitor hidden. Pausing or reaching a breakpoint stops playback. Stepping and reviewing history stay silent. Open **Window → Sound monitor** to mute, unmute or adjust playback from 0 to 100%. The controls leave the emulated volume register (`$D418`) and waveform unchanged. You can adjust the volume while muted. If the monitor shows **Audio unavailable**, hover over the message for details. The next run retries the audio device.

Use **Breakpoints → Break conditions** with `$D012 == 200` to stop when the low raster byte reaches 200, or `changed($D019)` to inspect VIC interrupt flags. Watches and the Memory view read the current CPU mapping without clearing collision or interrupt latches. Hardware inspectors read the chips even when software banks them out. Step into an interrupt to stop before its first handler instruction. Back and Restore recover the CPU, RAM, banking, keyboard matrix, chip clocks, framebuffer and SID sample history together.

The shared workbench is in [debugger/core](core/src/main/java/kickc/debugger). The [C64 extension](c64/src/main/java/kickc/debugger/c64) adds the machine adapter, detached device data and Swing views. Source and variable inspectors show the last stop. The display and C64 chip views also update during execution.

## RT display and keyboard

Click **RT display** to send keys to the program. The frame highlights while the display has keyboard focus. Letters arrive as uppercase PETSCII. Enter, cursor keys, Home, Shift+Home (clear), Insert and Backspace/Delete are supported. Hold **Escape** for RUN/STOP. You can also type while paused and then step through a call.

The normal RT supports `CHROUT`, `PLOT`, `SCREEN`, `GETIN`, `STOP`, `RDTIM` and `SETTIM`. The RT-specific `kbhit()` at $FF7E checks the keyboard queue without consuming input. `CLRSCR` at $FF7B clears the screen with the colour in A. In the disassembly each service appears by name and executes as one step returning to its caller. You can set a breakpoint on the entry address.

Keyboard `CHRIN` waits for Enter, then returns one character per call through the final carriage return. Backspace edits the queued line. Use `GETIN` to poll for individual keys.

The RT writes characters and colours to the display at $0400 and $D800. It keeps the keyboard queue, cursor, STOP state and clock private. There are no KERNAL status bytes or vectors in RAM. Programs using other ROM routines, chip timing or hardware I/O need a different backend.

## Virtual devices

| Device | RT behaviour |
|---|---|
| 0 | Keyboard |
| 1 | Virtual tape |
| 2 | RS-232 loopback |
| 3 | Display |
| 4–5 | Capture printer output as bytes |
| 6–7 | Capture plotter output as bytes |
| 8–30 | Separate virtual disks |

Devices keep their data in memory and never access host files. Rewinding restores the virtual files, open channels and file positions. Restarting clears the devices.

Populate a disk with `SAVE` or open a file for writing. For example, use `SETLFS`, `SETNAM`, `OPEN` and `CHKOUT` to redirect `CHROUT` to `ECHO,S,W` on device 8. After `CLRCHN` and `CLOSE`, reopen it as `ECHO,S,R` and use `CHKIN` and `CHRIN` to read it. `CLRCHN` restores keyboard input and screen output.

## Open and close a project

Select **File → Open project folder** or pass a folder as the first argument to the JAR. KickC-Debug scans for existing PRGs, including those under `target` and `.target`. It opens a single result automatically. When there are several, choose a relative path in **Window → Project** and press Enter or double-click it. Programs with a matching `.dbg` file appear first. Use **Rescan** after building new outputs. **File → Reload** reads the current program and its sidecars from disk again.

**Debug → Stop debugging** ends the session and leaves the project browser open. **File → Close project** ends execution and clears the project, watches, conditions, breakpoints and history. Both keep your dock layout. Save settings beforehand to reuse the watches and breakpoints.

## Try the counter

1. Open `counter.prg`. The first stop is line 9. Press **F10** to reach the loop on line 11. Click the gutter on `screen[i] = code;` in the C pane and press **F5**.
2. The **Locals** toggle adds `main.i` automatically. Add `letter` and `code` to Watches and compare their storage locations. Hover over a variable or double-click it to watch it. Use **Window → Variables** to browse declarations.
3. Press **F10** twice to write the first character and its color. Press **Shift+F10** to undo the color change. In **View → Execution history**, selecting a row previews the watch values before that instruction. **Restore** rewinds the machine and discards later history.
4. Clear breakpoints with **Ctrl+Shift+F9**. Add `changed(letter) && letter == 10` in **Breakpoints → Break conditions**. Restart and run to the tenth letter.
5. In **Memory map**, click the screen page $04 to inspect its contents. A red underline marks pages changed since the previous stop. Double-click a stack frame or breakpoint to navigate to its code.

| Action | Key |
| --- | --- |
| Open, reload | Ctrl+O, Ctrl+R |
| Open folder, close project | Ctrl+K, Ctrl+Shift+W |
| Stop debugging | Shift+F5 |
| Continue, pause, restart | F5, F6, Ctrl+Shift+F5 |
| Step over, into, out | F10, F11, Shift+F11 |
| One instruction, reverse one instruction | F7, Shift+F7 |
| Reverse a C line or instruction in the active view | Shift+F10 |
| Toggle breakpoint, run to cursor | F9, Ctrl+F10 |
| Add watch, edit conditions | Ctrl+W, Ctrl+B |
| History, memory map | Ctrl+H, Ctrl+M |

Click **C source** to step by line. Click **Assembly** or select **Disassembly** to step by 6502 instruction. The status bar shows the current mode, which stays active while you inspect watches and use the toolbar. **F10** steps over calls and **F11** enters them. **Shift+F11** returns to the caller. C steps skip generated instructions without source locations. Breakpoints still interrupt a step. **F7** and **Shift+F7** always move by one instruction. Plain PRGs start in instruction mode.

The stack follows JSR and RTS. Inlined calls and unconventional stack manipulation may have no corresponding frame. The listings and inspector values use the bundled JetBrains Mono font under the [SIL Open Font License](core/src/main/resources/fonts/OFL.txt).

## Watches and conditions

**Locals** and **Parameters** are enabled by default in **Window → Watches**. They show live variables in the current procedure and its active inline call. Each toggle works independently. Rebuild with the current `-g` option to preserve original C names, inline parameters and caller variables during argument setup. Older debug files may lack this information.

Enter an expression or double-click an identifier to pin it across calls. Pinning an automatic row keeps one copy. Remove the pin to return to automatic display. Saving settings records the pins and both toggles. Automatic rows are rebuilt from the paused program. **Location** shows the current register or address and **Storage** distinguishes registers, zero page, other memory and constants. Changed values and addresses appear in gold. Hover to see the previous value.

Watches accept C names, qualified names such as `main.i`, constant indexes such as `items[2]`, byte addresses such as `$0400`, and `%A`, `%X`, `%Y`, `%P`, `%SP` or `%PC`. The compiler supplies statement input locations. A variable can be unavailable after a register is overwritten, on ambiguous control-flow edges, or when optimization eliminated it. A bare C name resolves first in the active inline call, then in the enclosing procedure, then among globals. Qualify it to choose a specific procedure. Two loops declaring `i` in the same function share a watch name. Each instruction supplies the location for the active declaration.

Each condition is an independent reason to stop. Use parentheses, `&&`, `||`, numeric comparisons, `changed(watch)` and `call(symbol)`. For example, `call(draw) && %X == 2` stops on arrival at the address of the symbol `draw` with X equal to 2. A comparison stops when it becomes true. Change detection compares successive available values at instruction boundaries. It does not fire on a write of an identical value. After a restart or rewind, monitoring starts with a new baseline.

The RT retains up to 4,096 recent instructions in blocks of up to 256. Incoming keyboard events start a new block. Checkpoints include the complete RAM image, registers, cycle count, call sites and private KERNAL state. Preview and rewind replay at most one block. The display updates while running. Other inspectors refer to the last stop.

## Layout and preferences

Drag a tab to another pane, double-click to detach, or right-click for docking and close commands. The **Window** menu opens any pane and resets the layout. Choose **View → Light** or **Dark**. **File → Save settings** and **Load settings** use `.kiq` files containing the theme, window placement, pane layout, watches, addresses and conditions. Settings exclude program images and execution history. Load the settings for the intended build because breakpoints are saved as absolute addresses.

## Backend and tests

The application entry point is [`kickc.debugger.KickCIQ`](core/src/main/java/kickc/debugger/KickCIQ.java) in `debugger/core`. It starts with the RT profile and discovers additional profiles through Java's `ServiceLoader`. The [C64 profile provider](c64/src/main/java/kickc/debugger/c64/C64ProfileProvider.java) is listed in the [service registration](c64/src/main/resources/META-INF/services/kickc.debugger.RuntimeProfile$Provider). The `debugger/c64` build packages both profiles in `KickC-Debug.jar`.

Keep shared workbench tests in `debugger/core` and machine-specific tests in `debugger/c64`. [C64WorkbenchTest](c64/src/test/java/kickc/debugger/C64WorkbenchTest.java) uses the package `kickc.debugger` to access package-private workbench controls while testing the C64 extension.

`KickCIQ.open(DebugBackend.Factory, Path, Integer)` accepts another backend on the Swing event thread. The UI sends run requests to a worker and consumes detached stop snapshots and frame updates. `RtBackend` adapts the existing RT via `DebugSession` and `DebugTarget`. A future VICE adapter can implement the coarser `DebugBackend` contract using its monitor. History is optional.

```sh
mvn -pl ":KickC-Compiler,:KickC-Debug-C64" -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestDebugInfo,TestInProcess6502Runtime,TestC64*,TestInProcessC64Runtime,kickc.debugger.*Test,kickc.debugger.c64.*Test" test
```

Add `"-Dkickciq.desktop=true"` on a desktop to exercise live Swing window docking. Pass `"-Dkickciq.sample=/absolute/path/to/counter.prg"` to run the example through the toolbar and write dark and light PNGs under `debugger/core/target`.

### Eight Queens desktop tests

Compile the RT fixture with the current KickC executable. Run these commands from the repository root in a desktop session.

```sh
kickc -g -target rt -Oliverangecallpath -Onouplift -Onocoalesce -odir debugger/core/target/queens-ui/none compiler/src/test/kc/rt/algorithms/eightqueens.c
kickc -g -target rt -Oliverangecallpath -Onouplift -odir debugger/core/target/queens-ui/normal compiler/src/test/kc/rt/algorithms/eightqueens.c
kickc -g -target rt -Oliverangecallpath -Onouplift -Ocoalesce -odir debugger/core/target/queens-ui/coalesced compiler/src/test/kc/rt/algorithms/eightqueens.c
kickc -g -target rt -Oliverangecallpath -Ocoalesce -odir debugger/core/target/queens-ui/uplifted compiler/src/test/kc/rt/algorithms/eightqueens.c
mvn -pl ":KickC-Compiler,:KickC-Debug-Core" -am "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=TestDebugInfo,kickc.debugger.EightQueensTest" "-Dkickciq.queens=target/queens-ui" test
```

Each test opens a project in a Swing window, drives the controls, checks the C functions including the inlined `diff()`, and compares the RT screen after all 92 solutions with the matching reference image. Each build directory gets `eightqueens-legal.png` at the inline comparison, `eightqueens-print.png` in the second loop and `eightqueens-ui.png` after completion.

To try this yourself, open the uplifted build, pin `board[1]` and `board[2]`, and click the C gutter beside the diagonal check on line 76 of `eightqueens.c`. Press **F5**. The first hit has `row = 2` and `column = 2` in zero page, `i = 1` in X and the board entries in memory. Press **F10** with the C pane active to enter the inlined comparison. At line 86, `diff.a` reads the accumulator and `diff.b` reads `legal.column`. Step through the return and into the next comparison. The same parameter names now read `legal.i` in X and `legal.row` in zero page. In `print()`, pin `i` at line 97 and keep stepping into the second loop. At line 101, both `i` and `j` refer to the current board position. **Shift+F11** returns to the caller, where the automatic rows switch back to `queens()`.
