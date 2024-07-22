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

  .label main__1 = $1c
  .label r = $1d
  .label r_1 = $1e
  .label r_2 = $1f
  .label r_3 = $20
  .label r_4 = $21
  .label x = $22
  .label y = $23
    // [8] phi from main to main::@1 [phi:main->main::@1]
  // [8] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@1
__b1:
  // [9] if(main::x#2<$28) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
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
  // [13] stackpush(char) = 2 -- _stackpushbyte_=vbuc1 
  lda #2
  pha
  // [14] stackpush(char) = 4 -- _stackpushbyte_=vbuc1 
  lda #4
  pha
  // [15] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [17] main::r#2 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r
  // [18] main::$1 = main::r#2 - 1 -- vbuz1=vbuz2_minus_1 
  tax
  dex
  stx.z main__1
  // [19] *screen = main::$1 -- _deref_pbuz1=vbuz2 
  txa
  ldy #0
  sta (screen),y
  // [20] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [21] stackpush(char) = 9 -- _stackpushbyte_=vbuc1 
  lda #9
  pha
  // [22] stackpush(char) = 7 -- _stackpushbyte_=vbuc1 
  lda #7
  pha
  // [23] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [25] main::r#3 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r_1
  // [26] *screen = main::r#3 -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [27] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [28] stackpush(char) = $1f -- _stackpushbyte_=vbuc1 
  lda #$1f
  pha
  // [29] stackpush(char) = 8 -- _stackpushbyte_=vbuc1 
  lda #8
  pha
  // [30] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [32] main::r#4 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r_2
  // [33] *screen = main::r#4 -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [34] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [35] stackpush(char) = $26 -- _stackpushbyte_=vbuc1 
  lda #$26
  pha
  // [36] stackpush(char) = $f -- _stackpushbyte_=vbuc1 
  lda #$f
  pha
  // [37] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [39] main::r#5 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r_3
  // [40] *screen = main::r#5 -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [41] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [42] stackpush(char) = $b -- _stackpushbyte_=vbuc1 
  lda #$b
  pha
  // [43] stackpush(char) = $c -- _stackpushbyte_=vbuc1 
  lda #$c
  pha
  // [44] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [46] main::r#6 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z r_4
  // [47] *screen = main::r#6 -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [48] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [49] return 
  rts
  // [50] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [50] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // main::@3
__b3:
  // [51] if(main::y#2<$19) goto main::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcc __b4
  // main::@5
  // [52] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [8] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [8] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [53] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [54] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [55] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [50] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [50] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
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
  // [3] call __calc_lib_start
  // [62] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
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
    // [10] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [11] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [12] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a_1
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
    // [2] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [3] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [4] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbuz1_minus_vbuaa 
  eor #$ff
  sec
  adc.z a_1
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
