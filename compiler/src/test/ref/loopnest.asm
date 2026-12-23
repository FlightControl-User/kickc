  // Commodore 64 PRG executable file
.file [name="loopnest.prg", type="prg", segments="Program"]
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = $64 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #$64
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] call nest
  // [6] phi from main::@1 to nest [phi:main::@1->nest]
  jsr nest
  // main::@2
  // [3] main::i#1 = -- main::i#2 -- vbuyy=_dec_vbuyy 
  dey
  // [4] if(main::i#1>0) goto main::@1 -- vbuyy_gt_0_then_la1 
  cpy #0
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // nest
// void nest()
nest: {

    // constants

    // variables

    // [7] phi from nest to nest::@1 [phi:nest->nest::@1]
  // [7] phi nest::j#2 = $64 [phi:nest->nest::@1#0] -- vbuxx=vbuc1 
  ldx #$64
  // [7] phi from nest::@1 to nest::@1 [phi:nest::@1->nest::@1]
  // [7] phi nest::j#2 = nest::j#1 [phi:nest::@1->nest::@1#0] -- register_copy 
  // nest::@1
__b1:
  // [8] *SCREEN = nest::j#2 -- _deref_pbuc1=vbuxx 
  stx SCREEN
  // [9] nest::j#1 = -- nest::j#2 -- vbuxx=_dec_vbuxx 
  dex
  // [10] if(nest::j#1>0) goto nest::@1 -- vbuxx_gt_0_then_la1 
  cpx #0
  bne __b1
  // nest::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

