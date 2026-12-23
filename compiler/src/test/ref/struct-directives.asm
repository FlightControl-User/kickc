  // Commodore 64 PRG executable file
.file [name="struct-directives.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that struct variable and members can both have type directives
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

    // [0] *SCREEN = *((const char *)&y) -- _deref_pbuc1=_deref_pbuc2 
  lda y
  sta SCREEN
  // [1] *SCREEN = *((char *)&y+1) -- _deref_pbuc1=_deref_pbuc2 
  lda y+1
  sta SCREEN
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  y: .byte 1, 2

