  // Commodore 64 PRG executable file
.file [name="problem-negative-word-const.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Problem with assigning negative word constant (vwuz1=vbuc1)
  // Global constants and variables

    // constants
  .label screen = $400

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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::w#0 = (unsigned int)main::i#2 -- vwuz1=_word_vbuxx 
  txa
  sta.z w
  lda #0
  sta.z w+1
  // [3] main::$0 = main::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [4] if(0==main::$0) goto main::@3 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b2
  // [6] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [6] phi main::w#2 = -1 [phi:main::@1->main::@2#0] -- vwuz1=vbuc1 
  lda #<-1
  sta.z w
  sta.z w+1
  // [5] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [6] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [6] phi main::w#2 = main::w#0 [phi:main::@3->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [7] main::$3 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [8] screen[main::$3] = main::w#2 -- pwuc1_derefidx_vbuaa=vwuz1 
  tay
  lda.z w
  sta screen,y
  lda.z w+1
  sta screen+1,y
  // [9] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] if(main::i#1!=8) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // main::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

