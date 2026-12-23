  // Commodore 64 PRG executable file
.file [name="struct-17.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - struct containing struct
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
    // [0] *(&main::v) = memset(struct Vector, SIZEOF_STRUCT_VECTOR) -- _deref_pssc1=_memset_vbuc2 
  ldy #SIZEOF_STRUCT_VECTOR
  lda #0
!:
  dey
  sta v,y
  bne !-
  // [1] *((char *)(struct Point *)&main::v) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta.z v
  // [2] *((char *)(struct Point *)&main::v+OFFSET_STRUCT_POINT_Y) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta.z v+OFFSET_STRUCT_POINT_Y
  // [3] *((char *)(struct Point *)&main::v+OFFSET_STRUCT_VECTOR_Q) = 4 -- _deref_pbuc1=vbuc2 
  lda #4
  sta.z v+OFFSET_STRUCT_VECTOR_Q
  // [4] *((char *)(struct Point *)&main::v+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y) = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta.z v+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y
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

