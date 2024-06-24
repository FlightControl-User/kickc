  // Commodore 64 PRG executable file
.file [name="loopsplit.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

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
  // [1] phi main::s#3 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#2 = $64 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #$64
  // main::@1
__b1:
  // [2] main::i#1 = -- main::i#2 -- vbuxx=_dec_vbuxx 
  dex
  // [3] if(main::i#1>0) goto main::@2 -- vbuxx_gt_0_then_la1 
  cpx #0
  bne __b2
  // main::@3
  // [4] *main::SCREEN = main::s#3 -- _deref_pbuc1=vbuyy 
  sty SCREEN
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] if(main::i#1>=$32+1) goto main::@4 -- vbuxx_ge_vbuc1_then_la1 
  cpx #$32+1
  bcs __b4
  // main::@5
  // [7] main::s#2 = -- main::s#3 -- vbuyy=_dec_vbuyy 
  dey
  // [1] phi from main::@4 main::@5 to main::@1 [phi:main::@4/main::@5->main::@1]
  // [1] phi main::s#3 = main::s#1 [phi:main::@4/main::@5->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@4/main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [8] main::s#1 = ++ main::s#3 -- vbuyy=_inc_vbuyy 
  iny
  jmp __b1
}

    // File Data Internal or Ignore

