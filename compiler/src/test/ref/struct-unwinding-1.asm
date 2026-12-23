  // Commodore 64 PRG executable file
.file [name="struct-unwinding-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test combining unwind structs with classic structs
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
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
    // [0] *(&main::p1) = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta p1-1,y
  dey
  bne !-
  // [1] *SCREEN = memcpy(*(&main::p1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda p1-1,y
  sta SCREEN-1,y
  dey
  bne !-
  // [2] main::p2_x#0 = *((char *)&main::p1) -- vbuaa=_deref_pbuc1 
  lda.z p1
  // [3] main::p2_y#0 = *((char *)&main::p1+OFFSET_STRUCT_POINT_Y) -- vbuxx=_deref_pbuc1 
  ldx.z p1+OFFSET_STRUCT_POINT_Y
  // [4] *((char *)SCREEN+2*SIZEOF_STRUCT_POINT) = main::p2_x#0 -- _deref_pbuc1=vbuaa 
  sta SCREEN+2*SIZEOF_STRUCT_POINT
  // [5] *((char *)SCREEN+2*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y) = main::p2_y#0 -- _deref_pbuc1=vbuxx 
  stx SCREEN+2*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y
  // [6] *((char *)&main::p1) = 3 -- _deref_pbuc1=vbuc2 
  // Set in classic struct
  lda #3
  sta.z p1
  // [7] *(SCREEN+4*SIZEOF_STRUCT_POINT) = memcpy(*(&main::p1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda p1-1,y
  sta SCREEN+4*SIZEOF_STRUCT_POINT-1,y
  dey
  bne !-
  // [8] *((char *)SCREEN+6*SIZEOF_STRUCT_POINT) = 4 -- _deref_pbuc1=vbuc2 
  lda #4
  sta SCREEN+6*SIZEOF_STRUCT_POINT
  // [9] *((char *)SCREEN+6*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y) = main::p2_y#0 -- _deref_pbuc1=vbuxx 
  stx SCREEN+6*SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y
  // [10] *((char *)&main::p1) = 4 -- _deref_pbuc1=vbuc2 
  sta.z p1
  // [11] *((char *)&main::p1+OFFSET_STRUCT_POINT_Y) = main::p2_y#0 -- _deref_pbuc1=vbuxx 
  stx.z p1+OFFSET_STRUCT_POINT_Y
  // [12] *(SCREEN+8*SIZEOF_STRUCT_POINT) = memcpy(*(&main::p1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda p1-1,y
  sta SCREEN+8*SIZEOF_STRUCT_POINT-1,y
  dey
  bne !-
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 1, 2

