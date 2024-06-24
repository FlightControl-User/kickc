  // Commodore 64 PRG executable file
.file [name="sizeof-types.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the sizeof() operator on types
  // Global constants and variables

    // constants
  .label SIZEOF_CHAR = 1
  .label SIZEOF_SIGNED_CHAR = 1
  .label SIZEOF_BOOL = 1
  .label SIZEOF_UNSIGNED_INT = 2
  .label SIZEOF_INT = 2
  .label SIZEOF_POINTER = 2
  .label SIZEOF_UNSIGNED_LONG = 4
  .label SIZEOF_LONG = 4
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = '0' -- _deref_pbuc1=vbuc2 
  lda #'0'
  sta SCREEN
  // [1] *(SCREEN+2) = '0'+SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_CHAR
  sta SCREEN+2
  // [2] *(SCREEN+3) = '0'+SIZEOF_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_SIGNED_CHAR
  sta SCREEN+3
  // [3] *(SCREEN+4) = '0'+SIZEOF_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_CHAR
  sta SCREEN+4
  // [4] *(SCREEN+5) = '0'+SIZEOF_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_SIGNED_CHAR
  sta SCREEN+5
  // [5] *(SCREEN+6) = '0'+SIZEOF_BOOL -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_BOOL
  sta SCREEN+6
  // [6] *(SCREEN+8) = '0'+SIZEOF_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_UNSIGNED_INT
  sta SCREEN+8
  // [7] *(SCREEN+9) = '0'+SIZEOF_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_INT
  sta SCREEN+9
  // [8] *(SCREEN+$a) = '0'+SIZEOF_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_UNSIGNED_INT
  sta SCREEN+$a
  // [9] *(SCREEN+$b) = '0'+SIZEOF_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_INT
  sta SCREEN+$b
  // [10] *(SCREEN+$c) = '0'+SIZEOF_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_UNSIGNED_INT
  sta SCREEN+$c
  // [11] *(SCREEN+$d) = '0'+SIZEOF_INT -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_INT
  sta SCREEN+$d
  // [12] *(SCREEN+$f) = '0'+SIZEOF_POINTER -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_POINTER
  sta SCREEN+$f
  // [13] *(SCREEN+$10) = '0'+SIZEOF_POINTER -- _deref_pbuc1=vbuc2 
  sta SCREEN+$10
  // [14] *(SCREEN+$11) = '0'+SIZEOF_POINTER -- _deref_pbuc1=vbuc2 
  sta SCREEN+$11
  // [15] *(SCREEN+$12) = '0'+SIZEOF_POINTER -- _deref_pbuc1=vbuc2 
  sta SCREEN+$12
  // [16] *(SCREEN+$14) = '0'+SIZEOF_UNSIGNED_LONG -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_UNSIGNED_LONG
  sta SCREEN+$14
  // [17] *(SCREEN+$15) = '0'+SIZEOF_LONG -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_LONG
  sta SCREEN+$15
  // [18] *(SCREEN+$16) = '0'+SIZEOF_UNSIGNED_LONG -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_UNSIGNED_LONG
  sta SCREEN+$16
  // [19] *(SCREEN+$17) = '0'+SIZEOF_LONG -- _deref_pbuc1=vbuc2 
  lda #'0'+SIZEOF_LONG
  sta SCREEN+$17
  // main::@return
  // [20] return 
  rts
}

    // File Data Internal or Ignore

