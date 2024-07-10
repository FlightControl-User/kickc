  // Commodore 64 PRG executable file
.file [name="struct-43.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - struct with internal int array
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  .label OFFSET_STRUCT_POINT_ID = 5
  .label OFFSET_STRUCT_POINT_POS = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = *((unsigned int *)&point1+OFFSET_STRUCT_POINT_ID) -- _deref_pwuc1=_deref_pwuc2 
  lda point1+OFFSET_STRUCT_POINT_ID
  sta SCREEN
  lda point1+OFFSET_STRUCT_POINT_ID+1
  sta SCREEN+1
  // [1] *(SCREEN+1*SIZEOF_UNSIGNED_INT) = *((unsigned int *)&point1+OFFSET_STRUCT_POINT_POS) -- _deref_pwuc1=_deref_pwuc2 
  lda point1+OFFSET_STRUCT_POINT_POS
  sta SCREEN+1*SIZEOF_UNSIGNED_INT
  lda point1+OFFSET_STRUCT_POINT_POS+1
  sta SCREEN+1*SIZEOF_UNSIGNED_INT+1
  // [2] *(SCREEN+2*SIZEOF_UNSIGNED_INT) = *((unsigned int *)&point1+OFFSET_STRUCT_POINT_POS+1*SIZEOF_UNSIGNED_INT) -- _deref_pwuc1=_deref_pwuc2 
  lda point1+OFFSET_STRUCT_POINT_POS+1*SIZEOF_UNSIGNED_INT
  sta SCREEN+2*SIZEOF_UNSIGNED_INT
  lda point1+OFFSET_STRUCT_POINT_POS+1*SIZEOF_UNSIGNED_INT+1
  sta SCREEN+2*SIZEOF_UNSIGNED_INT+1
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  point1: .byte 4
  .word 1, 2, 3

