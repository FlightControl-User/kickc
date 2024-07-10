  // Commodore 64 PRG executable file
.file [name="calc-lib.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

  .label screen = $17
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = $1c
  .label i1 = $1d
  .label main__10 = $1e
  .label main__11 = $1f
  .label main__12 = $20
  .label main__14 = $21
  .label main__3 = $22
  .label main__5 = $23
  .label main__7 = $24
  .label r = $25
  .label r_1 = $26
  .label r_2 = $27
  .label x = $28
  .label y = $29
    // [6] phi from main to main::@1 [phi:main->main::@1]
  // [6] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@1
__b1:
  // [7] if(main::x#2<$28) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcs !__b2+
  jmp __b2
!__b2:
  // main::@2
  // [8] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [9] phi from main::@2 to main::@6 [phi:main::@2->main::@6]
  // [9] phi main::i#2 = 0 [phi:main::@2->main::@6#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@6
__b6:
  // [10] if(main::i#2<3) goto main::@7 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #3
  bcc __b7
  // [11] phi from main::@6 to main::@8 [phi:main::@6->main::@8]
  // [11] phi main::i1#2 = 0 [phi:main::@6->main::@8#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i1
  // main::@8
__b8:
  // [12] if(main::i1#2<3) goto main::@9 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i1
  cmp #3
  bcc __b9
  // main::@return
  // [13] return 
  rts
  // main::@9
__b9:
  // [14] main::$7 = main::i1#2 + 2 -- vbuz1=vbuz2_plus_2 
  lda.z i1
  clc
  adc #2
  sta.z main__7
  // [15] main::$11 = main::i1#2 - 2 -- vbuz1=vbuz2_minus_2 
  lda.z i1
  sec
  sbc #2
  sta.z main__11
  // [16] stackpush(char) = main::$7 -- _stackpushbyte_=vbuz1 
  lda.z main__7
  pha
  // [17] stackpush(char) = main::$11 -- _stackpushbyte_=vbuz1 
  lda.z main__11
  pha
  // [18] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [20] main::r#2 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r_1
  // [21] main::$10 = main::i1#2 + 2 -- vbuz1=vbuz2_plus_2 
  lda.z i1
  clc
  adc #2
  sta.z main__10
  // [22] stackpush(char) = main::$10 -- _stackpushbyte_=vbuz1 
  pha
  // [23] stackpush(char) = main::$11 -- _stackpushbyte_=vbuz1 
  lda.z main__11
  pha
  // [24] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [26] main::$12 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z main__12
  // [27] main::r#3 = main::r#2 + main::$12 -- vbuz1=vbuz2_plus_vbuz3 
  lda.z r_1
  clc
  adc.z main__12
  sta.z r_2
  // [28] main::$14 = main::r#3 - 1 -- vbuz1=vbuz2_minus_1 
  tax
  dex
  stx.z main__14
  // [29] *screen = main::$14 -- _deref_pbuz1=vbuz2 
  txa
  ldy #0
  sta (screen),y
  // [30] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [31] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [11] phi from main::@9 to main::@8 [phi:main::@9->main::@8]
  // [11] phi main::i1#2 = main::i1#1 [phi:main::@9->main::@8#0] -- register_copy 
  jmp __b8
  // main::@7
__b7:
  // [32] main::$3 = main::i#2 + 1 -- vbuz1=vbuz2_plus_1 
  ldy.z i
  iny
  sty.z main__3
  // [33] stackpush(char) = main::i#2 -- _stackpushbyte_=vbuz1 
  lda.z i
  pha
  // [34] stackpush(char) = main::$3 -- _stackpushbyte_=vbuz1 
  tya
  pha
  // [35] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [37] main::r#1 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r
  // [38] main::$5 = main::r#1 - 1 -- vbuz1=vbuz2_minus_1 
  tax
  dex
  stx.z main__5
  // [39] *screen = main::$5 -- _deref_pbuz1=vbuz2 
  txa
  ldy #0
  sta (screen),y
  // [40] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [41] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [9] phi from main::@7 to main::@6 [phi:main::@7->main::@6]
  // [9] phi main::i#2 = main::i#1 [phi:main::@7->main::@6#0] -- register_copy 
  jmp __b6
  // [42] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [42] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // main::@3
__b3:
  // [43] if(main::y#2<$19) goto main::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcc __b4
  // main::@5
  // [44] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [6] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [6] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [45] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [46] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [47] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [42] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [42] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

.namespace calc_lib {
    // File Comments
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // plus
// __register(A) char calc_lib.plus(__zp($17) char a, __register(A) char b)
plus: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = $19
  .label a_1 = $1a
  .label b = $1b
    // [8] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [9] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [10] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a_1
  // [11] multiply::d#0 = plus::r#0
  // [12] call multiply
  // [17] phi from plus to multiply [phi:plus->multiply]
  // [17] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [13] multiply::return#0 = multiply::return#2
  // plus::@1
  // [14] plus::return#0 = multiply::return#0
  // plus::@return
  // [15] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [16] return 
  rts
}

    // code segment
.segment Code
  // min
// __register(A) char calc_lib.min(__zp($17) char a, __register(A) char b)
min: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = $19
  .label a_1 = $1a
  .label b = $1b
    // [0] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [1] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [2] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbuz1_minus_vbuaa 
  eor #$ff
  sec
  adc.z a_1
  // [3] call multiply
  // [17] phi from min to multiply [phi:min->multiply]
  // [17] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [4] multiply::return#1 = multiply::return#2
  // min::@1
  // [5] min::return#0 = multiply::return#1
  // min::@return
  // [6] stackidx(char,min::OFFSET_STACK_RETURN_1) = min::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [7] return 
  rts
}

    // code segment
.segment Code
  // multiply
// __register(A) char multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [18] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [19] return 
  rts
}

    // Exported Global Data

} // namespace
