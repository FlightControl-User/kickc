  // Commodore 64 PRG executable file
.file [name="makeword-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test MAKEWORD()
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

  .label i = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::lo#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::lo#2<$64) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$64
  bcc __b4
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [4] phi main::hi#2 = 0 [phi:main::@1->main::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@2
__b2:
  // [5] if(main::hi#2<$64) goto main::@3 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$64
  bcc __b3
  // main::@4
  // [6] main::lo#1 = ++ main::lo#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::lo#2 = main::lo#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [7] main::i#0 = main::hi#2 w= main::lo#2 -- vwuz1=vbuyy_word_vbuxx 
  sty.z i+1
  stx.z i
  // [8] *main::SCREEN = main::i#0 -- _deref_pwuc1=vwuz1 
  txa
  sta SCREEN
  tya
  sta SCREEN+1
  // [9] main::hi#1 = ++ main::hi#2 -- vbuyy=_inc_vbuyy 
  iny
  // [4] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [4] phi main::hi#2 = main::hi#1 [phi:main::@3->main::@2#0] -- register_copy 
  jmp __b2
}

    // File Data Internal or Ignore

