  // Commodore 64 PRG executable file
.file [name="for-two-vars.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a for-loop with two iterating variables
// Illustrates that for()-loops currently cannot contain two variable declarations.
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

  .label sc = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::sc#2 = main::SCREEN+$27 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN+$27
  sta.z sc
  lda #>SCREEN+$27
  sta.z sc+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<$28) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] *main::sc#2 = main::i#2 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (sc),y
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] main::sc#1 = -- main::sc#2 -- pbuz1=_dec_pbuz1 
  lda.z sc
  bne !+
  dec.z sc+1
!:
  dec.z sc
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::sc#2 = main::sc#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

