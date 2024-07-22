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

    // [16] phi from main to main::@1 [phi:main->main::@1]
  // [16] phi screen#18 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [16] phi main::x#2 = 0 [phi:main->main::@1#1] -- vbum1=vbuc1 
  lda #0
  sta x
  // main::@1
__b1:
  // [17] if(main::x#2<$28) goto main::@3 -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  bcs !__b2+
  jmp __b2
!__b2:
  // main::@2
  // [18] *((char *) 1024) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta $400
  // [19] stackpush(unsigned long) = $10116 -- _stackpushdword_=vduc1 
  lda #>$10116>>$10
  pha
  lda #<$10116>>$10
  pha
  lda #>$10116
  pha
  lda #<$10116
  pha
  // [20] stackpush(unsigned long) = $10100 -- _stackpushdword_=vduc1 
  lda #>$10100>>$10
  pha
  lda #<$10100>>$10
  pha
  lda #>$10100
  pha
  lda #<$10100
  pha
  // [21] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [23] main::r#2 = stackpull(unsigned long) -- vdum1=_stackpulldword_ 
  pla
  sta r
  pla
  sta r+1
  pla
  sta r+2
  pla
  sta r+3
  // [24] *(++(char *) 1024) = main::r#2 -- _deref_pbuc1=vdum1 
  lda r
  sta $400+1
  // [25] stackpush(unsigned int) = $205 -- _stackpushword_=vwuc1 
  lda #>$205
  pha
  lda #<$205
  pha
  // [26] stackpush(unsigned int) = $20b -- _stackpushword_=vwuc1 
  lda #>$20b
  pha
  lda #<$20b
  pha
  // [27] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [29] main::r#3 = stackpull(unsigned int) -- vdum1=_stackpullword_ 
  pla
  sta r_1
  pla
  sta r_1+1
  lda #0
  sta r_1+2
  sta r_1+3
  // [30] *(++++(char *) 1024) = main::r#3 -- _deref_pbuc1=vdum1 
  lda r_1
  sta $400+1+1
  // [31] stackpush(unsigned long) = $a0 -- _stackpushdword_=vduc1 
  lda #>$a0>>$10
  pha
  lda #<$a0>>$10
  pha
  lda #>$a0
  pha
  lda #<$a0
  pha
  // [32] stackpush(unsigned long) = $44 -- _stackpushdword_=vduc1 
  lda #>$44>>$10
  pha
  lda #<$44>>$10
  pha
  lda #>$44
  pha
  lda #<$44
  pha
  // [33] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [35] main::r#4 = stackpull(unsigned long) -- vdum1=_stackpulldword_ 
  pla
  sta r_2
  pla
  sta r_2+1
  pla
  sta r_2+2
  pla
  sta r_2+3
  // [36] *(++++++(char *) 1024) = main::r#4 -- _deref_pbuc1=vdum1 
  lda r_2
  sta $400+1+1+1
  // [37] stackpush(unsigned long) = $34716c -- _stackpushdword_=vduc1 
  lda #>$34716c>>$10
  pha
  lda #<$34716c>>$10
  pha
  lda #>$34716c
  pha
  lda #<$34716c
  pha
  // [38] stackpush(unsigned long) = $347110 -- _stackpushdword_=vduc1 
  lda #>$347110>>$10
  pha
  lda #<$347110>>$10
  pha
  lda #>$347110
  pha
  lda #<$347110
  pha
  // [39] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [41] main::r#5 = stackpull(unsigned long) -- vdum1=_stackpulldword_ 
  pla
  sta r_3
  pla
  sta r_3+1
  pla
  sta r_3+2
  pla
  sta r_3+3
  // [42] *(++++++++(char *) 1024) = main::r#5 -- _deref_pbuc1=vdum1 
  lda r_3
  sta $400+1+1+1+1
  // [43] stackpush(unsigned int) = $b -- _stackpushword_=vbuc1 
  lda #0
  pha
  lda #<$b
  pha
  // [44] stackpush(unsigned int) = $c -- _stackpushword_=vbuc1 
  lda #0
  pha
  lda #<$c
  pha
  // [45] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [47] main::r#6 = stackpull(unsigned int) -- vdum1=_stackpullword_ 
  pla
  sta r_4
  pla
  sta r_4+1
  lda #0
  sta r_4+2
  sta r_4+3
  // [48] *(++++++++++(char *) 1024) = main::r#6 -- _deref_pbuc1=vdum1 
  lda r_4
  sta $400+1+1+1+1+1
  // main::@return
  // [49] return 
  rts
  // [50] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [50] phi screen#12 = screen#18 [phi:main::@1->main::@3#0] -- register_copy 
  // [50] phi main::y#2 = 0 [phi:main::@1->main::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [51] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [52] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [16] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [16] phi screen#18 = screen#12 [phi:main::@5->main::@1#0] -- register_copy 
  // [16] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [53] *screen#12 = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [54] screen#7 = ++ screen#12 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [55] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [50] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [50] phi screen#12 = screen#7 [phi:main::@4->main::@3#0] -- register_copy 
  // [50] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#1] -- register_copy 
  jmp __b3
.segment Data
  r: .dword 0
.segment Data
  r_1: .dword 0
.segment Data
  r_2: .dword 0
.segment Data
  r_3: .dword 0
.segment Data
  r_4: .dword 0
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

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call __calc_lib_start
  // [13] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
  jsr calc_lib.__calc_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call main
  // [15] phi from __start::@2 to main [phi:__start::@2->main]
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
// __mem() unsigned int calc_lib.plus(__mem() unsigned int a, __mem() unsigned int b)
plus: {

    // constants
  .const OFFSET_STACK_A = 2
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_2 = 2

    // variables

    // [10] plus::a#0 = stackidx(unsigned int,plus::OFFSET_STACK_A) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  lda STACK_BASE+OFFSET_STACK_A+1,x
  sta a_1+1
  // [11] plus::b#0 = stackidx(unsigned int,plus::OFFSET_STACK_B) -- vwum1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  sta b_1
  lda STACK_BASE+OFFSET_STACK_B+1,x
  sta b_1+1
  // [12] plus::r#0 = plus::a#0 + plus::b#0 -- vwum1=vwum1_plus_vwum2 
  clc
  lda r
  adc b_1
  sta r
  lda r+1
  adc b_1+1
  sta r+1
  // [13] multiply::m#0 = plus::r#0 -- vdum1=vwum2 
  lda r
  sta multiply.m
  lda r+1
  sta multiply.m+1
  lda #0
  sta multiply.m+2
  sta multiply.m+3
  // [14] call multiply
  jsr multiply
  // [15] multiply::return#0 = multiply::return#1
  // plus::@1
  // [16] plus::$1 = multiply::return#0 -- vdum1=vdum2 
  lda multiply.return
  sta plus__1
  lda multiply.return+1
  sta plus__1+1
  lda multiply.return+2
  sta plus__1+2
  lda multiply.return+3
  sta plus__1+3
  // [17] plus::return#0 = (unsigned int)plus::$1 -- vwum1=_word_vdum2 
  lda plus__1
  sta return
  lda plus__1+1
  sta return+1
  // plus::@return
  // [18] stackidx(unsigned int,plus::OFFSET_STACK_RETURN_2) = plus::return#0 -- _stackidxword_vbuc1=vwum1 
  tsx
  lda return
  sta STACK_BASE+OFFSET_STACK_RETURN_2,x
  lda return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_2+1,x
  // [19] return 
  rts
.segment Data
  plus__1: .dword 0
.segment Data
  a_1: .word 0
.segment Data
  b_1: .word 0
.segment Data
  .label r = a_1
.segment Data
  return: .word 0
}

    // code segment
.segment Code
  // min
// __mem() unsigned long calc_lib.min(__mem() unsigned long a, __mem() unsigned long b)
min: {

    // constants
  .const OFFSET_STACK_A = 4
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_4 = 4

    // variables

    // [2] min::a#0 = stackidx(unsigned long,min::OFFSET_STACK_A) -- vdum1=_stackidxdword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta a_1
  lda STACK_BASE+OFFSET_STACK_A+1,x
  sta a_1+1
  lda STACK_BASE+OFFSET_STACK_A+2,x
  sta a_1+2
  lda STACK_BASE+OFFSET_STACK_A+3,x
  sta a_1+3
  // [3] min::b#0 = stackidx(unsigned long,min::OFFSET_STACK_B) -- vdum1=_stackidxdword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  sta b_1
  lda STACK_BASE+OFFSET_STACK_B+1,x
  sta b_1+1
  lda STACK_BASE+OFFSET_STACK_B+2,x
  sta b_1+2
  lda STACK_BASE+OFFSET_STACK_B+3,x
  sta b_1+3
  // [4] divide::d#0 = min::a#0 - min::b#0 -- vdum1=vdum2_minus_vdum3 
  lda a_1
  sec
  sbc b_1
  sta divide.d
  lda a_1+1
  sbc b_1+1
  sta divide.d+1
  lda a_1+2
  sbc b_1+2
  sta divide.d+2
  lda a_1+3
  sbc b_1+3
  sta divide.d+3
  // [5] call divide
  jsr divide
  // [6] divide::return#0 = divide::return#1
  // min::@1
  // [7] min::return#0 = divide::return#0 -- vdum1=vdum2 
  lda divide.return
  sta return
  lda divide.return+1
  sta return+1
  lda divide.return+2
  sta return+2
  lda divide.return+3
  sta return+3
  // min::@return
  // [8] stackidx(unsigned long,min::OFFSET_STACK_RETURN_4) = min::return#0 -- _stackidxdword_vbuc1=vdum1 
  tsx
  lda return
  sta STACK_BASE+OFFSET_STACK_RETURN_4,x
  lda return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_4+1,x
  lda return+2
  sta STACK_BASE+OFFSET_STACK_RETURN_4+2,x
  lda return+3
  sta STACK_BASE+OFFSET_STACK_RETURN_4+3,x
  // [9] return 
  rts
.segment Data
  a_1: .dword 0
.segment Data
  b_1: .dword 0
.segment Data
  return: .dword 0
}

    // code segment
.segment Code
  // multiply
// __mem() unsigned long multiply(__mem() unsigned long m)
multiply: {

    // constants

    // variables

    // [22] multiply::return#1 = multiply::m#0 << 1 -- vdum1=vdum1_rol_1 
  asl return
  rol return+1
  rol return+2
  rol return+3
  // multiply::@return
  // [23] return 
  rts
.segment Data
  m: .dword 0
.segment Data
  .label return = m
}

    // code segment
.segment Code
  // divide
// __mem() unsigned long divide(__mem() unsigned long d)
divide: {

    // constants

    // variables

    // [20] divide::return#1 = divide::d#0 >> 1 -- vdum1=vdum1_ror_1 
  lsr return+3
  ror return+2
  ror return+1
  ror return
  // divide::@return
  // [21] return 
  rts
.segment Data
  d: .dword 0
.segment Data
  .label return = d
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
