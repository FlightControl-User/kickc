  // Commodore 64 PRG executable file
.file [name="sinusgen16.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Generates a 16-bit signed sine
/// @file
/// Sine Generator functions using only multiplication, addition and bit shifting
///
/// Uses a single division for converting the wavelength to a reciprocal.
/// Generates sine using the series sin(x) = x - x^/3! + x^-5! - x^7/7! ...
/// Uses the approximation sin(x) = x - x^/6 + x^/128
/// Optimization possibility: Use symmetries when generating sine tables. wavelength%2==0 -> mirror symmetry over PI, wavelength%4==0 -> mirror symmetry over PI/2.
  // Global constants and variables

    // constants
  // PI*2 in u[4.28] format
  .label PI2_u4f28 = $6487ed51
  // PI in u[4.28] format
  .label PI_u4f28 = $3243f6a9
  // PI/2 in u[4.28] format
  .label PI_HALF_u4f28 = $1921fb54
  .label SIZEOF_INT = 2
  .label print_screen = $400

    // variables

  .label print_char_cursor = 2
  .label rem16u = 4
    // code segment
.segment Code
  // sin16s_gen
// Generate signed (large) unsigned int sine table - on the full -$7fff - $7fff range
// sintab - the table to generate into
// wavelength - the number of sine points in a total sine wavelength (the size of the table)
// void sin16s_gen(__zp($1a) int *sintab, unsigned int wavelength)
sin16s_gen: {

    // constants

    // variables

  .label sin16s_gen__2 = $1a
  .label sintab = $20
  .label x = $22
  .label i = $26
  .label step = $16
    // [18] call div32u16u
// u[4.28] step = PI*2/wavelength
  // [52] phi from sin16s_gen to div32u16u [phi:sin16s_gen->div32u16u]
  jsr div32u16u
  // [19] div32u16u::return#0 = div32u16u::return#1
  // sin16s_gen::@3
  // [20] sin16s_gen::step#0 = div32u16u::return#0
  // [21] phi from sin16s_gen::@3 to sin16s_gen::@1 [phi:sin16s_gen::@3->sin16s_gen::@1]
  // [21] phi sin16s_gen::sintab#2 = main::sintab1 [phi:sin16s_gen::@3->sin16s_gen::@1#0] -- pwsz1=pwsc1 
  lda #<main.sintab1
  sta.z sintab
  lda #>main.sintab1
  sta.z sintab+1
  // [21] phi sin16s_gen::x#2 = 0 [phi:sin16s_gen::@3->sin16s_gen::@1#1] -- vduz1=vduc1 
  lda #<0
  sta.z x
  sta.z x+1
  lda #<0>>$10
  sta.z x+2
  lda #>0>>$10
  sta.z x+3
  // [21] phi sin16s_gen::i#2 = 0 [phi:sin16s_gen::@3->sin16s_gen::@1#2] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
// u[4.28]
  // sin16s_gen::@1
__b1:
  // [22] if(sin16s_gen::i#2<main::wavelength) goto sin16s_gen::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>main.wavelength
  bcc __b2
  bne !+
  lda.z i
  cmp #<main.wavelength
  bcc __b2
!:
  // sin16s_gen::@return
  // [23] return 
  rts
  // sin16s_gen::@2
__b2:
  // [24] sin16s::x#0 = sin16s_gen::x#2 -- vduz1=vduz2 
  lda.z x
  sta.z sin16s.x
  lda.z x+1
  sta.z sin16s.x+1
  lda.z x+2
  sta.z sin16s.x+2
  lda.z x+3
  sta.z sin16s.x+3
  // [25] call sin16s
  jsr sin16s
  // [26] sin16s::return#0 = sin16s::return#1
  // sin16s_gen::@4
  // [27] sin16s_gen::$2 = sin16s::return#0
  // [28] *sin16s_gen::sintab#2 = sin16s_gen::$2 -- _deref_pwsz1=vwsz2 
  ldy #0
  lda.z sin16s_gen__2
  sta (sintab),y
  iny
  lda.z sin16s_gen__2+1
  sta (sintab),y
  // [29] sin16s_gen::sintab#0 = sin16s_gen::sintab#2 + SIZEOF_INT -- pwsz1=pwsz1_plus_vbuc1 
  lda #SIZEOF_INT
  clc
  adc.z sintab
  sta.z sintab
  bcc !+
  inc.z sintab+1
!:
  // [30] sin16s_gen::x#1 = sin16s_gen::x#2 + sin16s_gen::step#0 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z x
  adc.z step
  sta.z x
  lda.z x+1
  adc.z step+1
  sta.z x+1
  lda.z x+2
  adc.z step+2
  sta.z x+2
  lda.z x+3
  adc.z step+3
  sta.z x+3
  // [31] sin16s_gen::i#1 = ++ sin16s_gen::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [21] phi from sin16s_gen::@4 to sin16s_gen::@1 [phi:sin16s_gen::@4->sin16s_gen::@1]
  // [21] phi sin16s_gen::sintab#2 = sin16s_gen::sintab#0 [phi:sin16s_gen::@4->sin16s_gen::@1#0] -- register_copy 
  // [21] phi sin16s_gen::x#2 = sin16s_gen::x#1 [phi:sin16s_gen::@4->sin16s_gen::@1#1] -- register_copy 
  // [21] phi sin16s_gen::i#2 = sin16s_gen::i#1 [phi:sin16s_gen::@4->sin16s_gen::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // sin16s
// Calculate signed int sine sin(x)
// x: unsigned long input u[4.28] in the interval $00000000 - PI2_u4f28
// result: signed int sin(x) s[0.15] - using the full range  -$7fff - $7fff
// __zp($18) int sin16s(__zp($14) unsigned long x)
sin16s: {

    // constants

    // variables

  .label usinx = $1a
  .label x3_6 = 6
  .label sinx = $1a
  .label x = $1c
  .label x1 = $12
  .label x5_128 = 6
  .label x2 = $14
  .label x3 = $14
  .label sin16s__4 = 8
  .label x4 = $14
  .label x5 = 6
  .label return = $1a
    // [62] if(sin16s::x#0<PI_u4f28) goto sin16s::@1 -- vduz1_lt_vduc1_then_la1 
  lda.z x+3
  cmp #>PI_u4f28>>$10
  bcc __b4
  bne !+
  lda.z x+2
  cmp #<PI_u4f28>>$10
  bcc __b4
  bne !+
  lda.z x+1
  cmp #>PI_u4f28
  bcc __b4
  bne !+
  lda.z x
  cmp #<PI_u4f28
  bcc __b4
!:
  // sin16s::@4
  // [63] sin16s::x#1 = sin16s::x#0 - PI_u4f28 -- vduz1=vduz1_minus_vduc1 
  lda.z x
  sec
  sbc #<PI_u4f28
  sta.z x
  lda.z x+1
  sbc #>PI_u4f28
  sta.z x+1
  lda.z x+2
  sbc #<PI_u4f28>>$10
  sta.z x+2
  lda.z x+3
  sbc #>PI_u4f28>>$10
  sta.z x+3
  // [64] phi from sin16s::@4 to sin16s::@1 [phi:sin16s::@4->sin16s::@1]
  // [64] phi sin16s::isUpper#2 = 1 [phi:sin16s::@4->sin16s::@1#0] -- vbuyy=vbuc1 
  ldy #1
  // [64] phi sin16s::x#4 = sin16s::x#1 [phi:sin16s::@4->sin16s::@1#1] -- register_copy 
  jmp __b1
  // [64] phi from sin16s to sin16s::@1 [phi:sin16s->sin16s::@1]
__b4:
  // [64] phi sin16s::isUpper#2 = 0 [phi:sin16s->sin16s::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [64] phi sin16s::x#4 = sin16s::x#0 [phi:sin16s->sin16s::@1#1] -- register_copy 
  // sin16s::@1
__b1:
  // [65] if(sin16s::x#4<PI_HALF_u4f28) goto sin16s::@2 -- vduz1_lt_vduc1_then_la1 
  lda.z x+3
  cmp #>PI_HALF_u4f28>>$10
  bcc __b2
  bne !+
  lda.z x+2
  cmp #<PI_HALF_u4f28>>$10
  bcc __b2
  bne !+
  lda.z x+1
  cmp #>PI_HALF_u4f28
  bcc __b2
  bne !+
  lda.z x
  cmp #<PI_HALF_u4f28
  bcc __b2
!:
  // sin16s::@5
  // [66] sin16s::x#2 = PI_u4f28 - sin16s::x#4 -- vduz1=vduc1_minus_vduz1 
  lda #<PI_u4f28
  sec
  sbc.z x
  sta.z x
  lda #>PI_u4f28
  sbc.z x+1
  sta.z x+1
  lda #<PI_u4f28>>$10
  sbc.z x+2
  sta.z x+2
  lda #>PI_u4f28>>$10
  sbc.z x+3
  sta.z x+3
  // [67] phi from sin16s::@1 sin16s::@5 to sin16s::@2 [phi:sin16s::@1/sin16s::@5->sin16s::@2]
  // [67] phi sin16s::x#6 = sin16s::x#4 [phi:sin16s::@1/sin16s::@5->sin16s::@2#0] -- register_copy 
  // sin16s::@2
__b2:
  // [68] sin16s::$4 = sin16s::x#6 << 3 -- vduz1=vduz2_rol_3 
  lda.z x
  asl
  sta.z sin16s__4
  lda.z x+1
  rol
  sta.z sin16s__4+1
  lda.z x+2
  rol
  sta.z sin16s__4+2
  lda.z x+3
  rol
  sta.z sin16s__4+3
  asl.z sin16s__4
  rol.z sin16s__4+1
  rol.z sin16s__4+2
  rol.z sin16s__4+3
  asl.z sin16s__4
  rol.z sin16s__4+1
  rol.z sin16s__4+2
  rol.z sin16s__4+3
  // [69] sin16s::x1#0 = word1  sin16s::$4 -- vwuz1=_word1_vduz2 
  // sinx = x - x^3/6 + x5/128;
  lda.z sin16s__4+2
  sta.z x1
  lda.z sin16s__4+3
  sta.z x1+1
  // [70] mulu16_sel::v1#0 = sin16s::x1#0 -- vwuz1=vwuz2 
  lda.z x1
  sta.z mulu16_sel.v1
  lda.z x1+1
  sta.z mulu16_sel.v1+1
  // [71] mulu16_sel::v2#0 = sin16s::x1#0 -- vwuz1=vwuz2 
  lda.z x1
  sta.z mulu16_sel.v2
  lda.z x1+1
  sta.z mulu16_sel.v2+1
  // [72] call mulu16_sel
// u[1.15]
  // [135] phi from sin16s::@2 to mulu16_sel [phi:sin16s::@2->mulu16_sel]
  // [135] phi mulu16_sel::select#5 = 0 [phi:sin16s::@2->mulu16_sel#0] -- vbuxx=vbuc1 
  ldx #0
  // [135] phi mulu16_sel::v2#5 = mulu16_sel::v2#0 [phi:sin16s::@2->mulu16_sel#1] -- register_copy 
  // [135] phi mulu16_sel::v1#5 = mulu16_sel::v1#0 [phi:sin16s::@2->mulu16_sel#2] -- register_copy 
  jsr mulu16_sel
  // [73] mulu16_sel::return#0 = mulu16_sel::return#12
  // sin16s::@7
  // [74] sin16s::x2#0 = mulu16_sel::return#0 -- vwuz1=vwuz2 
  lda.z mulu16_sel.return
  sta.z x2
  lda.z mulu16_sel.return+1
  sta.z x2+1
  // [75] mulu16_sel::v1#1 = sin16s::x2#0
  // [76] mulu16_sel::v2#1 = sin16s::x1#0 -- vwuz1=vwuz2 
  lda.z x1
  sta.z mulu16_sel.v2
  lda.z x1+1
  sta.z mulu16_sel.v2+1
  // [77] call mulu16_sel
// u[2.14] x^2
  // [135] phi from sin16s::@7 to mulu16_sel [phi:sin16s::@7->mulu16_sel]
  // [135] phi mulu16_sel::select#5 = 1 [phi:sin16s::@7->mulu16_sel#0] -- vbuxx=vbuc1 
  ldx #1
  // [135] phi mulu16_sel::v2#5 = mulu16_sel::v2#1 [phi:sin16s::@7->mulu16_sel#1] -- register_copy 
  // [135] phi mulu16_sel::v1#5 = mulu16_sel::v1#1 [phi:sin16s::@7->mulu16_sel#2] -- register_copy 
  jsr mulu16_sel
  // [78] mulu16_sel::return#1 = mulu16_sel::return#12 -- vwuz1=vwuz2 
  lda.z mulu16_sel.return
  sta.z mulu16_sel.return_1
  lda.z mulu16_sel.return+1
  sta.z mulu16_sel.return_1+1
  // sin16s::@8
  // [79] sin16s::x3#0 = mulu16_sel::return#1
  // [80] mulu16_sel::v1#2 = sin16s::x3#0
  // [81] call mulu16_sel
// u[2.14] x^3
  // [135] phi from sin16s::@8 to mulu16_sel [phi:sin16s::@8->mulu16_sel]
  // [135] phi mulu16_sel::select#5 = 1 [phi:sin16s::@8->mulu16_sel#0] -- vbuxx=vbuc1 
  ldx #1
  // [135] phi mulu16_sel::v2#5 = (unsigned int)$10000/6 [phi:sin16s::@8->mulu16_sel#1] -- vwuz1=vwuc1 
  lda #<$10000/6
  sta.z mulu16_sel.v2
  lda #>$10000/6
  sta.z mulu16_sel.v2+1
  // [135] phi mulu16_sel::v1#5 = mulu16_sel::v1#2 [phi:sin16s::@8->mulu16_sel#2] -- register_copy 
  jsr mulu16_sel
  // [82] mulu16_sel::return#2 = mulu16_sel::return#12
  // sin16s::@9
  // [83] sin16s::x3_6#0 = mulu16_sel::return#2
  // [84] sin16s::usinx#0 = sin16s::x1#0 - sin16s::x3_6#0 -- vwuz1=vwuz2_minus_vwuz3 
  // u[1.15] x^3/6;
  lda.z x1
  sec
  sbc.z x3_6
  sta.z usinx
  lda.z x1+1
  sbc.z x3_6+1
  sta.z usinx+1
  // [85] mulu16_sel::v1#3 = sin16s::x3#0
  // [86] mulu16_sel::v2#3 = sin16s::x1#0 -- vwuz1=vwuz2 
  lda.z x1
  sta.z mulu16_sel.v2
  lda.z x1+1
  sta.z mulu16_sel.v2+1
  // [87] call mulu16_sel
// u[1.15] x - x^3/6
  // [135] phi from sin16s::@9 to mulu16_sel [phi:sin16s::@9->mulu16_sel]
  // [135] phi mulu16_sel::select#5 = 0 [phi:sin16s::@9->mulu16_sel#0] -- vbuxx=vbuc1 
  ldx #0
  // [135] phi mulu16_sel::v2#5 = mulu16_sel::v2#3 [phi:sin16s::@9->mulu16_sel#1] -- register_copy 
  // [135] phi mulu16_sel::v1#5 = mulu16_sel::v1#3 [phi:sin16s::@9->mulu16_sel#2] -- register_copy 
  jsr mulu16_sel
  // [88] mulu16_sel::return#10 = mulu16_sel::return#12 -- vwuz1=vwuz2 
  lda.z mulu16_sel.return
  sta.z mulu16_sel.return_1
  lda.z mulu16_sel.return+1
  sta.z mulu16_sel.return_1+1
  // sin16s::@10
  // [89] sin16s::x4#0 = mulu16_sel::return#10
  // [90] mulu16_sel::v1#4 = sin16s::x4#0
  // [91] mulu16_sel::v2#4 = sin16s::x1#0 -- vwuz1=vwuz2 
  lda.z x1
  sta.z mulu16_sel.v2
  lda.z x1+1
  sta.z mulu16_sel.v2+1
  // [92] call mulu16_sel
// u[3.13] x^4
  // [135] phi from sin16s::@10 to mulu16_sel [phi:sin16s::@10->mulu16_sel]
  // [135] phi mulu16_sel::select#5 = 0 [phi:sin16s::@10->mulu16_sel#0] -- vbuxx=vbuc1 
  ldx #0
  // [135] phi mulu16_sel::v2#5 = mulu16_sel::v2#4 [phi:sin16s::@10->mulu16_sel#1] -- register_copy 
  // [135] phi mulu16_sel::v1#5 = mulu16_sel::v1#4 [phi:sin16s::@10->mulu16_sel#2] -- register_copy 
  jsr mulu16_sel
  // [93] mulu16_sel::return#11 = mulu16_sel::return#12
  // sin16s::@11
  // [94] sin16s::x5#0 = mulu16_sel::return#11
  // [95] sin16s::x5_128#0 = sin16s::x5#0 >> 4 -- vwuz1=vwuz1_ror_4 
  // u[4.12] x^5
  lsr.z x5_128+1
  ror.z x5_128
  lsr.z x5_128+1
  ror.z x5_128
  lsr.z x5_128+1
  ror.z x5_128
  lsr.z x5_128+1
  ror.z x5_128
  // [96] sin16s::usinx#1 = sin16s::usinx#0 + sin16s::x5_128#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z usinx
  adc.z x5_128
  sta.z usinx
  lda.z usinx+1
  adc.z x5_128+1
  sta.z usinx+1
  // [97] if(sin16s::isUpper#2==0) goto sin16s::@12 -- vbuyy_eq_0_then_la1 
  cpy #0
  beq __b3
  // sin16s::@6
  // [98] sin16s::sinx#1 = - (int)sin16s::usinx#1 -- vwsz1=_neg_vwsz1 
  lda #0
  sec
  sbc.z sinx
  sta.z sinx
  lda #0
  sbc.z sinx+1
  sta.z sinx+1
  // [99] phi from sin16s::@12 sin16s::@6 to sin16s::@3 [phi:sin16s::@12/sin16s::@6->sin16s::@3]
  // [99] phi sin16s::return#1 = sin16s::return#5 [phi:sin16s::@12/sin16s::@6->sin16s::@3#0] -- register_copy 
  // sin16s::@3
__b3:
  // sin16s::@return
  // [100] return 
  rts
  // sin16s::@12
  // [101] sin16s::return#5 = (int)sin16s::usinx#1
}

    // code segment
.segment Code
  // mulu16_sel
// Calculate val*val for two unsigned int values - the result is 16 selected bits of the 32-bit result.
// The select parameter indicates how many of the highest bits of the 32-bit result to skip
// __zp($a) unsigned int mulu16_sel(__zp($e) unsigned int v1, __zp($10) unsigned int v2, __register(X) char select)
mulu16_sel: {

    // constants

    // variables

  .label mulu16_sel__0 = 8
  .label return_1 = $14
  .label v1 = $14
  .label v2 = $c
  .label mulu16_sel__1 = 8
  .label return = 6
    // [136] mul16u::a#0 = mulu16_sel::v1#5 -- vwuz1=vwuz2 
  lda.z v1
  sta.z mul16u.a
  lda.z v1+1
  sta.z mul16u.a+1
  // [137] mul16u::b#0 = mulu16_sel::v2#5
  // [138] call mul16u
  jsr mul16u
  // [139] mul16u::return#0 = mul16u::res#2
  // mulu16_sel::@1
  // [140] mulu16_sel::$0 = mul16u::return#0
  // [141] mulu16_sel::$1 = mulu16_sel::$0 << mulu16_sel::select#5 -- vduz1=vduz1_rol_vbuxx 
  cpx #0
  beq !e+
!:
  asl.z mulu16_sel__1
  rol.z mulu16_sel__1+1
  rol.z mulu16_sel__1+2
  rol.z mulu16_sel__1+3
  dex
  bne !-
!e:
  // [142] mulu16_sel::return#12 = word1  mulu16_sel::$1 -- vwuz1=_word1_vduz2 
  lda.z mulu16_sel__1+2
  sta.z return
  lda.z mulu16_sel__1+3
  sta.z return+1
  // mulu16_sel::@return
  // [143] return 
  rts
}

    // code segment
.segment Code
  // divr16u
// Performs division on two 16 bit unsigned ints and an initial remainder
// Returns the quotient dividend/divisor.
// The final remainder will be set into the global variable rem16u
// Implemented using simple binary division
// __zp($10) unsigned int divr16u(__zp($c) unsigned int dividend, unsigned int divisor, __zp($e) unsigned int rem)
divr16u: {

    // constants

    // variables

  .label quotient = $c
  .label dividend = $12
  .label rem = $14
  .label return = $c
    // [118] phi from divr16u to divr16u::@1 [phi:divr16u->divr16u::@1]
  // [118] phi divr16u::i#2 = 0 [phi:divr16u->divr16u::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [118] phi divr16u::quotient#3 = 0 [phi:divr16u->divr16u::@1#1] -- vwuz1=vwuc1 
  txa
  sta.z quotient
  sta.z quotient+1
  // [118] phi divr16u::dividend#3 = divr16u::dividend#5 [phi:divr16u->divr16u::@1#2] -- register_copy 
  // [118] phi divr16u::rem#5 = divr16u::rem#10 [phi:divr16u->divr16u::@1#3] -- register_copy 
  // [118] phi from divr16u::@3 to divr16u::@1 [phi:divr16u::@3->divr16u::@1]
  // [118] phi divr16u::i#2 = divr16u::i#1 [phi:divr16u::@3->divr16u::@1#0] -- register_copy 
  // [118] phi divr16u::quotient#3 = divr16u::return#0 [phi:divr16u::@3->divr16u::@1#1] -- register_copy 
  // [118] phi divr16u::dividend#3 = divr16u::dividend#0 [phi:divr16u::@3->divr16u::@1#2] -- register_copy 
  // [118] phi divr16u::rem#5 = divr16u::rem#11 [phi:divr16u::@3->divr16u::@1#3] -- register_copy 
  // divr16u::@1
__b1:
  // [119] divr16u::rem#0 = divr16u::rem#5 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z rem
  rol.z rem+1
  // [120] divr16u::$1 = byte1  divr16u::dividend#3 -- vbuaa=_byte1_vwuz1 
  lda.z dividend+1
  // [121] divr16u::$2 = divr16u::$1 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [122] if(divr16u::$2==0) goto divr16u::@2 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b2
  // divr16u::@4
  // [123] divr16u::rem#1 = divr16u::rem#0 | 1 -- vwuz1=vwuz1_bor_vbuc1 
  lda #1
  ora.z rem
  sta.z rem
  // [124] phi from divr16u::@1 divr16u::@4 to divr16u::@2 [phi:divr16u::@1/divr16u::@4->divr16u::@2]
  // [124] phi divr16u::rem#6 = divr16u::rem#0 [phi:divr16u::@1/divr16u::@4->divr16u::@2#0] -- register_copy 
  // divr16u::@2
__b2:
  // [125] divr16u::dividend#0 = divr16u::dividend#3 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z dividend
  rol.z dividend+1
  // [126] divr16u::quotient#1 = divr16u::quotient#3 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z quotient
  rol.z quotient+1
  // [127] if(divr16u::rem#6<main::wavelength) goto divr16u::@3 -- vwuz1_lt_vwuc1_then_la1 
  lda.z rem+1
  cmp #>main.wavelength
  bcc __b3
  bne !+
  lda.z rem
  cmp #<main.wavelength
  bcc __b3
!:
  // divr16u::@5
  // [128] divr16u::quotient#2 = ++ divr16u::quotient#1 -- vwuz1=_inc_vwuz1 
  inc.z quotient
  bne !+
  inc.z quotient+1
!:
  // [129] divr16u::rem#2 = divr16u::rem#6 - main::wavelength -- vwuz1=vwuz1_minus_vwuc1 
  lda.z rem
  sec
  sbc #<main.wavelength
  sta.z rem
  lda.z rem+1
  sbc #>main.wavelength
  sta.z rem+1
  // [130] phi from divr16u::@2 divr16u::@5 to divr16u::@3 [phi:divr16u::@2/divr16u::@5->divr16u::@3]
  // [130] phi divr16u::return#0 = divr16u::quotient#1 [phi:divr16u::@2/divr16u::@5->divr16u::@3#0] -- register_copy 
  // [130] phi divr16u::rem#11 = divr16u::rem#6 [phi:divr16u::@2/divr16u::@5->divr16u::@3#1] -- register_copy 
  // divr16u::@3
__b3:
  // [131] divr16u::i#1 = ++ divr16u::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [132] if(divr16u::i#1!=$10) goto divr16u::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$10
  bne __b1
  // divr16u::@6
  // [133] rem16u#14 = divr16u::rem#11
  // divr16u::@return
  // [134] return 
  rts
}

    // code segment
.segment Code
  // div32u16u
// Divide unsigned 32-bit unsigned long dividend with a 16-bit unsigned int divisor
// The 16-bit unsigned int remainder can be found in rem16u after the division
// __zp($20) unsigned long div32u16u(unsigned long dividend, unsigned int divisor)
div32u16u: {

    // constants

    // variables

  .label quotient_hi = 6
  .label quotient_lo = $c
  .label return = $16
    // [53] call divr16u
  // [117] phi from div32u16u to divr16u [phi:div32u16u->divr16u]
  // [117] phi divr16u::dividend#5 = word1 PI2_u4f28 [phi:div32u16u->divr16u#0] -- vwuz1=vwuc1 
  lda #<PI2_u4f28>>$10
  sta.z divr16u.dividend
  lda #>PI2_u4f28>>$10
  sta.z divr16u.dividend+1
  // [117] phi divr16u::rem#10 = 0 [phi:div32u16u->divr16u#1] -- vwuz1=vbuc1 
  lda #<0
  sta.z divr16u.rem
  sta.z divr16u.rem+1
  jsr divr16u
  // [54] divr16u::return#2 = divr16u::return#0
  // div32u16u::@1
  // [55] div32u16u::quotient_hi#0 = divr16u::return#2 -- vwuz1=vwuz2 
  lda.z divr16u.return
  sta.z quotient_hi
  lda.z divr16u.return+1
  sta.z quotient_hi+1
  // [56] divr16u::rem#4 = rem16u#14
  // [57] call divr16u
  // [117] phi from div32u16u::@1 to divr16u [phi:div32u16u::@1->divr16u]
  // [117] phi divr16u::dividend#5 = word0 PI2_u4f28 [phi:div32u16u::@1->divr16u#0] -- vwuz1=vwuc1 
  lda #<PI2_u4f28&$ffff
  sta.z divr16u.dividend
  lda #>PI2_u4f28&$ffff
  sta.z divr16u.dividend+1
  // [117] phi divr16u::rem#10 = divr16u::rem#4 [phi:div32u16u::@1->divr16u#1] -- register_copy 
  jsr divr16u
  // [58] divr16u::return#3 = divr16u::return#0
  // div32u16u::@2
  // [59] div32u16u::quotient_lo#0 = divr16u::return#3
  // [60] div32u16u::return#1 = div32u16u::quotient_hi#0 dw= div32u16u::quotient_lo#0 -- vduz1=vwuz2_dword_vwuz3 
  lda.z quotient_hi
  sta.z return+2
  lda.z quotient_hi+1
  sta.z return+3
  lda.z quotient_lo
  sta.z return
  lda.z quotient_lo+1
  sta.z return+1
  // div32u16u::@return
  // [61] return 
  rts
}

    // code segment
.segment Code
  // mul16u
// Perform binary multiplication of two unsigned 16-bit unsigned ints into a 32-bit unsigned long
// __zp(2) unsigned long mul16u(__zp($a) unsigned int a, __zp($10) unsigned int b)
mul16u: {

    // constants

    // variables

  .label a = 6
  .label res = 8
  .label b = $c
  .label mb = $e
  .label return = 8
    // [152] mul16u::mb#0 = (unsigned long)mul16u::b#0 -- vduz1=_dword_vwuz2 
  lda.z b
  sta.z mb
  lda.z b+1
  sta.z mb+1
  lda #0
  sta.z mb+2
  sta.z mb+3
  // [153] phi from mul16u to mul16u::@1 [phi:mul16u->mul16u::@1]
  // [153] phi mul16u::mb#2 = mul16u::mb#0 [phi:mul16u->mul16u::@1#0] -- register_copy 
  // [153] phi mul16u::res#2 = 0 [phi:mul16u->mul16u::@1#1] -- vduz1=vduc1 
  sta.z res
  sta.z res+1
  lda #<0>>$10
  sta.z res+2
  lda #>0>>$10
  sta.z res+3
  // [153] phi mul16u::a#2 = mul16u::a#0 [phi:mul16u->mul16u::@1#2] -- register_copy 
  // mul16u::@1
__b1:
  // [154] if(mul16u::a#2!=0) goto mul16u::@2 -- vwuz1_neq_0_then_la1 
  lda.z a
  ora.z a+1
  bne __b2
  // mul16u::@return
  // [155] return 
  rts
  // mul16u::@2
__b2:
  // [156] mul16u::$1 = mul16u::a#2 & 1 -- vbuaa=vwuz1_band_vbuc1 
  lda #1
  and.z a
  // [157] if(mul16u::$1==0) goto mul16u::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // mul16u::@4
  // [158] mul16u::res#1 = mul16u::res#2 + mul16u::mb#2 -- vduz1=vduz1_plus_vduz2 
  clc
  lda.z res
  adc.z mb
  sta.z res
  lda.z res+1
  adc.z mb+1
  sta.z res+1
  lda.z res+2
  adc.z mb+2
  sta.z res+2
  lda.z res+3
  adc.z mb+3
  sta.z res+3
  // [159] phi from mul16u::@2 mul16u::@4 to mul16u::@3 [phi:mul16u::@2/mul16u::@4->mul16u::@3]
  // [159] phi mul16u::res#6 = mul16u::res#2 [phi:mul16u::@2/mul16u::@4->mul16u::@3#0] -- register_copy 
  // mul16u::@3
__b3:
  // [160] mul16u::a#1 = mul16u::a#2 >> 1 -- vwuz1=vwuz1_ror_1 
  lsr.z a+1
  ror.z a
  // [161] mul16u::mb#1 = mul16u::mb#2 << 1 -- vduz1=vduz1_rol_1 
  asl.z mb
  rol.z mb+1
  rol.z mb+2
  rol.z mb+3
  // [153] phi from mul16u::@3 to mul16u::@1 [phi:mul16u::@3->mul16u::@1]
  // [153] phi mul16u::mb#2 = mul16u::mb#1 [phi:mul16u::@3->mul16u::@1#0] -- register_copy 
  // [153] phi mul16u::res#2 = mul16u::res#6 [phi:mul16u::@3->mul16u::@1#1] -- register_copy 
  // [153] phi mul16u::a#2 = mul16u::a#1 [phi:mul16u::@3->mul16u::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // print_str
// Print a zero-terminated string
// void print_str(__zp($12) char *str)
print_str: {

    // constants

    // variables

  .label str = $26
    // [36] phi from print_str print_str::@3 to print_str::@1 [phi:print_str/print_str::@3->print_str::@1]
  // [36] phi print_char_cursor#1 = print_char_cursor#58 [phi:print_str/print_str::@3->print_str::@1#0] -- register_copy 
  // [36] phi print_str::str#3 = print_str::str#6 [phi:print_str/print_str::@3->print_str::@1#1] -- register_copy 
  // print_str::@1
__b1:
  // [37] if(0!=*print_str::str#3) goto print_str::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print_str::@return
  // [38] return 
  rts
  // print_str::@2
__b2:
  // [39] print_char::ch#0 = *print_str::str#3 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (str),y
  // [40] call print_char
  // [108] phi from print_str::@2 to print_char [phi:print_str::@2->print_char]
  // [108] phi print_char_cursor#36 = print_char_cursor#1 [phi:print_str::@2->print_char#0] -- register_copy 
  // [108] phi print_char::ch#5 = print_char::ch#0 [phi:print_str::@2->print_char#1] -- register_copy 
  jsr print_char
  // print_str::@3
  // [41] print_str::str#0 = ++ print_str::str#3 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // print_sint
// Print a signed int as HEX
// void print_sint(__zp($1a) int w)
print_sint: {

    // constants

    // variables

  .label w = $20
    // [42] if(print_sint::w#1<0) goto print_sint::@1 -- vwsz1_lt_0_then_la1 
  lda.z w+1
  bmi __b1
  // [43] phi from print_sint to print_sint::@3 [phi:print_sint->print_sint::@3]
  // print_sint::@3
  // [44] call print_char
  // [108] phi from print_sint::@3 to print_char [phi:print_sint::@3->print_char]
  // [108] phi print_char_cursor#36 = print_char_cursor#54 [phi:print_sint::@3->print_char#0] -- register_copy 
  // [108] phi print_char::ch#5 = ' ' [phi:print_sint::@3->print_char#1] -- vbuaa=vbuc1 
  lda #' '
  jsr print_char
  // [45] phi from print_sint::@3 print_sint::@4 to print_sint::@2 [phi:print_sint::@3/print_sint::@4->print_sint::@2]
  // [45] phi print_sint::w#4 = print_sint::w#1 [phi:print_sint::@3/print_sint::@4->print_sint::@2#0] -- register_copy 
  // print_sint::@2
__b2:
  // [46] print_uint::w#0 = (unsigned int)print_sint::w#4
  // [47] call print_uint
  jsr print_uint
  // print_sint::@return
  // [48] return 
  rts
  // [49] phi from print_sint to print_sint::@1 [phi:print_sint->print_sint::@1]
  // print_sint::@1
__b1:
  // [50] call print_char
  // [108] phi from print_sint::@1 to print_char [phi:print_sint::@1->print_char]
  // [108] phi print_char_cursor#36 = print_char_cursor#54 [phi:print_sint::@1->print_char#0] -- register_copy 
  // [108] phi print_char::ch#5 = '-' [phi:print_sint::@1->print_char#1] -- vbuaa=vbuc1 
  lda #'-'
  jsr print_char
  // print_sint::@4
  // [51] print_sint::w#0 = - print_sint::w#1 -- vwsz1=_neg_vwsz1 
  lda #0
  sec
  sbc.z w
  sta.z w
  lda #0
  sbc.z w+1
  sta.z w+1
  jmp __b2
}

    // code segment
.segment Code
  // print_uint
// Print a unsigned int as HEX
// void print_uint(__zp($1a) unsigned int w)
print_uint: {

    // constants

    // variables

  .label w = $20
    // [112] print_uchar::b#0 = byte1  print_uint::w#0 -- vbuxx=_byte1_vwuz1 
  ldx.z w+1
  // [113] call print_uchar
  // [144] phi from print_uint to print_uchar [phi:print_uint->print_uchar]
  // [144] phi print_uchar::b#2 = print_uchar::b#0 [phi:print_uint->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@1
  // [114] print_uchar::b#1 = byte0  print_uint::w#0 -- vbuxx=_byte0_vwuz1 
  ldx.z w
  // [115] call print_uchar
  // [144] phi from print_uint::@1 to print_uchar [phi:print_uint::@1->print_uchar]
  // [144] phi print_uchar::b#2 = print_uchar::b#1 [phi:print_uint::@1->print_uchar#0] -- register_copy 
  jsr print_uchar
  // print_uint::@return
  // [116] return 
  rts
}

    // code segment
.segment Code
  // print_uchar
// Print a char as HEX
// void print_uchar(__register(X) char b)
print_uchar: {

    // constants

    // variables

    // [145] print_uchar::$0 = print_uchar::b#2 >> 4 -- vbuaa=vbuxx_ror_4 
  txa
  lsr
  lsr
  lsr
  lsr
  // [146] print_char::ch#3 = print_hextab[print_uchar::$0] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda print_hextab,y
  // [147] call print_char
// Table of hexadecimal digits
  // [108] phi from print_uchar to print_char [phi:print_uchar->print_char]
  // [108] phi print_char_cursor#36 = print_char_cursor#12 [phi:print_uchar->print_char#0] -- register_copy 
  // [108] phi print_char::ch#5 = print_char::ch#3 [phi:print_uchar->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@1
  // [148] print_uchar::$2 = print_uchar::b#2 & $f -- vbuxx=vbuxx_band_vbuc1 
  lda #$f
  axs #0
  // [149] print_char::ch#4 = print_hextab[print_uchar::$2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda print_hextab,x
  // [150] call print_char
  // [108] phi from print_uchar::@1 to print_char [phi:print_uchar::@1->print_char]
  // [108] phi print_char_cursor#36 = print_char_cursor#12 [phi:print_uchar::@1->print_char#0] -- register_copy 
  // [108] phi print_char::ch#5 = print_char::ch#4 [phi:print_uchar::@1->print_char#1] -- register_copy 
  jsr print_char
  // print_uchar::@return
  // [151] return 
  rts
}

    // code segment
.segment Code
  // print_char
// Print a single char
// void print_char(__register(A) char ch)
print_char: {

    // constants

    // variables

    // [109] *print_char_cursor#36 = print_char::ch#5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (print_char_cursor),y
  // [110] print_char_cursor#12 = ++ print_char_cursor#36 -- pbuz1=_inc_pbuz1 
  inc.z print_char_cursor
  bne !+
  inc.z print_char_cursor+1
!:
  // print_char::@return
  // [111] return 
  rts
}

    // code segment
.segment Code
  // print_cls
// Clear the screen. Also resets current line/char cursor.
// void print_cls()
print_cls: {

    // constants

    // variables

    // [33] call memset
  // [102] phi from print_cls to memset [phi:print_cls->memset]
  jsr memset
  // print_cls::@return
  // [34] return 
  rts
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const c = ' '
  .const num = $3e8
  .label str = print_screen
  .label end = str+num

    // variables

  .label dst = $1a
    // [103] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [103] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [104] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [105] return 
  rts
  // memset::@2
__b2:
  // [106] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [107] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [103] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [103] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label wavelength = $78

    // variables

  .label st1 = $28
  .label sw = $20
    // [1] call sin16s_gen
  // [17] phi from main to sin16s_gen [phi:main->sin16s_gen]
  jsr sin16s_gen
  // [2] phi from main to main::@5 [phi:main->main::@5]
  // main::@5
  // [3] call print_cls
  // [32] phi from main::@5 to print_cls [phi:main::@5->print_cls]
  jsr print_cls
  // [4] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [4] phi print_char_cursor#20 = print_screen#0 [phi:main::@5->main::@1#0] -- pbuz1=pbuc1 
  lda #<print_screen
  sta.z print_char_cursor
  lda #>print_screen
  sta.z print_char_cursor+1
  // [4] phi main::st1#2 = main::sintab1 [phi:main::@5->main::@1#1] -- pwsz1=pwsc1 
  lda #<sintab1
  sta.z st1
  lda #>sintab1
  sta.z st1+1
  // main::@1
__b1:
  // [5] if(main::st1#2<main::sintab1+main::wavelength*SIZEOF_INT) goto main::@2 -- pwsz1_lt_pwsc1_then_la1 
  lda.z st1+1
  cmp #>sintab1+wavelength*SIZEOF_INT
  bcc __b2
  bne !+
  lda.z st1
  cmp #<sintab1+wavelength*SIZEOF_INT
  bcc __b2
!:
  // main::@return
  // [6] return 
  rts
  // main::@2
__b2:
  // [7] main::sw#0 = *main::st1#2 -- vwsz1=_deref_pwsz2 
  ldy #0
  lda (st1),y
  sta.z sw
  iny
  lda (st1),y
  sta.z sw+1
  // [8] if(main::sw#0<0) goto main::@3 -- vwsz1_lt_0_then_la1 
  bmi __b3
  // [9] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // main::@4
  // [10] call print_str
  // [35] phi from main::@4 to print_str [phi:main::@4->print_str]
  // [35] phi print_char_cursor#58 = print_char_cursor#20 [phi:main::@4->print_str#0] -- register_copy 
  // [35] phi print_str::str#6 = main::str1 [phi:main::@4->print_str#1] -- pbuz1=pbuc1 
  lda #<str1
  sta.z print_str.str
  lda #>str1
  sta.z print_str.str+1
  jsr print_str
  // [11] phi from main::@2 main::@4 to main::@3 [phi:main::@2/main::@4->main::@3]
  // [11] phi print_char_cursor#54 = print_char_cursor#20 [phi:main::@2/main::@4->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [12] print_sint::w#1 = main::sw#0
  // [13] call print_sint
  jsr print_sint
  // [14] phi from main::@3 to main::@6 [phi:main::@3->main::@6]
  // main::@6
  // [15] call print_str
  // [35] phi from main::@6 to print_str [phi:main::@6->print_str]
  // [35] phi print_char_cursor#58 = print_char_cursor#12 [phi:main::@6->print_str#0] -- register_copy 
  // [35] phi print_str::str#6 = main::str [phi:main::@6->print_str#1] -- pbuz1=pbuc1 
  lda #<str
  sta.z print_str.str
  lda #>str
  sta.z print_str.str+1
  jsr print_str
  // main::@7
  // [16] main::st1#1 = main::st1#2 + SIZEOF_INT -- pwsz1=pwsz1_plus_vbuc1 
  lda #SIZEOF_INT
  clc
  adc.z st1
  sta.z st1
  bcc !+
  inc.z st1+1
!:
  // [4] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [4] phi print_char_cursor#20 = print_char_cursor#1 [phi:main::@7->main::@1#0] -- register_copy 
  // [4] phi main::st1#2 = main::st1#1 [phi:main::@7->main::@1#1] -- register_copy 
  jmp __b1
.segment Data
  sintab1: .fill 2*$78, 0
.segment Data
  str: .text "   "
  .byte 0
.segment Data
  str1: .text " "
  .byte 0
}

    // File Data Internal or Ignore
.segment Data
  print_hextab: .text "0123456789abcdef"

