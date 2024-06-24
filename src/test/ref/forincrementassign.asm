  // Commodore 64 PRG executable file
.file [name="forincrementassign.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Classic for() does not allow assignment as increment, eg. for(byte i=0;i<40;i=i+2) {}
// The following should give a program rendering a char on every second char of the first line - but results in a syntax error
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuaa=vbuc1 
  lda #0
  // main::@1
__b1:
  // [2] if(main::i#2<$28) goto main::@2 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$28
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] SCREEN[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuaa=vbuaa 
  tax
  sta SCREEN,x
  // [5] main::i#1 = main::i#2 + 2 -- vbuaa=vbuaa_plus_2 
  clc
  adc #2
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

