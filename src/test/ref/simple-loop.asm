  // Commodore 64 PRG executable file
.file [name="simple-loop.prg", type="prg", segments="Program"]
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
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<$80) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$80
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::SCREEN[main::i#2] = 'a' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'a'
  sta SCREEN,x
  // [5] *((char *) 53280) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta $d020
  // [6] main::i#1 = main::i#2 + 2 -- vbuxx=vbuxx_plus_2 
  inx
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

