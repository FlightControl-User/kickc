  .cpu _65ce02// Commodore 64 PRG executable file
.file [name="cpu-65ce02.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the 65CE02 CPU
// A program that uses 65CE02 instructions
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

    // [0] main::a#0 = *SCREEN -- vbsaa=_deref_pbsc1 
  lda SCREEN
  // [1] main::a#1 = - main::a#0 -- vbsaa=_neg_vbsaa 
  neg
  // [2] *(SCREEN+1) = main::a#1 -- _deref_pbsc1=vbsaa 
  sta SCREEN+1
  // [3] main::$1 = main::a#1 >> 2 -- vbsaa=vbsaa_ror_2 
  asr
  asr
  // [4] *(SCREEN+2) = main::$1 -- _deref_pbsc1=vbsaa 
  // Becomes a NEG
  sta SCREEN+2
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

