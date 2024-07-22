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

  .label r = $17
  .label screen = $18
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__0 = $1d
  .label main__1 = $1e
  .label x = $1f
  .label y = $20
    // [9] phi from main to main::@1 [phi:main->main::@1]
  // [9] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@1
__b1:
  // [10] if(main::x#2<$28) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcc __b2
  // main::@2
  // [11] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [12] r = $f -- vbuz1=vbuc1 
  lda #$f
  sta.z r
  // [13] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [14] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [15] stackpush(char) = 5 -- _stackpushbyte_=vbuc1 
  lda #5
  pha
  // [16] stackpush(char) = 6 -- _stackpushbyte_=vbuc1 
  lda #6
  pha
  // [17] callexecute plus  -- call_stack_near 
  jsr calc.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [19] main::$0 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z main__0
  // [20] r = main::$0 -- vbuz1=vbuz2 
  sta.z r
  // [21] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [22] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [23] stackpush(char) = $35 -- _stackpushbyte_=vbuc1 
  lda #$35
  pha
  // [24] stackpush(char) = $14 -- _stackpushbyte_=vbuc1 
  lda #$14
  pha
  // [25] callexecute min  -- call_stack_near 
  jsr calc.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [27] main::$1 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z main__1
  // [28] r = main::$1 -- vbuz1=vbuz2 
  sta.z r
  // [29] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [30] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [31] return 
  rts
  // [32] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [32] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // main::@3
__b3:
  // [33] if(main::y#2<$19) goto main::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcc __b4
  // main::@5
  // [34] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [9] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [9] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [35] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [36] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [37] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [32] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [32] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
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
  // [1] r = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z r
  // [2] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call __calc_start
  // [44] phi from __start::@1 to __calc_start [phi:__start::@1->__calc_start]
  jsr calc.__calc_start
  // [5] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [6] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

.namespace calc {
    // File Comments
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // plus
// __register(A) char calc.plus(__zp($17) char a, __register(A) char b)
plus: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = $1a
  .label a_1 = $1b
  .label b = $1c
    // [7] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [8] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [9] plus::return#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a_1
  // plus::@return
  // [10] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [11] return 
  rts
}

    // code segment
.segment Code
  // min
// __register(A) char calc.min(__zp($17) char a, __register(A) char b)
min: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = $1a
  .label a_1 = $1b
  .label b = $1c
    // [2] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [3] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [4] min::return#0 = min::a#0 - min::b#0 -- vbuaa=vbuz1_minus_vbuaa 
  eor #$ff
  sec
  adc.z a_1
  // min::@return
  // [5] stackidx(char,min::OFFSET_STACK_RETURN_1) = min::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [6] return 
  rts
}

    // code segment
.segment Code
  // __calc_start
// void calc.__calc_start()
__calc_start: {

    // constants

    // variables

    // __calc_start::@return
  // [1] return 
  rts
}

    // Exported Global Data

} // namespace
