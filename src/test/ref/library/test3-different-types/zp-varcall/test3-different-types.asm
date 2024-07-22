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

  .label r = $2d
  .label r_1 = $31
  .label r_2 = $35
  .label r_3 = $39
  .label r_4 = $3d
  .label x = $41
    // [14] phi from main to main::@1 [phi:main->main::@1]
  // [14] phi screen#18 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [14] phi main::x#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@1
__b1:
  // [15] if(main::x#2<$28) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcs !__b2+
  jmp __b2
!__b2:
  // main::@2
  // [16] *((char *) 1024) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta $400
  // [17] min::a = $10116 -- vduz1=vduc1 
  lda #<$10116
  sta.z calc_lib.min.a
  lda #>$10116
  sta.z calc_lib.min.a+1
  lda #<$10116>>$10
  sta.z calc_lib.min.a+2
  lda #>$10116>>$10
  sta.z calc_lib.min.a+3
  // [18] min::b = $10100 -- vduz1=vduc1 
  lda #<$10100
  sta.z calc_lib.min.b
  lda #>$10100
  sta.z calc_lib.min.b+1
  lda #<$10100>>$10
  sta.z calc_lib.min.b+2
  lda #>$10100>>$10
  sta.z calc_lib.min.b+3
  // [19] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [20] main::r#2 = min::return -- vduz1=vduz2 
  lda.z calc_lib.min.return
  sta.z r
  lda.z calc_lib.min.return+1
  sta.z r+1
  lda.z calc_lib.min.return+2
  sta.z r+2
  lda.z calc_lib.min.return+3
  sta.z r+3
  // [21] *(++(char *) 1024) = main::r#2 -- _deref_pbuc1=vduz1 
  lda.z r
  sta $400+1
  // [22] plus::a = $205 -- vwuz1=vwuc1 
  lda #<$205
  sta.z calc_lib.plus.a
  lda #>$205
  sta.z calc_lib.plus.a+1
  // [23] plus::b = $20b -- vwuz1=vwuc1 
  lda #<$20b
  sta.z calc_lib.plus.b
  lda #>$20b
  sta.z calc_lib.plus.b+1
  // [24] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [25] main::r#3 = plus::return -- vduz1=vwuz2 
  lda.z calc_lib.plus.return
  sta.z r_1
  lda.z calc_lib.plus.return+1
  sta.z r_1+1
  lda #0
  sta.z r_1+2
  sta.z r_1+3
  // [26] *(++++(char *) 1024) = main::r#3 -- _deref_pbuc1=vduz1 
  lda.z r_1
  sta $400+1+1
  // [27] min::a = $a0 -- vduz1=vbuc1 
  lda #$a0
  sta.z calc_lib.min.a
  lda #0
  sta.z calc_lib.min.a+1
  sta.z calc_lib.min.a+2
  sta.z calc_lib.min.a+3
  // [28] min::b = $44 -- vduz1=vbuc1 
  lda #$44
  sta.z calc_lib.min.b
  lda #0
  sta.z calc_lib.min.b+1
  sta.z calc_lib.min.b+2
  sta.z calc_lib.min.b+3
  // [29] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [30] main::r#4 = min::return -- vduz1=vduz2 
  lda.z calc_lib.min.return
  sta.z r_2
  lda.z calc_lib.min.return+1
  sta.z r_2+1
  lda.z calc_lib.min.return+2
  sta.z r_2+2
  lda.z calc_lib.min.return+3
  sta.z r_2+3
  // [31] *(++++++(char *) 1024) = main::r#4 -- _deref_pbuc1=vduz1 
  lda.z r_2
  sta $400+1+1+1
  // [32] min::a = $34716c -- vduz1=vduc1 
  lda #<$34716c
  sta.z calc_lib.min.a
  lda #>$34716c
  sta.z calc_lib.min.a+1
  lda #<$34716c>>$10
  sta.z calc_lib.min.a+2
  lda #>$34716c>>$10
  sta.z calc_lib.min.a+3
  // [33] min::b = $347110 -- vduz1=vduc1 
  lda #<$347110
  sta.z calc_lib.min.b
  lda #>$347110
  sta.z calc_lib.min.b+1
  lda #<$347110>>$10
  sta.z calc_lib.min.b+2
  lda #>$347110>>$10
  sta.z calc_lib.min.b+3
  // [34] callexecute min  -- call_var_near 
  jsr calc_lib.min
  // [35] main::r#5 = min::return -- vduz1=vduz2 
  lda.z calc_lib.min.return
  sta.z r_3
  lda.z calc_lib.min.return+1
  sta.z r_3+1
  lda.z calc_lib.min.return+2
  sta.z r_3+2
  lda.z calc_lib.min.return+3
  sta.z r_3+3
  // [36] *(++++++++(char *) 1024) = main::r#5 -- _deref_pbuc1=vduz1 
  lda.z r_3
  sta $400+1+1+1+1
  // [37] plus::a = $b -- vwuz1=vbuc1 
  lda #<$b
  sta.z calc_lib.plus.a
  lda #>$b
  sta.z calc_lib.plus.a+1
  // [38] plus::b = $c -- vwuz1=vbuc1 
  lda #<$c
  sta.z calc_lib.plus.b
  lda #>$c
  sta.z calc_lib.plus.b+1
  // [39] callexecute plus  -- call_var_near 
  jsr calc_lib.plus
  // [40] main::r#6 = plus::return -- vduz1=vwuz2 
  lda.z calc_lib.plus.return
  sta.z r_4
  lda.z calc_lib.plus.return+1
  sta.z r_4+1
  lda #0
  sta.z r_4+2
  sta.z r_4+3
  // [41] *(++++++++++(char *) 1024) = main::r#6 -- _deref_pbuc1=vduz1 
  lda.z r_4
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
  // [45] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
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
// __zp($1b) unsigned int calc_lib.plus(__zp($1f) unsigned int a, __zp($21) unsigned int b)
plus: {

    // constants

    // variables

  .label a = $25
  .label b = $27
  .label plus__1 = $19
  .label r = $29
  .label return = $2b
    // [8] plus::r#0 = plus::a + plus::b -- vwuz1=vwuz2_plus_vwuz3 
  lda.z a
  clc
  adc.z b
  sta.z r
  lda.z a+1
  adc.z b+1
  sta.z r+1
  // [9] multiply::m#0 = plus::r#0 -- vduz1=vwuz2 
  lda.z r
  sta.z multiply.m
  lda.z r+1
  sta.z multiply.m+1
  lda #0
  sta.z multiply.m+2
  sta.z multiply.m+3
  // [10] call multiply
  jsr multiply
  // [11] multiply::return#0 = multiply::return#1
  // plus::@1
  // [12] plus::$1 = multiply::return#0
  // [13] plus::return = (unsigned int)plus::$1 -- vwuz1=_word_vduz2 
  lda.z plus__1
  sta.z return
  lda.z plus__1+1
  sta.z return+1
  // plus::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // min
// __zp($17) unsigned long calc_lib.min(__zp($23) unsigned long a, __zp($27) unsigned long b)
min: {

    // constants

    // variables

  .label a = $1d
  .label b = $21
  .label min__1 = $19
  .label return = $19
    // [2] divide::d#0 = min::a - min::b -- vduz1=vduz2_minus_vduz3 
  lda.z a
  sec
  sbc.z b
  sta.z divide.d
  lda.z a+1
  sbc.z b+1
  sta.z divide.d+1
  lda.z a+2
  sbc.z b+2
  sta.z divide.d+2
  lda.z a+3
  sbc.z b+3
  sta.z divide.d+3
  // [3] call divide
  jsr divide
  // [4] divide::return#0 = divide::return#1
  // min::@1
  // [5] min::$1 = divide::return#0
  // [6] min::return = min::$1
  // min::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // multiply
// __zp($17) unsigned long multiply(__zp($17) unsigned long m)
multiply: {

    // constants

    // variables

  .label m = $19
  .label return = $19
    // [17] multiply::return#1 = multiply::m#0 << 1 -- vduz1=vduz1_rol_1 
  asl.z return
  rol.z return+1
  rol.z return+2
  rol.z return+3
  // multiply::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // divide
// __zp($17) unsigned long divide(__zp($17) unsigned long d)
divide: {

    // constants

    // variables

  .label d = $19
  .label return = $19
    // [15] divide::return#1 = divide::d#0 >> 1 -- vduz1=vduz1_ror_1 
  lsr.z return+3
  ror.z return+2
  ror.z return+1
  ror.z return
  // divide::@return
  // [16] return 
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
