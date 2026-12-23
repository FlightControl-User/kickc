  // Commodore 64 PRG executable file
.file [name="immzero.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that immediate zero values are reused - even when assigning to words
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

  .label w = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::j#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::w#2 = 0 [phi:main->main::@1#1] -- vwuz1=vwuc1 
  txa
  sta.z w
  sta.z w+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::j#2 = main::j#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::w#2 = main::w#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::w#1 = main::w#2 + main::j#2 -- vwuz1=vwuz1_plus_vbuxx 
  txa
  clc
  adc.z w
  sta.z w
  bcc !+
  inc.z w+1
!:
  // [3] main::j#1 = ++ main::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::j#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

