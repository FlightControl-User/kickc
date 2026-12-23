  // Commodore 64 PRG executable file
.file [name="test-comments-usage.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that single-line comments are only included once in the output
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// The program entry point
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

