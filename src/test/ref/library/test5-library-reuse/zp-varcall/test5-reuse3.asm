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

  .label a = $1c
  .label a1 = $1d
  .label b = $1e
  .label i = $1f
  .label i1 = $20
  .label r = $21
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
  // [13] plus::a = main::a1#0 -- vbuz1=vbuz2 
  tya
  sta.z calc_lib.plus.a
  // [14] plus::b = main::b#0 -- vbuz1=vbuz2 
  lda.z b
  sta.z calc_lib.plus.b
  // [15] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [16] main::r#2 = plus::return -- vbuz1=vbuz2 
  lda.z calc_lib.plus.return
  sta.z r
  // [17] min::a = main::a1#0 -- vbuz1=vbuz2 
  lda.z a1
  sta.z calc_lib.min.a
  // [18] min::b = main::b#0 -- vbuz1=vbuz2 
  lda.z b
  sta.z calc_lib.min.b
  // [19] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [20] main::$10 = min::return -- vbuaa=vbuz1 
  lda.z calc_lib.min.return
  // [21] main::r#3 = main::r#2 + main::$10 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z r
  // [22] main::$12 = main::r#3 - main::b#0 -- vbuaa=vbuaa_minus_vbuz1 
  sec
  sbc.z b
  // [23] main::$13 = main::$12 + main::a1#0 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z a1
  // [24] *screen = main::$13 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [25] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [26] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [8] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [8] phi main::i1#2 = main::i1#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [27] main::a#0 = main::i#2 + 1 -- vbuz1=vbuz2_plus_1 
  ldy.z i
  iny
  sty.z a
  // [28] main::$2 = main::a#0 + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z a
  inx
  // [29] main::$3 = main::i#2 - main::a#0 -- vbuaa=vbuz1_minus_vbuz2 
  lda.z i
  sec
  sbc.z a
  // [30] plus::a = main::$2 -- vbuz1=vbuxx 
  stx.z calc_lib.plus.a
  // [31] plus::b = main::$3 -- vbuz1=vbuaa 
  sta.z calc_lib.plus.b
  // [32] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [33] main::r#1 = plus::return -- vbuaa=vbuz1 
  lda.z calc_lib.plus.return
  // [34] main::$5 = main::r#1 - main::a#0 -- vbuaa=vbuaa_minus_vbuz1 
  sec
  sbc.z a
  // [35] *screen = main::$5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [36] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [37] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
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

    // variables

    // code segment
.segment Code
  // plus
// __zp($17) char calc_lib.plus(__zp($18) char a, __zp($19) char b)
plus: {

    // constants

    // variables

  .label a = $19
  .label b = $1a
  .label return = $1b
    // [6] plus::r#0 = plus::a + plus::b -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a
  clc
  adc.z b
  // [7] multiply::d#0 = plus::r#0
  // [8] call multiply
  // [13] phi from plus to multiply [phi:plus->multiply]
  // [13] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [9] multiply::return#0 = multiply::return#2
  // plus::@1
  // [10] plus::$1 = multiply::return#0
  // [11] plus::return = plus::$1 -- vbuz1=vbuaa 
  sta.z return
  // plus::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // min
// __zp($17) char calc_lib.min(__zp($18) char a, __zp($19) char b)
min: {

    // constants

    // variables

  .label a = $19
  .label b = $1a
  .label return = $1b
    // [0] multiply::d#1 = min::a - min::b -- vbuaa=vbuz1_minus_vbuz2 
  lda.z a
  sec
  sbc.z b
  // [1] call multiply
  // [13] phi from min to multiply [phi:min->multiply]
  // [13] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [2] multiply::return#1 = multiply::return#2
  // min::@1
  // [3] min::$1 = multiply::return#1
  // [4] min::return = min::$1 -- vbuz1=vbuaa 
  sta.z return
  // min::@return
  // [5] return 
  rts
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
