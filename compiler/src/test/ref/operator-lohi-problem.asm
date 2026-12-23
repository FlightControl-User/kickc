  // Commodore 64 PRG executable file
.file [name="operator-lohi-problem.prg", type="prg", segments="Program"]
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
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const dw = $2000
  .const w1 = dw&$ffff
  .const w2 = dw+1&$ffff

    // variables

    // [0] *SCREEN = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN
  // [1] *(SCREEN+1) = byte1 main::w1#0 -- _deref_pbuc1=vbuc2 
  lda #>w1
  sta SCREEN+1
  // [2] *(SCREEN+3) = byte0 main::w2#0 -- _deref_pbuc1=vbuc2 
  lda #<w2
  sta SCREEN+3
  // [3] *(SCREEN+4) = byte1 main::w2#0 -- _deref_pbuc1=vbuc2 
  lda #>w2
  sta SCREEN+4
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

