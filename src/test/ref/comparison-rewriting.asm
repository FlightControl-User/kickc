  // Commodore 64 PRG executable file
.file [name="comparison-rewriting.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test rewriting of constant comparisons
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
  .label screen = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::sc#2 = main::SCREEN [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z sc
  lda #>SCREEN
  sta.z sc+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::sc#2 = main::sc#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] *main::sc#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (sc),y
  // [3] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [4] if(main::sc#1!=main::SCREEN+$3e8+1) goto main::@1 -- pbuz1_neq_pbuc1_then_la1 
  lda.z sc+1
  cmp #>SCREEN+$3e8+1
  bne __b1
  lda.z sc
  cmp #<SCREEN+$3e8+1
  bne __b1
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [5] phi main::i#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@2
__b2:
  // [6] if(main::header[main::i#2]!=0) goto main::@3 -- pbuc1_derefidx_vbuxx_neq_0_then_la1 
  lda header,x
  cmp #0
  bne __b3
  // [7] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // [7] phi main::screen#2 = main::SCREEN [phi:main::@2->main::@4#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z screen
  lda #>SCREEN
  sta.z screen+1
  // [7] phi main::i1#10 = 0 [phi:main::@2->main::@4#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@4
__b4:
  // [8] if(main::i1#10<9+1) goto main::@5 -- vbuxx_lt_vbuc1_then_la1 
  cpx #9+1
  bcc __b5
  // main::@return
  // [9] return 
  rts
  // main::@5
__b5:
  // [10] main::screen#1 = main::screen#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [11] main::$3 = '0' + main::i1#10 -- vbuaa=vbuc1_plus_vbuxx 
  txa
  clc
  adc #'0'
  // [12] *main::screen#1 = main::$3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [13] if(main::i1#10>=5) goto main::@6 -- vbuxx_ge_vbuc1_then_la1 
  cpx #5
  bcs __b6
  // main::@11
  // [14] main::screen#1[2] = '+' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'+'
  ldy #2
  sta (screen),y
  // main::@6
__b6:
  // [15] if(main::i1#10>=5+1) goto main::@7 -- vbuxx_ge_vbuc1_then_la1 
  cpx #5+1
  bcs __b7
  // main::@12
  // [16] main::screen#1[5] = '+' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'+'
  ldy #5
  sta (screen),y
  // main::@7
__b7:
  // [17] if(main::i1#10!=5) goto main::@8 -- vbuxx_neq_vbuc1_then_la1 
  cpx #5
  bne __b8
  // main::@13
  // [18] main::screen#1[8] = '+' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'+'
  ldy #8
  sta (screen),y
  // main::@8
__b8:
  // [19] if(main::i1#10<5) goto main::@9 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5
  bcc __b9
  // main::@14
  // [20] main::screen#1[$b] = '+' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'+'
  ldy #$b
  sta (screen),y
  // main::@9
__b9:
  // [21] if(main::i1#10<5+1) goto main::@10 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5+1
  bcc __b10
  // main::@15
  // [22] main::screen#1[$e] = '+' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'+'
  ldy #$e
  sta (screen),y
  // main::@10
__b10:
  // [23] main::i1#1 = ++ main::i1#10 -- vbuxx=_inc_vbuxx 
  inx
  // [7] phi from main::@10 to main::@4 [phi:main::@10->main::@4]
  // [7] phi main::screen#2 = main::screen#1 [phi:main::@10->main::@4#0] -- register_copy 
  // [7] phi main::i1#10 = main::i1#1 [phi:main::@10->main::@4#1] -- register_copy 
  jmp __b4
  // main::@3
__b3:
  // [24] main::SCREEN[main::i#2] = main::header[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda header,x
  sta SCREEN,x
  // [25] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [5] phi main::i#2 = main::i#1 [phi:main::@3->main::@2#0] -- register_copy 
  jmp __b2
.segment Data
  header: .text "  <  <= == >= >"
  .byte 0
}

    // File Data Internal or Ignore

