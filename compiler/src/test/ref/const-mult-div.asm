  // Commodore 64 PRG executable file
.file [name="const-mult-div.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a constant with multiplication and division
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const b = 6*$e/3+mod($16,3)
  .label screen = $400

    // variables

    // [0] *main::screen = main::b -- _deref_pbuc1=vbuc2 
  lda #b
  sta screen
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

