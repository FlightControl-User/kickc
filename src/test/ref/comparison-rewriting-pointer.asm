  // Commodore 64 PRG executable file
.file [name="comparison-rewriting-pointer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test rewriting of constant comparisons for pointers
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400
  .label cols = $d800

    // variables

  .label cc = 2
  .label sc = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::sc#2 = main::screen [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<screen
  sta.z sc
  lda #>screen
  sta.z sc+1
  // main::@1
__b1:
  // [2] if(main::sc#2<=main::screen+$3e7) goto main::@2 -- pbuz1_le_pbuc1_then_la1 
  lda.z sc+1
  cmp #>screen+$3e7
  bne !+
  lda.z sc
  cmp #<screen+$3e7
!:
  bcc __b2
  beq __b2
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [3] phi main::cc#2 = main::cols+$3e7 [phi:main::@1->main::@3#0] -- pbuz1=pbuc1 
  lda #<cols+$3e7
  sta.z cc
  lda #>cols+$3e7
  sta.z cc+1
  // main::@3
__b3:
  // [4] if(main::cc#2>main::cols-1) goto main::@4 -- pbuz1_gt_pbuc1_then_la1 
  lda #>cols-1
  cmp.z cc+1
  bcc __b4
  bne !+
  lda #<cols-1
  cmp.z cc
  bcc __b4
!:
  // main::@return
  // [5] return 
  rts
  // main::@4
__b4:
  // [6] *main::cc#2 = 2 -- _deref_pbuz1=vbuc1 
  lda #2
  ldy #0
  sta (cc),y
  // [7] main::cc#1 = -- main::cc#2 -- pbuz1=_dec_pbuz1 
  lda.z cc
  bne !+
  dec.z cc+1
!:
  dec.z cc
  // [3] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [3] phi main::cc#2 = main::cc#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [8] *main::sc#2 = 'a' -- _deref_pbuz1=vbuc1 
  lda #'a'
  ldy #0
  sta (sc),y
  // [9] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::sc#2 = main::sc#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

