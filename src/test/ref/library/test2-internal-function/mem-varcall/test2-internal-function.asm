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
  // [11] *screen = $f -- _deref_pbuz1=vbuc1 
  lda #$f
  ldy #0
  sta (screen),y
  // [12] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] plus::a = 2 -- vbum1=vbuc1 
  lda #2
  sta calc_lib.plus.a
  // [14] plus::b = 4 -- vbum1=vbuc1 
  lda #4
  sta calc_lib.plus.b
  // [15] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [16] main::r#2 = plus::return -- vbuaa=vbum1 
  lda calc_lib.plus.return
  // [17] main::$1 = main::r#2 - 1 -- vbuaa=vbuaa_minus_1 
  sec
  sbc #1
  // [18] *screen = main::$1 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [19] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [20] plus::a = 9 -- vbum1=vbuc1 
  lda #9
  sta calc_lib.plus.a
  // [21] plus::b = 7 -- vbum1=vbuc1 
  lda #7
  sta calc_lib.plus.b
  // [22] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [23] main::r#3 = plus::return -- vbuaa=vbum1 
  lda calc_lib.plus.return
  // [24] *screen = main::r#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [25] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [26] min::a = $1f -- vbum1=vbuc1 
  lda #$1f
  sta calc_lib.min.a
  // [27] min::b = 8 -- vbum1=vbuc1 
  lda #8
  sta calc_lib.min.b
  // [28] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [29] main::r#4 = min::return -- vbuaa=vbum1 
  lda calc_lib.min.return
  // [30] *screen = main::r#4 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [31] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [32] min::a = $26 -- vbum1=vbuc1 
  lda #$26
  sta calc_lib.min.a
  // [33] min::b = $f -- vbum1=vbuc1 
  lda #$f
  sta calc_lib.min.b
  // [34] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [35] main::r#5 = min::return -- vbuaa=vbum1 
  lda calc_lib.min.return
  // [36] *screen = main::r#5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [37] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [38] plus::a = $b -- vbum1=vbuc1 
  lda #$b
  sta calc_lib.plus.a
  // [39] plus::b = $c -- vbum1=vbuc1 
  lda #$c
  sta calc_lib.plus.b
  // [40] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [41] main::r#6 = plus::return -- vbuaa=vbum1 
  lda calc_lib.plus.return
  // [42] *screen = main::r#6 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [43] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [44] return 
  rts
  // [45] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [45] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [46] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [47] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [8] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [8] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [48] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [49] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [50] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [45] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [45] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
.segment Data
  x: .byte 0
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
  // [55] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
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
