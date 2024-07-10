  // Commodore 64 PRG executable file
.file [name="preprocessor-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the preprocessor
// #define and #undef - expected output on screen is xa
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
  .const a = 'a'

    // variables

    // [0] *SCREEN = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN
  // [1] *(SCREEN+1) = main::a -- _deref_pbuc1=vbuc2 
  lda #a
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

