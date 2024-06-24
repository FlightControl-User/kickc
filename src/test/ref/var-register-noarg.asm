  // Commodore 64 PRG executable file
.file [name="var-register-noarg.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as register with no information about which register (for compatibility with standard C)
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<$28*4) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28*4
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::i#2 & 7 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #7
  // [5] SCREEN[main::i#2] = MSG[main::$1] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuaa 
  tay
  lda MSG,y
  sta SCREEN,x
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
.encoding "screencode_upper"
  MSG: .text "CAMELOT!"
  .byte 0

