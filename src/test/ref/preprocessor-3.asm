  // Commodore 64 PRG executable file
.file [name="preprocessor-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the preprocessor
// #define inside an #included file
  // Global constants and variables

    // constants
  // Test the preprocessor
  // #define inside an #included file
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = '*' -- _deref_pbuc1=vbuc2 
  lda #'*'
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

