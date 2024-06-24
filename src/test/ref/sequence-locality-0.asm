  // Commodore 64 PRG executable file
.file [name="sequence-locality-0.prg", type="prg", segments="Program"]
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
  // [1] phi main::idx#3 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::idx#3 = main::idx#6 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#2>=5+1) goto main::@2 -- vbuxx_ge_vbuc1_then_la1 
  cpx #5+1
  bcs __b2
  // main::@4
  // [3] main::$1 = main::i#2 - 5 -- vbuaa=vbuxx_minus_vbuc1 
  txa
  sec
  sbc #5
  // [4] main::screen[main::idx#3] = main::$1 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta screen,y
  // [5] main::idx#2 = ++ main::idx#3 -- vbuyy=_inc_vbuyy 
  iny
  // [6] phi from main::@2 main::@4 to main::@3 [phi:main::@2/main::@4->main::@3]
  // [6] phi main::idx#6 = main::idx#1 [phi:main::@2/main::@4->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [9] return 
  rts
  // main::@2
__b2:
  // [10] main::screen[main::idx#3] = main::i#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta screen,y
  // [11] main::idx#1 = ++ main::idx#3 -- vbuyy=_inc_vbuyy 
  iny
  jmp __b3
}

    // File Data Internal or Ignore

