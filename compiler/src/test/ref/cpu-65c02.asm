  .cpu _65c02// Commodore 64 PRG executable file
.file [name="cpu-65c02.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the 65C02 CPU
// A program that uses 65C02 instructions
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] main::a#0 = *SCREEN -- vbuaa=_deref_pbuc1 
  lda SCREEN
  // [1] main::$0 = main::a#0 + 1 -- vbuaa=vbuaa_plus_1 
  inc
  // [2] *(SCREEN+1) = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

