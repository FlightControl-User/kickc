  // Commodore 64 PRG executable file
.file [name="const-parenthesis.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test parenthesising of constants
// See https://gitlab.com/camelot/kickc/-/issues/470#note_356486132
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
  .const dy = $80

    // variables

    // [0] *SCREEN = main::dy-1/$10 -- _deref_pbuc1=vbuc2 
  // A parenthesis should be added in the ASM to ensure operator precedence 
  lda #(dy-1)/$10
  sta SCREEN
  // [1] *(SCREEN+1) = main::dy-1>>4 -- _deref_pbuc1=vbuc2 
  // No parenthesis should be added in the ASM because minus (-) has higher precedence than shift (>>)
  lda #dy-1>>4
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

