  // Commodore 64 PRG executable file
.file [name="condition-type-mismatch.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a condition type mismatch (not boolean)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // main::@1
  // [1] *main::screen = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta screen
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

