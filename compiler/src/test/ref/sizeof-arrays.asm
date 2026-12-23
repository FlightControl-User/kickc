  // Commodore 64 PRG executable file
.file [name="sizeof-arrays.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the sizeof() operator on arrays
  // Global constants and variables

    // constants
  .label SIZEOF_CHAR = 1
  .label SIZEOF_UNSIGNED_INT = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const sz = 7

    // variables

    // [0] *SCREEN = '0'+3*SIZEOF_CHAR/SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+3*SIZEOF_CHAR/SIZEOF_CHAR
  sta SCREEN
  // [1] *(SCREEN+1) = '0'+3*SIZEOF_UNSIGNED_INT/SIZEOF_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+3*SIZEOF_UNSIGNED_INT/SIZEOF_UNSIGNED_INT
  sta SCREEN+1
  // [2] *(SCREEN+2) = '0'+main::sz+2*SIZEOF_CHAR/SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+(sz+2)*SIZEOF_CHAR/SIZEOF_CHAR
  sta SCREEN+2
  // [3] *(SCREEN+3) = '0'+4*SIZEOF_UNSIGNED_INT/SIZEOF_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+4*SIZEOF_UNSIGNED_INT/SIZEOF_UNSIGNED_INT
  sta SCREEN+3
  // [4] *(SCREEN+4) = '0'+8*SIZEOF_CHAR/SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+8*SIZEOF_CHAR/SIZEOF_CHAR
  sta SCREEN+4
  // [5] *(SCREEN+5) = '0'+4*SIZEOF_CHAR/SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+4*SIZEOF_CHAR/SIZEOF_CHAR
  sta SCREEN+5
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

