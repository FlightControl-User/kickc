  // Commodore 64 PRG executable file
.file [name="struct-ptr-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - array of struct - near pointer math indexing
  // Global constants and variables

    // constants
  .label OFFS_Y = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$2 = main::i#2 << 1 -- vbuyy=vbuxx_rol_1 
  txa
  asl
  tay
  // [3] ((char *)points)[main::$2] = main::i#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta points,y
  // [4] main::$4 = main::i#2 + 4 -- vbuaa=vbuxx_plus_vbuc1 
  txa
  clc
  adc #4
  // [5] ((char *)points+OFFS_Y)[main::$2] = main::$4 -- pbuc1_derefidx_vbuyy=vbuaa 
  // points[i].x = i;
  sta points+OFFS_Y,y
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::i#1!=4) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // [8] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [8] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // [8] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [8] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [9] main::$8 = main::i1#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [10] main::SCREEN[main::i1#2] = ((char *)points)[main::$8] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda points,x
  sta SCREEN,y
  // [11] (main::SCREEN+$28)[main::i1#2] = ((char *)points+OFFS_Y)[main::$8] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  // SCREEN[i] = points[i].x;
  lda points+OFFS_Y,x
  sta SCREEN+$28,y
  // [12] main::i1#1 = ++ main::i1#2 -- vbuyy=_inc_vbuyy 
  iny
  // [13] if(main::i1#1!=4) goto main::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #4
  bne __b2
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  points: .fill 2*4, 0

