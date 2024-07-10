  // Commodore 64 PRG executable file
.file [name="scroll-clobber.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

  .label nxt = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::nxt#3 = TEXT [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // main::@1
__b1:
  // [2] main::c#0 = *main::nxt#3 -- vbuyy=_deref_pbuz1 
  ldy #0
  lda (nxt),y
  tay
  // [3] if(main::c#0!=0) goto main::@2 -- vbuyy_neq_0_then_la1 
  cpy #0
  bne __b2
  // main::@3
  // [4] main::c#1 = *TEXT -- vbuyy=_deref_pbuc1 
  ldy TEXT
  // [5] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [5] phi main::nxt#4 = TEXT [phi:main::@3->main::@2#0] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // [5] phi main::c#2 = main::c#1 [phi:main::@3->main::@2#1] -- register_copy 
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [5] phi main::nxt#4 = main::nxt#3 [phi:main::@1->main::@2#0] -- register_copy 
  // [5] phi main::c#2 = main::c#0 [phi:main::@1->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] SCREEN[main::i#1] = main::c#2 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta SCREEN,x
  // [8] main::nxt#1 = ++ main::nxt#4 -- pbuz1=_inc_pbuz1 
  inc.z nxt
  bne !+
  inc.z nxt+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::nxt#3 = main::nxt#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  TEXT: .text "01234567"
  .byte 0

