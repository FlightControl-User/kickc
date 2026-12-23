  // Commodore 64 PRG executable file
.file [name="const-declaration.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a number of constant declarations
  // Global constants and variables

    // constants
  .label LINE_LEN = $28
  .label MARGIN_TOP = 4
  .label MARGIN_LEFT = 4
  .label OFFSET = $28*5+5
  .label SCREEN = $400
  .label BODY1 = SCREEN+MARGIN_TOP*LINE_LEN+MARGIN_LEFT
  .label BODY2 = SCREEN+OFFSET

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *BODY1 = '*' -- _deref_pbuc1=vbuc2 
  lda #'*'
  sta BODY1
  // [1] *BODY2 = '*' -- _deref_pbuc1=vbuc2 
  sta BODY2
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

