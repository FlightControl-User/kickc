  // Commodore 64 PRG executable file
.file [name="asm-uses-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that inline asm uses clause makes the compiler not cull a procedure referenced
  // Global constants and variables

    // constants
  .label BG_COLOR = $d020

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { jsrinit  }
  jsr init
  // main::@return
  // [3] return 
  rts
}

    // code segment
.segment Code
  // init
// Function only used inside the inline asm
// void init()
init: {

    // constants

    // variables

    // [0] *BG_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta BG_COLOR
  // init::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

