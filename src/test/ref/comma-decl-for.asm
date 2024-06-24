  // Commodore 64 PRG executable file
.file [name="comma-decl-for.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests comma-separated declarations inside for()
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
  // [1] phi main::j#2 = 'g' [phi:main->main::@1#0] -- vbuaa=vbuc1 
  lda #'g'
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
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
  // [4] main::SCREEN[main::i#2] = main::j#2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] main::j#1 = ++ main::j#2 -- vbuaa=_inc_vbuaa 
  clc
  adc #1
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::j#2 = main::j#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

