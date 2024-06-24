  // Commodore 64 PRG executable file
.file [name="struct-38.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Complex C-struct - copying a sub-struct with 2-byte members from C-standard layout to Unwound layout
  // Global constants and variables

    // constants
  .label MOVE_TO = 0
  .label SPLINE_TO = 1
  .label OFFSET_STRUCT_SEGMENT_TO = 1
  .label OFFSET_STRUCT_SPLINEVECTOR16_Y = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label to_x = 2
  .label to_y = 4
  .label j = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::j#3 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  tax
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::j#3 = main::j#2 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$4 = main::i#2 << 3 -- vbuaa=vbuxx_rol_3 
  txa
  asl
  asl
  asl
  // [3] main::$1 = main::$4 + main::i#2 -- vbuyy=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  tay
  // [4] main::to_x#0 = ((int *)(struct SplineVector16 *)letter_c+OFFSET_STRUCT_SEGMENT_TO)[main::$1] -- vwsz1=pwsc1_derefidx_vbuyy 
  lda letter_c+OFFSET_STRUCT_SEGMENT_TO,y
  sta.z to_x
  lda letter_c+OFFSET_STRUCT_SEGMENT_TO+1,y
  sta.z to_x+1
  // [5] main::to_y#0 = ((int *)(struct SplineVector16 *)letter_c+OFFSET_STRUCT_SEGMENT_TO+OFFSET_STRUCT_SPLINEVECTOR16_Y)[main::$1] -- vwsz1=pwsc1_derefidx_vbuyy 
  lda letter_c+OFFSET_STRUCT_SEGMENT_TO+OFFSET_STRUCT_SPLINEVECTOR16_Y,y
  sta.z to_y
  lda letter_c+OFFSET_STRUCT_SEGMENT_TO+OFFSET_STRUCT_SPLINEVECTOR16_Y+1,y
  sta.z to_y+1
  // [6] main::$2 = main::j#3 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z j
  asl
  // [7] SCREEN[main::$2] = main::to_x#0 -- pwsc1_derefidx_vbuaa=vwsz1 
  tay
  lda.z to_x
  sta SCREEN,y
  lda.z to_x+1
  sta SCREEN+1,y
  // [8] main::j#1 = ++ main::j#3 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [9] main::$3 = main::j#1 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z j
  asl
  // [10] SCREEN[main::$3] = main::to_y#0 -- pwsc1_derefidx_vbuaa=vwsz1 
  tay
  lda.z to_y
  sta SCREEN,y
  lda.z to_y+1
  sta SCREEN+1,y
  // [11] main::j#2 = ++ main::j#1 -- vbuz1=_inc_vbuz1 
  inc.z j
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
  // True type letter c
  letter_c: .byte MOVE_TO
  .word 'a', 'b', 0, 0
  .byte SPLINE_TO
  .word 'c', 'd', $67, $a9
  .byte SPLINE_TO
  .word 'e', 'f', $4b, $c3

