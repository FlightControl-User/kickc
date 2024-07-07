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
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(__mem() char x, __mem() char y)
gotoxy: {

    // constants

    // variables

    // [57] if(gotoxy::y<$19+1) goto gotoxy::@1 -- vbum1_lt_vbuc1_then_la1 
  lda y
  cmp #$19+1
  bcc __b1
  // gotoxy::@2
  // [58] gotoxy::y = 0 -- vbum1=vbuc1 
  lda #0
  sta y
  // gotoxy::@1
__b1:
  // [59] if(gotoxy::x<$28) goto gotoxy::@return -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  bcc __breturn
  // gotoxy::@3
  // [60] gotoxy::x = 0 -- vbum1=vbuc1 
  lda #0
  sta x
  // gotoxy::@return
__breturn:
  // [61] return 
  rts
.segment Data
  x: .byte 0
.segment Data
  y: .byte 0
}

    // code segment
.segment Code
  // conio_c64_init
// Set initial cursor position
// void conio_c64_init()
conio_c64_init: {

    // constants
  // Position cursor at current line
  .label BASIC_CURSOR_LINE = $d6

    // variables

    // [49] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbuaa=_deref_pbuc1 
  lda.z BASIC_CURSOR_LINE
  // [50] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19
  bcc __b1
  // [52] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [52] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbuaa=vbuc1 
  lda #$19-1
  // [51] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [52] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [52] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [53] gotoxy::x = 0 -- vbum1=vbuc1 
  lda #0
  sta gotoxy.x
  // [54] gotoxy::y = conio_c64_init::line#2 -- vbum1=vbuaa 
  sta gotoxy.y
  // [55] callexecute gotoxy  -- call_vprc1 
  jsr gotoxy
  // conio_c64_init::@return
  // [56] return 
  rts
}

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
  // [9] *screen = $f -- _deref_pbuz1=vbuc1 
  lda #$f
  ldy #0
  sta (screen),y
  // [10] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [11] plus::a = 2 -- vbum1=vbuc1 
  lda #2
  sta calc_lib.plus.a
  // [12] plus::b = 4 -- vbum1=vbuc1 
  lda #4
  sta calc_lib.plus.b
  // [13] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [14] main::r#2 = plus::return -- vbuaa=vbum1 
  lda calc_lib.plus.return
  // [15] main::$1 = main::r#2 - 1 -- vbuaa=vbuaa_minus_1 
  sec
  sbc #1
  // [16] *screen = main::$1 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [17] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [18] plus::a = 9 -- vbum1=vbuc1 
  lda #9
  sta calc_lib.plus.a
  // [19] plus::b = 7 -- vbum1=vbuc1 
  lda #7
  sta calc_lib.plus.b
  // [20] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [21] main::r#3 = plus::return -- vbuaa=vbum1 
  lda calc_lib.plus.return
  // [22] *screen = main::r#3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [23] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [24] min::a = $1f -- vbum1=vbuc1 
  lda #$1f
  sta calc_lib.min.a
  // [25] min::b = 8 -- vbum1=vbuc1 
  lda #8
  sta calc_lib.min.b
  // [26] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [27] main::r#4 = min::return -- vbuaa=vbum1 
  lda calc_lib.min.return
  // [28] *screen = main::r#4 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [29] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [30] min::a = $26 -- vbum1=vbuc1 
  lda #$26
  sta calc_lib.min.a
  // [31] min::b = $f -- vbum1=vbuc1 
  lda #$f
  sta calc_lib.min.b
  // [32] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [33] main::r#5 = min::return -- vbuaa=vbum1 
  lda calc_lib.min.return
  // [34] *screen = main::r#5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [35] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [36] plus::a = $b -- vbum1=vbuc1 
  lda #$b
  sta calc_lib.plus.a
  // [37] plus::b = $c -- vbum1=vbuc1 
  lda #$c
  sta calc_lib.plus.b
  // [38] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [39] main::r#6 = plus::return -- vbuaa=vbum1 
  lda calc_lib.plus.return
  // [40] *screen = main::r#6 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [41] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [42] return 
  rts
  // [43] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [43] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [44] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [45] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [6] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [6] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [46] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [47] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [48] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [43] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [43] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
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
