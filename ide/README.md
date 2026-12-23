# KickC-IQ

Build the IDE from the repository root with JDK 25 and Maven.

```sh
mvn -pl :KickC-IQ-App -am -DskipTests package
java -jar ide/app/target/KickC-IQ.jar
```

You can pass a project directory or a C file to the launcher. Try the debugger example with the default RT target.

```sh
java -jar ide/app/target/KickC-IQ.jar debugger/examples/counter.c
```

To move the IDE, keep the generated `kc/` and `fragment/` directories beside `KickC-IQ.jar`. The application includes the compiler, assembler, debugger and RT and C64 runtimes. C64 ROMs are separate.

In IntelliJ IDEA, import the root Maven project with JDK 25. The shared configurations under [`.run/`](../.run/) start **KickC-IQ**, **KickC-Debug**, **KickC-Runtime-RT** (select a PRG) and **KickC-Runtime-C64** (boot to BASIC).

## A first project

1. Choose **New project**, enter a new folder name and select a **Target machine**. The dialog shows the machine description, CPU, layout script, output extension and debugger availability. RT is preselected.
2. Double-click a file in **Project** to edit it. Use **New file** or **New folder** in the selected directory. **Ctrl+R** rescans the folder after external additions.
3. Choose the entry C file in the toolbar. **Ctrl+B** saves all tabs and builds with debug information into `build/`. Double-click a problem to jump to its source. **Shift+F5** cancels a running build.
4. **F5** saves, rebuilds and opens [KickC-Debug](../debugger/README.md) in another window. Use **F10** to step over a source line or click the gutter to set a breakpoint. RT and RTX use the RT backend. For C64, [install the ROMs](../runtime/README.md#boot-the-c64) or choose their folder in the debugger's Runtime menu. Other targets support compilation.

The starter contains `src/main.c`, `include/screen.h` and an empty `lib/`. It writes A through Z to screen memory on RT, RTX and C64, and to an ordinary buffer on other computers. NES and Atari 2600 start with a cartridge loop.

## Project target

The toolbar's **Target** selector saves changes to `kickc-iq.properties` in the project root. For example, `target=pet3032` selects `pet3032.tgt`. Commit that file to share the choice. **Ctrl+K** opens an existing project. Folders without settings start on RT, and opening them creates no files.

KickC-IQ discovers machines from the compiler's [target directory](../compiler/src/main/kc/target/). An open project can supply its own `.tgt` and `.ld` files. KickC searches the project root, its `target/` directory and the SDK in that order. Press **Ctrl+R** to rescan. If the saved definition is missing or unreadable, builds stay disabled until you restore it or choose another machine.

The selected machine is passed to KickC with `-p`. Its definition supplies compiler settings, platform macros, layout script and output filename extension. For example, NES produces `build/main.nes`. A source-level `#pragma target` can override the project selection. If the resulting object names another machine, the IDE reports the mismatch and skips debugger launch.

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

The emulator command is a KickC setting. **F5** uses KickC-Debug and requires a supported target producing a PRG.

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

Use **Ctrl+K** to open a `.c` file under [compiler/src/test/kc](../compiler/src/test/kc/). Check **Target** before building. IQ defaults to RT in an unconfigured folder. The compiler's general test harness usually selects C64, runtime tests can use RT or RTX, and some sources are built for several machines. Choosing another target saves a setting for the folder. To keep test sources clean, copy the example and its supporting files to a separate project before saving settings.

For example, select **asm6502** for [examples/rom/rom.c](../compiler/src/test/kc/examples/rom/rom.c). Its pragmas select the adjacent `rom.ld`, a start address of `$F000` and the `.bin` extension. Building a single entry does not reproduce extra include paths, runtime checks or expected errors supplied by the Java test harness.

### Source and library lookup

The first `main.c` is preferred. The compiler searches the entry file's directory, `include/`, `src/`, the project root and SDK for headers. It uses KickC's normal library discovery in `lib/`, `src/`, the root and SDK. It builds from the chosen entry file. Extra C files in the tree are available as separate entry points.

## Editing

| Action | Shortcut |
| --- | --- |
| Complete names, members, directives or include paths | Ctrl+Space |
| Accept a suggestion | Tab or Enter |
| Show information | Hover or Ctrl+Q |
| Open a declaration | F12 |
| Find in this tab | Ctrl+F |
| Undo or redo | Ctrl+Z or Ctrl+Y |
| Save tab or save all | Ctrl+S or Ctrl+Shift+S |
| Close tab | Ctrl+W |

The outline jumps to declarations on double-click. Drag pane tabs to rearrange the workspace. The Window menu restores closed panes and resets the layout.

The editor reads UTF-8 text up to 4 MiB per file. Headers outside the project open read-only. Completion uses the KickC lexer and an index of project and SDK declarations, including unsaved edits. The index tolerates incomplete statements and does not evaluate conditional preprocessing, so inactive branches can contribute suggestions. Build for compiler diagnostics.

## Modules and tests

`ide/core` provides the shared Swing theme, code font, docking system and debugger service interface. KickC-Debug consumes this module and supplies the debugger service. `ide/app` contains the editor, language services and build integration. It loads the debugger at runtime.

```sh
mvn -pl :KickC-IQ-App -am "-Dtest=kickc.ide.**.*Test*,kickc.debugger.*Test" "-Dsurefire.failIfNoSpecifiedTests=false" test
mvn -pl :KickC-Debug-C64 -am test
```

Add `"-Dkickciq.desktop=true"` to exercise real Swing windows on a desktop. The IDE desktop test writes `kickc-iq.png`, `machine-properties.png` and `layout.png` to `ide/app/target/`.
