  // Commodore 64 PRG executable file
.file [name="cordic-atan2-clear.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Find atan2(x, y) using the CORDIC method
// See http://bsvi.ru/uploads/CORDIC--_10EBA/cordic.pdf
// Creates a font where each char contains the number of the char (00-ff)
  // Global constants and variables

    // constants
  // The number of iterations performed during 16-bit CORDIC atan2 calculation
  .label CORDIC_ITERATIONS_16 = $f
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  .label CHARSET = $2000
  .label SCREEN = $2800

    // variables

    // code segment
.segment Code
  // init_font_hex
// Make charset from proto chars
// void init_font_hex(__zp($f) char *charset)
init_font_hex: {

    // constants

    // variables

  .label proto_lo = 2
  .label charset = $10
  .label proto_hi = $12
  .label init_font_hex__0 = $14
  .label c = $15
  .label idx = $16
  .label c1 = $17
    // [11] phi from init_font_hex to init_font_hex::@1 [phi:init_font_hex->init_font_hex::@1]
  // [11] phi init_font_hex::c#6 = 0 [phi:init_font_hex->init_font_hex::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c
  // [11] phi init_font_hex::proto_hi#6 = FONT_HEX_PROTO [phi:init_font_hex->init_font_hex::@1#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_hi
  lda #>FONT_HEX_PROTO
  sta.z proto_hi+1
  // [11] phi init_font_hex::charset#5 = CHARSET [phi:init_font_hex->init_font_hex::@1#2] -- pbuz1=pbuc1 
  lda #<CHARSET
  sta.z charset
  lda #>CHARSET
  sta.z charset+1
  // [11] phi from init_font_hex::@5 to init_font_hex::@1 [phi:init_font_hex::@5->init_font_hex::@1]
  // [11] phi init_font_hex::c#6 = init_font_hex::c#1 [phi:init_font_hex::@5->init_font_hex::@1#0] -- register_copy 
  // [11] phi init_font_hex::proto_hi#6 = init_font_hex::proto_hi#1 [phi:init_font_hex::@5->init_font_hex::@1#1] -- register_copy 
  // [11] phi init_font_hex::charset#5 = init_font_hex::charset#0 [phi:init_font_hex::@5->init_font_hex::@1#2] -- register_copy 
  // init_font_hex::@1
__b1:
  // [12] phi from init_font_hex::@1 to init_font_hex::@2 [phi:init_font_hex::@1->init_font_hex::@2]
  // [12] phi init_font_hex::c1#4 = 0 [phi:init_font_hex::@1->init_font_hex::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c1
  // [12] phi init_font_hex::proto_lo#4 = FONT_HEX_PROTO [phi:init_font_hex::@1->init_font_hex::@2#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_lo
  lda #>FONT_HEX_PROTO
  sta.z proto_lo+1
  // [12] phi init_font_hex::charset#2 = init_font_hex::charset#5 [phi:init_font_hex::@1->init_font_hex::@2#2] -- register_copy 
  // [12] phi from init_font_hex::@4 to init_font_hex::@2 [phi:init_font_hex::@4->init_font_hex::@2]
  // [12] phi init_font_hex::c1#4 = init_font_hex::c1#1 [phi:init_font_hex::@4->init_font_hex::@2#0] -- register_copy 
  // [12] phi init_font_hex::proto_lo#4 = init_font_hex::proto_lo#1 [phi:init_font_hex::@4->init_font_hex::@2#1] -- register_copy 
  // [12] phi init_font_hex::charset#2 = init_font_hex::charset#0 [phi:init_font_hex::@4->init_font_hex::@2#2] -- register_copy 
  // init_font_hex::@2
__b2:
  // [13] *init_font_hex::charset#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (charset),y
  // [14] phi from init_font_hex::@2 to init_font_hex::@3 [phi:init_font_hex::@2->init_font_hex::@3]
  // [14] phi init_font_hex::idx#5 = 1 [phi:init_font_hex::@2->init_font_hex::@3#0] -- vbuz1=vbuc1 
  lda #1
  sta.z idx
  // [14] phi init_font_hex::i#2 = 0 [phi:init_font_hex::@2->init_font_hex::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [14] phi from init_font_hex::@3 to init_font_hex::@3 [phi:init_font_hex::@3->init_font_hex::@3]
  // [14] phi init_font_hex::idx#5 = init_font_hex::idx#2 [phi:init_font_hex::@3->init_font_hex::@3#0] -- register_copy 
  // [14] phi init_font_hex::i#2 = init_font_hex::i#1 [phi:init_font_hex::@3->init_font_hex::@3#1] -- register_copy 
  // init_font_hex::@3
__b3:
  // [15] init_font_hex::$0 = init_font_hex::proto_hi#6[init_font_hex::i#2] << 4 -- vbuz1=pbuz2_derefidx_vbuxx_rol_4 
  txa
  tay
  lda (proto_hi),y
  asl
  asl
  asl
  asl
  sta.z init_font_hex__0
  // [16] init_font_hex::$1 = init_font_hex::proto_lo#4[init_font_hex::i#2] << 1 -- vbuaa=pbuz1_derefidx_vbuxx_rol_1 
  txa
  tay
  lda (proto_lo),y
  asl
  // [17] init_font_hex::$2 = init_font_hex::$0 | init_font_hex::$1 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z init_font_hex__0
  // [18] init_font_hex::charset#2[init_font_hex::idx#5] = init_font_hex::$2 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z idx
  sta (charset),y
  // [19] init_font_hex::idx#2 = ++ init_font_hex::idx#5 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [20] init_font_hex::i#1 = ++ init_font_hex::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [21] if(init_font_hex::i#1!=5) goto init_font_hex::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #5
  bne __b3
  // init_font_hex::@4
  // [22] init_font_hex::charset#2[init_font_hex::idx#2] = 0 -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #0
  ldy.z idx
  sta (charset),y
  // [23] init_font_hex::idx#3 = ++ init_font_hex::idx#2 -- vbuyy=_inc_vbuz1 
  iny
  // [24] init_font_hex::charset#2[init_font_hex::idx#3] = 0 -- pbuz1_derefidx_vbuyy=vbuc1 
  sta (charset),y
  // [25] init_font_hex::proto_lo#1 = init_font_hex::proto_lo#4 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_lo
  sta.z proto_lo
  bcc !+
  inc.z proto_lo+1
!:
  // [26] init_font_hex::charset#0 = init_font_hex::charset#2 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z charset
  sta.z charset
  bcc !+
  inc.z charset+1
!:
  // [27] init_font_hex::c1#1 = ++ init_font_hex::c1#4 -- vbuz1=_inc_vbuz1 
  inc.z c1
  // [28] if(init_font_hex::c1#1!=$10) goto init_font_hex::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c1
  bne __b2
  // init_font_hex::@5
  // [29] init_font_hex::proto_hi#1 = init_font_hex::proto_hi#6 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_hi
  sta.z proto_hi
  bcc !+
  inc.z proto_hi+1
!:
  // [30] init_font_hex::c#1 = ++ init_font_hex::c#6 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [31] if(init_font_hex::c#1!=$10) goto init_font_hex::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c
  bne __b1
  // init_font_hex::@return
  // [32] return 
  rts
}

    // code segment
.segment Code
  // atan2_16
// Find the atan2(x, y) - which is the angle of the line from (0,0) to (x,y)
// Finding the angle requires a binary search using CORDIC_ITERATIONS_16
// Returns the angle in hex-degrees (0=0, 0x8000=PI, 0x10000=2*PI)
// __zp(6) unsigned int atan2_16(__zp($13) int x, __zp($11) int y)
atan2_16: {

    // constants

    // variables

  .label yi = 2
  .label xi = 4
  .label x = 6
  .label angle = 8
  .label y = $a
  .label atan2_16__7 = 4
  .label yd = $c
  .label xd = $e
  .label atan2_16__2 = 2
  .label return = 8
    // [63] if(atan2_16::y#0>=0) goto atan2_16::@1 -- vwsz1_ge_0_then_la1 
  lda.z y+1
  bmi !__b1+
  jmp __b1
!__b1:
  // atan2_16::@2
  // [64] atan2_16::$2 = - atan2_16::y#0 -- vwsz1=_neg_vwsz2 
  sec
  lda #0
  sbc.z y
  sta.z atan2_16__2
  lda #0
  sbc.z y+1
  sta.z atan2_16__2+1
  // [65] phi from atan2_16::@1 atan2_16::@2 to atan2_16::@3 [phi:atan2_16::@1/atan2_16::@2->atan2_16::@3]
  // [65] phi atan2_16::yi#0 = atan2_16::yi#16 [phi:atan2_16::@1/atan2_16::@2->atan2_16::@3#0] -- register_copy 
  // atan2_16::@3
__b3:
  // [66] if(atan2_16::x#0>=0) goto atan2_16::@4 -- vwsz1_ge_0_then_la1 
  lda.z x+1
  bmi !__b4+
  jmp __b4
!__b4:
  // atan2_16::@5
  // [67] atan2_16::$7 = - atan2_16::x#0 -- vwsz1=_neg_vwsz2 
  sec
  lda #0
  sbc.z x
  sta.z atan2_16__7
  lda #0
  sbc.z x+1
  sta.z atan2_16__7+1
  // [68] phi from atan2_16::@4 atan2_16::@5 to atan2_16::@6 [phi:atan2_16::@4/atan2_16::@5->atan2_16::@6]
  // [68] phi atan2_16::xi#0 = atan2_16::xi#13 [phi:atan2_16::@4/atan2_16::@5->atan2_16::@6#0] -- register_copy 
  // atan2_16::@6
__b6:
  // [69] phi from atan2_16::@6 to atan2_16::@10 [phi:atan2_16::@6->atan2_16::@10]
  // [69] phi atan2_16::angle#12 = 0 [phi:atan2_16::@6->atan2_16::@10#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z angle
  sta.z angle+1
  // [69] phi atan2_16::i#2 = 0 [phi:atan2_16::@6->atan2_16::@10#1] -- vbuxx=vbuc1 
  tax
  // [69] phi atan2_16::xi#3 = atan2_16::xi#0 [phi:atan2_16::@6->atan2_16::@10#2] -- register_copy 
  // [69] phi atan2_16::yi#3 = atan2_16::yi#0 [phi:atan2_16::@6->atan2_16::@10#3] -- register_copy 
  // atan2_16::@10
__b10:
  // [70] if(atan2_16::yi#3!=0) goto atan2_16::@11 -- vwsz1_neq_0_then_la1 
  lda.z yi+1
  ora.z yi
  bne __b11
  // [71] phi from atan2_16::@10 atan2_16::@19 to atan2_16::@12 [phi:atan2_16::@10/atan2_16::@19->atan2_16::@12]
  // [71] phi atan2_16::angle#6 = atan2_16::angle#12 [phi:atan2_16::@10/atan2_16::@19->atan2_16::@12#0] -- register_copy 
  // atan2_16::@12
__b12:
  // [72] atan2_16::angle#1 = atan2_16::angle#6 >> 1 -- vwuz1=vwuz1_ror_1 
  lsr.z angle+1
  ror.z angle
  // [73] if(atan2_16::x#0>=0) goto atan2_16::@7 -- vwsz1_ge_0_then_la1 
  lda.z x+1
  bpl __b7
  // atan2_16::@21
  // [74] atan2_16::angle#4 = $8000 - atan2_16::angle#1 -- vwuz1=vwuc1_minus_vwuz1 
  lda #<$8000
  sec
  sbc.z angle
  sta.z angle
  lda #>$8000
  sbc.z angle+1
  sta.z angle+1
  // [75] phi from atan2_16::@12 atan2_16::@21 to atan2_16::@7 [phi:atan2_16::@12/atan2_16::@21->atan2_16::@7]
  // [75] phi atan2_16::angle#11 = atan2_16::angle#1 [phi:atan2_16::@12/atan2_16::@21->atan2_16::@7#0] -- register_copy 
  // atan2_16::@7
__b7:
  // [76] if(atan2_16::y#0>=0) goto atan2_16::@8 -- vwsz1_ge_0_then_la1 
  lda.z y+1
  bpl __b8
  // atan2_16::@9
  // [77] atan2_16::angle#5 = - atan2_16::angle#11 -- vwuz1=_neg_vwuz1 
  sec
  lda #0
  sbc.z angle
  sta.z angle
  lda #0
  sbc.z angle+1
  sta.z angle+1
  // [78] phi from atan2_16::@7 atan2_16::@9 to atan2_16::@8 [phi:atan2_16::@7/atan2_16::@9->atan2_16::@8]
  // [78] phi atan2_16::return#0 = atan2_16::angle#11 [phi:atan2_16::@7/atan2_16::@9->atan2_16::@8#0] -- register_copy 
  // atan2_16::@8
__b8:
  // atan2_16::@return
  // [79] return 
  rts
  // atan2_16::@11
__b11:
  // [80] atan2_16::shift#5 = atan2_16::i#2 -- vbuyy=vbuxx 
  txa
  tay
  // [81] atan2_16::xd#10 = atan2_16::xi#3 -- vwsz1=vwsz2 
  lda.z xi
  sta.z xd
  lda.z xi+1
  sta.z xd+1
  // [82] atan2_16::yd#10 = atan2_16::yi#3 -- vwsz1=vwsz2 
  lda.z yi
  sta.z yd
  lda.z yi+1
  sta.z yd+1
  // [83] phi from atan2_16::@11 atan2_16::@14 to atan2_16::@13 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13]
  // [83] phi atan2_16::yd#3 = atan2_16::yd#10 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13#0] -- register_copy 
  // [83] phi atan2_16::xd#3 = atan2_16::xd#10 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13#1] -- register_copy 
  // [83] phi atan2_16::shift#2 = atan2_16::shift#5 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13#2] -- register_copy 
  // atan2_16::@13
__b13:
  // [84] if(atan2_16::shift#2>=2) goto atan2_16::@14 -- vbuyy_ge_vbuc1_then_la1 
  cpy #2
  bcs __b14
  // atan2_16::@15
  // [85] if(0==atan2_16::shift#2) goto atan2_16::@17 -- 0_eq_vbuyy_then_la1 
  cpy #0
  beq __b17
  // atan2_16::@16
  // [86] atan2_16::xd#2 = atan2_16::xd#3 >> 1 -- vwsz1=vwsz1_ror_1 
  lda.z xd+1
  cmp #$80
  ror.z xd+1
  ror.z xd
  // [87] atan2_16::yd#2 = atan2_16::yd#3 >> 1 -- vwsz1=vwsz1_ror_1 
  lda.z yd+1
  cmp #$80
  ror.z yd+1
  ror.z yd
  // [88] phi from atan2_16::@15 atan2_16::@16 to atan2_16::@17 [phi:atan2_16::@15/atan2_16::@16->atan2_16::@17]
  // [88] phi atan2_16::xd#5 = atan2_16::xd#3 [phi:atan2_16::@15/atan2_16::@16->atan2_16::@17#0] -- register_copy 
  // [88] phi atan2_16::yd#5 = atan2_16::yd#3 [phi:atan2_16::@15/atan2_16::@16->atan2_16::@17#1] -- register_copy 
  // atan2_16::@17
__b17:
  // [89] if(atan2_16::yi#3>=0) goto atan2_16::@18 -- vwsz1_ge_0_then_la1 
  lda.z yi+1
  bpl __b18
  // atan2_16::@20
  // [90] atan2_16::xi#2 = atan2_16::xi#3 - atan2_16::yd#5 -- vwsz1=vwsz1_minus_vwsz2 
  lda.z xi
  sec
  sbc.z yd
  sta.z xi
  lda.z xi+1
  sbc.z yd+1
  sta.z xi+1
  // [91] atan2_16::yi#2 = atan2_16::yi#3 + atan2_16::xd#5 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z yi
  adc.z xd
  sta.z yi
  lda.z yi+1
  adc.z xd+1
  sta.z yi+1
  // [92] atan2_16::$23 = atan2_16::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [93] atan2_16::angle#3 = atan2_16::angle#12 - CORDIC_ATAN2_ANGLES_16[atan2_16::$23] -- vwuz1=vwuz1_minus_pwuc1_derefidx_vbuaa 
  tay
  lda.z angle
  sec
  sbc CORDIC_ATAN2_ANGLES_16,y
  sta.z angle
  lda.z angle+1
  sbc CORDIC_ATAN2_ANGLES_16+1,y
  sta.z angle+1
  // [94] phi from atan2_16::@18 atan2_16::@20 to atan2_16::@19 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19]
  // [94] phi atan2_16::xi#8 = atan2_16::xi#1 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19#0] -- register_copy 
  // [94] phi atan2_16::angle#13 = atan2_16::angle#2 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19#1] -- register_copy 
  // [94] phi atan2_16::yi#8 = atan2_16::yi#1 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19#2] -- register_copy 
  // atan2_16::@19
__b19:
  // [95] atan2_16::i#1 = ++ atan2_16::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [96] if(atan2_16::i#1==CORDIC_ITERATIONS_16-1+1) goto atan2_16::@12 -- vbuxx_eq_vbuc1_then_la1 
  cpx #CORDIC_ITERATIONS_16-1+1
  bne !__b12+
  jmp __b12
!__b12:
  // [69] phi from atan2_16::@19 to atan2_16::@10 [phi:atan2_16::@19->atan2_16::@10]
  // [69] phi atan2_16::angle#12 = atan2_16::angle#13 [phi:atan2_16::@19->atan2_16::@10#0] -- register_copy 
  // [69] phi atan2_16::i#2 = atan2_16::i#1 [phi:atan2_16::@19->atan2_16::@10#1] -- register_copy 
  // [69] phi atan2_16::xi#3 = atan2_16::xi#8 [phi:atan2_16::@19->atan2_16::@10#2] -- register_copy 
  // [69] phi atan2_16::yi#3 = atan2_16::yi#8 [phi:atan2_16::@19->atan2_16::@10#3] -- register_copy 
  jmp __b10
  // atan2_16::@18
__b18:
  // [97] atan2_16::xi#1 = atan2_16::xi#3 + atan2_16::yd#5 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z xi
  adc.z yd
  sta.z xi
  lda.z xi+1
  adc.z yd+1
  sta.z xi+1
  // [98] atan2_16::yi#1 = atan2_16::yi#3 - atan2_16::xd#5 -- vwsz1=vwsz1_minus_vwsz2 
  lda.z yi
  sec
  sbc.z xd
  sta.z yi
  lda.z yi+1
  sbc.z xd+1
  sta.z yi+1
  // [99] atan2_16::$22 = atan2_16::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [100] atan2_16::angle#2 = atan2_16::angle#12 + CORDIC_ATAN2_ANGLES_16[atan2_16::$22] -- vwuz1=vwuz1_plus_pwuc1_derefidx_vbuaa 
  tay
  clc
  lda.z angle
  adc CORDIC_ATAN2_ANGLES_16,y
  sta.z angle
  lda.z angle+1
  adc CORDIC_ATAN2_ANGLES_16+1,y
  sta.z angle+1
  jmp __b19
  // atan2_16::@14
__b14:
  // [101] atan2_16::xd#1 = atan2_16::xd#3 >> 2 -- vwsz1=vwsz1_ror_2 
  lda.z xd+1
  cmp #$80
  ror.z xd+1
  ror.z xd
  lda.z xd+1
  cmp #$80
  ror.z xd+1
  ror.z xd
  // [102] atan2_16::yd#1 = atan2_16::yd#3 >> 2 -- vwsz1=vwsz1_ror_2 
  lda.z yd+1
  cmp #$80
  ror.z yd+1
  ror.z yd
  lda.z yd+1
  cmp #$80
  ror.z yd+1
  ror.z yd
  // [103] atan2_16::shift#1 = atan2_16::shift#2 - 2 -- vbuyy=vbuyy_minus_2 
  dey
  dey
  jmp __b13
  // atan2_16::@4
__b4:
  // [104] atan2_16::xi#13 = atan2_16::x#0 -- vwsz1=vwsz2 
  lda.z x
  sta.z xi
  lda.z x+1
  sta.z xi+1
  jmp __b6
  // atan2_16::@1
__b1:
  // [105] atan2_16::yi#16 = atan2_16::y#0 -- vwsz1=vwsz2 
  lda.z y
  sta.z yi
  lda.z y+1
  sta.z yi+1
  jmp __b3
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = (>(SCREEN&$3fff)*4)|(>CHARSET)/4&$f

    // variables

  .label clear_char = $18
    // [1] call init_font_hex
  // [10] phi from main to init_font_hex [phi:main->init_font_hex]
  jsr init_font_hex
  // [2] phi from main to main::toD0181 [phi:main->main::toD0181]
  // main::toD0181
  // main::@5
  // [3] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [4] call init_angle_screen
  // [33] phi from main::@5 to init_angle_screen [phi:main::@5->init_angle_screen]
  jsr init_angle_screen
  // [5] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [5] phi main::clear_char#5 = CHARSET [phi:main::@5->main::@1#0] -- pbuz1=pbuc1 
  lda #<CHARSET
  sta.z clear_char
  lda #>CHARSET
  sta.z clear_char+1
  // [5] phi from main::@3 main::@4 to main::@1 [phi:main::@3/main::@4->main::@1]
  // [5] phi main::clear_char#5 = main::clear_char#5 [phi:main::@3/main::@4->main::@1#0] -- register_copy 
  // main::@1
  // main::@2
__b2:
  // [6] if(*RASTER!=$ff) goto main::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b2
  // main::@3
  // [7] if(main::clear_char#5>=CHARSET+$800) goto main::@1 -- pbuz1_ge_pbuc1_then_la1 
  lda.z clear_char+1
  cmp #>CHARSET+$800
  bcc !+
  bne __b2
  lda.z clear_char
  cmp #<CHARSET+$800
  bcs __b2
!:
  // main::@4
  // [8] *main::clear_char#5 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (clear_char),y
  // [9] main::clear_char#1 = ++ main::clear_char#5 -- pbuz1=_inc_pbuz1 
  inc.z clear_char
  bne !+
  inc.z clear_char+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // init_angle_screen
// Populates 1000 bytes (a screen) with values representing the angle to the center.
// Utilizes symmetry around the  center
// void init_angle_screen(char *screen)
init_angle_screen: {

    // constants

    // variables

  .label screen_bottomline = $10
  .label init_angle_screen__9 = 8
  .label angle_w = 8
  .label ang_w = $14
  .label x = $17
  .label y = $15
  .label xb = $16
  .label screen_topline = $12
  .label yw = $a
  .label xw = 6
    // [34] phi from init_angle_screen to init_angle_screen::@1 [phi:init_angle_screen->init_angle_screen::@1]
  // [34] phi init_angle_screen::screen_bottomline#6 = SCREEN+(unsigned int)$28*$c [phi:init_angle_screen->init_angle_screen::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN+$28*$c
  sta.z screen_bottomline
  lda #>SCREEN+$28*$c
  sta.z screen_bottomline+1
  // [34] phi init_angle_screen::screen_topline#6 = SCREEN+(unsigned int)$28*$c [phi:init_angle_screen->init_angle_screen::@1#1] -- pbuz1=pbuc1 
  lda #<SCREEN+$28*$c
  sta.z screen_topline
  lda #>SCREEN+$28*$c
  sta.z screen_topline+1
  // [34] phi init_angle_screen::y#5 = 0 [phi:init_angle_screen->init_angle_screen::@1#2] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [34] phi from init_angle_screen::@4 to init_angle_screen::@1 [phi:init_angle_screen::@4->init_angle_screen::@1]
  // [34] phi init_angle_screen::screen_bottomline#6 = init_angle_screen::screen_bottomline#1 [phi:init_angle_screen::@4->init_angle_screen::@1#0] -- register_copy 
  // [34] phi init_angle_screen::screen_topline#6 = init_angle_screen::screen_topline#1 [phi:init_angle_screen::@4->init_angle_screen::@1#1] -- register_copy 
  // [34] phi init_angle_screen::y#5 = init_angle_screen::y#1 [phi:init_angle_screen::@4->init_angle_screen::@1#2] -- register_copy 
  // init_angle_screen::@1
__b1:
  // [35] phi from init_angle_screen::@1 to init_angle_screen::@2 [phi:init_angle_screen::@1->init_angle_screen::@2]
  // [35] phi init_angle_screen::xb#2 = $27 [phi:init_angle_screen::@1->init_angle_screen::@2#0] -- vbuz1=vbuc1 
  lda #$27
  sta.z xb
  // [35] phi init_angle_screen::x#2 = 0 [phi:init_angle_screen::@1->init_angle_screen::@2#1] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // init_angle_screen::@2
__b2:
  // [36] if(init_angle_screen::x#2<$13+1) goto init_angle_screen::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$13+1
  bcc __b3
  // init_angle_screen::@4
  // [37] init_angle_screen::screen_topline#1 = init_angle_screen::screen_topline#6 - $28 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z screen_topline
  sbc #$28
  sta.z screen_topline
  lda.z screen_topline+1
  sbc #0
  sta.z screen_topline+1
  // [38] init_angle_screen::screen_bottomline#1 = init_angle_screen::screen_bottomline#6 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen_bottomline
  sta.z screen_bottomline
  bcc !+
  inc.z screen_bottomline+1
!:
  // [39] init_angle_screen::y#1 = ++ init_angle_screen::y#5 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [40] if(init_angle_screen::y#1!=$d) goto init_angle_screen::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$d
  cmp.z y
  bne __b1
  // init_angle_screen::@return
  // [41] return 
  rts
  // init_angle_screen::@3
__b3:
  // [42] init_angle_screen::$3 = init_angle_screen::x#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z x
  asl
  // [43] init_angle_screen::$4 = $27 - init_angle_screen::$3 -- vbuaa=vbuc1_minus_vbuaa 
  eor #$ff
  sec
  adc #$27
  // [44] init_angle_screen::xw#0 = init_angle_screen::$4 w= 0 -- vwuz1=vbuaa_word_vbuc1 
  ldy #0
  sta.z xw+1
  sty.z xw
  // [45] init_angle_screen::$6 = init_angle_screen::y#5 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z y
  asl
  // [46] init_angle_screen::yw#0 = init_angle_screen::$6 w= 0 -- vwuz1=vbuaa_word_vbuc1 
  sta.z yw+1
  sty.z yw
  // [47] atan2_16::x#0 = (int)init_angle_screen::xw#0
  // [48] atan2_16::y#0 = (int)init_angle_screen::yw#0
  // [49] call atan2_16
  jsr atan2_16
  // [50] atan2_16::return#2 = atan2_16::return#0
  // init_angle_screen::@5
  // [51] init_angle_screen::angle_w#0 = atan2_16::return#2
  // [52] init_angle_screen::$9 = init_angle_screen::angle_w#0 + $80 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$80
  clc
  adc.z init_angle_screen__9
  sta.z init_angle_screen__9
  bcc !+
  inc.z init_angle_screen__9+1
!:
  // [53] init_angle_screen::ang_w#0 = byte1  init_angle_screen::$9 -- vbuz1=_byte1_vwuz2 
  lda.z init_angle_screen__9+1
  sta.z ang_w
  // [54] init_angle_screen::$11 = $80 + init_angle_screen::ang_w#0 -- vbuaa=vbuc1_plus_vbuz1 
  lda #$80
  clc
  adc.z ang_w
  // [55] init_angle_screen::screen_topline#6[init_angle_screen::x#2] = init_angle_screen::$11 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z x
  sta (screen_topline),y
  // [56] init_angle_screen::$12 = $80 - init_angle_screen::ang_w#0 -- vbuaa=vbuc1_minus_vbuz1 
  lda #$80
  sec
  sbc.z ang_w
  // [57] init_angle_screen::screen_bottomline#6[init_angle_screen::x#2] = init_angle_screen::$12 -- pbuz1_derefidx_vbuz2=vbuaa 
  sta (screen_bottomline),y
  // [58] init_angle_screen::$13 = - init_angle_screen::ang_w#0 -- vbuaa=_neg_vbuz1 
  lda.z ang_w
  eor #$ff
  clc
  adc #1
  // [59] init_angle_screen::screen_topline#6[init_angle_screen::xb#2] = init_angle_screen::$13 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z xb
  sta (screen_topline),y
  // [60] init_angle_screen::screen_bottomline#6[init_angle_screen::xb#2] = init_angle_screen::ang_w#0 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z ang_w
  sta (screen_bottomline),y
  // [61] init_angle_screen::x#1 = ++ init_angle_screen::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [62] init_angle_screen::xb#1 = -- init_angle_screen::xb#2 -- vbuz1=_dec_vbuz1 
  dec.z xb
  // [35] phi from init_angle_screen::@5 to init_angle_screen::@2 [phi:init_angle_screen::@5->init_angle_screen::@2]
  // [35] phi init_angle_screen::xb#2 = init_angle_screen::xb#1 [phi:init_angle_screen::@5->init_angle_screen::@2#0] -- register_copy 
  // [35] phi init_angle_screen::x#2 = init_angle_screen::x#1 [phi:init_angle_screen::@5->init_angle_screen::@2#1] -- register_copy 
  jmp __b2
}

    // File Data Internal or Ignore
.segment Data
  // Bit patterns for symbols 0-f (3x5 pixels) used in font hex
  FONT_HEX_PROTO: .byte 2, 5, 5, 5, 2, 6, 2, 2, 2, 7, 6, 1, 2, 4, 7, 6, 1, 2, 1, 6, 5, 5, 7, 1, 1, 7, 4, 6, 1, 6, 3, 4, 6, 5, 2, 7, 1, 1, 1, 1, 2, 5, 2, 5, 2, 2, 5, 3, 1, 1, 2, 5, 7, 5, 5, 6, 5, 6, 5, 6, 2, 5, 4, 5, 2, 6, 5, 5, 5, 6, 7, 4, 6, 4, 7, 7, 4, 6, 4, 4
.segment Data
// Angles representing ATAN(0.5), ATAN(0.25), ATAN(0.125), ...
CORDIC_ATAN2_ANGLES_16:
.for (var i=0; i<CORDIC_ITERATIONS_16; i++)
        .word 256*2*256*atan(1/pow(2,i))/PI/2


