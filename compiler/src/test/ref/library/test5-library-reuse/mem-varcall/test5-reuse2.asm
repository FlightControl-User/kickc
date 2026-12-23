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
  // [16] main::$7 = main::i1#2 + 2 -- vbuxx=vbum1_plus_2 
  ldx i1
  inx
  inx
  // [17] main::$8 = main::i1#2 - 2 -- vbum1=vbum2_minus_2 
  lda i1
  sec
  sbc #2
  sta main__8
  // [18] plus::a = main::$7 -- vbum1=vbuxx 
  stx calc_lib.plus.a
  // [19] plus::b = main::$8 -- vbum1=vbum2 
  sta calc_lib.plus.b
  // [20] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [21] main::r#2 = plus::return -- vbum1=vbum2 
  lda calc_lib.plus.return
  sta r
  // [22] main::$10 = main::i1#2 + 2 -- vbuxx=vbum1_plus_2 
  ldx i1
  inx
  inx
  // [23] main::$11 = main::$8 -- vbuaa=vbum1 
  lda main__8
  // [24] min::a = main::$10 -- vbum1=vbuxx 
  stx calc_lib.min.a
  // [25] min::b = main::$11 -- vbum1=vbuaa 
  sta calc_lib.min.b
  // [26] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [27] main::$12 = min::return -- vbuaa=vbum1 
  lda calc_lib.min.return
  // [28] main::r#3 = main::r#2 + main::$12 -- vbuaa=vbum1_plus_vbuaa 
  clc
  adc r
  // [29] main::$14 = main::r#3 - 1 -- vbuaa=vbuaa_minus_1 
  sec
  sbc #1
  // [30] *screen = main::$14 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [31] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [32] main::i1#1 = ++ main::i1#2 -- vbum1=_inc_vbum1 
  inc i1
  // [13] phi from main::@9 to main::@8 [phi:main::@9->main::@8]
  // [13] phi main::i1#2 = main::i1#1 [phi:main::@9->main::@8#0] -- register_copy 
  jmp __b8
  // main::@7
__b7:
  // [33] main::$3 = main::i#2 + 1 -- vbuxx=vbum1_plus_1 
  ldx i
  inx
  // [34] plus::a = main::i#2 -- vbum1=vbum2 
  lda i
  sta calc_lib.plus.a
  // [35] plus::b = main::$3 -- vbum1=vbuxx 
  stx calc_lib.plus.b
  // [36] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [37] main::r#1 = plus::return -- vbuxx=vbum1 
  ldx calc_lib.plus.return
  // [38] main::$5 = main::r#1 - 1 -- vbuxx=vbuxx_minus_1 
  dex
  // [39] *screen = main::$5 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (screen),y
  // [40] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [41] main::i#1 = ++ main::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [11] phi from main::@7 to main::@6 [phi:main::@7->main::@6]
  // [11] phi main::i#2 = main::i#1 [phi:main::@7->main::@6#0] -- register_copy 
  jmp __b6
  // [42] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [42] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [43] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [44] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [8] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [8] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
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
  // [47] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [42] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [42] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
.segment Data
  main__8: .byte 0
.segment Data
  x: .byte 0
.segment Data
  i: .byte 0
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
  // [52] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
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
