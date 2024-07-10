  // Commodore 64 PRG executable file
.file [name="struct-37.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Complex C-struct - copying a sub-struct from C-standard layout to Unwound layout
  // Global constants and variables

    // constants
  .label MOVE_TO = 0
  .label SPLINE_TO = 1
  .label OFFSET_STRUCT_SEGMENT_TO = 1
  .label OFFSET_STRUCT_SPLINEVECTOR16_Y = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label j = 2
  .label to_x = 3
  .label to_y = 4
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
  // [2] main::$2 = main::i#2 << 2 -- vbuaa=vbuxx_rol_2 
  txa
  asl
  asl
  // [3] main::$1 = main::$2 + main::i#2 -- vbuyy=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  tay
  // [4] main::to_x#0 = ((char *)(struct SplineVector16 *)letter_c+OFFSET_STRUCT_SEGMENT_TO)[main::$1] -- vbuz1=pbuc1_derefidx_vbuyy 
  lda letter_c+OFFSET_STRUCT_SEGMENT_TO,y
  sta.z to_x
  // [5] main::to_y#0 = ((char *)(struct SplineVector16 *)letter_c+OFFSET_STRUCT_SEGMENT_TO+OFFSET_STRUCT_SPLINEVECTOR16_Y)[main::$1] -- vbuz1=pbuc1_derefidx_vbuyy 
  lda letter_c+OFFSET_STRUCT_SEGMENT_TO+OFFSET_STRUCT_SPLINEVECTOR16_Y,y
  sta.z to_y
  // [6] SCREEN[main::j#3] = main::to_x#0 -- pbuc1_derefidx_vbuz1=vbuz2 
  lda.z to_x
  ldy.z j
  sta SCREEN,y
  // [7] main::j#1 = ++ main::j#3 -- vbuyy=_inc_vbuz1 
  iny
  // [8] SCREEN[main::j#1] = main::to_y#0 -- pbuc1_derefidx_vbuyy=vbuz1 
  lda.z to_y
  sta SCREEN,y
  // [9] main::j#2 = ++ main::j#1 -- vbuz1=_inc_vbuyy 
  iny
  sty.z j
  // [10] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] if(main::i#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // True type letter c
  letter_c: .byte MOVE_TO, 'a', 'b', 0, 0, SPLINE_TO, 'c', 'd', $67, $a9, SPLINE_TO, 'e', 'f', $4b, $c3

