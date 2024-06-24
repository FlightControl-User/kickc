  // Commodore 64 PRG executable file
.file [name="post-increment-problem-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem with post-incrementing inside the while loop condition
// https://gitlab.com/camelot/kickc/-/issues/486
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

  .label s = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::s#2 = MESSAGE [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<MESSAGE
  sta.z s
  lda #>MESSAGE
  sta.z s+1
  // main::@1
__b1:
  // [2] main::c#1 = *main::s#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [3] main::s#1 = ++ main::s#2 -- pbuz1=_inc_pbuz1 
  inc.z s
  bne !+
  inc.z s+1
!:
  // [4] if(0!=main::c#1) goto main::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] SCREEN[main::i#2] = main::c#1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::s#2 = main::s#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text "hello world!"
  .byte 0

