  // Commodore 64 PRG executable file
.file [name="struct-ptr-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct -  variable array access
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

  .label i1 = 2
  .label i = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = 2 + main::i#2 -- vbuxx=vbuc1_plus_vbuz1 
  lax.z i
  axs #-[2]
  // [3] main::$5 = main::i#2 << 1 -- vbuyy=vbuz1_rol_1 
  lda.z i
  asl
  tay
  // [4] ((char *)points)[main::$5] = main::$0 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta points,y
  // [5] main::$1 = 3 + main::i#2 -- vbuaa=vbuc1_plus_vbuz1 
  lda #3
  clc
  adc.z i
  // [6] ((char *)points+OFFSET_STRUCT_POINT_Y)[main::$5] = main::$1 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta points+OFFSET_STRUCT_POINT_Y,y
  // [7] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [8] if(main::i#1!=2) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #2
  cmp.z i
  bne __b1
  // [9] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [9] phi main::idx#4 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [9] phi main::i1#2 = 0 [phi:main::@1->main::@2#1] -- vbuz1=vbuc1 
  txa
  sta.z i1
  // [9] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [9] phi main::idx#4 = main::idx#3 [phi:main::@2->main::@2#0] -- register_copy 
  // [9] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [10] main::$7 = main::i1#2 << 1 -- vbuyy=vbuz1_rol_1 
  lda.z i1
  asl
  tay
  // [11] main::SCREEN[main::idx#4] = ((char *)points)[main::$7] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda points,y
  sta SCREEN,x
  // [12] main::idx#1 = ++ main::idx#4 -- vbuxx=_inc_vbuxx 
  inx
  // [13] main::SCREEN[main::idx#1] = ((char *)points+OFFSET_STRUCT_POINT_Y)[main::$7] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda points+OFFSET_STRUCT_POINT_Y,y
  sta SCREEN,x
  // [14] main::idx#2 = ++ main::idx#1 -- vbuxx=_inc_vbuxx 
  inx
  // [15] main::SCREEN[main::idx#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [16] main::idx#3 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [17] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [18] if(main::i1#1!=2) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #2
  cmp.z i1
  bne __b2
  // main::@return
  // [19] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*2, 0

