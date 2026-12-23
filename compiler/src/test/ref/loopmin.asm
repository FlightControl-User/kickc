  // Commodore 64 PRG executable file
.file [name="loopmin.prg", type="prg", segments="Program"]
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

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::s#2 = 0 [phi:main->main::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [1] phi main::i#2 = $a [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #$a
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::s#2 = main::s#4 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#2<5+1) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5+1
  bcc __b2
  // main::@3
  // [3] main::s#1 = main::s#2 + main::i#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [4] phi from main::@1 main::@3 to main::@2 [phi:main::@1/main::@3->main::@2]
  // [4] phi main::s#4 = main::s#2 [phi:main::@1/main::@3->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [5] main::i#1 = -- main::i#2 -- vbuxx=_dec_vbuxx 
  dex
  // [6] if(main::i#1>0) goto main::@1 -- vbuxx_gt_0_then_la1 
  cpx #0
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

