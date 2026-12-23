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

    // [8] phi from main to main::@1 [phi:main->main::@1]
  // [8] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbum1=vbuc1 
  lda #0
  sta x
  // main::@1
__b1:
  // [9] if(main::x#2<$28) goto main::@3 -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  bcs !__b2+
  jmp __b2
!__b2:
  // main::@2
  // [10] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [11] phi from main::@2 to main::@6 [phi:main::@2->main::@6]
  // [11] phi main::i#2 = 0 [phi:main::@2->main::@6#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // main::@6
__b6:
  // [12] if(main::i#2<3) goto main::@7 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #3
  bcc __b7
  // [13] phi from main::@6 to main::@8 [phi:main::@6->main::@8]
  // [13] phi main::i1#2 = 0 [phi:main::@6->main::@8#0] -- vbum1=vbuc1 
  lda #0
  sta i1
  // main::@8
__b8:
  // [14] if(main::i1#2<3) goto main::@9 -- vbum1_lt_vbuc1_then_la1 
  lda i1
  cmp #3
  bcc __b9
  // main::@return
  // [15] return 
  rts
  // main::@9
__b9:
  // [16] main::$7 = main::i1#2 + 2 -- vbum1=vbum2_plus_2 
  lda i1
  clc
  adc #2
  sta main__7
  // [17] main::$11 = main::i1#2 - 2 -- vbum1=vbum2_minus_2 
  lda i1
  sec
  sbc #2
  sta main__11
  // [18] stackpush(char) = main::$7 -- _stackpushbyte_=vbum1 
  lda main__7
  pha
  // [19] stackpush(char) = main::$11 -- _stackpushbyte_=vbum1 
  lda main__11
  pha
  // [20] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [22] main::r#2 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r_1
  // [23] main::$10 = main::i1#2 + 2 -- vbum1=vbum2_plus_2 
  lda i1
  clc
  adc #2
  sta main__10
  // [24] stackpush(char) = main::$10 -- _stackpushbyte_=vbum1 
  pha
  // [25] stackpush(char) = main::$11 -- _stackpushbyte_=vbum1 
  lda main__11
  pha
  // [26] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [28] main::$12 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta main__12
  // [29] main::r#3 = main::r#2 + main::$12 -- vbum1=vbum2_plus_vbum3 
  lda r_1
  clc
  adc main__12
  sta r_2
  // [30] main::$14 = main::r#3 - 1 -- vbum1=vbum2_minus_1 
  tax
  dex
  stx main__14
  // [31] *screen = main::$14 -- _deref_pbuz1=vbum2 
  txa
  ldy #0
  sta (screen),y
  // [32] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [33] main::i1#1 = ++ main::i1#2 -- vbum1=_inc_vbum1 
  inc i1
  // [13] phi from main::@9 to main::@8 [phi:main::@9->main::@8]
  // [13] phi main::i1#2 = main::i1#1 [phi:main::@9->main::@8#0] -- register_copy 
  jmp __b8
  // main::@7
__b7:
  // [34] main::$3 = main::i#2 + 1 -- vbum1=vbum2_plus_1 
  ldy i
  iny
  sty main__3
  // [35] stackpush(char) = main::i#2 -- _stackpushbyte_=vbum1 
  lda i
  pha
  // [36] stackpush(char) = main::$3 -- _stackpushbyte_=vbum1 
  tya
  pha
  // [37] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [39] main::r#1 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r
  // [40] main::$5 = main::r#1 - 1 -- vbum1=vbum2_minus_1 
  tax
  dex
  stx main__5
  // [41] *screen = main::$5 -- _deref_pbuz1=vbum2 
  txa
  ldy #0
  sta (screen),y
  // [42] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [43] main::i#1 = ++ main::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [11] phi from main::@7 to main::@6 [phi:main::@7->main::@6]
  // [11] phi main::i#2 = main::i#1 [phi:main::@7->main::@6#0] -- register_copy 
  jmp __b6
  // [44] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [44] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbum1=vbuc1 
  lda #0
  sta y
  // main::@3
__b3:
  // [45] if(main::y#2<$19) goto main::@4 -- vbum1_lt_vbuc1_then_la1 
  lda y
  cmp #$19
  bcc __b4
  // main::@5
  // [46] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [8] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [8] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [47] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [48] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [49] main::y#1 = ++ main::y#2 -- vbum1=_inc_vbum1 
  inc y
  // [44] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [44] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
.segment Data
  main__3: .byte 0
.segment Data
  main__5: .byte 0
.segment Data
  main__7: .byte 0
.segment Data
  main__10: .byte 0
.segment Data
  main__11: .byte 0
.segment Data
  main__12: .byte 0
.segment Data
  main__14: .byte 0
.segment Data
  y: .byte 0
.segment Data
  x: .byte 0
.segment Data
  r: .byte 0
.segment Data
  i: .byte 0
.segment Data
  r_1: .byte 0
.segment Data
  r_2: .byte 0
.segment Data
  i1: .byte 0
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
  // [3] call __calc_lib_start
  // [56] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
  jsr calc_lib.__calc_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [6] return 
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
// __register(A) char calc_lib.plus(__mem() char a, __register(A) char b)
plus: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [10] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  // [11] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [12] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbum1_plus_vbuaa 
  clc
  adc a_1
  // [13] multiply::d#0 = plus::r#0
  // [14] call multiply
  // [19] phi from plus to multiply [phi:plus->multiply]
  // [19] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [15] multiply::return#0 = multiply::return#2
  // plus::@1
  // [16] plus::return#0 = multiply::return#0
  // plus::@return
  // [17] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [18] return 
  rts
.segment Data
  a_1: .byte 0
}

    // code segment
.segment Code
  // min
// __register(A) char calc_lib.min(__mem() char a, __register(A) char b)
min: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [2] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  // [3] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [4] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbum1_minus_vbuaa 
  eor #$ff
  sec
  adc a_1
  // [5] call multiply
  // [19] phi from min to multiply [phi:min->multiply]
  // [19] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [6] multiply::return#1 = multiply::return#2
  // min::@1
  // [7] min::return#0 = multiply::return#1
  // min::@return
  // [8] stackidx(char,min::OFFSET_STACK_RETURN_1) = min::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [9] return 
  rts
.segment Data
  a_1: .byte 0
}

    // code segment
.segment Code
  // multiply
// __register(A) char multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [20] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // __calc_lib_start
// void calc_lib.__calc_lib_start()
__calc_lib_start: {

    // constants

    // variables

    // __calc_lib_start::@return
  // [1] return 
  rts
}

    // Exported Global Data

} // namespace
