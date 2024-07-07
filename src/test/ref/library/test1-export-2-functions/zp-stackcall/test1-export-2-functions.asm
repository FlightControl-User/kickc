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
    // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@1
__b1:
  // [8] if(main::x#2<$28) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcc __b2
  // main::@2
  // [9] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [10] r = $f -- vbuz1=vbuc1 
  lda #$f
  sta.z r
  // [11] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [12] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] stackpush(char) = 5 -- _stackpushbyte_=vbuc1 
  lda #5
  pha
  // [14] stackpush(char) = 6 -- _stackpushbyte_=vbuc1 
  lda #6
  pha
  // [15] callexecute plus  -- call_stack_near 
  jsr calc.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [17] main::$0 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z main__0
  // [18] r = main::$0 -- vbuz1=vbuz2 
  sta.z r
  // [19] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [20] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [21] stackpush(char) = $35 -- _stackpushbyte_=vbuc1 
  lda #$35
  pha
  // [22] stackpush(char) = $14 -- _stackpushbyte_=vbuc1 
  lda #$14
  pha
  // [23] callexecute min  -- call_stack_near 
  jsr calc.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [25] main::$1 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z main__1
  // [26] r = main::$1 -- vbuz1=vbuz2 
  sta.z r
  // [27] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [28] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [29] return 
  rts
  // [30] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [30] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // main::@3
__b3:
  // [31] if(main::y#2<$19) goto main::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #$19
  bcc __b4
  // main::@5
  // [32] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [7] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [7] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [33] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [34] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [35] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [30] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [30] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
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
  // [4] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [5] return 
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
    // [5] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [6] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [7] plus::return#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a_1
  // plus::@return
  // [8] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [9] return 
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
    // [0] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  // [1] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [2] min::return#0 = min::a#0 - min::b#0 -- vbuaa=vbuz1_minus_vbuaa 
  eor #$ff
  sec
  adc.z a_1
  // min::@return
  // [3] stackidx(char,min::OFFSET_STACK_RETURN_1) = min::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [4] return 
  rts
}

    // Exported Global Data

} // namespace
