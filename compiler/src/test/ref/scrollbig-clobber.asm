  // Commodore 64 PRG executable file
.file [name="scrollbig-clobber.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Clobber problem in next_char return value
  // Global constants and variables

    // constants

    // variables

  .label nxt = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label i = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi nxt#15 = TEXT [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi nxt#15 = nxt#12 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] call next_char
  jsr next_char
  // [3] next_char::return#0 = next_char::return#1
  // main::@2
  // [4] main::$0 = next_char::return#0 -- vbuaa=vbuxx 
  txa
  // [5] main::SCREEN[main::i#2] = main::$0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta SCREEN,y
  // [6] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [7] if(main::i#1!=0) goto main::@1 -- vbuz1_neq_0_then_la1 
  lda.z i
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // next_char
// Find the next char of the text
// __register(X) char next_char()
next_char: {

    // constants

    // variables

    // [9] next_char::c#0 = *nxt#15 -- vbuxx=_deref_pbuz1 
  ldy #0
  lda (nxt),y
  tax
  // [10] if(next_char::c#0!=0) goto next_char::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // next_char::@2
  // [11] next_char::c#1 = *TEXT -- vbuxx=_deref_pbuc1 
  ldx TEXT
  // [12] phi from next_char::@2 to next_char::@1 [phi:next_char::@2->next_char::@1]
  // [12] phi next_char::return#1 = next_char::c#1 [phi:next_char::@2->next_char::@1#0] -- register_copy 
  // [12] phi nxt#11 = TEXT [phi:next_char::@2->next_char::@1#1] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // [12] phi from next_char to next_char::@1 [phi:next_char->next_char::@1]
  // [12] phi next_char::return#1 = next_char::c#0 [phi:next_char->next_char::@1#0] -- register_copy 
  // [12] phi nxt#11 = nxt#15 [phi:next_char->next_char::@1#1] -- register_copy 
  // next_char::@1
__b1:
  // [13] nxt#12 = ++ nxt#11 -- pbuz1=_inc_pbuz1 
  inc.z nxt
  bne !+
  inc.z nxt+1
!:
  // next_char::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  TEXT: .text "cml "
  .byte 0

