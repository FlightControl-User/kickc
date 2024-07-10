  // Commodore 64 PRG executable file
.file [name="preprocessor-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the preprocessor
// Test multi-line macro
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
  // [1] *(SCREEN+1) = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN+1
  // [2] *(SCREEN+2) = 'x' -- _deref_pbuc1=vbuc2 
  sta SCREEN+2
  // [3] *(SCREEN+3) = '-' -- _deref_pbuc1=vbuc2 
  lda #'-'
  sta SCREEN+3
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

