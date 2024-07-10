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

    // [6] phi from main to main::@1 [phi:main->main::@1]
  // [6] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbum1=vbuc1 
  lda #0
  sta x
  // main::@1
__b1:
  // [7] if(main::x#2<$28) goto main::@3 -- vbum1_lt_vbuc1_then_la1 
  lda x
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
  // [9] phi main::i#2 = 0 [phi:main::@2->main::@6#0] -- vbum1=vbuc1 
  lda #0
  sta i
  // main::@6
__b6:
  // [10] if(main::i#2<3) goto main::@7 -- vbum1_lt_vbuc1_then_la1 
  lda i
  cmp #3
  bcc __b7
  // [11] phi from main::@6 to main::@8 [phi:main::@6->main::@8]
  // [11] phi main::i1#2 = 0 [phi:main::@6->main::@8#0] -- vbum1=vbuc1 
  lda #0
  sta i1
  // main::@8
__b8:
  // [12] if(main::i1#2<3) goto main::@9 -- vbum1_lt_vbuc1_then_la1 
  lda i1
  cmp #3
  bcc __b9
  // main::@return
  // [13] return 
  rts
  // main::@9
__b9:
  // [14] main::$7 = main::i1#2 + 2 -- vbuxx=vbum1_plus_2 
  ldx i1
  inx
  inx
  // [15] main::$8 = main::i1#2 - 2 -- vbum1=vbum2_minus_2 
  lda i1
  sec
  sbc #2
  sta main__8
  // [16] plus::a = main::$7 -- vbum1=vbuxx 
  stx calc_lib.plus.a
  // [17] plus::b = main::$8 -- vbum1=vbum2 
  sta calc_lib.plus.b
  // [18] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [19] main::r#2 = plus::return -- vbum1=vbum2 
  lda calc_lib.plus.return
  sta r
  // [20] main::$10 = main::i1#2 + 2 -- vbuxx=vbum1_plus_2 
  ldx i1
  inx
  inx
  // [21] main::$11 = main::$8 -- vbuaa=vbum1 
  lda main__8
  // [22] min::a = main::$10 -- vbum1=vbuxx 
  stx calc_lib.min.a
  // [23] min::b = main::$11 -- vbum1=vbuaa 
  sta calc_lib.min.b
  // [24] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [25] main::$12 = min::return -- vbuaa=vbum1 
  lda calc_lib.min.return
  // [26] main::r#3 = main::r#2 + main::$12 -- vbuaa=vbum1_plus_vbuaa 
  clc
  adc r
  // [27] main::$14 = main::r#3 - 1 -- vbuaa=vbuaa_minus_1 
  sec
  sbc #1
  // [28] *screen = main::$14 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [29] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [30] main::i1#1 = ++ main::i1#2 -- vbum1=_inc_vbum1 
  inc i1
  // [11] phi from main::@9 to main::@8 [phi:main::@9->main::@8]
  // [11] phi main::i1#2 = main::i1#1 [phi:main::@9->main::@8#0] -- register_copy 
  jmp __b8
  // main::@7
__b7:
  // [31] main::$3 = main::i#2 + 1 -- vbuxx=vbum1_plus_1 
  ldx i
  inx
  // [32] plus::a = main::i#2 -- vbum1=vbum2 
  lda i
  sta calc_lib.plus.a
  // [33] plus::b = main::$3 -- vbum1=vbuxx 
  stx calc_lib.plus.b
  // [34] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [35] main::r#1 = plus::return -- vbuxx=vbum1 
  ldx calc_lib.plus.return
  // [36] main::$5 = main::r#1 - 1 -- vbuxx=vbuxx_minus_1 
  dex
  // [37] *screen = main::$5 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (screen),y
  // [38] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [39] main::i#1 = ++ main::i#2 -- vbum1=_inc_vbum1 
  inc i
  // [9] phi from main::@7 to main::@6 [phi:main::@7->main::@6]
  // [9] phi main::i#2 = main::i#1 [phi:main::@7->main::@6#0] -- register_copy 
  jmp __b6
  // [40] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [40] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [41] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [42] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [6] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [6] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [43] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [44] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [45] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [40] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [40] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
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

    // variables

    // code segment
.segment Code
  // plus
// __mem() char calc_lib.plus(__mem() char a, __mem() char b)
plus: {

    // constants

    // variables

    // [6] plus::r#0 = plus::a + plus::b -- vbuaa=vbum1_plus_vbum2 
  lda a
  clc
  adc b
  // [7] multiply::d#0 = plus::r#0
  // [8] call multiply
  // [13] phi from plus to multiply [phi:plus->multiply]
  // [13] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [9] multiply::return#0 = multiply::return#2
  // plus::@1
  // [10] plus::$1 = multiply::return#0
  // [11] plus::return = plus::$1 -- vbum1=vbuaa 
  sta return
  // plus::@return
  // [12] return 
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

    // [0] multiply::d#1 = min::a - min::b -- vbuaa=vbum1_minus_vbum2 
  lda a
  sec
  sbc b
  // [1] call multiply
  // [13] phi from min to multiply [phi:min->multiply]
  // [13] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [2] multiply::return#1 = multiply::return#2
  // min::@1
  // [3] min::$1 = multiply::return#1
  // [4] min::return = min::$1 -- vbum1=vbuaa 
  sta return
  // min::@return
  // [5] return 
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

    // [14] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [15] return 
  rts
}

    // Exported Global Data

} // namespace
