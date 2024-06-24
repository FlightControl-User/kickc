  // Commodore 64 PRG executable file
.file [name="ternary-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the ternary operator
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
  // [2] if(main::i#2<5) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5
  bcc __b2
  // [4] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [4] phi main::$3 = 'b' [phi:main::@1->main::@3#0] -- vbuaa=vbuc1 
  lda #'b'
  jmp __b3
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [4] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [4] phi main::$3 = 'a' [phi:main::@2->main::@3#0] -- vbuaa=vbuc1 
  lda #'a'
  // main::@3
__b3:
  // [5] main::SCREEN[main::i#2] = main::$3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::i#1!=$a) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$a
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

