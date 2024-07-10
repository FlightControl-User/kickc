  // Commodore 64 PRG executable file
.file [name="mem-alignment.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that memory alignment of arrays work
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] bs[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta bs,x
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::i#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [5] phi main::i1#2 = 0 [phi:main::@1->main::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // [5] phi main::j#2 = $ff [phi:main::@1->main::@2#1] -- vbuxx=vbuc1 
  ldx #$ff
  // [5] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [5] phi main::i1#2 = main::i1#1 [phi:main::@2->main::@2#0] -- register_copy 
  // [5] phi main::j#2 = main::j#1 [phi:main::@2->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [6] main::cs[main::i1#2] = bs[main::j#2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda bs,x
  sta cs,y
  // [7] main::j#1 = -- main::j#2 -- vbuxx=_dec_vbuxx 
  dex
  // [8] main::i1#1 = ++ main::i1#2 -- vbuyy=_inc_vbuyy 
  iny
  // [9] if(main::i1#1!=0) goto main::@2 -- vbuyy_neq_0_then_la1 
  cpy #0
  bne __b2
  // main::@return
  // [10] return 
  rts
.segment Data
  .align $100
  cs: .fill $100, 0
}

    // File Data Internal or Ignore
.segment Data
  .align $100
  bs: .fill $100, 0

