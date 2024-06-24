  // Commodore 64 PRG executable file
.file [name="sizeof-noparen.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the sizeof operator without parenthesis
  // Global constants and variables

    // constants
  .label SIZEOF_CHAR = 1
  .label SIZEOF_INT = 2
  .label SIZEOF_NUMBER = -1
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
  // [2] *(SCREEN+2) = '0'+SIZEOF_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_INT
  sta SCREEN+2
  // [3] *(SCREEN+3) = '0'+SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_CHAR
  sta SCREEN+3
  // [4] *(SCREEN+4) = '0'+SIZEOF_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_INT
  sta SCREEN+4
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

