  // Commodore 64 PRG executable file
.file [name="wordexpr.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Expressions based on bytes but resulting in words are as words - eg. b = b + 40*8;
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

  .label b = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::b#2 = 0 [phi:main->main::@1#1] -- vwuz1=vwuc1 
  txa
  sta.z b
  sta.z b+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::b#2 = main::b#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::b#1 = main::b#2 + (unsigned int)$28*8 -- vwuz1=vwuz1_plus_vwuc1 
  lda.z b
  clc
  adc #<$28*8
  sta.z b
  lda.z b+1
  adc #>$28*8
  sta.z b+1
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

