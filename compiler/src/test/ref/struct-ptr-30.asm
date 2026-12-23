  // Commodore 64 PRG executable file
.file [name="struct-ptr-30.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a struct array initialized with to few members (zero-filled for the rest)
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SIZEOF_STRUCT_POINT = 3
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 5
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi idx#16 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  sta.z i
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi idx#16 = idx#13 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$3 = main::i#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [3] main::$2 = main::$3 + main::i#2 -- vbuyy=vbuaa_plus_vbuz1 
  clc
  adc.z i
  tay
  // [4] print::p_x#0 = ((char *)points)[main::$2] -- vbuxx=pbuc1_derefidx_vbuyy 
  ldx points,y
  // [5] print::p_y#0 = ((int *)points+OFFSET_STRUCT_POINT_Y)[main::$2] -- vwsz1=pwsc1_derefidx_vbuyy 
  lda points+OFFSET_STRUCT_POINT_Y,y
  sta.z print.p_y
  lda points+OFFSET_STRUCT_POINT_Y+1,y
  sta.z print.p_y+1
  // [6] call print
  jsr print
  // main::@2
  // [7] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [8] if(main::i#1!=4) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #4
  cmp.z i
  bne __b1
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__register(X) char p_x, __zp(3) int p_y)
print: {

    // constants

    // variables

  .label p_y = 3
    // [10] SCREEN[idx#16] = print::p_x#0 -- pbuc1_derefidx_vbuz1=vbuxx 
  ldy.z idx
  txa
  sta SCREEN,y
  // [11] idx#2 = ++ idx#16 -- vbuxx=_inc_vbuz1 
  ldx.z idx
  inx
  // [12] print::$0 = byte0  print::p_y#0 -- vbuaa=_byte0_vwsz1 
  lda.z p_y
  // [13] SCREEN[idx#2] = print::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [14] idx#3 = ++ idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [15] print::$1 = byte1  print::p_y#0 -- vbuaa=_byte1_vwsz1 
  lda.z p_y+1
  // [16] SCREEN[idx#3] = print::$1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [17] idx#4 = ++ idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [18] SCREEN[idx#4] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [19] idx#13 = ++ idx#4 -- vbuz1=_inc_vbuxx 
  inx
  stx.z idx
  // print::@return
  // [20] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .byte 1
  .word $83f
  .byte 3
  .word $107e
  .fill SIZEOF_STRUCT_POINT, 0
  .fill SIZEOF_STRUCT_POINT, 0

