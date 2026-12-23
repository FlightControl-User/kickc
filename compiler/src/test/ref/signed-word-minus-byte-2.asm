  // Commodore 64 PRG executable file
.file [name="signed-word-minus-byte-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests subtracting bytes from signed words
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

  .label w1 = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::w1#2 = $4d2 [phi:main->main::@1#1] -- vwsz1=vwsc1 
  lda #<$4d2
  sta.z w1
  lda #>$4d2
  sta.z w1+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::w1#2 = main::w1#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::w1#1 = main::w1#2 - $29 -- vwsz1=vwsz1_minus_vbsc1 
  lda.z w1
  sec
  sbc #$29
  sta.z w1
  lda.z w1+1
  sbc #>$29
  sta.z w1+1
  // [3] main::$2 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [4] main::screen[main::$2] = main::w1#1 -- pwsc1_derefidx_vbuaa=vwsz1 
  tay
  lda.z w1
  sta screen,y
  lda.z w1+1
  sta screen+1,y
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

