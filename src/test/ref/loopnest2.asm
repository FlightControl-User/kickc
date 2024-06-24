  // Commodore 64 PRG executable file
.file [name="loopnest2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 3
  .label j = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#5 = $64 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #$64
  sta.z i
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#5 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::j#2 = $64 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #$64
  sta.z j
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::j#2 = main::j#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] call nest1
  // [9] phi from main::@2 to nest1 [phi:main::@2->nest1]
  jsr nest1
  // main::@4
  // [4] main::j#1 = -- main::j#2 -- vbuz1=_dec_vbuz1 
  dec.z j
  // [5] if(main::j#1>0) goto main::@2 -- vbuz1_gt_0_then_la1 
  lda.z j
  bne __b2
  // main::@3
  // [6] main::i#1 = -- main::i#5 -- vbuz1=_dec_vbuz1 
  dec.z i
  // [7] if(main::i#1>0) goto main::@1 -- vbuz1_gt_0_then_la1 
  lda.z i
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // nest1
// void nest1()
nest1: {

    // constants

    // variables

  .label i = 2
    // [10] phi from nest1 to nest1::@1 [phi:nest1->nest1::@1]
  // [10] phi nest1::i#5 = $64 [phi:nest1->nest1::@1#0] -- vbuz1=vbuc1 
  lda #$64
  sta.z i
  // [10] phi from nest1::@3 to nest1::@1 [phi:nest1::@3->nest1::@1]
  // [10] phi nest1::i#5 = nest1::i#1 [phi:nest1::@3->nest1::@1#0] -- register_copy 
  // nest1::@1
__b1:
  // [11] phi from nest1::@1 to nest1::@2 [phi:nest1::@1->nest1::@2]
  // [11] phi nest1::j#2 = $64 [phi:nest1::@1->nest1::@2#0] -- vbuaa=vbuc1 
  lda #$64
  // [11] phi from nest1::@4 to nest1::@2 [phi:nest1::@4->nest1::@2]
  // [11] phi nest1::j#2 = nest1::j#1 [phi:nest1::@4->nest1::@2#0] -- register_copy 
  // nest1::@2
__b2:
  // [12] call nest2
  // [18] phi from nest1::@2 to nest2 [phi:nest1::@2->nest2]
  jsr nest2
  // nest1::@4
  // [13] nest1::j#1 = -- nest1::j#2 -- vbuaa=_dec_vbuaa 
  sec
  sbc #1
  // [14] if(nest1::j#1>0) goto nest1::@2 -- vbuaa_gt_0_then_la1 
  cmp #0
  bne __b2
  // nest1::@3
  // [15] nest1::i#1 = -- nest1::i#5 -- vbuz1=_dec_vbuz1 
  dec.z i
  // [16] if(nest1::i#1>0) goto nest1::@1 -- vbuz1_gt_0_then_la1 
  lda.z i
  bne __b1
  // nest1::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // nest2
// void nest2()
nest2: {

    // constants

    // variables

    // [19] phi from nest2 to nest2::@1 [phi:nest2->nest2::@1]
  // [19] phi nest2::i#4 = $64 [phi:nest2->nest2::@1#0] -- vbuxx=vbuc1 
  ldx #$64
  // [19] phi from nest2::@3 to nest2::@1 [phi:nest2::@3->nest2::@1]
  // [19] phi nest2::i#4 = nest2::i#1 [phi:nest2::@3->nest2::@1#0] -- register_copy 
  // nest2::@1
__b1:
  // [20] phi from nest2::@1 to nest2::@2 [phi:nest2::@1->nest2::@2]
  // [20] phi nest2::j#2 = $64 [phi:nest2::@1->nest2::@2#0] -- vbuyy=vbuc1 
  ldy #$64
  // [20] phi from nest2::@2 to nest2::@2 [phi:nest2::@2->nest2::@2]
  // [20] phi nest2::j#2 = nest2::j#1 [phi:nest2::@2->nest2::@2#0] -- register_copy 
  // nest2::@2
__b2:
  // [21] *SCREEN = nest2::j#2 -- _deref_pbuc1=vbuyy 
  sty SCREEN
  // [22] nest2::j#1 = -- nest2::j#2 -- vbuyy=_dec_vbuyy 
  dey
  // [23] if(nest2::j#1>0) goto nest2::@2 -- vbuyy_gt_0_then_la1 
  cpy #0
  bne __b2
  // nest2::@3
  // [24] nest2::i#1 = -- nest2::i#4 -- vbuxx=_dec_vbuxx 
  dex
  // [25] if(nest2::i#1>0) goto nest2::@1 -- vbuxx_gt_0_then_la1 
  cpx #0
  bne __b1
  // nest2::@return
  // [26] return 
  rts
}

    // File Data Internal or Ignore

