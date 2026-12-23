  // Commodore 64 PRG executable file
.file [name="signed-bytes.prg", type="prg", segments="Program"]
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
  .label screen = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::j#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#2 = -$7f [phi:main->main::@1#1] -- vbsxx=vbsc1 
  ldx #-$7f
  // main::@1
__b1:
  // [2] if(main::i#2<$7f) goto main::@2 -- vbsxx_lt_vbsc1_then_la1 
  txa
  sec
  sbc #$7f
  bvc !+
  eor #$80
!:
  bmi __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::screen[main::j#2] = (char)main::i#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta screen,y
  // [5] main::i#1 = ++ main::i#2 -- vbsxx=_inc_vbsxx 
  inx
  // [6] main::j#1 = ++ main::j#2 -- vbuyy=_inc_vbuyy 
  iny
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::j#2 = main::j#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

