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

  .label a = $1c
  .label a1 = $1d
  .label b = $1e
  .label i = $1f
  .label i1 = $20
  .label main__10 = $21
  .label main__12 = $22
  .label main__13 = $23
  .label main__2 = $24
  .label main__3 = $25
  .label main__5 = $26
  .label r = $27
  .label r_1 = $28
  .label r_2 = $29
    // [5] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [6] phi from main to main::@1 [phi:main->main::@1]
  // [6] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [7] if(main::i#2<3) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #3
  bcc __b2
  // [8] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [8] phi main::i1#2 = 0 [phi:main::@1->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i1
  // main::@3
__b3:
  // [9] if(main::i1#2<3) goto main::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i1
  cmp #3
  bcc __b4
  // main::@return
  // [10] return 
  rts
  // main::@4
__b4:
  // [11] main::a1#0 = main::i1#2 + 1 -- vbuz1=vbuz2_plus_1 
  ldy.z i1
  iny
  sty.z a1
  // [12] main::b#0 = main::i1#2 - main::a1#0 -- vbuz1=vbuz2_minus_vbuz3 
  lda.z i1
  sec
  sbc.z a1
  sta.z b
  // [13] stackpush(char) = main::a1#0 -- _stackpushbyte_=vbuz1 
  tya
  pha
  // [14] stackpush(char) = main::b#0 -- _stackpushbyte_=vbuz1 
  lda.z b
  pha
  // [15] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [17] main::r#2 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r_1
  // [18] stackpush(char) = main::a1#0 -- _stackpushbyte_=vbuz1 
  lda.z a1
  pha
  // [19] stackpush(char) = main::b#0 -- _stackpushbyte_=vbuz1 
  lda.z b
  pha
  // [20] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [22] main::$10 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z main__10
  // [23] main::r#3 = main::r#2 + main::$10 -- vbuz1=vbuz2_plus_vbuz3 
  lda.z r_1
  clc
  adc.z main__10
  sta.z r_2
  // [24] main::$12 = main::r#3 - main::b#0 -- vbuz1=vbuz2_minus_vbuz3 
  sec
  sbc.z b
  sta.z main__12
  // [25] main::$13 = main::$12 + main::a1#0 -- vbuz1=vbuz2_plus_vbuz3 
  clc
  adc.z a1
  sta.z main__13
  // [26] *screen = main::$13 -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [27] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [28] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [8] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [8] phi main::i1#2 = main::i1#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [29] main::a#0 = main::i#2 + 1 -- vbuz1=vbuz2_plus_1 
  ldy.z i
  iny
  sty.z a
  // [30] main::$2 = main::a#0 + 1 -- vbuz1=vbuz2_plus_1 
  iny
  sty.z main__2
  // [31] main::$3 = main::i#2 - main::a#0 -- vbuz1=vbuz2_minus_vbuz3 
  lda.z i
  sec
  sbc.z a
  sta.z main__3
  // [32] stackpush(char) = main::$2 -- _stackpushbyte_=vbuz1 
  tya
  pha
  // [33] stackpush(char) = main::$3 -- _stackpushbyte_=vbuz1 
  lda.z main__3
  pha
  // [34] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [36] main::r#1 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r
  // [37] main::$5 = main::r#1 - main::a#0 -- vbuz1=vbuz2_minus_vbuz3 
  sec
  sbc.z a
  sta.z main__5
  // [38] *screen = main::$5 -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [39] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [40] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [6] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [6] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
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
