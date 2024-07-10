  // Commodore 64 PRG executable file
.file [name="varcall-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Struct parameter & return value - only a single call
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_COLS_BG = 1
  .label COLS = $d020

    // variables

    // code segment
.segment Code
  // plus
// struct Cols plus()
plus: {

    // constants
  .label return_border = main.a_border+main.b_border
  .label return_bg = main.a_bg+main.b_bg

    // variables

    // plus::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label a_border = 1
  .label a_bg = 2
  .label b_border = 2
  .label b_bg = 3

    // variables

    // [1] callexecute plus  -- call_vprc1 
  jsr plus
  // [2] *((char *)COLS) = plus::return_border -- _deref_pbuc1=vbuc2 
  lda #plus.return_border
  sta COLS
  // [3] *((char *)COLS+OFFSET_STRUCT_COLS_BG) = plus::return_bg -- _deref_pbuc1=vbuc2 
  lda #plus.return_bg
  sta COLS+OFFSET_STRUCT_COLS_BG
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

