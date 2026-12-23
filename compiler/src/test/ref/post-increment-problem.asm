  // Commodore 64 PRG executable file
.file [name="post-increment-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem with post-incrementing a pointer used in a loop comparison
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

  .label msg = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::msg#4 = MESSAGE [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<MESSAGE
  sta.z msg
  lda #>MESSAGE
  sta.z msg+1
// Error! The post-increment in the following loop is turned into a pre-increment by the compiler.
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::msg#4 = main::msg#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = *main::msg#4 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (msg),y
  // [3] main::msg#1 = ++ main::msg#4 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  // [4] if(0!=main::$0) goto main::@1 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b1
  // main::@2
  // [5] main::msg#2 = -- main::msg#1 -- pbuz1=_dec_pbuz1 
  lda.z msg
  bne !+
  dec.z msg+1
!:
  dec.z msg
  // [6] *main::msg#2 = 'x' -- _deref_pbuz1=vbuc1 
  // Now msg should point right after the zero, since the post increment was executed in the last condition that evaluated to zero.
  lda #'x'
  ldy #0
  sta (msg),y
  // [7] main::msg#3 = ++ main::msg#2 -- pbuz1=_inc_pbuz1 
  inc.z msg
  bne !+
  inc.z msg+1
!:
  // [8] *main::msg#3 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (msg),y
  // [9] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [9] phi main::i#2 = 0 [phi:main::@2->main::@3#0] -- vbuxx=vbuc1 
  tax
  // main::@3
__b3:
  // [10] if(0!=MESSAGE[main::i#2]) goto main::@4 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda MESSAGE,x
  cmp #0
  bne __b4
  // main::@return
  // [11] return 
  rts
  // main::@4
__b4:
  // [12] SCREEN[main::i#2] = MESSAGE[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MESSAGE,x
  sta SCREEN,x
  // [13] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [9] phi main::i#2 = main::i#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text "camelot"
  .byte 0
  .fill $c, 0

