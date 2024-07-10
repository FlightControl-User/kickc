  // Commodore 64 PRG executable file
.file [name="struct-ptr-18.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with passing struct array element as parameter to call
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

  .label i = 3
    // [0] *points = memcpy(*(&$0), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __0-1,y
  sta points-1,y
  dey
  bne !-
  // [1] *(points+1*SIZEOF_STRUCT_POINT) = memcpy(*(&$1), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda __1-1,y
  sta points+1*SIZEOF_STRUCT_POINT-1,y
  dey
  bne !-
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi idx#14 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  txa
  sta.z i
  // [2] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [2] phi idx#14 = idx#11 [phi:main::@2->main::@1#0] -- register_copy 
  // [2] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [3] main::$4 = main::i#2 << 1 -- vbuyy=vbuz1_rol_1 
  lda.z i
  asl
  tay
  // [4] print::p_x#0 = ((char *)points)[main::$4] -- vbuz1=pbuc1_derefidx_vbuyy 
  lda points,y
  sta.z print.p_x
  // [5] print::p_y#0 = ((char *)points+OFFSET_STRUCT_POINT_Y)[main::$4] -- vbuyy=pbuc1_derefidx_vbuyy 
  lda points+OFFSET_STRUCT_POINT_Y,y
  tay
  // [6] call print
  jsr print
  // main::@2
  // [7] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [8] if(main::i#1!=2) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #2
  cmp.z i
  bne __b1
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char p_x, __register(Y) char p_y)
print: {

    // constants

    // variables

  .label p_x = 2
    // [10] SCREEN[idx#14] = print::p_x#0 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z p_x
  sta SCREEN,x
  // [11] idx#2 = ++ idx#14 -- vbuxx=_inc_vbuxx 
  inx
  // [12] SCREEN[idx#2] = print::p_y#0 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta SCREEN,x
  // [13] idx#11 = ++ idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // print::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*2, 0
.segment Data
  __0: .byte 1, 2
.segment Data
  __1: .byte 3, 4

