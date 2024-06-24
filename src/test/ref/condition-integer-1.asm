  // Commodore 64 PRG executable file
.file [name="condition-integer-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests using integer conditions in if()
// This should produce '0 0 0' at the top of the screen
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

  .label i1 = 2
    // main::@2
  // [1] *SCREEN = '0' -- _deref_pbuc1=vbuc2 
  lda #'0'
  sta SCREEN
  // main::@1
  // [2] *(SCREEN+1) = ' ' -- _deref_pbuc1=vbuc2 
  lda #' '
  sta SCREEN+1
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [3] phi main::idx#10 = 2 [phi:main::@1->main::@3#0] -- vbuyy=vbuc1 
  ldy #2
  // [3] phi main::i#2 = 0 [phi:main::@1->main::@3#1] -- vbuxx=vbuc1 
  ldx #0
// loop byte
  // [3] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [3] phi main::idx#10 = main::idx#11 [phi:main::@4->main::@3#0] -- register_copy 
  // [3] phi main::i#2 = main::i#1 [phi:main::@4->main::@3#1] -- register_copy 
  // main::@3
__b3:
  // [4] if(0!=main::i#2) goto main::@4 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b4
  // main::@5
  // [5] SCREEN[main::idx#10] = '0' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'0'
  sta SCREEN,y
  // [6] main::idx#4 = ++ main::idx#10 -- vbuyy=_inc_vbuyy 
  iny
  // [7] phi from main::@3 main::@5 to main::@4 [phi:main::@3/main::@5->main::@4]
  // [7] phi main::idx#11 = main::idx#10 [phi:main::@3/main::@5->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::i#1!=3) goto main::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b3
  // main::@6
  // [10] SCREEN[main::idx#11] = ' ' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #' '
  sta SCREEN,y
  // [11] main::idx#5 = ++ main::idx#11 -- vbuyy=_inc_vbuyy 
  iny
  // [12] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // [12] phi main::idx#12 = main::idx#5 [phi:main::@6->main::@7#0] -- register_copy 
  // [12] phi main::i1#2 = 0 [phi:main::@6->main::@7#1] -- vwuz1=vwuc1 
  lda #<0
  sta.z i1
  sta.z i1+1
// loop word
  // [12] phi from main::@8 to main::@7 [phi:main::@8->main::@7]
  // [12] phi main::idx#12 = main::idx#17 [phi:main::@8->main::@7#0] -- register_copy 
  // [12] phi main::i1#2 = main::i1#1 [phi:main::@8->main::@7#1] -- register_copy 
  // main::@7
__b7:
  // [13] if(0!=main::i1#2) goto main::@8 -- 0_neq_vwuz1_then_la1 
  lda.z i1
  ora.z i1+1
  bne __b8
  // main::@9
  // [14] SCREEN[main::idx#12] = '0' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'0'
  sta SCREEN,y
  // [15] main::idx#6 = ++ main::idx#12 -- vbuyy=_inc_vbuyy 
  iny
  // [16] phi from main::@7 main::@9 to main::@8 [phi:main::@7/main::@9->main::@8]
  // [16] phi main::idx#17 = main::idx#12 [phi:main::@7/main::@9->main::@8#0] -- register_copy 
  // main::@8
__b8:
  // [17] main::i1#1 = ++ main::i1#2 -- vwuz1=_inc_vwuz1 
  inc.z i1
  bne !+
  inc.z i1+1
!:
  // [18] if(main::i1#1!=3) goto main::@7 -- vwuz1_neq_vbuc1_then_la1 
  lda.z i1+1
  bne __b7
  lda.z i1
  cmp #3
  bne __b7
  // main::@return
  // [19] return 
  rts
}

    // File Data Internal or Ignore

