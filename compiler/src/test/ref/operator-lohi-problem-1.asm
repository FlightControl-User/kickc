  // Commodore 64 PRG executable file
.file [name="operator-lohi-problem-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates problem with constant evaluation of lo/hi-operator
// $20000 /$400 results in a byte value - confusing the lo/hi-evaluation
// which currently relies on getting the type from the literal value.
// A fix could be adding support for "declared" types for constant literal values
// - enabling the lo/hi to know that their operand is a word (from the cast).
  // Global constants and variables

    // constants
  .label DVAL = $20000
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = byte0 (unsigned int)DVAL/$400 -- _deref_pbuc1=vbuc2 
  lda #<DVAL/$400
  sta SCREEN
  // [1] *(SCREEN+1) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

