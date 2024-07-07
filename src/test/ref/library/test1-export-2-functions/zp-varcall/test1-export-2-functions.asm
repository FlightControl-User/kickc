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

  .label r = $17
  .label screen = $18
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label x = $1d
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
  // [13] plus::a = 5 -- vbuz1=vbuc1 
  lda #5
  sta.z calc.plus.a
  // [14] plus::b = 6 -- vbuz1=vbuc1 
  lda #6
  sta.z calc.plus.b
  // [15] callexecute plus  -- call_var_near 
  jsr calc.plus
  // [16] main::$0 = plus::return -- vbuaa=vbuz1 
  lda.z calc.plus.return
  // [17] r = main::$0 -- vbuz1=vbuaa 
  sta.z r
  // [18] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [19] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [20] min::a = $35 -- vbuz1=vbuc1 
  lda #$35
  sta.z calc.min.a
  // [21] min::b = $14 -- vbuz1=vbuc1 
  lda #$14
  sta.z calc.min.b
  // [22] callexecute min  -- call_var_near 
  jsr calc.min
  // [23] main::$1 = min::return -- vbuaa=vbuz1 
  lda.z calc.min.return
  // [24] r = main::$1 -- vbuz1=vbuaa 
  sta.z r
  // [25] *screen = r -- _deref_pbuz1=vbuz2 
  ldy #0
  sta (screen),y
  // [26] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [27] return 
  rts
  // [28] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [28] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [29] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [30] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [7] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [7] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [31] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [32] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [33] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [28] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [28] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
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

    // variables

    // code segment
.segment Code
  // plus
// __zp($17) char calc.plus(__zp($18) char a, __zp($19) char b)
plus: {

    // constants

    // variables

  .label a = $1a
  .label b = $1b
  .label return = $1c
    // [3] plus::$0 = plus::a + plus::b -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a
  clc
  adc.z b
  // [4] plus::return = plus::$0 -- vbuz1=vbuaa 
  sta.z return
  // plus::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // min
// __zp($17) char calc.min(__zp($18) char a, __zp($19) char b)
min: {

    // constants

    // variables

  .label a = $1a
  .label b = $1b
  .label return = $1c
    // [0] min::r#0 = min::a - min::b -- vbuaa=vbuz1_minus_vbuz2 
  lda.z a
  sec
  sbc.z b
  // [1] min::return = min::r#0 -- vbuz1=vbuaa 
  sta.z return
  // min::@return
  // [2] return 
  rts
}

    // Exported Global Data

} // namespace
