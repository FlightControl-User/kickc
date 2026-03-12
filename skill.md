# Skill: KickC syntax vs standaard C (met C64-focus)

Deze skill is een praktische vergelijking van KickC met standaard C99, met extra nadruk op wat je op de C64 anders doet.

## 1) Syntax: KickC vs standaard C

| Onderwerp | Standaard C99 | KickC | Praktische noot |
|---|---|---|---|
| Basistypes | `char`, `short`, `int`, `long` | Zelfde + `byte`, `word`, `dword`, `bool` | Handig op 6502 om typegrootte expliciet te maken |
| Default signedness | `char` vaak implementation-defined | `char` is standaard unsigned | Belangrijk voor vergelijkingen en overflow |
| Hex/Bin literals | `0x40`, `0b101` (compiler-afhankelijk) | `0x40` **en** `$40`, `0b101` **en** `%101` | 6502-notatie werkt direct in C-code |
| Main entry | `int main(void)` | `void main()` is standaardpatroon | Past bij 8-bit target startup |
| Lo/Hi operators | Niet aanwezig | `<w` en `>w` | Direct low/high byte lezen of schrijven |
| Word-opbouw | Handmatig shiften/or-en | `word w = { hi, lo };` | Kortere code voor 16-bit opbouw |
| For-loop extension | Alleen klassieke `for(init;cond;step)` | Ook range-loop: `for(char i: 0..10)` | Compact voor vaste ranges |
| Inline asm | `asm(...)` (compiler-specifiek) | `asm { ... }` + `kickasm {{ ... }}` | `kickasm` voor macros/.fill/resources |
| Geheugenplaatsing | Compiler/linker-attributen per toolchain | Directives zoals `__address()`, `__zp`, `__mem`, `__align()` | Essentieel voor hardware-adressen |
| Calling convention | Toolchain-specifiek | `__phicall`, `__varcall`, `__stackcall` | Direct performance/recursie-impact |
| Compile control | Flags/attributen | `#pragma target`, `#pragma var_model`, `#pragma zp_reserve`, `#pragma code_seg`, `#pragma data_seg` | Veel hardwarecontrole in broncode |

## 2) Niet ondersteund of beperkt t.o.v. standaard C

Volgens de KickC-handleiding zijn dit de belangrijkste verschillen:

- Geen `float` of `double`.
- Geen algemene runtime `a*b`, `a/b`, `a%b` (alleen specifieke/constante gevallen).
- Geen arrays van arrays.
- Geen `union`.
- Function pointers zijn beperkt: alleen functies zonder return en zonder parameters.
- Geen variadische functies (behalve speciale gevallen zoals `printf`).
- Recursie niet algemeen bruikbaar met standaard calling conventions.

## 3) C64-ontwikkelen: verschillenlijst (wat je dagelijks merkt)

### A. Geheugen en data

- Denk in **adressen**: scherm/IO/sprites zitten op vaste C64-locaties.
- Plaats performance-kritieke variabelen in zero-page met `__zp` of via `#pragma var_model`.
- Reserveer conflictadressen met `#pragma zp_reserve(...)`.
- Arrays en strings zijn statisch; geen normale heap-workflow zoals op moderne C-platforms.

### B. Performance en types

- Kies `byte`/`char` waar mogelijk; `word/int` alleen waar nodig.
- Gebruik unsigned types als default voor snellere/duidelijkere 6502-code.
- Vermijd runtime multiply/divide/modulo in hotspots; vervang door shifts, tabellen of constant-trucs.

### C. Functie-aanroepen en structuur

- Selecteer calling convention bewust:
  - `__phicall`: snel, maar geen recursie.
  - `__varcall`: flexibeler, nog steeds geen echte stack-recursie.
  - `__stackcall`: nodig voor recursie/diepe call-structuren.
- Houd API’s en library-grenzen expliciet (import/export-directives als je object-libraries gebruikt).

### D. Toolchain & output

- KickC genereert ASM (KickAssembler), daarna pas binary (`.prg` etc.).
- Target/emulator kies je met `#pragma target(...)` en eventueel `#pragma emulator(...)`.
- Character encoding is relevant op C64 (`#pragma encoding(...)`, bv. screen code vs PETSCII).

### E. Praktische codepatronen op C64

- Gebruik lookup-tabellen voor trig, easing, animatie, kleurtransities.
- Gebruik low/high-byte operators `<` en `>` voor pointer- en registerwerk.
- Gebruik `kickasm` voor data-generatie/import van assets waar C-syntax omslachtig wordt.

## 4) Mini cheatsheet

```c
// Types en literals
byte c = $20;
word scr = $0400;
bool enabled = true;

// Lo/Hi
word addr = $1234;
byte lo = <addr;
byte hi = >addr;
<addr = 0;     // addr wordt $1200

// Range-loop
for(byte i: 0..39) {
    ((byte*)$0400)[i] = 'A';
}

// Geheugenplaatsing
__address($c000) byte table[256];
__zp byte tmp;

// Calling convention
__stackcall void recurse_safe();
```

## 5) Wanneer je van standaard C naar KickC migreert

Gebruik deze volgorde:

1. Verwijder float/double en vervang met integer/fixed-point.
2. Vervang dynamische/2D-array patronen door lineaire statische buffers.
3. Controleer alle `char`-aannames (signed/unsigned).
4. Breng hardware-adressen en segmenten expliciet in kaart (`__address`, pragmas).
5. Tune daarna pas `var_model`, `__zp`, calling conventions en hotspots.

## 6) C64 input in KickC: `conio` en keyboard key presses

Voor C64 heb je in de praktijk 3 niveaus van keyboard input:

1. **Snel en simpel (`conio`)**: check of er *iets* ingedrukt is.
2. **Karakter-georiënteerd (KERNAL)**: lees echte key-characters uit de inputbuffer.
3. **Exacte key-state (matrix)**: direct scannen welke fysieke toets(en) ingedrukt zijn.

### A. `conio.h` (simpel)

Belangrijkste functies voor UI en input:

- `clrscr()`, `gotoxy(x,y)`, `cputs()`, `cputc()`
- `textcolor()`, `bgcolor()`, `bordercolor()`
- `kbhit()`

**Let op op C64**: `kbhit()` geeft in deze implementatie een non-zero terug als er op dat moment een toets actief is in de matrix (dus geen ASCII-return).

```c
#include <conio.h>

void main() {
  clrscr();
  cputs("Druk een toets...\n");
  while(!kbhit()) {
    // wacht
  }
  cputs("Toets gedetecteerd\n");
}
```

### B. Karakterinput via KERNAL (`cbm.h`)

Als je daadwerkelijk een character wil (bijv. menu met letters/cijfers), gebruik:

- `cbm_k_getin()` -> volgende byte uit inputbuffer, of `0` als leeg.

```c
#include <conio.h>
#include <cbm.h>

void main() {
  clrscr();
  cputs("Type iets (A/B/Q)\n");
  while(1) {
    byte ch = cbm_k_getin();
    if(ch!=0) {
      cputc(ch);
      cputc('\n');
      if(ch=='Q') break;
    }
  }
}
```

### C. Exacte key presses met `c64-keyboard.h` (matrix)

Voor realtime controls (game input) is matrix-scanning meestal het best:

- `keyboard_init()` eenmalig bij start.
- `keyboard_key_pressed(KEY_XXX)` voor huidige staat.
- `keyboard_event_scan()` + `keyboard_event_get()` voor press/release events.

```c
#include <conio.h>
#include <c64-keyboard.h>

void main() {
  keyboard_init();
  clrscr();
  cputs("WASD + SPACE, RUN/STOP om te stoppen\n");

  while(keyboard_key_pressed(KEY_RUNSTOP)==0) {
    if(keyboard_key_pressed(KEY_W)) cputsxy(0,2,"UP   ");
    if(keyboard_key_pressed(KEY_A)) cputsxy(0,3,"LEFT ");
    if(keyboard_key_pressed(KEY_S)) cputsxy(0,4,"DOWN ");
    if(keyboard_key_pressed(KEY_D)) cputsxy(0,5,"RIGHT");
    if(keyboard_key_pressed(KEY_SPACE)) cputsxy(0,6,"FIRE ");
  }
}
```

Event-gedreven variant (met key up/down):

```c
#include <c64-keyboard.h>

void poll_keys() {
  keyboard_event_scan();
  while(1) {
    byte ev = keyboard_event_get();
    if((ev & $80) != 0) break;   // $ff = geen event

    byte key = ev & $3f;
    byte released = ev & $40;    // 0 = pressed, !=0 = released
    // verwerk key/released
  }
}
```

### D. Belangrijke valkuilen op C64

- Matrix-read en normale IRQ-keyboardscan kunnen elkaar storen; voor zeer strakke matrix-reads eventueel `sei/cli` of eigen IRQ-strategie gebruiken.
- `kbhit()` is handig als “wacht op een toets”, maar niet ideaal als je exacte toets-identiteit nodig hebt.
- Voor game-loop input: liever `keyboard_key_pressed(KEY_...)` of events i.p.v. alleen character-input.

## 7) VIC-II coderen in KickC (C64)

KickC geeft je twee stijlen om VIC-II te programmeren:

1. **Struct-based** via `VICII->...` (leesbaar)
2. **Register-pointer** via `*D011`, `*D018`, `*RASTER`, etc. (compact/traditioneel)

### A. Basis: include en eerste registerwrites

```c
#include <c64.h>

void main() {
  VICII->BORDER_COLOR = BLACK;
  VICII->BG_COLOR = BLUE;
  while(true) {}
}
```

Belangrijk uit `c64.h` / `mos6569.h`:

- `VICII` wijst naar `$d000` als `struct MOS6569_VICII*`.
- Kleurregisters: `BORDER_COLOR`, `BG_COLOR`, `BG_COLOR1..3`.
- Raster/IRQ registers: `RASTER`, `IRQ_STATUS`, `IRQ_ENABLE`.
- Control bits: `VICII_DEN`, `VICII_BMM`, `VICII_ECM`, `VICII_MCM`, `VICII_CSEL`, `VICII_RSEL`, `VICII_RST8`.

### B. Screen/charset/bitmap bank instellen

KickC heeft helpers om D018/DD00 correct te berekenen:

- `toD018(screen, gfx)`
- `toDd00(gfx)`
- `vicSelectGfxBank(gfx)`

Praktisch patroon:

```c
#include <c64.h>

char* SCREEN = (char*)$0400;
char* CHARSET = (char*)$2000;

void init_video() {
  *D018 = toD018(SCREEN, CHARSET);
  *D016 = VICII_CSEL;                 // 40 kolommen
  *D011 = VICII_DEN | VICII_RSEL | 3; // display aan, 25 rijen, y-scroll=3
}
```

### C. Raster timing (zonder IRQ)

Voor cycle/timing effecten kun je poll’en op rasterlijnen:

```c
void wait_raster(byte line) {
  while(VICII->RASTER != line) {}
}
```

Veelgebruikt demo-patroon (zoals rasterbars):

- Wacht op regel X
- Schrijf kleur/register
- Eventueel NOP-pacing met `asm { nop }`

### D. Raster IRQ in KickC

Standaard flow voor VIC raster interrupt:

1. `sei`
2. CIA-IRQ uitzetten (`CIA1->INTERRUPT = CIA_INTERRUPT_CLEAR_ALL`)
3. Rasterlijn instellen (`VICII->RASTER = ...` + evt. bit 8 via `CONTROL1`)
4. `VICII->IRQ_ENABLE = IRQ_RASTER`
5. IRQ vector zetten (`*HARDWARE_IRQ = &irq_fn`)
6. In handler: werk doen + **ack** met `VICII->IRQ_STATUS = IRQ_RASTER`

```c
__interrupt(hardware_clobber) void irq_raster() {
  VICII->BORDER_COLOR = RED;
  VICII->IRQ_STATUS = IRQ_RASTER; // acknowledge
}
```

### E. Sprites op VIC-II

Belangrijkste registers:

- `VICII->SPRITES_ENABLE`
- `SPRITES_XPOS[]`, `SPRITES_YPOS[]`, `SPRITES_COLOR[]`
- `VICII->SPRITES_XMSB`, `VICII->SPRITES_MC`, `VICII->SPRITES_EXPAND_X/Y`
- Sprite pointers op `SCREEN + OFFSET_SPRITE_PTRS`

KickC helper:

- `toSpritePtr(sprite_addr)` voor pointerwaarde `sprite_addr/64`

Kort patroon:

```c
SCREEN[OFFSET_SPRITE_PTRS + 0] = toSpritePtr(spriteData);
VICII->SPRITES_ENABLE = 1;
SPRITES_XPOS[0] = 100;
SPRITES_YPOS[0] = 120;
SPRITES_COLOR[0] = WHITE;
```

### F. Praktische tips voor KickC + VIC-II

- Gebruik `char/byte` voor registers en counters; dat compileert meestal het strakst op 6502.
- Houd kritieke rastercode klein; verplaats zware logica buiten de IRQ.
- Zet in IRQ altijd statusbits terug (`IRQ_STATUS`) om retrigger-problemen te voorkomen.
- Voor stabiele effects: combineer `RASTER`-polling met vaste instructievolgorde (of ASM NOP pacing).
- Als je mixed C/ASM doet, blijf consistent met `VICII->` of `*D0xx` stijl binnen hetzelfde blok voor leesbaarheid.

---

Bron: KickC-handleiding in deze workspace, vooral sectie “Comparison with Standard C99” en compilatie-directives.