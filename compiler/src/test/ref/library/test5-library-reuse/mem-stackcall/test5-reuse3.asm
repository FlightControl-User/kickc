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

    // [7] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [8] phi from main to main::@1 [phi:main->main::@1]
  // [8] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // main::@1
__b1:
  // [9] if(main::i#2<3) goto main::@2 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #3
  bcc __b2
  // [10] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [10] phi main::i1#2 = 0 [phi:main::@1->main::@3#0] -- vbum1=vbuc1 
  lda #0
  sta i1
  // main::@3
__b3:
  // [11] if(main::i1#2<3) goto main::@4 -- vbum1_lt_vbuc1_then_la1 
  lda i1
  cmp #3
  bcc __b4
  // main::@return
  // [12] return 
  rts
  // main::@4
__b4:
  // [13] main::a1#0 = main::i1#2 + 1 -- vbum1=vbum2_plus_1 
  ldy i1
  iny
  sty a1
  // [14] main::b#0 = main::i1#2 - main::a1#0 -- vbum1=vbum2_minus_vbum3 
  lda i1
  sec
  sbc a1
  sta b
  // [15] stackpush(char) = main::a1#0 -- _stackpushbyte_=vbum1 
  tya
  pha
  // [16] stackpush(char) = main::b#0 -- _stackpushbyte_=vbum1 
  lda b
  pha
  // [17] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [19] main::r#2 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r_1
  // [20] stackpush(char) = main::a1#0 -- _stackpushbyte_=vbum1 
  lda a1
  pha
  // [21] stackpush(char) = main::b#0 -- _stackpushbyte_=vbum1 
  lda b
  pha
  // [22] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [24] main::$10 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta main__10
  // [25] main::r#3 = main::r#2 + main::$10 -- vbum1=vbum2_plus_vbum3 
  lda r_1
  clc
  adc main__10
  sta r_2
  // [26] main::$12 = main::r#3 - main::b#0 -- vbum1=vbum2_minus_vbum3 
  sec
  sbc b
  sta main__12
  // [27] main::$13 = main::$12 + main::a1#0 -- vbum1=vbum2_plus_vbum3 
  clc
  adc a1
  sta main__13
  // [28] *screen = main::$13 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [29] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [30] main::i1#1 = ++ main::i1#2 -- vbum1=_inc_vbum1 
  inc i1
  // [10] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [10] phi main::i1#2 = main::i1#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [31] main::a#0 = main::i#2 + 1 -- vbum1=vbum2_plus_1 
  ldy i
  iny
  sty a
  // [32] main::$2 = main::a#0 + 1 -- vbum1=vbum2_plus_1 
  iny
  sty main__2
  // [33] main::$3 = main::i#2 - main::a#0 -- vbum1=vbum2_minus_vbum3 
  lda i
  sec
  sbc a
  sta main__3
  // [34] stackpush(char) = main::$2 -- _stackpushbyte_=vbum1 
  tya
  pha
  // [35] stackpush(char) = main::$3 -- _stackpushbyte_=vbum1 
  lda main__3
  pha
  // [36] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [38] main::r#1 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r
  // [39] main::$5 = main::r#1 - main::a#0 -- vbum1=vbum2_minus_vbum3 
  sec
  sbc a
  sta main__5
  // [40] *screen = main::$5 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [41] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [42] main::i#1 = ++ main::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [8] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [8] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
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
  // [3] call __calc_lib_start
  // [49] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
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
