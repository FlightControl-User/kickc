  // Commodore 64 PRG executable file
.file [name="comma-expr-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple comma-expression (in parenthesis)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const b = 3
  .const c = b+1
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = main::c#0 -- _deref_pbuc1=vbuc2 
  lda #c
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

