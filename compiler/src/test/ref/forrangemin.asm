  // Commodore 64 PRG executable file
.file [name="forrangemin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal range based for() loop
  // Global constants and variables

    // constants
  .label SCREEN1 = $400
  .label SCREEN2 = $500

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
  // [2] SCREEN1[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN1,x
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::i#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [5] phi main::j#2 = $64 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #$64
  // [5] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [5] phi main::j#2 = main::j#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [6] SCREEN2[main::j#2] = main::j#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN2,x
  // [7] main::j#1 = -- main::j#2 -- vbuxx=_dec_vbuxx 
  dex
  // [8] if(main::j#1!=$ff) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$ff
  bne __b2
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

