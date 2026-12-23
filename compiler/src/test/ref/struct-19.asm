  // Commodore 64 PRG executable file
.file [name="struct-19.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - struct containing struct with assignment of sub-struct
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_VECTOR = 4
  .label SIZEOF_STRUCT_POINT = 2
  .label OFFSET_STRUCT_VECTOR_Q = 2
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label p1 = 2
  .label p2 = 4
  .label v = 6
    // [0] *(&main::v) = memset(struct Vector, SIZEOF_STRUCT_VECTOR) -- _deref_pssc1=_memset_vbuc2 
  ldy #SIZEOF_STRUCT_VECTOR
  lda #0
!:
  dey
  sta v,y
  bne !-
  // [1] *(&main::p1) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta p1-1,y
  dey
  bne !-
  // [2] *(&main::p2) = memcpy(*(&$1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __1-1,y
  sta p2-1,y
  dey
  bne !-
  // [3] *((struct Point *)&main::v) = memcpy(*(&main::p1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda p1-1,y
  sta v-1,y
  dey
  bne !-
  // [4] *((struct Point *)&main::v+OFFSET_STRUCT_VECTOR_Q) = memcpy(*(&main::p2), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda p2-1,y
  sta v+OFFSET_STRUCT_VECTOR_Q-1,y
  dey
  bne !-
  // [5] *SCREEN = *((char *)(struct Point *)&main::v) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v
  sta SCREEN
  // [6] *(SCREEN+1) = *((char *)(struct Point *)&main::v+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // [7] *(SCREEN+2) = *((char *)(struct Point *)&main::v+OFFSET_STRUCT_VECTOR_Q) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_VECTOR_Q
  sta SCREEN+2
  // [8] *(SCREEN+3) = *((char *)(struct Point *)&main::v+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y
  sta SCREEN+3
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 2, 3
.segment Data
  __1: .byte 4, 5

