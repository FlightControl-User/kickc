  // Commodore 64 PRG executable file
.file [name="preprocessor-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the preprocessor
// Test #ifdef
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

    // variables

    // [0] *SCREEN = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta SCREEN
  // [1] *(SCREEN+1) = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta SCREEN+1
  // [2] *(SCREEN+2) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

