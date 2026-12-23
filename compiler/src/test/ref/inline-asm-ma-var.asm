  // Commodore 64 PRG executable file
.file [name="inline-asm-ma-var.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test access to __ma variable from inline ASM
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

  .label value = 2
    // [0] main::value = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z value
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  tax
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::value = main::value + main::i#2 -- vbuz1=vbuz1_plus_vbuxx 
  txa
  clc
  adc.z value
  sta.z value
  // asm { lda#$55 eorvalue staSCREEN  }
  lda #$55
  eor value
  sta SCREEN
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

