  // Commodore 64 PRG executable file
.file [name="calc-lib.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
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

  .label r = $33
  .label r_1 = $37
  .label r_2 = $3b
  .label r_3 = $3f
  .label r_4 = $43
  .label x = $47
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi screen#18 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::x#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@1
__b1:
  // [2] if(main::x#2<$28) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$28
  bcs !__b2+
  jmp __b2
!__b2:
  // main::@2
  // [3] *((char *) 1024) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta $400
  // [4] stackpush(unsigned long) = $10116 -- _stackpushdword_=vduc1 
  lda #>$10116>>$10
  pha
  lda #<$10116>>$10
  pha
  lda #>$10116
  pha
  lda #<$10116
  pha
  // [5] stackpush(unsigned long) = $10100 -- _stackpushdword_=vduc1 
  lda #>$10100>>$10
  pha
  lda #<$10100>>$10
  pha
  lda #>$10100
  pha
  lda #<$10100
  pha
  // [6] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [8] main::r#2 = stackpull(unsigned long) -- vduz1=_stackpulldword_ 
  pla
  sta.z r
  pla
  sta.z r+1
  pla
  sta.z r+2
  pla
  sta.z r+3
  // [9] *(++(char *) 1024) = main::r#2 -- _deref_pbuc1=vduz1 
  lda.z r
  sta $400+1
  // [10] stackpush(unsigned int) = $205 -- _stackpushword_=vwuc1 
  lda #>$205
  pha
  lda #<$205
  pha
  // [11] stackpush(unsigned int) = $20b -- _stackpushword_=vwuc1 
  lda #>$20b
  pha
  lda #<$20b
  pha
  // [12] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [14] main::r#3 = stackpull(unsigned int)
  .assert "Missing ASM fragment Fragment not found Fragment not found vduz1=_stackpullword_. Attempted variations vduz1=_stackpullword_ ", 0, 1
  // [15] *(++++(char *) 1024) = main::r#3 -- _deref_pbuc1=vduz1 
  lda.z r_1
  sta $400+1+1
  // [16] stackpush(unsigned long) = $a0 -- _stackpushdword_=vduc1 
  lda #>$a0>>$10
  pha
  lda #<$a0>>$10
  pha
  lda #>$a0
  pha
  lda #<$a0
  pha
  // [17] stackpush(unsigned long) = $44 -- _stackpushdword_=vduc1 
  lda #>$44>>$10
  pha
  lda #<$44>>$10
  pha
  lda #>$44
  pha
  lda #<$44
  pha
  // [18] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [20] main::r#4 = stackpull(unsigned long) -- vduz1=_stackpulldword_ 
  pla
  sta.z r_2
  pla
  sta.z r_2+1
  pla
  sta.z r_2+2
  pla
  sta.z r_2+3
  // [21] *(++++++(char *) 1024) = main::r#4 -- _deref_pbuc1=vduz1 
  lda.z r_2
  sta $400+1+1+1
  // [22] stackpush(unsigned long) = $34716c -- _stackpushdword_=vduc1 
  lda #>$34716c>>$10
  pha
  lda #<$34716c>>$10
  pha
  lda #>$34716c
  pha
  lda #<$34716c
  pha
  // [23] stackpush(unsigned long) = $347110 -- _stackpushdword_=vduc1 
  lda #>$347110>>$10
  pha
  lda #<$347110>>$10
  pha
  lda #>$347110
  pha
  lda #<$347110
  pha
  // [24] callexecute min  -- call_stack_near 
  jsr calc_lib.min
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [26] main::r#5 = stackpull(unsigned long) -- vduz1=_stackpulldword_ 
  pla
  sta.z r_3
  pla
  sta.z r_3+1
  pla
  sta.z r_3+2
  pla
  sta.z r_3+3
  // [27] *(++++++++(char *) 1024) = main::r#5 -- _deref_pbuc1=vduz1 
  lda.z r_3
  sta $400+1+1+1+1
  // [28] stackpush(unsigned int) = $b -- _stackpushword_=vbuc1 
  lda #0
  pha
  lda #<$b
  pha
  // [29] stackpush(unsigned int) = $c -- _stackpushword_=vbuc1 
  lda #0
  pha
  lda #<$c
  pha
  // [30] callexecute plus  -- call_stack_near 
  jsr calc_lib.plus
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [32] main::r#6 = stackpull(unsigned int)
  .assert "Missing ASM fragment Fragment not found Fragment not found vduz1=_stackpullword_. Attempted variations vduz1=_stackpullword_ ", 0, 1
  // [33] *(++++++++++(char *) 1024) = main::r#6 -- _deref_pbuc1=vduz1 
  lda.z r_4
  sta $400+1+1+1+1+1
  // main::@return
  // [34] return 
  rts
  // [35] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [35] phi screen#12 = screen#18 [phi:main::@1->main::@3#0] -- register_copy 
  // [35] phi main::y#2 = 0 [phi:main::@1->main::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [36] if(main::y#2<$19) goto main::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b4
  // main::@5
  // [37] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi screen#18 = screen#12 [phi:main::@5->main::@1#0] -- register_copy 
  // [1] phi main::x#2 = main::x#1 [phi:main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [38] *screen#12 = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen),y
  // [39] screen#7 = ++ screen#12 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [40] main::y#1 = ++ main::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [35] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [35] phi screen#12 = screen#7 [phi:main::@4->main::@3#0] -- register_copy 
  // [35] phi main::y#2 = main::y#1 [phi:main::@4->main::@3#1] -- register_copy 
  jmp __b3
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
// __zp($23) unsigned int calc_lib.plus(__zp($1b) unsigned int a, __zp($21) unsigned int b)
plus: {

    // constants
  .const OFFSET_STACK_A = 2
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_2 = 2

    // variables

  .label a = $29
  .label a_1 = $2b
  .label b = $2d
  .label b_1 = $2f
  .label plus__1 = $19
  .label r = $2b
  .label return = $31
    // [8] plus::a#0 = stackidx(unsigned int,plus::OFFSET_STACK_A) -- vwuz1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  lda STACK_BASE+OFFSET_STACK_A+1,x
  sta.z a_1+1
  // [9] plus::b#0 = stackidx(unsigned int,plus::OFFSET_STACK_B) -- vwuz1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  sta.z b_1
  lda STACK_BASE+OFFSET_STACK_B+1,x
  sta.z b_1+1
  // [10] plus::r#0 = plus::a#0 + plus::b#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z r
  adc.z b_1
  sta.z r
  lda.z r+1
  adc.z b_1+1
  sta.z r+1
  // [11] multiply::m#0 = plus::r#0 -- vduz1=vwuz2 
  lda.z r
  sta.z multiply.m
  lda.z r+1
  sta.z multiply.m+1
  lda #0
  sta.z multiply.m+2
  sta.z multiply.m+3
  // [12] call multiply
  jsr multiply
  // [13] multiply::return#0 = multiply::return#1
  // plus::@1
  // [14] plus::$1 = multiply::return#0
  // [15] plus::return#0 = (unsigned int)plus::$1 -- vwuz1=_word_vduz2 
  lda.z plus__1
  sta.z return
  lda.z plus__1+1
  sta.z return+1
  // plus::@return
  // [16] stackidx(unsigned int,plus::OFFSET_STACK_RETURN_2) = plus::return#0 -- _stackidxword_vbuc1=vwuz1 
  tsx
  lda.z return
  sta STACK_BASE+OFFSET_STACK_RETURN_2,x
  lda.z return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_2+1,x
  // [17] return 
  rts
}

    // code segment
.segment Code
  // min
// __zp($17) unsigned long calc_lib.min(__zp($17) unsigned long a, __zp($1d) unsigned long b)
min: {

    // constants
  .const OFFSET_STACK_A = 4
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_4 = 4

    // variables

  .label a = $1d
  .label a_1 = $19
  .label b = $21
  .label b_1 = $25
  .label return = $19
    // [0] min::a#0 = stackidx(unsigned long,min::OFFSET_STACK_A) -- vduz1=_stackidxdword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a_1
  lda STACK_BASE+OFFSET_STACK_A+1,x
  sta.z a_1+1
  lda STACK_BASE+OFFSET_STACK_A+2,x
  sta.z a_1+2
  lda STACK_BASE+OFFSET_STACK_A+3,x
  sta.z a_1+3
  // [1] min::b#0 = stackidx(unsigned long,min::OFFSET_STACK_B) -- vduz1=_stackidxdword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  sta.z b_1
  lda STACK_BASE+OFFSET_STACK_B+1,x
  sta.z b_1+1
  lda STACK_BASE+OFFSET_STACK_B+2,x
  sta.z b_1+2
  lda STACK_BASE+OFFSET_STACK_B+3,x
  sta.z b_1+3
  // [2] divide::d#0 = min::a#0 - min::b#0 -- vduz1=vduz1_minus_vduz2 
  lda.z divide.d
  sec
  sbc.z b_1
  sta.z divide.d
  lda.z divide.d+1
  sbc.z b_1+1
  sta.z divide.d+1
  lda.z divide.d+2
  sbc.z b_1+2
  sta.z divide.d+2
  lda.z divide.d+3
  sbc.z b_1+3
  sta.z divide.d+3
  // [3] call divide
  jsr divide
  // [4] divide::return#0 = divide::return#1
  // min::@1
  // [5] min::return#0 = divide::return#0
  // min::@return
  // [6] stackidx(unsigned long,min::OFFSET_STACK_RETURN_4) = min::return#0 -- _stackidxdword_vbuc1=vduz1 
  tsx
  lda.z return
  sta STACK_BASE+OFFSET_STACK_RETURN_4,x
  lda.z return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_4+1,x
  lda.z return+2
  sta STACK_BASE+OFFSET_STACK_RETURN_4+2,x
  lda.z return+3
  sta STACK_BASE+OFFSET_STACK_RETURN_4+3,x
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
    // [20] multiply::return#1 = multiply::m#0 << 1 -- vduz1=vduz1_rol_1 
  asl.z return
  rol.z return+1
  rol.z return+2
  rol.z return+3
  // multiply::@return
  // [21] return 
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
    // [18] divide::return#1 = divide::d#0 >> 1 -- vduz1=vduz1_ror_1 
  lsr.z return+3
  ror.z return+2
  ror.z return+1
  ror.z return
  // divide::@return
  // [19] return 
  rts
}

    // Exported Global Data

} // namespace
