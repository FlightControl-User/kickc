  // Commodore 64 PRG executable file
.file [name="sizeof-expr.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the sizeof() operator on values/expressions
  // Global constants and variables

    // constants
  .label SIZEOF_CHAR = 1
  .label SIZEOF_NUMBER = -1
  .label SIZEOF_UNSIGNED_INT = 2
  .label SIZEOF_POINTER = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = '0'+SIZEOF_NUMBER -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_NUMBER
  sta SCREEN
  // [1] *(SCREEN+1) = '0'+SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_CHAR
  sta SCREEN+1
  // [2] *(SCREEN+2) = '0'+SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  sta SCREEN+2
  // [3] *(SCREEN+3) = '0'+SIZEOF_NUMBER -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_NUMBER
  sta SCREEN+3
  // [4] *(SCREEN+5) = '0'+SIZEOF_NUMBER -- _deref_pbuc1=vbuc2 
  sta SCREEN+5
  // [5] *(SCREEN+6) = '0'+SIZEOF_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_UNSIGNED_INT
  sta SCREEN+6
  // [6] *(SCREEN+8) = '0'+SIZEOF_POINTER -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_POINTER
  sta SCREEN+8
  // [7] *(SCREEN+9) = '0'+SIZEOF_POINTER -- _deref_pbuc1=vbuc2 
  sta SCREEN+9
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

