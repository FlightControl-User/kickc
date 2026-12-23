  // Commodore 64 PRG executable file
.file [name="unused-method.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

    // [0] *main::screen = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

