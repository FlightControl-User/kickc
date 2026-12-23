  // Commodore 64 PRG executable file
.file [name="runtime-unused-procedure.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that a procedure that is never called, but requires static analysis is correctly eliminated
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *screen = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

