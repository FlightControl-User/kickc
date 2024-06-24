  // Commodore 64 PRG executable file
.file [name="sequence-locality-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests statement sequence locality of if(cond) { stmt1; } else { stmt2; }
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::i#3 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::idx#2 = main::idx#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#3 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#3<5+1) goto main::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #5+1
  bcc __b4
  // main::@3
  // [3] main::j#1 = main::i#3 + main::i#3 -- vbuaa=vbuyy_plus_vbuyy 
  tya
  asl
  // [4] phi from main::@3 main::@4 to main::@2 [phi:main::@3/main::@4->main::@2]
  // [4] phi main::j#2 = main::j#1 [phi:main::@3/main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [5] main::screen[main::idx#2] = main::j#2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta screen,x
  // [6] main::idx#1 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] main::i#1 = ++ main::i#3 -- vbuyy=_inc_vbuyy 
  iny
  // [8] if(main::i#1!=$b) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b1
  // main::@return
  // [9] return 
  rts
  // main::@4
__b4:
  // [10] main::j#4 = main::i#3 -- vbuaa=vbuyy 
  tya
  jmp __b2
}

    // File Data Internal or Ignore

