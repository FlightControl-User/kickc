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

    // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbum1=vbuc1 
  lda #0
  sta x
  // main::@1
__b1:
  // [8] if(main::x#2<$28) goto main::@3 -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  bcc __b2
  // main::@2
  // [9] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [10] r = $f -- vbum1=vbuc1 
  lda #$f
  sta r
  // [11] *screen = r -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [12] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] plus::a = 5 -- vbum1=vbuc1 
  lda #5
  sta calc.plus.a
  // [14] plus::b = 6 -- vbum1=vbuc1 
  lda #6
  sta calc.plus.b
  // [15] callexecute plus  -- call_var_near 
  jsr calc.plus
  // [16] main::$0 = plus::return -- vbuaa=vbum1 
  lda calc.plus.return
  // [17] r = main::$0 -- vbum1=vbuaa 
  sta r
  // [18] *screen = r -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [19] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [20] min::a = $35 -- vbum1=vbuc1 
  lda #$35
  sta calc.min.a
  // [21] min::b = $14 -- vbum1=vbuc1 
  lda #$14
  sta calc.min.b
  // [22] callexecute min  -- call_var_near 
  jsr calc.min
  // [23] main::$1 = min::return -- vbuaa=vbum1 
  lda calc.min.return
  // [24] r = main::$1 -- vbum1=vbuaa 
  sta r
  // [25] *screen = r -- _deref_pbuz1=vbum2 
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
  // [30] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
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
  // [1] r = 0 -- vbum1=vbuc1 
  lda #0
  sta r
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
.segment Data
  r: .byte 0

.namespace calc {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // plus
// __mem() char calc.plus(__mem() char a, __mem() char b)
plus: {

    // constants

    // variables

    // [3] plus::$0 = plus::a + plus::b -- vbuaa=vbum1_plus_vbum2 
  lda a
  clc
  adc b
  // [4] plus::return = plus::$0 -- vbum1=vbuaa 
  sta return
  // plus::@return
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
  // min
// __mem() char calc.min(__mem() char a, __mem() char b)
min: {

    // constants

    // variables

    // [0] min::r#0 = min::a - min::b -- vbuaa=vbum1_minus_vbum2 
  lda a
  sec
  sbc b
  // [1] min::return = min::r#0 -- vbum1=vbuaa 
  sta return
  // min::@return
  // [2] return 
  rts
.segment Data
  a: .byte 0
.segment Data
  b: .byte 0
.segment Data
  return: .byte 0
}

    // Exported Global Data

} // namespace
