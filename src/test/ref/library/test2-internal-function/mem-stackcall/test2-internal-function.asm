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
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(__mem() char x, __mem() char y)
gotoxy: {

    // constants
  .const OFFSET_STACK_X = 1
  .const OFFSET_STACK_Y = 0

    // variables

    // [63] gotoxy::x#0 = stackidx(char,gotoxy::OFFSET_STACK_X) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_X,x
  sta x
  // [64] gotoxy::y#0 = stackidx(char,gotoxy::OFFSET_STACK_Y) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_Y,x
  sta y
  // [65] if(gotoxy::y#0<$19+1) goto gotoxy::@1 -- vbum1_lt_vbuc1_then_la1 
  cmp #$19+1
  // [66] phi from gotoxy to gotoxy::@2 [phi:gotoxy->gotoxy::@2]
  // gotoxy::@2
  // gotoxy::@1
  // [67] if(gotoxy::x#0<$28) goto gotoxy::@return -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  // [68] phi from gotoxy::@1 to gotoxy::@3 [phi:gotoxy::@1->gotoxy::@3]
  // gotoxy::@3
  // gotoxy::@return
  // [69] return 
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

    // [54] conio_c64_init::line#0 = *conio_c64_init::BASIC_CURSOR_LINE -- vbum1=_deref_pbuc1 
  lda.z BASIC_CURSOR_LINE
  sta line
  // [55] if(conio_c64_init::line#0<$19) goto conio_c64_init::@2 -- vbum1_lt_vbuc1_then_la1 
  cmp #$19
  bcc __b1
  // [57] phi from conio_c64_init to conio_c64_init::@1 [phi:conio_c64_init->conio_c64_init::@1]
  // [57] phi conio_c64_init::line#2 = $19-1 [phi:conio_c64_init->conio_c64_init::@1#0] -- vbum1=vbuc1 
  lda #$19-1
  sta line
  // [56] phi from conio_c64_init to conio_c64_init::@2 [phi:conio_c64_init->conio_c64_init::@2]
  // conio_c64_init::@2
  // [57] phi from conio_c64_init::@2 to conio_c64_init::@1 [phi:conio_c64_init::@2->conio_c64_init::@1]
  // [57] phi conio_c64_init::line#2 = conio_c64_init::line#0 [phi:conio_c64_init::@2->conio_c64_init::@1#0] -- register_copy 
  // conio_c64_init::@1
__b1:
  // [58] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
  lda #0
  pha
  // [59] stackpush(char) = conio_c64_init::line#2 -- _stackpushbyte_=vbum1 
  lda line
  pha
  // [60] callexecute gotoxy  -- call_vprc1 
  jsr gotoxy
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // conio_c64_init::@return
  // [62] return 
  rts
.segment Data
  line: .byte 0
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
  // [11] stackpush(char) = 2 -- _stackpushbyte_=vbuc1 
  lda #2
  pha
  // [12] stackpush(char) = 4 -- _stackpushbyte_=vbuc1 
  lda #4
  pha
  // [13] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [15] main::r#2 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r
  // [16] main::$1 = main::r#2 - 1 -- vbum1=vbum2_minus_1 
  tax
  dex
  stx main__1
  // [17] *screen = main::$1 -- _deref_pbuz1=vbum2 
  txa
  ldy #0
  sta (screen),y
  // [18] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [19] stackpush(char) = 9 -- _stackpushbyte_=vbuc1 
  lda #9
  pha
  // [20] stackpush(char) = 7 -- _stackpushbyte_=vbuc1 
  lda #7
  pha
  // [21] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [23] main::r#3 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r_1
  // [24] *screen = main::r#3 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [25] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [26] stackpush(char) = $1f -- _stackpushbyte_=vbuc1 
  lda #$1f
  pha
  // [27] stackpush(char) = 8 -- _stackpushbyte_=vbuc1 
  lda #8
  pha
  // [28] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [30] main::r#4 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r_2
  // [31] *screen = main::r#4 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [32] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [33] stackpush(char) = $26 -- _stackpushbyte_=vbuc1 
  lda #$26
  pha
  // [34] stackpush(char) = $f -- _stackpushbyte_=vbuc1 
  lda #$f
  pha
  // [35] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [37] main::r#5 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r_3
  // [38] *screen = main::r#5 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [39] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [40] stackpush(char) = $b -- _stackpushbyte_=vbuc1 
  lda #$b
  pha
  // [41] stackpush(char) = $c -- _stackpushbyte_=vbuc1 
  lda #$c
  pha
  // [42] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [44] main::r#6 = stackpull(char) -- vbum1=_stackpullbyte_ 
  pla
  sta r_4
  // [45] *screen = main::r#6 -- _deref_pbuz1=vbum2 
  ldy #0
  sta (screen),y
  // [46] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [47] return 
  rts
  // [48] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [48] phi main::y#2 = 0 [phi:main::@1->main::@3#0] -- vbum1=vbuc1 
  lda #0
  sta y
  // main::@3
__b3:
  // [49] if(main::y#2<$19) goto main::@4 -- vbum1_lt_vbuc1_then_la1 
  lda y
  cmp #$19
  bcc __b4
  // main::@5
  // [50] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [6] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [6] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [51] *screen = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [52] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [53] main::y#1 = ++ main::y#2 -- vbum1=_inc_vbum1 
  inc y
  // [48] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [48] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
.segment Data
  main__1: .byte 0
.segment Data
  r: .byte 0
.segment Data
  r_1: .byte 0
.segment Data
  r_2: .byte 0
.segment Data
  r_3: .byte 0
.segment Data
  r_4: .byte 0
.segment Data
  y: .byte 0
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
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // plus
// __register(A) char calc_lib.plus(__mem() char a, __register(A) char b)
plus: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [8] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  // [9] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [10] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbum1_plus_vbuaa 
  clc
  adc a_1
  // [11] multiply::d#0 = plus::r#0
  // [12] call multiply
  // [17] phi from plus to multiply [phi:plus->multiply]
  // [17] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [13] multiply::return#0 = multiply::return#2
  // plus::@1
  // [14] plus::return#0 = multiply::return#0
  // plus::@return
  // [15] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [16] return 
  rts
.segment Data
  a_1: .byte 0
}

    // code segment
.segment Code
  // min
// __register(A) char calc_lib.min(__mem() char a, __register(A) char b)
min: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [0] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbum1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  // [1] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [2] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbum1_minus_vbuaa 
  eor #$ff
  sec
  adc a_1
  // [3] call multiply
  // [17] phi from min to multiply [phi:min->multiply]
  // [17] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [4] multiply::return#1 = multiply::return#2
  // min::@1
  // [5] min::return#0 = multiply::return#1
  // min::@return
  // [6] stackidx(char,min::OFFSET_STACK_RETURN_1) = min::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [7] return 
  rts
.segment Data
  a_1: .byte 0
}

    // code segment
.segment Code
  // multiply
// __register(A) char multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [18] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [19] return 
  rts
}

    // Exported Global Data

} // namespace
