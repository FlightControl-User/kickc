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

    // [14] phi from main to main::@1 [phi:main->main::@1]
  // [14] phi screen#18 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [14] phi main::x#2 = 0 [phi:main->main::@1#1] -- vbum1=vbuc1 
  lda #0
  sta x
  // main::@1
__b1:
  // [15] if(main::x#2<$28) goto main::@3 -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  bcs !__b2+
  jmp __b2
!__b2:
  // main::@2
  // [16] *((char *) 1024) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta $400
  // [17] min::a = $10116 -- vdum1=vduc1 
  lda #<$10116
  sta calc_lib.min.a
  lda #>$10116
  sta calc_lib.min.a+1
  lda #<$10116>>$10
  sta calc_lib.min.a+2
  lda #>$10116>>$10
  sta calc_lib.min.a+3
  // [18] min::b = $10100 -- vdum1=vduc1 
  lda #<$10100
  sta calc_lib.min.b
  lda #>$10100
  sta calc_lib.min.b+1
  lda #<$10100>>$10
  sta calc_lib.min.b+2
  lda #>$10100>>$10
  sta calc_lib.min.b+3
  // [19] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [20] main::r#2 = min::return -- vdum1=vdum2 
  lda calc_lib.min.return
  sta r
  lda calc_lib.min.return+1
  sta r+1
  lda calc_lib.min.return+2
  sta r+2
  lda calc_lib.min.return+3
  sta r+3
  // [21] *(++(char *) 1024) = main::r#2 -- _deref_pbuc1=vdum1 
  lda r
  sta $400+1
  // [22] plus::a = $205 -- vwum1=vwuc1 
  lda #<$205
  sta calc_lib.plus.a
  lda #>$205
  sta calc_lib.plus.a+1
  // [23] plus::b = $20b -- vwum1=vwuc1 
  lda #<$20b
  sta calc_lib.plus.b
  lda #>$20b
  sta calc_lib.plus.b+1
  // [24] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [25] main::r#3 = plus::return -- vdum1=vwum2 
  lda calc_lib.plus.return
  sta r_1
  lda calc_lib.plus.return+1
  sta r_1+1
  lda #0
  sta r_1+2
  sta r_1+3
  // [26] *(++++(char *) 1024) = main::r#3 -- _deref_pbuc1=vdum1 
  lda r_1
  sta $400+1+1
  // [27] min::a = $a0 -- vdum1=vbuc1 
  lda #$a0
  sta calc_lib.min.a
  lda #0
  sta calc_lib.min.a+1
  sta calc_lib.min.a+2
  sta calc_lib.min.a+3
  // [28] min::b = $44 -- vdum1=vbuc1 
  lda #$44
  sta calc_lib.min.b
  lda #0
  sta calc_lib.min.b+1
  sta calc_lib.min.b+2
  sta calc_lib.min.b+3
  // [29] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [30] main::r#4 = min::return -- vdum1=vdum2 
  lda calc_lib.min.return
  sta r_2
  lda calc_lib.min.return+1
  sta r_2+1
  lda calc_lib.min.return+2
  sta r_2+2
  lda calc_lib.min.return+3
  sta r_2+3
  // [31] *(++++++(char *) 1024) = main::r#4 -- _deref_pbuc1=vdum1 
  lda r_2
  sta $400+1+1+1
  // [32] min::a = $34716c -- vdum1=vduc1 
  lda #<$34716c
  sta calc_lib.min.a
  lda #>$34716c
  sta calc_lib.min.a+1
  lda #<$34716c>>$10
  sta calc_lib.min.a+2
  lda #>$34716c>>$10
  sta calc_lib.min.a+3
  // [33] min::b = $347110 -- vdum1=vduc1 
  lda #<$347110
  sta calc_lib.min.b
  lda #>$347110
  sta calc_lib.min.b+1
  lda #<$347110>>$10
  sta calc_lib.min.b+2
  lda #>$347110>>$10
  sta calc_lib.min.b+3
  // [34] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [35] main::r#5 = min::return -- vdum1=vdum2 
  lda calc_lib.min.return
  sta r_3
  lda calc_lib.min.return+1
  sta r_3+1
  lda calc_lib.min.return+2
  sta r_3+2
  lda calc_lib.min.return+3
  sta r_3+3
  // [36] *(++++++++(char *) 1024) = main::r#5 -- _deref_pbuc1=vdum1 
  lda r_3
  sta $400+1+1+1+1
  // [37] plus::a = $b -- vwum1=vbuc1 
  lda #<$b
  sta calc_lib.plus.a
  lda #>$b
  sta calc_lib.plus.a+1
  // [38] plus::b = $c -- vwum1=vbuc1 
  lda #<$c
  sta calc_lib.plus.b
  lda #>$c
  sta calc_lib.plus.b+1
  // [39] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [40] main::r#6 = plus::return -- vdum1=vwum2 
  lda calc_lib.plus.return
  sta r_4
  lda calc_lib.plus.return+1
  sta r_4+1
  lda #0
  sta r_4+2
  sta r_4+3
  // [41] *(++++++++++(char *) 1024) = main::r#6 -- _deref_pbuc1=vdum1 
  lda r_4
  sta $400+1+1+1+1+1
  // main::@return
  // [42] return 
  rts
  // [43] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [43] phi screen#12 = screen#18 [phi:main::@1->main::@3#0] -- register_copy 
  // [43] phi main::y#2 = 0 [phi:main::@1->main::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [44] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [45] main::x#1 = ++ main::x#2 -- vbum1=_inc_vbum1 
  inc x
  // [14] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [14] phi screen#18 = screen#12 [phi:main::@5->main::@1#0] -- register_copy 
  // [14] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [46] *screen#12 = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [47] screen#7 = ++ screen#12 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [48] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [43] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [43] phi screen#12 = screen#7 [phi:main::@4->main::@3#0] -- register_copy 
  // [43] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#1] -- register_copy 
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
  // [11] phi from __start::@1 to __calc_lib_start [phi:__start::@1->__calc_lib_start]
  jsr calc_lib.__calc_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call main
  // [13] phi from __start::@2 to main [phi:__start::@2->main]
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
// __mem() unsigned int calc_lib.plus(__mem() unsigned int a, __mem() unsigned int b)
plus: {

    // constants

    // variables

    // [8] plus::r#0 = plus::a + plus::b -- vwum1=vwum2_plus_vwum3 
  lda a
  clc
  adc b
  sta r
  lda a+1
  adc b+1
  sta r+1
  // [9] multiply::m#0 = plus::r#0 -- vdum1=vwum2 
  lda r
  sta multiply.m
  lda r+1
  sta multiply.m+1
  lda #0
  sta multiply.m+2
  sta multiply.m+3
  // [10] call multiply
  jsr multiply
  // [11] multiply::return#0 = multiply::return#1
  // plus::@1
  // [12] plus::$1 = multiply::return#0 -- vdum1=vdum2 
  lda multiply.return
  sta plus__1
  lda multiply.return+1
  sta plus__1+1
  lda multiply.return+2
  sta plus__1+2
  lda multiply.return+3
  sta plus__1+3
  // [13] plus::return = (unsigned int)plus::$1 -- vwum1=_word_vdum2 
  lda plus__1
  sta return
  lda plus__1+1
  sta return+1
  // plus::@return
  // [14] return 
  rts
.segment Data
  a: .word 0
.segment Data
  b: .word 0
.segment Data
  return: .word 0
.segment Data
  plus__1: .dword 0
.segment Data
  r: .word 0
}

    // code segment
.segment Code
  // min
// __mem() unsigned long calc_lib.min(__mem() unsigned long a, __mem() unsigned long b)
min: {

    // constants

    // variables

    // [2] divide::d#0 = min::a - min::b -- vdum1=vdum2_minus_vdum3 
  lda a
  sec
  sbc b
  sta divide.d
  lda a+1
  sbc b+1
  sta divide.d+1
  lda a+2
  sbc b+2
  sta divide.d+2
  lda a+3
  sbc b+3
  sta divide.d+3
  // [3] call divide
  jsr divide
  // [4] divide::return#0 = divide::return#1
  // min::@1
  // [5] min::$1 = divide::return#0 -- vdum1=vdum2 
  lda divide.return
  sta min__1
  lda divide.return+1
  sta min__1+1
  lda divide.return+2
  sta min__1+2
  lda divide.return+3
  sta min__1+3
  // [6] min::return = min::$1
  // min::@return
  // [7] return 
  rts
.segment Data
  a: .dword 0
.segment Data
  b: .dword 0
.segment Data
  .label return = min__1
.segment Data
  min__1: .dword 0
}

    // code segment
.segment Code
  // multiply
// __mem() unsigned long multiply(__mem() unsigned long m)
multiply: {

    // constants

    // variables

    // [17] multiply::return#1 = multiply::m#0 << 1 -- vdum1=vdum1_rol_1 
  asl return
  rol return+1
  rol return+2
  rol return+3
  // multiply::@return
  // [18] return 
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

    // [15] divide::return#1 = divide::d#0 >> 1 -- vdum1=vdum1_ror_1 
  lsr return+3
  ror return+2
  ror return+1
  ror return
  // divide::@return
  // [16] return 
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
