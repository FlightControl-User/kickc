  // Commodore 64 PRG executable file
.file [name="signed-char-comparison.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates problem with > comparison of signed chars.
// Reported by Danny Spijksma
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
  // [1] phi main::dy#2 = -$80 [phi:main->main::@1#0] -- vbsxx=vbsc1 
  ldx #-$80
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::dy#2 = main::dy#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] debug::dy#0 = main::dy#2
  // [3] call debug
  jsr debug
  // main::@2
  // [4] main::dy#1 = ++ main::dy#2 -- vbsxx=_inc_vbsxx 
  inx
  // [5] if(main::dy#1!=-$80) goto main::@1 -- vbsxx_neq_vbsc1_then_la1 
  cpx #-$80
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // debug
// void debug(__register(X) signed char dy)
debug: {

    // constants

    // variables

    // [7] if(debug::dy#0<=-$78) goto debug::@return -- vbsxx_le_vbsc1_then_la1 
  txa
  sec
  sbc #-$78
  beq __breturn
  bvc !+
  eor #$80
!:
  bmi __breturn
  // debug::@1
  // [8] SCREEN[(char)debug::dy#0] = $a -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #$a
  sta SCREEN,x
  // debug::@return
__breturn:
  // [9] return 
  rts
}

    // File Data Internal or Ignore

