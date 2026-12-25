# CBM KERNAL compatibility

Include [`<cbm.h>`](../compiler/src/main/kc/include/cbm.h) for the KERNAL and [`<conio.h>`](../compiler/src/main/kc/include/conio.h) for console functions. Both headers select the machine from KickC's target defines. For example, `-target pet4032` selects a 40-column PET with BASIC 4.

## CBM-II

Use `-target cbm510` for the P500, `cbm610` or `cbm620` for the low-profile business machines and `cbm710` or `cbm720` for the high-profile machines. Use `RUN` on the generated PRG. The [upstart](../compiler/src/main/kc/target/cbm2.ld) loads at $0003, installs a bank switch in low system RAM and calls it with SYS 256. Code starts at $0400 in bank 0 on the 510 and bank 1 on the other machines. The linker resolves `%{__CBM2_BANK__}` from the target's defines.

The 6509 uses $00 for the execution bank and $01 for indirect indexed LDA and STA. Leave these set to the program bank during ordinary C code. The targets reserve $00–$07. The startup code also uses the bottom of the stack page and page 2. Firmware interrupt service is enabled during KERNAL calls and when returning to BASIC. Code that needs its own IRQ handlers must provide vectors in the execution bank.

Use [cbm2.h](../compiler/src/main/kc/include/cbm2.h) for banked memory and device addresses. A direct pointer to $D000 addresses program RAM. The display lives at $D000 in bank 15. The P500 uses 40 columns and color RAM at $D400. The CRTC machines have 80 monochrome columns.

```c
#include <conio.h>

void main() {
    clrscr();
    cputs("hello");
    cbm2_poke(CBM2_SYSTEM_BANK, CBM2_SCREEN + CBM2_COLUMNS, 1);
}
```

`<cbm.h>` provides the channel API, screen dimensions and UDTIM via the system bank. The IEEE-488 drives are accessible to BASIC and the firmware. The later VIC-20 file setup API is unavailable on these targets.

## How the headers fit together

Each public header selects one platform header. KickC loads the matching library source automatically and includes each file once per translation unit. Applications can include either public header first.

| API | Header selection |
|---|---|
| KERNAL | [cbm-channels.h](../compiler/src/main/kc/include/cbm-channels.h) declares the operations shared with PET. [cbm-standard.h](../compiler/src/main/kc/include/cbm-standard.h) adds file, clock and cursor functions. [cbm-native.h](../compiler/src/main/kc/include/cbm-native.h) adds hardware services. |
| Machine extensions | [cbm-c128.h](../compiler/src/main/kc/include/cbm-c128.h) and [cbm-mega65.h](../compiler/src/main/kc/include/cbm-mega65.h) share the bank-selection API. [cbm-rt.h](../compiler/src/main/kc/include/cbm-rt.h) adds the two host calls to the standard interface. |
| Console | [conio-common.h](../compiler/src/main/kc/include/conio-common.h) declares the common console API. Memory-mapped displays share [conio-cbm-shared.h](../compiler/src/main/kc/include/conio-cbm-shared.h). The platform headers set the screen dimensions and defaults. |
| Console extensions | PET adds `getch()`, Atari XL adds `revers()` and `clrkb()`, and X16 adds `screenlayer0()`, `screenlayer1()`, `cpeekc()`, `cpeekcxy()` and `hscroll()`. Include `<conio-lines.h>` separately for line drawing. |

The older X16 includes `<cx16-kernal.h>` and `<cx16-conio.h>` forward to the public headers.

Use the same public headers when linking a precompiled console library. KickC uses the library's calling conventions for the functions it exports. Include a generated `.i` file only for functions without a public header.

## Native calls

The [C64 Programmer’s Reference Guide](https://www.devili.iki.fi/Computers/Commodore/C64/Programmers_Reference/Chapter_5/page_272.html) lists the standard jump table. The [annotated ROM](https://www.pagetable.com/c64ref/c64disasm/) resolves register details. See the [RT table](rt-kernal.md#entry-points) for the corresponding register conventions on RT.

| Operation | Native calling convention |
|---|---|
| Input and output | CHKIN and CHKOUT take the logical file in X. CHRIN and GETIN return a byte in A. CHROUT takes a byte in A. CLRCHN restores keyboard and screen. CLALL clears the logical file table. |
| Files | SETNAM takes the byte count in A and the name address in X/Y, low byte first. SETLFS takes logical file, device and secondary address in A/X/Y. OPEN reports errors with carry and A. CLOSE takes the logical file in A. KickC clears carry to request an ordinary close, including on disk command channel 15. |
| LOAD and SAVE | For [LOAD](https://www.devili.iki.fi/Computers/Commodore/C64/Programmers_Reference/Chapter_5/page_286.html), flag 0 loads and 1 verifies. Secondary address 0 uses X/Y, 1 uses the PRG header. The returned X/Y point just beyond the data. A C64 verification mismatch sets READST bit 4 even if carry is clear. SAVE takes the address of a caller-owned zero-page start pointer in A and the exclusive end in X/Y. |
| Cursor and size | PLOT takes X = row and Y = column, with carry clear to set and set to query. SCREEN returns X = columns and Y = rows. KickC packs column or width into the high byte and row or height into the low byte. |
| STOP and clock | STOP reports a press with the zero flag set. The [C64 ROM at $F6DD and $F6E4](https://www.pagetable.com/c64ref/c64disasm/#F6DD) reads and writes jiffies in A/X/Y, least significant byte first. |
| Native serial bus | LISTEN, TALK, SECOND, TKSA and CIOUT take A. ACPTR returns A. UNLSN and UNTLK end listening and talking. SECOND and TKSA take an encoded [IEC command](https://www.pagetable.com/?p=1031), typically `0x60 \| channel` for data. IOBASE returns the I/O base in X/Y. |

### Machine differences

| Target | Symbol | Details and references |
|---|---|---|
| `vic20`, `vic20_3k`, `vic20_8k` | `__VIC20__` | The [VIC-20 ROM](https://gist.github.com/cbmeeks/65c0f2acc1f0ad041c236637732aac8c) provides the standard channel, file, clock and display calls. SCREEN reports 22×23. |
| `c64` | `__C64__` | Standard 40×25 display and 60 jiffies per second. See the [KERNAL API reference](https://www.pagetable.com/c64ref/kernal/). |
| `plus4` | `__PLUS4__` | SCREEN reports 40×25. [CLOSE at $EE5D](https://www.pagetable.com/c64ref/plus4disasm/#EE5D) reads carry when handling the command channel. |
| `c128` | `__C128__` | PLOT and SCREEN use the [current window](https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=450). [SETBNK at $FF68](https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=461) selects data and filename banks 0–15. See also [CLOSE](https://www.pagetable.com/docs/Commodore%20128%20Programmer%27s%20Reference%20Guide.pdf#page=439). |
| `mega65` | `__MEGA65__` | [SETBNK at $FF6B](https://github.com/MEGA65/mega65-user-guide/blob/master/appendix-kernal-jumptable.tex#L2127-L2156) supports banks 0–5 through the C wrapper. [LOAD](https://github.com/MEGA65/mega65-user-guide/blob/master/appendix-kernal-jumptable.tex#L1212-L1245) accepts bit 6 for raw data. $FFF3 is reserved. [$FFEA scans STOP](https://github.com/MEGA65/mega65-user-guide/blob/master/appendix-kernal-jumptable.tex#L2020-L2040) without resetting channels. |
| `mega65_c64` | `__MEGA65__`, `__MEGA65_C64__` | Uses the C64 wrappers, including UDTIM at $FFEA. |
| `cx16` | `__CX16__` | [X16 LOAD](https://github.com/X16Community/x16-docs/blob/master/X16%20Reference%20-%2005%20-%20KERNAL.md#function-name-load) accepts secondary address 2 for headerless files and flags 2 and 3 for the two halves of VRAM. [Text modes](https://github.com/X16Community/x16-docs/blob/master/X16%20Reference%20-%2003%20-%20Editor.md#modes) include 40×30 ($03) and 80×60 ($00). |
| `rt`, `rtx` | `__RT__`, also `__RTX__` on RTX | [RT emulates the API](rt-kernal.md). $FF7B and $FF7E are RT-only extensions. |

On C128 and native MEGA65, call `cbm_k_setbnk(dataBank, nameBank)` before setting up OPEN, LOAD or SAVE. The filename must be readable by the C code when `cbm_k_setnam()` measures it. The MEGA65 wrapper uses the simple bank form of SETBNK.

On native MEGA65, [RDTIM](https://github.com/MEGA65/mega65-user-guide/blob/master/appendix-kernal-jumptable.tex#L1717-L1735) and [SETTIM](https://github.com/MEGA65/mega65-user-guide/blob/master/appendix-kernal-jumptable.tex#L2295-L2327) use CIA1 time of day. The C value is packed as `0x0THHMMSS`. Hours, minutes and seconds are binary-coded decimal in Y, X and A. Z holds tenths. For example, `cbm_k_settim(0x05143057UL)` sets 14:30:57.5.

## PET family

All PET targets define `__PET__` and their own model symbol. For example, `pet3032b` defines `__PET3032B__` and `superpet` defines `__SUPERPET__`. The [VICE model list](https://vice-emu.sourceforge.io/vice_7.html) and [model configurations](https://github.com/VICE-Team/svn-mirror/blob/main/vice/src/pet/petmodel.c#L173-L311) determine the stock ROM, keyboard and display. Models with matching ROM conventions share an implementation.

| KickC targets | BASIC | Screen at $8000 | STOP check | Implementation |
|---|---|---|---|---|
| `pet2001` | 1 | 40×25 | [$F32A](https://www.zimmers.net/anonftp/pub/cbm/src/pet/rom-1.html) | [cbm-pet2001.c](../compiler/src/main/kc/lib/cbm-pet2001.c) |
| `pet3008`, `pet3016`, `pet3032`, `pet3032b` | 2 (also called ROM 3) | 40×25 | [$F301](https://www.masswerk.at/pet/manuals/Commodore_PET_ROM_Listing_Version_BASIC_3.00.pdf#page=86) | [cbm-pet3032.c](../compiler/src/main/kc/lib/cbm-pet3032.c) |
| `pet4016`, `pet4032`, `pet4032b` | 4 | 40×25 | [$F335](https://www.zimmers.net/anonftp/pub/cbm/src/pet/pet_rom4_disassembly.txt) | [cbm-pet4032.c](../compiler/src/main/kc/lib/cbm-pet4032.c) |
| `pet8032`, `pet8096`, `pet8296`, `superpet` | 4 | 80×25 | [$F335](https://www.zimmers.net/anonftp/pub/cbm/src/pet/pet_rom4_disassembly.txt) | [cbm-pet8032.c](../compiler/src/main/kc/lib/cbm-pet8032.c) |

The [PET jump table](https://www.pagetable.com/158) supports CHKIN, CHKOUT, CLRCHN, CHRIN, CHROUT, GETIN, CLALL and UDTIM. Channel errors can transfer control to BASIC. The PET file entries parse BASIC statements. $FFDB and $FFDE are VERIFY and SYS. The header omits the later register-based file, clock and PLOT APIs on PET. KickC supplies the display size and uses the returning STOP test because the PET $FFE1 entry can exit to BASIC. Native `kbhit()` reads the ROM keyboard count without consuming a key.

The 6502 PRG starts BASIC text at $0401. The [original 2001 file format](https://vice-emu.sourceforge.io/vice_1.html) includes a leading zero at $0400. The linker bounds the program to 8 KiB on 2001 and 3008, 16 KiB on 3016 and 4016, and the first 32 KiB on larger models. SuperPET uses the 6502. Expansion RAM requires separate bank switching.

Native PET interrupt handlers use the ROM's saved registers. The default `rom_min_pet` exit restores Y, X and A and returns from the interrupt. The handler is responsible for acknowledging its interrupt source.
