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

    // [5] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [6] phi from main to main::@1 [phi:main->main::@1]
  // [6] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // main::@1
__b1:
  // [7] if(main::i#2<3) goto main::@2 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #3
  bcc __b2
  // [8] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [8] phi main::i1#2 = 0 [phi:main::@1->main::@3#0] -- vbum1=vbuc1 
  lda #0
  sta i1
  // main::@3
__b3:
  // [9] if(main::i1#2<3) goto main::@4 -- vbum1_lt_vbuc1_then_la1 
  lda i1
  cmp #3
  bcc __b4
  // main::@return
  // [10] return 
  rts
  // main::@4
__b4:
  // [11] main::a1#0 = main::i1#2 + 1 -- vbum1=vbum2_plus_1 
  ldy i1
  iny
  sty a1
  // [12] main::b#0 = main::i1#2 - main::a1#0 -- vbum1=vbum2_minus_vbum3 
  lda i1
  sec
  sbc a1
  sta b
  // [13] stackpush(char) = main::a1#0 -- _stackpushbyte_=vbum1 
  tya
  pha
  // [14] stackpush(char) = main::b#0 -- _stackpushbyte_=vbum1 
  lda b
  pha
  // [15] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [17] main::r#2 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r_1
  // [18] stackpush(char) = main::a1#0 -- _stackpushbyte_=vbum1 
  lda a1
  pha
  // [19] stackpush(char) = main::b#0 -- _stackpushbyte_=vbum1 
  lda b
  pha
  // [20] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [22] main::$10 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta main__10
  // [23] main::r#3 = main::r#2 + main::$10 -- vbum1=vbum2_plus_vbum3 
  lda r_1
  clc
  adc main__10
  sta r_2
  // [24] main::$12 = main::r#3 - main::b#0 -- vbum1=vbum2_minus_vbum3 
  sec
  sbc b
  sta main__12
  // [25] main::$13 = main::$12 + main::a1#0 -- vbum1=vbum2_plus_vbum3 
  clc
  adc a1
  sta main__13
  // [26] *screen = main::$13 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [27] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [28] main::i1#1 = ++ main::i1#2 -- vbum1=_inc_vbum1 
  inc i1
  // [8] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [8] phi main::i1#2 = main::i1#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [29] main::a#0 = main::i#2 + 1 -- vbum1=vbum2_plus_1 
  ldy i
  iny
  sty a
  // [30] main::$2 = main::a#0 + 1 -- vbum1=vbum2_plus_1 
  iny
  sty main__2
  // [31] main::$3 = main::i#2 - main::a#0 -- vbum1=vbum2_minus_vbum3 
  lda i
  sec
  sbc a
  sta main__3
  // [32] stackpush(char) = main::$2 -- _stackpushbyte_=vbum1 
  tya
  pha
  // [33] stackpush(char) = main::$3 -- _stackpushbyte_=vbum1 
  lda main__3
  pha
  // [34] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [36] main::r#1 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r
  // [37] main::$5 = main::r#1 - main::a#0 -- vbum1=vbum2_minus_vbum3 
  sec
  sbc a
  sta main__5
  // [38] *screen = main::$5 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [39] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [40] main::i#1 = ++ main::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [6] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [6] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  main__2: .byte 0
.segment Data
  main__3: .byte 0
.segment Data
  main__5: .byte 0
.segment Data
  main__10: .byte 0
.segment Data
  main__12: .byte 0
.segment Data
  main__13: .byte 0
.segment Data
  a: .byte 0
.segment Data
  r: .byte 0
.segment Data
  i: .byte 0
.segment Data
  a1: .byte 0
.segment Data
  b: .byte 0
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
// __register(A) char calc_lib.plus(__mem() char a, __register(A) char b)
plus: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [8] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  // [9] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [10] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbum1_plus_vbuaa 
  clc
  adc a_1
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

    // [0] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  // [1] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [2] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbum1_minus_vbuaa 
  eor #$ff
  sec
  adc a_1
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

    // [18] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [19] return 
  rts
}

    // Exported Global Data

} // namespace
