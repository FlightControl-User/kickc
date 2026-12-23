  // Commodore 64 PRG executable file
.file [name="declared-ssa-var-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests declaring variables as __ssa / __notssa
  // Global constants and variables

    // constants
  .label SCREEN1 = $400
  .label SCREEN2 = $400+$28
  .label SCREEN3 = $400+$50
  .label SCREEN4 = $400+$78

    // variables

  .label idx_nssa_g = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label idx_nssa_l = 3
    // [5] main::idx_nssa_l = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx_nssa_l
  // [6] *SCREEN1 = 'C' -- _deref_pbuc1=vbuc2 
  lda #'C'
  sta SCREEN1
  // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi idx_ssa_g#8 = 1 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #1
  // [7] phi main::i#2 = 'M' [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #'M'
  // [7] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [7] phi idx_ssa_g#8 = idx_ssa_g#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [7] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [8] SCREEN1[idx_ssa_g#8] = main::i#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta SCREEN1,y
  // [9] idx_ssa_g#1 = ++ idx_ssa_g#8 -- vbuyy=_inc_vbuyy 
  iny
  // [10] main::i#1 = -- main::i#2 -- vbuxx=_dec_vbuxx 
  dex
  // [11] if(main::i#1!='L'-1) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #'L'-1
  bne __b1
  // main::@2
  // [12] SCREEN1[idx_ssa_g#1] = '!' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'!'
  sta SCREEN1,y
  // [13] SCREEN2[idx_nssa_g] = 'C' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #'C'
  ldy.z idx_nssa_g
  sta SCREEN2,y
  // [14] idx_nssa_g = ++ idx_nssa_g -- vbuz1=_inc_vbuz1 
  inc.z idx_nssa_g
  // [15] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [15] phi main::i1#2 = 'M' [phi:main::@2->main::@3#0] -- vbuaa=vbuc1 
  lda #'M'
  // [15] phi from main::@3 to main::@3 [phi:main::@3->main::@3]
  // [15] phi main::i1#2 = main::i1#1 [phi:main::@3->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [16] SCREEN2[idx_nssa_g] = main::i1#2 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z idx_nssa_g
  sta SCREEN2,y
  // [17] idx_nssa_g = ++ idx_nssa_g -- vbuz1=_inc_vbuz1 
  inc.z idx_nssa_g
  // [18] main::i1#1 = -- main::i1#2 -- vbuaa=_dec_vbuaa 
  sec
  sbc #1
  // [19] if(main::i1#1!='L'-1) goto main::@3 -- vbuaa_neq_vbuc1_then_la1 
  cmp #'L'-1
  bne __b3
  // main::@4
  // [20] SCREEN2[idx_nssa_g] = '!' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #'!'
  ldy.z idx_nssa_g
  sta SCREEN2,y
  // [21] idx_nssa_g = ++ idx_nssa_g -- vbuz1=_inc_vbuz1 
  inc.z idx_nssa_g
  // [22] *SCREEN3 = 'C' -- _deref_pbuc1=vbuc2 
  lda #'C'
  sta SCREEN3
  // [23] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // [23] phi main::idx_ssa_l#5 = 1 [phi:main::@4->main::@5#0] -- vbuyy=vbuc1 
  ldy #1
  // [23] phi main::i2#2 = 'M' [phi:main::@4->main::@5#1] -- vbuxx=vbuc1 
  ldx #'M'
  // [23] phi from main::@5 to main::@5 [phi:main::@5->main::@5]
  // [23] phi main::idx_ssa_l#5 = main::idx_ssa_l#2 [phi:main::@5->main::@5#0] -- register_copy 
  // [23] phi main::i2#2 = main::i2#1 [phi:main::@5->main::@5#1] -- register_copy 
  // main::@5
__b5:
  // [24] SCREEN3[main::idx_ssa_l#5] = main::i2#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta SCREEN3,y
  // [25] main::idx_ssa_l#2 = ++ main::idx_ssa_l#5 -- vbuyy=_inc_vbuyy 
  iny
  // [26] main::i2#1 = -- main::i2#2 -- vbuxx=_dec_vbuxx 
  dex
  // [27] if(main::i2#1!='L'-1) goto main::@5 -- vbuxx_neq_vbuc1_then_la1 
  cpx #'L'-1
  bne __b5
  // main::@6
  // [28] SCREEN3[main::idx_ssa_l#2] = '!' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'!'
  sta SCREEN3,y
  // [29] SCREEN4[main::idx_nssa_l] = 'C' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #'C'
  ldy.z idx_nssa_l
  sta SCREEN4,y
  // [30] main::idx_nssa_l = ++ main::idx_nssa_l -- vbuz1=_inc_vbuz1 
  inc.z idx_nssa_l
  // [31] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // [31] phi main::i3#2 = 'M' [phi:main::@6->main::@7#0] -- vbuaa=vbuc1 
  lda #'M'
  // [31] phi from main::@7 to main::@7 [phi:main::@7->main::@7]
  // [31] phi main::i3#2 = main::i3#1 [phi:main::@7->main::@7#0] -- register_copy 
  // main::@7
__b7:
  // [32] SCREEN4[main::idx_nssa_l] = main::i3#2 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z idx_nssa_l
  sta SCREEN4,y
  // [33] main::idx_nssa_l = ++ main::idx_nssa_l -- vbuz1=_inc_vbuz1 
  inc.z idx_nssa_l
  // [34] main::i3#1 = -- main::i3#2 -- vbuaa=_dec_vbuaa 
  sec
  sbc #1
  // [35] if(main::i3#1!='L'-1) goto main::@7 -- vbuaa_neq_vbuc1_then_la1 
  cmp #'L'-1
  bne __b7
  // main::@8
  // [36] SCREEN4[main::idx_nssa_l] = '!' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #'!'
  ldy.z idx_nssa_l
  sta SCREEN4,y
  // [37] main::idx_nssa_l = ++ main::idx_nssa_l -- vbuz1=_inc_vbuz1 
  inc.z idx_nssa_l
  // main::@return
  // [38] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] idx_nssa_g = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx_nssa_g
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

