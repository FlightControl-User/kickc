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
  // [15] plus::a = main::a1#0 -- vbum1=vbum2 
  tya
  sta calc_lib.plus.a
  // [16] plus::b = main::b#0 -- vbum1=vbum2 
  lda b
  sta calc_lib.plus.b
  // [17] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [18] main::r#2 = plus::return -- vbum1=vbum2 
  lda calc_lib.plus.return
  sta r
  // [19] min::a = main::a1#0 -- vbum1=vbum2 
  lda a1
  sta calc_lib.min.a
  // [20] min::b = main::b#0 -- vbum1=vbum2 
  lda b
  sta calc_lib.min.b
  // [21] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [22] main::$10 = min::return -- vbuaa=vbum1 
  lda calc_lib.min.return
  // [23] main::r#3 = main::r#2 + main::$10 -- vbuaa=vbum1_plus_vbuaa 
  clc
  adc r
  // [24] main::$12 = main::r#3 - main::b#0 -- vbuaa=vbuaa_minus_vbum1 
  sec
  sbc b
  // [25] main::$13 = main::$12 + main::a1#0 -- vbuaa=vbuaa_plus_vbum1 
  clc
  adc a1
  // [26] *screen = main::$13 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [27] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [28] main::i1#1 = ++ main::i1#2 -- vbum1=_inc_vbum1 
  inc i1
  // [10] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [10] phi main::i1#2 = main::i1#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [29] main::a#0 = main::i#2 + 1 -- vbum1=vbum2_plus_1 
  ldy i
  iny
  sty a
  // [30] main::$2 = main::a#0 + 1 -- vbuxx=vbum1_plus_1 
  ldx a
  inx
  // [31] main::$3 = main::i#2 - main::a#0 -- vbuaa=vbum1_minus_vbum2 
  lda i
  sec
  sbc a
  // [32] plus::a = main::$2 -- vbum1=vbuxx 
  stx calc_lib.plus.a
  // [33] plus::b = main::$3 -- vbum1=vbuaa 
  sta calc_lib.plus.b
  // [34] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [35] main::r#1 = plus::return -- vbuaa=vbum1 
  lda calc_lib.plus.return
  // [36] main::$5 = main::r#1 - main::a#0 -- vbuaa=vbuaa_minus_vbum1 
  sec
  sbc a
  // [37] *screen = main::$5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [38] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [39] main::i#1 = ++ main::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [8] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [8] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  a: .byte 0
.segment Data
  i: .byte 0
.segment Data
  a1: .byte 0
.segment Data
  b: .byte 0
.segment Data
  r: .byte 0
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
  // [44] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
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

    // variables

    // code segment
.segment Code
  // plus
// __mem() char calc_lib.plus(__mem() char a, __mem() char b)
plus: {

    // constants

    // variables

    // [8] plus::r#0 = plus::a + plus::b -- vbuaa=vbum1_plus_vbum2 
  lda a
  clc
  adc b
  // [9] multiply::d#0 = plus::r#0
  // [10] call multiply
  // [15] phi from plus to multiply [phi:plus->multiply]
  // [15] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [11] multiply::return#0 = multiply::return#2
  // plus::@1
  // [12] plus::$1 = multiply::return#0
  // [13] plus::return = plus::$1 -- vbum1=vbuaa 
  sta return
  // plus::@return
  // [14] return 
  rts
.segment Data
  a: .byte 0
.segment Data
  b: .byte 0
.segment Data
  return: .byte 0
}

    // code segment
.segment Code
  // min
// __mem() char calc_lib.min(__mem() char a, __mem() char b)
min: {

    // constants

    // variables

    // [2] multiply::d#1 = min::a - min::b -- vbuaa=vbum1_minus_vbum2 
  lda a
  sec
  sbc b
  // [3] call multiply
  // [15] phi from min to multiply [phi:min->multiply]
  // [15] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [4] multiply::return#1 = multiply::return#2
  // min::@1
  // [5] min::$1 = multiply::return#1
  // [6] min::return = min::$1 -- vbum1=vbuaa 
  sta return
  // min::@return
  // [7] return 
  rts
.segment Data
  a: .byte 0
.segment Data
  b: .byte 0
.segment Data
  return: .byte 0
}

    // code segment
.segment Code
  // multiply
// __register(A) char multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [16] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [17] return 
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
