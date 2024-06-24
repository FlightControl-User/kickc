  // Commodore 64 PRG executable file
.file [name="fillscreen-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Fill screen using an efficient char-based index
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
  // [2] if(main::i#2<$fa) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$fa
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] SCREEN[main::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [5] (SCREEN+$fa)[main::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  sta SCREEN+$fa,x
  // [6] (SCREEN+$1f4)[main::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  sta SCREEN+$1f4,x
  // [7] (SCREEN+$2ee)[main::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  sta SCREEN+$2ee,x
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

