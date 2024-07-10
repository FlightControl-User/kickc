  // Commodore 64 PRG executable file
.file [name="type-mix.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that mixing types can synthesize a fragment correctly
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

  .label w = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::w#2 = 0 [phi:main->main::@1#1] -- vwsz1=vwsc1 
  txa
  sta.z w
  sta.z w+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::w#2 = main::w#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::w#1 = main::w#2 - $c -- vwsz1=vwsz1_minus_vbsc1 
  lda.z w
  sec
  sbc #$c
  sta.z w
  lda.z w+1
  sbc #>$c
  sta.z w+1
  // [3] main::$1 = byte0  main::w#1 -- vbuaa=_byte0_vwsz1 
  lda.z w
  // [4] main::SCREEN[main::i#2] = main::$1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

