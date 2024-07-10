  // Commodore 64 PRG executable file
.file [name="cstyle-decl-var.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declarations of variables without definition
  // Global constants and variables

    // constants
  // The actual declarations
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// And a little code using them
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = 'c' -- _deref_pbuc1=vbuc2 
  lda #'c'
  sta SCREEN
  // [1] *(SCREEN+1) = 'm' -- _deref_pbuc1=vbuc2 
  lda #'m'
  sta SCREEN+1
  // [2] *(SCREEN+2) = 'l' -- _deref_pbuc1=vbuc2 
  lda #'l'
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

