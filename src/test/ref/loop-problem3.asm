  // Commodore 64 PRG executable file
.file [name="loop-problem3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A loop that compiles to a wrong sequence - skipping the initilization
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label sc = 2
    // [1] phi from main main::@1 to main::@1 [phi:main/main::@1->main::@1]
__b3:
  // [1] phi main::sc#2 = (char *) 1024 [phi:main/main::@1->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z sc
  lda #>$400
  sta.z sc+1
  // main::@1
__b1:
  // [2] if(main::sc#2<$800) goto main::@2 -- pbuz1_lt_vwuc1_then_la1 
  lda.z sc+1
  cmp #>$800
  bcc __b2
  bne !+
  lda.z sc
  cmp #<$800
  bcc __b2
!:
  jmp __b3
  // main::@2
__b2:
  // [3] *main::sc#2 = ++ *main::sc#2 -- _deref_pbuz1=_inc__deref_pbuz1 
  ldy #0
  lda (sc),y
  clc
  adc #1
  sta (sc),y
  // [4] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::sc#2 = main::sc#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

