  // Commodore 64 PRG executable file
.file [name="double-assignment.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that a double-assignment works.
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const a = $c
  .label screen = $400

    // variables

    // [0] *main::screen = main::a#1 -- _deref_pbuc1=vbuc2 
  lda #a
  sta screen
  // [1] *(main::screen+1) = main::a#1 -- _deref_pbuc1=vbuc2 
  sta screen+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

