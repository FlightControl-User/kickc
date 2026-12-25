# KickC-IQ

Choose `cbm510`, `cbm610`, `cbm620`, `cbm710` or `cbm720` when creating a [CBM-II project](../manual/cbm-kernal.md#cbm-ii). The starter writes the alphabet to bank 15. Use F5 to build and debug it, or pass `--debug cbm610` to boot the machine without a project.

Build the IDE from the repository root with JDK 25 and Maven.

```sh
mvn -pl :KickC-IQ-App -am -DskipTests package
java -jar ide/app/target/KickC-IQ.jar
```

You can pass a project directory or a C file to the launcher. Try the debugger example with the default RT target.

```sh
java -jar ide/app/target/KickC-IQ.jar debugger/examples/counter.c
```

To move the IDE, keep the generated `kc/` and `fragment/` directories beside `KickC-IQ.jar`. The application includes the compiler, assembler, debugger and RT, VIC-20, C64, C128, Plus/4, C16 and PET runtimes. Machine ROMs are separate.

In IntelliJ IDEA, import the root Maven project with JDK 25. The shared configurations under [`.run/`](../.run/) start **KickC-IQ**, **KickC-Debug**, **KickC-Runtime-RT** (opens an idle window), **KickC-Runtime-C64** and [**KickC-Runtime-PET**](../runtime/README.md#boot-a-pet) (boot to BASIC).

## A first project

1. Choose **New project**, enter a new folder name and select a **Target machine**. The dialog shows the machine description, CPU, layout script, output extension and debugger availability. RT is preselected.
2. Double-click a file in **Project** to edit it. Use **New file** or **New folder** in the selected directory. **Ctrl+R** rescans the folder after external additions.
3. Choose the entry C file in the toolbar. **Ctrl+B** saves all tabs and builds with debug information into `build/`. Double-click a problem to jump to its source. **Shift+F5** cancels a running build.
4. **F5** saves, rebuilds and launches your configured debugger or emulator. By default, RT, RTX, VIC-20, C64, C128, Plus/4, C16 and PET targets open [KickC-Debug](../debugger/README.md). Use **F10** to step over a source line or click the gutter to set a breakpoint. For VIC-20, C64, C128, Plus/4, C16 or PET, install the machine's ROMs or choose their folder in the debugger's Runtime menu.

The starter contains `src/main.c`, `include/screen.h` and an empty `lib/`. It writes A through Z to screen memory at $0400 on RT, RTX and C64, $1E00 or $1000 on VIC-20, $0C00 on Plus/4 and C16 or $8000 on PET. Other computers use an ordinary buffer. NES and Atari 2600 start with a cartridge loop.

## Project target

Open a folder or C file with **Ctrl+K**. Unless the project has a saved machine, the toolbar follows the selected entry file's `#pragma target` and defaults to RT when the file has none. Place the directive before platform-specific includes, for example `#pragma target(c64)`. Opening a folder or switching entries creates no settings files.

Choose a **Target** in the toolbar to override the source for the whole project, including when you explicitly choose RT. The IDE saves the choice in `kickc-iq.properties` in the project root. For example, `target=pet3032` selects `pet3032.tgt`. Choose **Build → Use entry target** to clear the override.

KickC-IQ discovers machines from the compiler's [target directory](../compiler/src/main/kc/target/). An open project can supply its own `.tgt` and `.ld` files. KickC searches the project root, its `target/` directory and the SDK in that order. Press **Ctrl+R** to rescan. If the saved definition is missing or unreadable, builds stay disabled until you restore it or choose another machine.

The selected machine supplies compiler settings, platform macros, layout script and output filename extension. For example, NES produces `build/main.nes`. The toolbar reads directives directly in the entry file without evaluating conditional compilation or included headers. If the resulting object names another machine, the IDE reports the mismatch and skips debugger launch.

### Debug configuration

Use **Build → Debug configuration** to choose how **F5** launches the selected machine. This choice is saved locally per target across projects. It leaves the compiler target and project settings unchanged.

* **KickC-Debug** uses the matching runtime for PRG output. RT and RTX share the RT runtime. VIC-20, C64, C128, Plus/4, C16 and PET targets boot their own firmware. Machines without a compatible runtime start in **Build only** mode.
* **External emulator** runs a command you review and save. The initial suggestion comes from the machine’s `emulator` setting. Enter the executable and any options, such as `xvic -memory 8k`. Quote paths containing spaces. The IDE appends the newly built file and passes the symbol file to VICE and C64Debugger. Use the emulator’s own debugging controls.

[Debug a VIC-20 program](../debugger/README.md#debug-a-vic-20-program) with **F5** on `vic20`, `vic20_3k` or `vic20_8k`. Use **Build > Debug VIC-20** or [KickC-IQ-VIC20](../.run/KickC-IQ-VIC20.run.xml) to boot directly. Select other expansions under **Runtime > VIC-20**.

[Debug a Plus/4 or C16 program](../debugger/README.md#debug-a-plus4-or-c16-program) by selecting `plus4` or `c16` and pressing **F5**. Both use the same [PAL firmware directory](../runtime/README.md#boot-the-plus4-or-c16). The C16 target limits code and data to $3FFF.

To boot without building a project, choose **Build → Debug Plus/4…** or **Build → Debug C16…**. The IntelliJ presets **KickC-IQ-Plus4** and **KickC-IQ-C16** do the same. From the repository root, append a PRG path to either command to debug an existing file.

```sh
java -jar ide/app/target/KickC-IQ.jar --debug plus4
java -jar ide/app/target/KickC-IQ.jar --debug c16
```

[Debug a C128 program](../debugger/README.md#debug-a-c128-program) by selecting the `c128` target. F5 opens the 40-column profile. Select **Runtime → C128 → C128 · 80 columns** to restart with the VDC selected. Both live displays are available under **Window**.

For [C64 compatibility mode](../debugger/README.md#debug-c64-compatibility-mode), build with the `c64` target and choose **C128 · C64 mode** in the debugger.

The [C128 Z80 and CP/M profiles](../debugger/README.md#debug-z80-and-cpm-software) open D64, COM and BIN files in the assembly debugger. Select a CP/M profile in the debugger toolbar before opening the file.

[Debug a PET program](../debugger/README.md#debug-a-pet-program) by selecting `pet2001`, `pet3008`, `pet3016`, `pet3032`, `pet3032b`, `pet4016`, `pet4032`, `pet4032b`, `pet8032`, `pet8096`, `pet8296` or `superpet`. F5 passes the model to the debugger. Choose **Runtime → PET → PET ROM directory…** in KickC-Debug to locate the firmware, then reload the PRG.

For [SuperPET 6809 debugging](../debugger/README.md#debug-the-superpet-6809), select **Build → Debug SuperPET 6809…** even with no project open. Use **File → Open native program…** in the debugger to load machine code. KickC compiles `superpet` C projects for the 6502, so the 6809 command skips the C build. IntelliJ's **KickC-IQ-SuperPET-6809** preset starts the IDE and debugger together. From the repository root, try `java -jar ide/app/target/KickC-IQ.jar --debug superpet-6809 runtime/pet/examples/superpet-6809.s19`.

For example, open a C128 source with `#pragma target(c128)`, choose **External emulator**, and save `x128` if it is on your path. Press **F5** to build for C128 and start VICE. Choose **Build only** to disable the emulator again.

### Machine properties

Select a target and open **Build → Machine properties** with **Ctrl+Alt+M** or the sliders beside **Target**.

| Tab | Settings |
| --- | --- |
| Machine | Description, CPU, start address, output extension and emulator command |
| [Layout](#layout) | Assembly script, memory map, segment placement, entry point and output files |
| Code generation | String encoding, interrupt convention, variable model and struct model |
| Defines | Preprocessor macro names, values and types |
| Zero page | Reserved byte addresses and inclusive ranges such as `0xfc..0xff` |

### How project settings override SDK defaults

**Machine properties belong to the project.** Choosing a machine saves its name in `kickc-iq.properties`. Until you customize that machine, KickC uses the definition shipped with the SDK. Changing a machine setting creates a complete local `.tgt` definition on save. Editing an SDK layout creates a local `.ld` script on save. KickC uses these project files for subsequent builds. The IDE leaves the SDK and other projects untouched.

For example, select **asm6502**, open **Machine properties**, set **Start address** to `0x3000` and **Output extension** to `bin`, then save and build. The table compares two projects with the same entry file, `src/main.c`.

| | This project | Another project using SDK defaults |
| --- | --- | --- |
| Machine choice in `kickc-iq.properties` | `target=asm6502` | `target=asm6502` |
| Definition used | Project’s `target/asm6502.tgt` | SDK’s `kc/target/asm6502.tgt` |
| Load address | `$3000` | `$2000` |
| Output | `build/main.bin` | `build/main.prg` |

Changing the extension changes the filename. The layout script determines the binary format. In this example `asm6502.ld` writes a two-byte load address at the start of the file, even when the name ends in `.bin`.

Switching machines keeps each definition separate. If the project already has a higher-priority `.tgt` file in its root, the dialog edits that file instead. Check the **Project file** path in the dialog. Share the project settings, customized `.tgt` files and any custom `.ld` scripts in version control. Some projects ignore `target/` as a build directory, so check that these files are included.

**Load SDK defaults** fills the form with the current SDK settings. When a project script shadows the default SDK script, this also stages the SDK script text in **Layout**. Check the destination before saving, especially for shared project scripts. Choose **Save** to store changes locally or **Cancel** to discard them. A local copy continues to take precedence after SDK upgrades. To inherit future SDK changes automatically, move the local overrides out of the search path and press **Ctrl+R**.

The emulator command in Machine properties also applies to the compiler’s `-e` option. Editing it leaves a previously saved F5 command unchanged.

### Layout

Open **Machine properties → Layout**. The target's `link` property selects a `.ld` file containing Kick Assembler directives. The **Script** selector shows the resolved path and where edits will be saved. You can also enter a project-relative path. Previewing a script or cancelling creates no files.

1. **Segments** edits `.segmentdef` directives. Double-click a cell to set a fixed **Start** or place a segment **After** another. Set **Min**, **Max**, **Align** and **Contains** for address bounds, alignment and segment groups. For a known start, **Size limit** sets the inclusive maximum from a decimal byte count. For example, 4096 bytes at `$2000` sets `max=$2fff`.
2. **Output** edits each `.file` directive's filename, format and included segments. **Edit entry point** selects the first `%E` in the script. Some machines have multiple entry references, such as cartridge reset and interrupt vectors.
3. **Script** lets you edit the full source, including custom assembly, plugins and directives outside the tables. The map and tables follow source changes. **Ctrl+Z** and **Ctrl+Y** undo and redo changes in the script.

The map shows start addresses, placement limits and reserved zero-page bytes. It warns about conflicts it can resolve, including overlaps within a group, missing references, circular placement and address overflow. Separate output files may use the same addresses. Symbolic expressions and final code sizes depend on assembly. Build with **Ctrl+B** to check the result.

| Placeholder | KickC substitution | Example in a layout script |
| --- | --- | --- |
| `%P` | Configured start address when supplied | `.segmentdef Code [start=%P]` |
| `%E` | Entry procedure symbol | `:BasicUpstart(%E)` or `jsr %E` |
| `%O` | Output filename including extension | `.file [name="%O", type="prg", segments="Program"]` |

For example, [c64.ld](../compiler/src/main/kc/target/c64.ld) places BASIC at `$0801` and starts Code at `%P`. Changing Code to `$2000` leaves the PRG load address at `$0801`. Restore `%P` in **Start** to follow the machine setting again. [nes.ld](../compiler/src/main/kc/target/nes.ld) fixes Code at `$C000`.

**Saving an SDK layout** creates a script under the project's `target/` directory. If the name already matches the target and is unshared, a local script with that name takes precedence without a `.tgt` change. For shared scripts the IDE chooses a separate name and updates the project's `.tgt` as needed. For example, RT and RTX both use `rt.ld`. Editing the SDK layout for RTX creates `target/rtx.ld` and points `target/rtx.tgt` to it. An existing project script is edited in place, affecting every project target that uses it.

An active `#pragma link("other.ld")` can select another script. `#pragma code_seg(RomCode)` and `#pragma data_seg(RomData)` route code and data to segment names declared by the script. The Layout tab shows the target configuration before source directives are applied.

### Opening compiler tests

Use **Ctrl+K** to open a `.c` file in the [compiler test categories](../compiler/src/test/kc/compiler/README.md). Each entry declares its machine with `#pragma target(...)`. The IDE and category tests follow that directive. Choose **Target** in the toolbar to override the machine, then **Build → Use entry target** to follow the source again. Files without a target still default to RT in the IDE.

The shared IntelliJ **KickC Compiler** group runs all categories or one category at a time. The runtime suites separately execute programs with RT or RTX checks. Some cross-platform tests deliberately build one entry for several machines.

For example, [examples/rom/rom.c](../compiler/src/test/kc/examples/rom/rom.c) selects **asm6502**, the adjacent `rom.ld`, a start address of `$F000` and the `.bin` extension. Building a single entry does not reproduce extra include paths, runtime checks or expected errors supplied by the Java test harness.

### Source and library lookup

The first `main.c` is preferred. For quoted headers, KickC checks the directory of the file containing the directive first. Both quoted and angle-bracket headers then use the entry file's directory, `include/`, `src/`, the project root and SDK in order. It uses KickC's normal library discovery in `lib/`, `src/`, the root and SDK. It builds from the chosen entry file. Extra C files in the tree are available as separate entry points.

## Appearance

Open **View → Appearance… → Fonts** to choose typefaces and sizes. The editor and debugger use fixed-width fonts. The editor font also applies to line numbers, code completion and layout scripts. The information font covers the project tree, outline, build messages and status bar.

In **Panels**, customize colors separately for **Dark** and **Light**. Padding applies to both modes. Check the preview and click **Save** to apply your choices across projects. The IDE, debugger and standalone runtime windows share these preferences. Use **View → Dark** or **View → Light** to switch modes.

## Editing

| Action | Shortcut |
| --- | --- |
| Complete names, members, directives or include paths | Ctrl+Space |
| Accept a suggestion | Tab or Enter |
| Show information | Hover or Ctrl+Q |
| Open a declaration | F12 |
| Open a header | Right-click the `#include` or `#import` directive or filename and choose **Open include file**, or press F12 |
| Find in this tab | Ctrl+F |
| Undo or redo | Ctrl+Z or Ctrl+Y |
| Save tab or save all | Ctrl+S or Ctrl+Shift+S |
| Close tab | Ctrl+W |

The outline lists procedures, other declarations and preprocessor directives in source order. Double-click an entry or select it and press **Enter** to jump to its line. Drag pane tabs to rearrange the workspace. The Window menu restores closed panes and resets the layout.

In editable tabs, suggestions appear as you type. Try typing `SC` in the starter project or `#include <con` for header names. Use the arrow keys to select a suggestion or **Esc** to dismiss the list. Inside a call, the editor can show the function signature.

The editor reads UTF-8 text up to 4 MiB per file. Headers outside the project open read-only. Completion uses the KickC lexer and an index of project and SDK declarations, including unsaved edits. The index tolerates incomplete statements and does not evaluate conditional preprocessing, so inactive branches can contribute suggestions. Build for compiler diagnostics.

## Modules and tests

`ide/core` provides shared Swing appearance settings, the docking system and the debugger service interface. KickC-Debug consumes this module and supplies the debugger service. `ide/app` contains the editor, language services and build integration. It loads the debugger at runtime.

```sh
mvn -pl :KickC-IQ-App -am "-Dtest=kickc.ide.**.*Test*,kickc.debugger.*Test" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -pl :KickC-Debug-C64 -am test
```

Add `"-Dkickciq.desktop=true"` to exercise real Swing windows on a desktop. The IDE desktop test writes `kickc-iq.png`, `machine-properties.png` and `layout.png` to `ide/app/target/`.
