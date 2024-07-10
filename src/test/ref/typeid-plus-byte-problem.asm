  // Commodore 64 PRG executable file
.file [name="typeid-plus-byte-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that byte+byte creates a byte - even when there is a value overflow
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
  .const ubc1 = $c+$d+$e
  .const ubc2 = $fa

    // variables

    // [0] *SCREEN = main::ubc1+main::ubc2 -- _deref_pbuc1=vbuc2 
  lda #ubc1+ubc2
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

