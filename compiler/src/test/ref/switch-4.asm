  // Commodore 64 PRG executable file
.file [name="switch-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple switch()-statement - switch without default
// Expected output " 1  4 "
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#2==1) goto main::@2 -- vbuxx_eq_vbuc1_then_la1 
  cpx #1
  beq __b2
  // main::@4
  // [3] if(main::i#2!=4) goto main::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b3
  // main::@2
__b2:
  // [4] main::$0 = '0' + main::i#2 -- vbuaa=vbuc1_plus_vbuxx 
  txa
  clc
  adc #'0'
  // [5] main::SCREEN[main::i#2] = main::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // main::@3
__b3:
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::i#1!=6) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

