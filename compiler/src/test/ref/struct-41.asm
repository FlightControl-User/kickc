  // Commodore 64 PRG executable file
.file [name="struct-41.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with Unwound behavior - struct containing struct copying
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label OFFSET_STRUCT_VECTOR_Q = 2
  .label SIZEOF_STRUCT_POINT = 2
  .label SIZEOF_STRUCT_VECTOR = 4
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const v1_p_x = 2
  .const v1_p_y = 3
  .const v1_q_x = 4
  .const v1_q_y = 5
  .const v5_q_x = 8
  .const v5_q_y = 9

    // variables

  .label v2 = 2
  .label v3 = 6
  .label v4 = $a
    // [0] *((char *)(struct Point *)&main::v2) = main::v1_p_x -- _deref_pbuc1=vbuc2 
  lda #v1_p_x
  sta.z v2
  // [1] *((char *)(struct Point *)&main::v2+OFFSET_STRUCT_POINT_Y) = main::v1_p_y -- _deref_pbuc1=vbuc2 
  lda #v1_p_y
  sta.z v2+OFFSET_STRUCT_POINT_Y
  // [2] *((char *)(struct Point *)&main::v2+OFFSET_STRUCT_VECTOR_Q) = main::v1_q_x -- _deref_pbuc1=vbuc2 
  lda #v1_q_x
  sta.z v2+OFFSET_STRUCT_VECTOR_Q
  // [3] *((char *)(struct Point *)&main::v2+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y) = main::v1_q_y -- _deref_pbuc1=vbuc2 
  lda #v1_q_y
  sta.z v2+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y
  // [4] *((struct Point *)&main::v3) = memcpy(*((struct Point *)&main::v2), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda v2-1,y
  sta v3-1,y
  dey
  bne !-
  // [5] *((struct Point *)&main::v3+OFFSET_STRUCT_VECTOR_Q) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta v3+OFFSET_STRUCT_VECTOR_Q-1,y
  dey
  bne !-
  // [6] *(&main::v4) = memcpy(*(&main::v3), struct Vector, SIZEOF_STRUCT_VECTOR) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_VECTOR
!:
  lda v3-1,y
  sta v4-1,y
  dey
  bne !-
  // [7] main::v5_p_x#0 = *((char *)(struct Point *)&main::v4) -- vbuyy=_deref_pbuc1 
  ldy.z v4
  // [8] main::v5_p_y#0 = *((char *)(struct Point *)&main::v4+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx.z v4+OFFSET_STRUCT_POINT_Y
  // [9] *SCREEN = main::v1_p_x -- _deref_pbuc1=vbuc2 
  lda #v1_p_x
  sta SCREEN
  // [10] *(SCREEN+1) = main::v1_p_y -- _deref_pbuc1=vbuc2 
  lda #v1_p_y
  sta SCREEN+1
  // [11] *(SCREEN+2) = main::v1_q_x -- _deref_pbuc1=vbuc2 
  lda #v1_q_x
  sta SCREEN+2
  // [12] *(SCREEN+3) = main::v1_q_y -- _deref_pbuc1=vbuc2 
  lda #v1_q_y
  sta SCREEN+3
  // [13] *(SCREEN+4) = *((char *)(struct Point *)&main::v2) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v2
  sta SCREEN+4
  // [14] *(SCREEN+5) = *((char *)(struct Point *)&main::v2+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v2+OFFSET_STRUCT_POINT_Y
  sta SCREEN+5
  // [15] *(SCREEN+6) = *((char *)(struct Point *)&main::v2+OFFSET_STRUCT_VECTOR_Q) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v2+OFFSET_STRUCT_VECTOR_Q
  sta SCREEN+6
  // [16] *(SCREEN+7) = *((char *)(struct Point *)&main::v2+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v2+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y
  sta SCREEN+7
  // [17] *(SCREEN+8) = *((char *)(struct Point *)&main::v3) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v3
  sta SCREEN+8
  // [18] *(SCREEN+9) = *((char *)(struct Point *)&main::v3+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v3+OFFSET_STRUCT_POINT_Y
  sta SCREEN+9
  // [19] *(SCREEN+$a) = *((char *)(struct Point *)&main::v3+OFFSET_STRUCT_VECTOR_Q) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v3+OFFSET_STRUCT_VECTOR_Q
  sta SCREEN+$a
  // [20] *(SCREEN+$b) = *((char *)(struct Point *)&main::v3+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v3+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y
  sta SCREEN+$b
  // [21] *(SCREEN+$c) = *((char *)(struct Point *)&main::v4) -- _deref_pbuc1=_deref_pbuc2 
  tya
  sta SCREEN+$c
  // [22] *(SCREEN+$d) = *((char *)(struct Point *)&main::v4+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  txa
  sta SCREEN+$d
  // [23] *(SCREEN+$e) = *((char *)(struct Point *)&main::v4+OFFSET_STRUCT_VECTOR_Q) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v4+OFFSET_STRUCT_VECTOR_Q
  sta SCREEN+$e
  // [24] *(SCREEN+$f) = *((char *)(struct Point *)&main::v4+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z v4+OFFSET_STRUCT_VECTOR_Q+OFFSET_STRUCT_POINT_Y
  sta SCREEN+$f
  // [25] *(SCREEN+$10) = main::v5_p_x#0 -- _deref_pbuc1=vbuyy 
  sty SCREEN+$10
  // [26] *(SCREEN+$11) = main::v5_p_y#0 -- _deref_pbuc1=vbuxx 
  stx SCREEN+$11
  // [27] *(SCREEN+$12) = main::v5_q_x -- _deref_pbuc1=vbuc2 
  lda #v5_q_x
  sta SCREEN+$12
  // [28] *(SCREEN+$13) = main::v5_q_y -- _deref_pbuc1=vbuc2 
  lda #v5_q_y
  sta SCREEN+$13
  // main::@return
  // [29] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 6, 7

