  // Commodore 64 PRG executable file
.file [name="labelgoto-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test labels/goto
// a few simple labels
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

    // [1] phi from main to main::label1 [phi:main->main::label1]
  // main::label1
  // [2] phi from main::label1 to main::label2 [phi:main::label1->main::label2]
  // main::label2
  // [3] phi from main::label2 to main::@1 [phi:main::label2->main::@1]
  // [3] phi main::i#2 = 0 [phi:main::label2->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [4] if(main::i#2<$a) goto main::label3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc label3
  // main::label5
  // [5] *(main::SCREEN+$28) = '*' -- _deref_pbuc1=vbuc2 
  lda #'*'
  sta SCREEN+$28
  // [6] phi from main::label5 to main::label6 [phi:main::label5->main::label6]
  // main::label6
  // main::@return
  // [7] return 
  rts
  // main::label3
label3:
  // [8] main::SCREEN[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // main::label4
  // [9] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [3] phi from main::label4 to main::@1 [phi:main::label4->main::@1]
  // [3] phi main::i#2 = main::i#1 [phi:main::label4->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

