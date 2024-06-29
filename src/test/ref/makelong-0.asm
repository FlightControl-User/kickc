  // Commodore 64 PRG executable file
.file [name="makelong-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test MAKELONG()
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

  .label hi = 2
  .label i = 4
  .label lo = 8
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::lo#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z lo
  sta.z lo+1
  // main::@1
__b1:
  // [2] if(main::lo#2<$64) goto main::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z lo+1
  bne !+
  lda.z lo
  cmp #$64
  bcc __b4
!:
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [4] phi main::hi#2 = 0 [phi:main::@1->main::@2#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z hi
  sta.z hi+1
  // main::@2
__b2:
  // [5] if(main::hi#2<$64) goto main::@3 -- vwuz1_lt_vbuc1_then_la1 
  lda.z hi+1
  bne !+
  lda.z hi
  cmp #$64
  bcc __b3
!:
  // main::@4
  // [6] main::lo#1 = ++ main::lo#2 -- vwuz1=_inc_vwuz1 
  inc.z lo
  bne !+
  inc.z lo+1
!:
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::lo#2 = main::lo#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [7] main::i#0 = main::hi#2 dw= main::lo#2 -- vduz1=vwuz2_dword_vwuz3 
  lda.z hi
  sta.z i+2
  lda.z hi+1
  sta.z i+3
  lda.z lo
  sta.z i
  lda.z lo+1
  sta.z i+1
  // [8] *main::SCREEN = main::i#0 -- _deref_pduc1=vduz1 
  lda.z i
  sta SCREEN
  lda.z i+1
  sta SCREEN+1
  lda.z i+2
  sta SCREEN+2
  lda.z i+3
  sta SCREEN+3
  // [9] main::hi#1 = ++ main::hi#2 -- vwuz1=_inc_vwuz1 
  inc.z hi
  bne !+
  inc.z hi+1
!:
  // [4] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [4] phi main::hi#2 = main::hi#1 [phi:main::@3->main::@2#0] -- register_copy 
  jmp __b2
}

    // File Data Internal or Ignore

