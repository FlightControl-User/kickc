  // Commodore 64 PRG executable file
.file [name="struct-18.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - struct containing struct with initializer
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_VECTOR = 4
  .label OFFSET_STRUCT_POINT_Y = 1
  .label OFFSET_STRUCT_VECTOR_Q = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label v = 2
    // [0] *(&main::v) = memcpy(*(&$0), struct Vector, SIZEOF_STRUCT_VECTOR) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_VECTOR
!:
  lda __0-1,y
  sta v-1,y
  dey
  bne !-
  // [1] *SCREEN = *((char *)(struct Point *)&main::v) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v
  sta SCREEN
  // [2] *(SCREEN+1) = *((char *)(struct Point *)&main::v+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // [3] *(SCREEN+2) = *((char *)(struct Point *)&main::v+OFFSET_STRUCT_VECTOR_Q) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_VECTOR_Q
  sta SCREEN+2
  // [4] *(SCREEN+3) = *((char *)(struct Point *)&main::v+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y
  sta SCREEN+3
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 2, 3, 4, 5

