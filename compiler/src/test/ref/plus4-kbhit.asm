  // Commodore 16 / Plus/4 executable PRG file
.file [name="plus4-kbhit.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$1001]
.segmentdef Code [start=$100d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test implementation of kbhit() for Plus/4
/// @file
/// Plus/4 / Commodore 16 registers and memory layout
///
/// http://zimmers.net/anonftp/pub/cbm/schematics/computers/plus4/264_Hardware_Spec.pdf
/// http://www.zimmers.net/anonftp/pub/cbm/schematics/computers/plus4/Plus_4_Technical_Docs.pdf
/// http://personalpages.tds.net/~rcarlsen/cbm/c16/C16_Service_Manual_314001-03_(1984_Oct).pdf
/// https://www.floodgap.com/retrobits/ckb/secret/264memory.txt
/// @file
/// The MOS 7360/8360 TED chip used for graphics and sound in Plus/4 and Commodore 16
///
/// https://www.karlstechnology.com/commodore/TED7360-datasheet.pdf
/// http://mclauchlan.site.net.au/scott/C=Hacking/C-Hacking12/gfx.html
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS7360_TED_KEYBOARD_INPUT = 8
  /// Keyboard Port PIO (P0-P7)
  /// The input latch is part of the TED.
  .label KEYBOARD_PORT = $fd30
  /// The TED chip controlling video and sound on the Plus/4 and Commodore 16
  .label TED = $ff00

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main main::@2 to main::@1 [phi:main/main::@2->main::@1]
  // main::@1
__b1:
  // [2] call kbhit
  jsr kbhit
  // [3] kbhit::return#0 = kbhit::return#1
  // main::@2
  // [4] main::$0 = kbhit::return#0
  // [5] if(0==main::$0) goto main::@1 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b1
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // kbhit
// Return true if there's a key waiting, return false if not
// __register(A) char kbhit()
kbhit: {

    // constants

    // variables

    // [7] *((char *)KEYBOARD_PORT) = 0 -- _deref_pbuc1=vbuc2 
  // Read all keyboard matrix rows
  lda #0
  sta KEYBOARD_PORT
  // [8] *((volatile char *)TED+OFFSET_STRUCT_MOS7360_TED_KEYBOARD_INPUT) = 0 -- _deref_pbuc1=vbuc2 
  // Write to the keyboard input to latch the matrix column values
  sta TED+OFFSET_STRUCT_MOS7360_TED_KEYBOARD_INPUT
  // [9] kbhit::return#1 = ~ *((volatile char *)TED+OFFSET_STRUCT_MOS7360_TED_KEYBOARD_INPUT) -- vbuaa=_bnot__deref_pbuc1 
  eor #$ff
  // kbhit::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

