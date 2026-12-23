  // Commodore 64 PRG executable file
.file [name="condition-integer-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests using integer conditions in while() / for() / do..while
// This should produce 'ba ba@ ba@' at the top of the screen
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

  .label j = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi idx#10 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::i#2 = 2 [phi:main->main::@1#1] -- vbuaa=vbuc1 
  lda #2
// for()
  // main::@1
__b1:
  // [2] if(0!=main::i#2) goto main::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // main::@3
  // [3] SCREEN[idx#10] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [4] idx#1 = ++ idx#10 -- vbuxx=_inc_vbuxx 
  inx
  // [5] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // [5] phi idx#11 = idx#1 [phi:main::@3->main::@4#0] -- register_copy 
  // [5] phi main::j#2 = 3 [phi:main::@3->main::@4#1] -- vbuz1=vbuc1 
  lda #3
  sta.z j
  // main::@4
__b4:
  // [6] main::j#1 = -- main::j#2 -- vbuyy=_dec_vbuz1 
  ldy.z j
  dey
  // [7] if(0!=main::j#2) goto main::@5 -- 0_neq_vbuz1_then_la1 
  lda.z j
  bne __b5
  // main::@6
  // [8] SCREEN[idx#11] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [9] idx#3 = ++ idx#11 -- vbuyy=_inc_vbuxx 
  txa
  tay
  iny
  // [10] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // [10] phi idx#13 = idx#3 [phi:main::@6->main::@7#0] -- register_copy 
  // [10] phi main::k#2 = 2 [phi:main::@6->main::@7#1] -- vbuxx=vbuc1 
  ldx #2
  // main::@7
__b7:
  // [11] SCREEN[idx#13] = main::k#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta SCREEN,y
  // [12] idx#14 = ++ idx#13 -- vbuyy=_inc_vbuyy 
  iny
  // [13] main::k#1 = -- main::k#2 -- vbuaa=_dec_vbuxx 
  txa
  sec
  sbc #1
  // [14] if(0!=main::k#2) goto main::@8 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b8
  // main::@return
  // [15] return 
  rts
  // main::@8
__b8:
  // [16] main::k#3 = main::k#1 -- vbuxx=vbuaa 
  tax
  // [10] phi from main::@8 to main::@7 [phi:main::@8->main::@7]
  // [10] phi idx#13 = idx#14 [phi:main::@8->main::@7#0] -- register_copy 
  // [10] phi main::k#2 = main::k#3 [phi:main::@8->main::@7#1] -- register_copy 
  jmp __b7
  // main::@5
__b5:
  // [17] SCREEN[idx#11] = main::j#1 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta SCREEN,x
  // [18] idx#2 = ++ idx#11 -- vbuxx=_inc_vbuxx 
  inx
  // [19] main::j#4 = main::j#1 -- vbuz1=vbuyy 
  sty.z j
  // [5] phi from main::@5 to main::@4 [phi:main::@5->main::@4]
  // [5] phi idx#11 = idx#2 [phi:main::@5->main::@4#0] -- register_copy 
  // [5] phi main::j#2 = main::j#4 [phi:main::@5->main::@4#1] -- register_copy 
  jmp __b4
  // main::@2
__b2:
  // [20] SCREEN[idx#10] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [21] idx#0 = ++ idx#10 -- vbuxx=_inc_vbuxx 
  inx
  // [22] main::i#1 = -- main::i#2 -- vbuaa=_dec_vbuaa 
  sec
  sbc #1
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi idx#10 = idx#0 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

