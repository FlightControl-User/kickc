  // Commodore 64 PRG executable file
.file [name="initializer-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates initializing an array of structs
// Array of structs containing words
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label idx = 2
  .label main__4 = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#4 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  tax
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::idx#4 = main::idx#3 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$6 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [3] main::$4 = main::$6 + main::i#2 -- vbuz1=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  sta.z main__4
  // [4] main::SCREEN[main::idx#4] = ((char *)points)[main::$4] -- pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuz2 
  tay
  lda points,y
  ldy.z idx
  sta SCREEN,y
  // [5] main::idx#1 = ++ main::idx#4 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [6] main::$0 = byte0  ((int *)points+OFFSET_STRUCT_POINT_Y)[main::$4] -- vbuaa=_byte0_pwsc1_derefidx_vbuz1 
  ldy.z main__4
  lda points+OFFSET_STRUCT_POINT_Y,y
  // [7] main::SCREEN[main::idx#1] = main::$0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z idx
  sta SCREEN,y
  // [8] main::idx#2 = ++ main::idx#1 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [9] main::$1 = byte1  ((int *)points+OFFSET_STRUCT_POINT_Y)[main::$4] -- vbuaa=_byte1_pwsc1_derefidx_vbuz1 
  ldy.z main__4
  lda points+OFFSET_STRUCT_POINT_Y+1,y
  // [10] main::SCREEN[main::idx#2] = main::$1 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z idx
  sta SCREEN,y
  // [11] main::idx#3 = ++ main::idx#2 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [12] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [13] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .byte 1
  .word 2
  .byte 3
  .word 4
  .byte 5
  .word 6

