  // Commodore 64 PRG executable file
.file [name="labelgoto-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test labels/goto
// goto a label nested in a loop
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

    // [1] phi from main to main::first [phi:main->main::first]
  // [1] phi main::i#2 = 0 [phi:main->main::first#0] -- vbuxx=vbuc1 
  ldx #0
  // main::first
first:
  // [2] *(main::SCREEN+$28) = ++ *(main::SCREEN+$28) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN+$28
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // main::@1
  // [4] if(main::i#1<$a) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] main::SCREEN[main::i#1] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta SCREEN,x
  // [1] phi from main::@2 to main::first [phi:main::@2->main::first]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::first#0] -- register_copy 
  jmp first
}

    // File Data Internal or Ignore

