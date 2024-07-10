  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// struct array with 8bit index
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_BALL_VEL = 1
  .label OFFSET_STRUCT_BALL_SYM = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@1
__b1:
  // [2] if(main::i#2<$19) goto main::@2 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$19
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$4 = main::i#2 << 1 -- vbuaa=vbuyy_rol_1 
  tya
  asl
  // [5] main::$2 = main::$4 + main::i#2 -- vbuxx=vbuaa_plus_vbuyy 
  sty.z $ff
  clc
  adc.z $ff
  tax
  // [6] ((char *)balls)[main::$2] = ((char *)balls)[main::$2] + ((char *)balls+OFFSET_STRUCT_BALL_VEL)[main::$2] -- pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_pbuc2_derefidx_vbuxx 
  lda balls,x
  clc
  adc balls+OFFSET_STRUCT_BALL_VEL,x
  sta balls,x
  // [7] ((char *)balls+OFFSET_STRUCT_BALL_VEL)[main::$2] = ((char *)balls+OFFSET_STRUCT_BALL_VEL)[main::$2] + $a -- pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_vbuc2 
  lda #$a
  clc
  adc balls+OFFSET_STRUCT_BALL_VEL,x
  sta balls+OFFSET_STRUCT_BALL_VEL,x
  // [8] ((char *)balls+OFFSET_STRUCT_BALL_SYM)[main::$2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta balls+OFFSET_STRUCT_BALL_SYM,x
  // [9] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  balls: .fill 3*$19, 0

