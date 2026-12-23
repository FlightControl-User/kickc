  // Commodore 64 PRG executable file
.file [name="ducks-array.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// Functions for performing input and output.
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // chrout
// void chrout(__zp(2) volatile char petscii)
chrout: {

    // constants

    // variables

  .label petscii = 2
    // asm { jsr$ffd2  }
  jsr $ffd2
  // chrout::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] chrout::petscii = $95 -- vbuz1=vbuc1 
  lda #$95
  sta.z chrout.petscii
  // [1] call chrout
  jsr chrout
  // main::@1
  // [2] chrout::petscii = *points -- vbuz1=_deref_pbuc1 
  lda points
  sta.z chrout.petscii
  // [3] call chrout
  jsr chrout
  // main::@2
  // [4] chrout::petscii = *(points+1) -- vbuz1=_deref_pbuc1 
  lda points+1
  sta.z chrout.petscii
  // [5] call chrout
  jsr chrout
  // main::@3
  // [6] chrout::petscii = *(points+2) -- vbuz1=_deref_pbuc1 
  lda points+2
  sta.z chrout.petscii
  // [7] call chrout
  jsr chrout
  // main::@4
  // [8] chrout::petscii = *(points+3) -- vbuz1=_deref_pbuc1 
  lda points+3
  sta.z chrout.petscii
  // [9] call chrout
  jsr chrout
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  //#define __STDIO_ERROR
  points: .byte 1, 2, 3, 4

