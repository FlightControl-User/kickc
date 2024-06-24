  // Commodore 64 PRG executable file
.file [name="struct-ptr-11.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct -  array of 3-byte structs (required *3)
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 3
  .label OFFSET_STRUCT_POINT_Y = 1
  .label OFFSET_STRUCT_POINT_Z = 2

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
  .label main__0 = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = - (signed char)main::i#2 -- vbsz1=_neg_vbsxx 
  txa
  eor #$ff
  clc
  adc #1
  sta.z main__0
  // [3] main::$5 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [4] main::$3 = main::$5 + main::i#2 -- vbuyy=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  tay
  // [5] ((signed char *)points)[main::$3] = (signed char)main::i#2 -- pbsc1_derefidx_vbuyy=vbsxx 
  txa
  sta points,y
  // [6] ((signed char *)points+OFFSET_STRUCT_POINT_Y)[main::$3] = main::$0 -- pbsc1_derefidx_vbuyy=vbsz1 
  lda.z main__0
  sta points+OFFSET_STRUCT_POINT_Y,y
  // [7] ((signed char *)points+OFFSET_STRUCT_POINT_Z)[main::$3] = (signed char)main::i#2 -- pbsc1_derefidx_vbuyy=vbsxx 
  txa
  sta points+OFFSET_STRUCT_POINT_Z,y
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::i#1!=4) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // [10] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [10] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i1
  // [10] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [10] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [11] main::$7 = main::i1#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i1
  asl
  // [12] main::$4 = main::$7 + main::i1#2 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z i1
  // [13] main::SCREEN[main::$4] = memcpy(points[main::$4], struct Point, SIZEOF_STRUCT_POINT) -- pssc1_derefidx_vbuaa=pssc2_derefidx_vbuaa_memcpy_vbuc3 
  ldx #SIZEOF_STRUCT_POINT
  tay
!:
  lda points,y
  sta SCREEN,y
  iny
  dex
  bne !-
  // [14] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [15] if(main::i1#1!=4) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #4
  cmp.z i1
  bne __b2
  // main::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 3*4, 0

