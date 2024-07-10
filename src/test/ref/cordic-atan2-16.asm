  // Commodore 64 PRG executable file
.file [name="cordic-atan2-16.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Find atan2(x, y) using the CORDIC method
// See http://bsvi.ru/uploads/CORDIC--_10EBA/cordic.pdf
  // Global constants and variables

    // constants
  // The number of iterations performed during 16-bit CORDIC atan2 calculation
  .label CORDIC_ITERATIONS_16 = $f
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  /// Color Ram
  .label COLS = $d800
  .label CHARSET = $2000
  .label SCREEN = $2800

    // variables

    // code segment
.segment Code
  // init_font_hex
// Make charset from proto chars
// void init_font_hex(__zp($a) char *charset)
init_font_hex: {

    // constants

    // variables

  .label c = 2
  .label c1 = 3
  .label charset = 4
  .label idx = 6
  .label init_font_hex__0 = 7
  .label proto_hi = 8
  .label proto_lo = $a
    // [23] phi from init_font_hex to init_font_hex::@1 [phi:init_font_hex->init_font_hex::@1]
  // [23] phi init_font_hex::c#6 = 0 [phi:init_font_hex->init_font_hex::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c
  // [23] phi init_font_hex::proto_hi#6 = FONT_HEX_PROTO [phi:init_font_hex->init_font_hex::@1#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_hi
  lda #>FONT_HEX_PROTO
  sta.z proto_hi+1
  // [23] phi init_font_hex::charset#5 = CHARSET [phi:init_font_hex->init_font_hex::@1#2] -- pbuz1=pbuc1 
  lda #<CHARSET
  sta.z charset
  lda #>CHARSET
  sta.z charset+1
  // [23] phi from init_font_hex::@5 to init_font_hex::@1 [phi:init_font_hex::@5->init_font_hex::@1]
  // [23] phi init_font_hex::c#6 = init_font_hex::c#1 [phi:init_font_hex::@5->init_font_hex::@1#0] -- register_copy 
  // [23] phi init_font_hex::proto_hi#6 = init_font_hex::proto_hi#1 [phi:init_font_hex::@5->init_font_hex::@1#1] -- register_copy 
  // [23] phi init_font_hex::charset#5 = init_font_hex::charset#0 [phi:init_font_hex::@5->init_font_hex::@1#2] -- register_copy 
  // init_font_hex::@1
__b1:
  // [24] phi from init_font_hex::@1 to init_font_hex::@2 [phi:init_font_hex::@1->init_font_hex::@2]
  // [24] phi init_font_hex::c1#4 = 0 [phi:init_font_hex::@1->init_font_hex::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c1
  // [24] phi init_font_hex::proto_lo#4 = FONT_HEX_PROTO [phi:init_font_hex::@1->init_font_hex::@2#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_lo
  lda #>FONT_HEX_PROTO
  sta.z proto_lo+1
  // [24] phi init_font_hex::charset#2 = init_font_hex::charset#5 [phi:init_font_hex::@1->init_font_hex::@2#2] -- register_copy 
  // [24] phi from init_font_hex::@4 to init_font_hex::@2 [phi:init_font_hex::@4->init_font_hex::@2]
  // [24] phi init_font_hex::c1#4 = init_font_hex::c1#1 [phi:init_font_hex::@4->init_font_hex::@2#0] -- register_copy 
  // [24] phi init_font_hex::proto_lo#4 = init_font_hex::proto_lo#1 [phi:init_font_hex::@4->init_font_hex::@2#1] -- register_copy 
  // [24] phi init_font_hex::charset#2 = init_font_hex::charset#0 [phi:init_font_hex::@4->init_font_hex::@2#2] -- register_copy 
  // init_font_hex::@2
__b2:
  // [25] *init_font_hex::charset#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (charset),y
  // [26] phi from init_font_hex::@2 to init_font_hex::@3 [phi:init_font_hex::@2->init_font_hex::@3]
  // [26] phi init_font_hex::idx#5 = 1 [phi:init_font_hex::@2->init_font_hex::@3#0] -- vbuz1=vbuc1 
  lda #1
  sta.z idx
  // [26] phi init_font_hex::i#2 = 0 [phi:init_font_hex::@2->init_font_hex::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [26] phi from init_font_hex::@3 to init_font_hex::@3 [phi:init_font_hex::@3->init_font_hex::@3]
  // [26] phi init_font_hex::idx#5 = init_font_hex::idx#2 [phi:init_font_hex::@3->init_font_hex::@3#0] -- register_copy 
  // [26] phi init_font_hex::i#2 = init_font_hex::i#1 [phi:init_font_hex::@3->init_font_hex::@3#1] -- register_copy 
  // init_font_hex::@3
__b3:
  // [27] init_font_hex::$0 = init_font_hex::proto_hi#6[init_font_hex::i#2] << 4 -- vbuz1=pbuz2_derefidx_vbuxx_rol_4 
  txa
  tay
  lda (proto_hi),y
  asl
  asl
  asl
  asl
  sta.z init_font_hex__0
  // [28] init_font_hex::$1 = init_font_hex::proto_lo#4[init_font_hex::i#2] << 1 -- vbuaa=pbuz1_derefidx_vbuxx_rol_1 
  txa
  tay
  lda (proto_lo),y
  asl
  // [29] init_font_hex::$2 = init_font_hex::$0 | init_font_hex::$1 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z init_font_hex__0
  // [30] init_font_hex::charset#2[init_font_hex::idx#5] = init_font_hex::$2 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z idx
  sta (charset),y
  // [31] init_font_hex::idx#2 = ++ init_font_hex::idx#5 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [32] init_font_hex::i#1 = ++ init_font_hex::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [33] if(init_font_hex::i#1!=5) goto init_font_hex::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #5
  bne __b3
  // init_font_hex::@4
  // [34] init_font_hex::charset#2[init_font_hex::idx#2] = 0 -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #0
  ldy.z idx
  sta (charset),y
  // [35] init_font_hex::idx#3 = ++ init_font_hex::idx#2 -- vbuyy=_inc_vbuz1 
  iny
  // [36] init_font_hex::charset#2[init_font_hex::idx#3] = 0 -- pbuz1_derefidx_vbuyy=vbuc1 
  sta (charset),y
  // [37] init_font_hex::proto_lo#1 = init_font_hex::proto_lo#4 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_lo
  sta.z proto_lo
  bcc !+
  inc.z proto_lo+1
!:
  // [38] init_font_hex::charset#0 = init_font_hex::charset#2 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z charset
  sta.z charset
  bcc !+
  inc.z charset+1
!:
  // [39] init_font_hex::c1#1 = ++ init_font_hex::c1#4 -- vbuz1=_inc_vbuz1 
  inc.z c1
  // [40] if(init_font_hex::c1#1!=$10) goto init_font_hex::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c1
  bne __b2
  // init_font_hex::@5
  // [41] init_font_hex::proto_hi#1 = init_font_hex::proto_hi#6 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_hi
  sta.z proto_hi
  bcc !+
  inc.z proto_hi+1
!:
  // [42] init_font_hex::c#1 = ++ init_font_hex::c#6 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [43] if(init_font_hex::c#1!=$10) goto init_font_hex::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c
  bne __b1
  // init_font_hex::@return
  // [44] return 
  rts
}

    // code segment
.segment Code
  // atan2_16
// Find the atan2(x, y) - which is the angle of the line from (0,0) to (x,y)
// Finding the angle requires a binary search using CORDIC_ITERATIONS_16
// Returns the angle in hex-degrees (0=0, 0x8000=PI, 0x10000=2*PI)
// __zp(6) unsigned int atan2_16(__zp($11) int x, __zp($13) int y)
atan2_16: {

    // constants

    // variables

  .label angle = $a
  .label atan2_16__2 = 8
  .label atan2_16__7 = 4
  .label return = $a
  .label x = $c
  .label xd = $e
  .label xi = 4
  .label y = $10
  .label yd = $12
  .label yi = 8
    // [45] if(atan2_16::y#0>=0) goto atan2_16::@1 -- vwsz1_ge_0_then_la1 
  lda.z y+1
  bmi !__b1+
  jmp __b1
!__b1:
  // atan2_16::@2
  // [46] atan2_16::$2 = - atan2_16::y#0 -- vwsz1=_neg_vwsz2 
  sec
  lda #0
  sbc.z y
  sta.z atan2_16__2
  lda #0
  sbc.z y+1
  sta.z atan2_16__2+1
  // [47] phi from atan2_16::@1 atan2_16::@2 to atan2_16::@3 [phi:atan2_16::@1/atan2_16::@2->atan2_16::@3]
  // [47] phi atan2_16::yi#0 = atan2_16::yi#16 [phi:atan2_16::@1/atan2_16::@2->atan2_16::@3#0] -- register_copy 
  // atan2_16::@3
__b3:
  // [48] if(atan2_16::x#0>=0) goto atan2_16::@4 -- vwsz1_ge_0_then_la1 
  lda.z x+1
  bmi !__b4+
  jmp __b4
!__b4:
  // atan2_16::@5
  // [49] atan2_16::$7 = - atan2_16::x#0 -- vwsz1=_neg_vwsz2 
  sec
  lda #0
  sbc.z x
  sta.z atan2_16__7
  lda #0
  sbc.z x+1
  sta.z atan2_16__7+1
  // [50] phi from atan2_16::@4 atan2_16::@5 to atan2_16::@6 [phi:atan2_16::@4/atan2_16::@5->atan2_16::@6]
  // [50] phi atan2_16::xi#0 = atan2_16::xi#13 [phi:atan2_16::@4/atan2_16::@5->atan2_16::@6#0] -- register_copy 
  // atan2_16::@6
__b6:
  // [51] phi from atan2_16::@6 to atan2_16::@10 [phi:atan2_16::@6->atan2_16::@10]
  // [51] phi atan2_16::angle#12 = 0 [phi:atan2_16::@6->atan2_16::@10#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z angle
  sta.z angle+1
  // [51] phi atan2_16::i#2 = 0 [phi:atan2_16::@6->atan2_16::@10#1] -- vbuxx=vbuc1 
  tax
  // [51] phi atan2_16::xi#3 = atan2_16::xi#0 [phi:atan2_16::@6->atan2_16::@10#2] -- register_copy 
  // [51] phi atan2_16::yi#3 = atan2_16::yi#0 [phi:atan2_16::@6->atan2_16::@10#3] -- register_copy 
  // atan2_16::@10
__b10:
  // [52] if(atan2_16::yi#3!=0) goto atan2_16::@11 -- vwsz1_neq_0_then_la1 
  lda.z yi+1
  ora.z yi
  bne __b11
  // [53] phi from atan2_16::@10 atan2_16::@19 to atan2_16::@12 [phi:atan2_16::@10/atan2_16::@19->atan2_16::@12]
  // [53] phi atan2_16::angle#6 = atan2_16::angle#12 [phi:atan2_16::@10/atan2_16::@19->atan2_16::@12#0] -- register_copy 
  // atan2_16::@12
__b12:
  // [54] atan2_16::angle#1 = atan2_16::angle#6 >> 1 -- vwuz1=vwuz1_ror_1 
  lsr.z angle+1
  ror.z angle
  // [55] if(atan2_16::x#0>=0) goto atan2_16::@7 -- vwsz1_ge_0_then_la1 
  lda.z x+1
  bpl __b7
  // atan2_16::@21
  // [56] atan2_16::angle#4 = $8000 - atan2_16::angle#1 -- vwuz1=vwuc1_minus_vwuz1 
  lda #<$8000
  sec
  sbc.z angle
  sta.z angle
  lda #>$8000
  sbc.z angle+1
  sta.z angle+1
  // [57] phi from atan2_16::@12 atan2_16::@21 to atan2_16::@7 [phi:atan2_16::@12/atan2_16::@21->atan2_16::@7]
  // [57] phi atan2_16::angle#11 = atan2_16::angle#1 [phi:atan2_16::@12/atan2_16::@21->atan2_16::@7#0] -- register_copy 
  // atan2_16::@7
__b7:
  // [58] if(atan2_16::y#0>=0) goto atan2_16::@8 -- vwsz1_ge_0_then_la1 
  lda.z y+1
  bpl __b8
  // atan2_16::@9
  // [59] atan2_16::angle#5 = - atan2_16::angle#11 -- vwuz1=_neg_vwuz1 
  sec
  lda #0
  sbc.z angle
  sta.z angle
  lda #0
  sbc.z angle+1
  sta.z angle+1
  // [60] phi from atan2_16::@7 atan2_16::@9 to atan2_16::@8 [phi:atan2_16::@7/atan2_16::@9->atan2_16::@8]
  // [60] phi atan2_16::return#0 = atan2_16::angle#11 [phi:atan2_16::@7/atan2_16::@9->atan2_16::@8#0] -- register_copy 
  // atan2_16::@8
__b8:
  // atan2_16::@return
  // [61] return 
  rts
  // atan2_16::@11
__b11:
  // [62] atan2_16::shift#5 = atan2_16::i#2 -- vbuyy=vbuxx 
  txa
  tay
  // [63] atan2_16::xd#10 = atan2_16::xi#3 -- vwsz1=vwsz2 
  lda.z xi
  sta.z xd
  lda.z xi+1
  sta.z xd+1
  // [64] atan2_16::yd#10 = atan2_16::yi#3 -- vwsz1=vwsz2 
  lda.z yi
  sta.z yd
  lda.z yi+1
  sta.z yd+1
  // [65] phi from atan2_16::@11 atan2_16::@14 to atan2_16::@13 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13]
  // [65] phi atan2_16::yd#3 = atan2_16::yd#10 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13#0] -- register_copy 
  // [65] phi atan2_16::xd#3 = atan2_16::xd#10 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13#1] -- register_copy 
  // [65] phi atan2_16::shift#2 = atan2_16::shift#5 [phi:atan2_16::@11/atan2_16::@14->atan2_16::@13#2] -- register_copy 
  // atan2_16::@13
__b13:
  // [66] if(atan2_16::shift#2>=2) goto atan2_16::@14 -- vbuyy_ge_vbuc1_then_la1 
  cpy #2
  bcs __b14
  // atan2_16::@15
  // [67] if(0==atan2_16::shift#2) goto atan2_16::@17 -- 0_eq_vbuyy_then_la1 
  cpy #0
  beq __b17
  // atan2_16::@16
  // [68] atan2_16::xd#2 = atan2_16::xd#3 >> 1 -- vwsz1=vwsz1_ror_1 
  lda.z xd+1
  cmp #$80
  ror.z xd+1
  ror.z xd
  // [69] atan2_16::yd#2 = atan2_16::yd#3 >> 1 -- vwsz1=vwsz1_ror_1 
  lda.z yd+1
  cmp #$80
  ror.z yd+1
  ror.z yd
  // [70] phi from atan2_16::@15 atan2_16::@16 to atan2_16::@17 [phi:atan2_16::@15/atan2_16::@16->atan2_16::@17]
  // [70] phi atan2_16::xd#5 = atan2_16::xd#3 [phi:atan2_16::@15/atan2_16::@16->atan2_16::@17#0] -- register_copy 
  // [70] phi atan2_16::yd#5 = atan2_16::yd#3 [phi:atan2_16::@15/atan2_16::@16->atan2_16::@17#1] -- register_copy 
  // atan2_16::@17
__b17:
  // [71] if(atan2_16::yi#3>=0) goto atan2_16::@18 -- vwsz1_ge_0_then_la1 
  lda.z yi+1
  bpl __b18
  // atan2_16::@20
  // [72] atan2_16::xi#2 = atan2_16::xi#3 - atan2_16::yd#5 -- vwsz1=vwsz1_minus_vwsz2 
  lda.z xi
  sec
  sbc.z yd
  sta.z xi
  lda.z xi+1
  sbc.z yd+1
  sta.z xi+1
  // [73] atan2_16::yi#2 = atan2_16::yi#3 + atan2_16::xd#5 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z yi
  adc.z xd
  sta.z yi
  lda.z yi+1
  adc.z xd+1
  sta.z yi+1
  // [74] atan2_16::$23 = atan2_16::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [75] atan2_16::angle#3 = atan2_16::angle#12 - CORDIC_ATAN2_ANGLES_16[atan2_16::$23] -- vwuz1=vwuz1_minus_pwuc1_derefidx_vbuaa 
  tay
  lda.z angle
  sec
  sbc CORDIC_ATAN2_ANGLES_16,y
  sta.z angle
  lda.z angle+1
  sbc CORDIC_ATAN2_ANGLES_16+1,y
  sta.z angle+1
  // [76] phi from atan2_16::@18 atan2_16::@20 to atan2_16::@19 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19]
  // [76] phi atan2_16::xi#8 = atan2_16::xi#1 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19#0] -- register_copy 
  // [76] phi atan2_16::angle#13 = atan2_16::angle#2 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19#1] -- register_copy 
  // [76] phi atan2_16::yi#8 = atan2_16::yi#1 [phi:atan2_16::@18/atan2_16::@20->atan2_16::@19#2] -- register_copy 
  // atan2_16::@19
__b19:
  // [77] atan2_16::i#1 = ++ atan2_16::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [78] if(atan2_16::i#1==CORDIC_ITERATIONS_16-1+1) goto atan2_16::@12 -- vbuxx_eq_vbuc1_then_la1 
  cpx #CORDIC_ITERATIONS_16-1+1
  bne !__b12+
  jmp __b12
!__b12:
  // [51] phi from atan2_16::@19 to atan2_16::@10 [phi:atan2_16::@19->atan2_16::@10]
  // [51] phi atan2_16::angle#12 = atan2_16::angle#13 [phi:atan2_16::@19->atan2_16::@10#0] -- register_copy 
  // [51] phi atan2_16::i#2 = atan2_16::i#1 [phi:atan2_16::@19->atan2_16::@10#1] -- register_copy 
  // [51] phi atan2_16::xi#3 = atan2_16::xi#8 [phi:atan2_16::@19->atan2_16::@10#2] -- register_copy 
  // [51] phi atan2_16::yi#3 = atan2_16::yi#8 [phi:atan2_16::@19->atan2_16::@10#3] -- register_copy 
  jmp __b10
  // atan2_16::@18
__b18:
  // [79] atan2_16::xi#1 = atan2_16::xi#3 + atan2_16::yd#5 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z xi
  adc.z yd
  sta.z xi
  lda.z xi+1
  adc.z yd+1
  sta.z xi+1
  // [80] atan2_16::yi#1 = atan2_16::yi#3 - atan2_16::xd#5 -- vwsz1=vwsz1_minus_vwsz2 
  lda.z yi
  sec
  sbc.z xd
  sta.z yi
  lda.z yi+1
  sbc.z xd+1
  sta.z yi+1
  // [81] atan2_16::$22 = atan2_16::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [82] atan2_16::angle#2 = atan2_16::angle#12 + CORDIC_ATAN2_ANGLES_16[atan2_16::$22] -- vwuz1=vwuz1_plus_pwuc1_derefidx_vbuaa 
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
  // [83] atan2_16::xd#1 = atan2_16::xd#3 >> 2 -- vwsz1=vwsz1_ror_2 
  lda.z xd+1
  cmp #$80
  ror.z xd+1
  ror.z xd
  lda.z xd+1
  cmp #$80
  ror.z xd+1
  ror.z xd
  // [84] atan2_16::yd#1 = atan2_16::yd#3 >> 2 -- vwsz1=vwsz1_ror_2 
  lda.z yd+1
  cmp #$80
  ror.z yd+1
  ror.z yd
  lda.z yd+1
  cmp #$80
  ror.z yd+1
  ror.z yd
  // [85] atan2_16::shift#1 = atan2_16::shift#2 - 2 -- vbuyy=vbuyy_minus_2 
  dey
  dey
  jmp __b13
  // atan2_16::@4
__b4:
  // [86] atan2_16::xi#13 = atan2_16::x#0 -- vwsz1=vwsz2 
  lda.z x
  sta.z xi
  lda.z x+1
  sta.z xi+1
  jmp __b6
  // atan2_16::@1
__b1:
  // [87] atan2_16::yi#16 = atan2_16::y#0 -- vwsz1=vwsz2 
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
  .label col00 = COLS+$c*$28+$13

    // variables

  .label angle_w = $a
  .label main__5 = $a
  .label screen = $14
  .label x = $16
  .label xw = $c
  .label y = $17
  .label yw = $10
    // [1] call init_font_hex
  // [22] phi from main to init_font_hex [phi:main->init_font_hex]
  jsr init_font_hex
  // [2] phi from main to main::toD0181 [phi:main->main::toD0181]
  // main::toD0181
  // main::@5
  // [3] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [4] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [4] phi main::screen#4 = SCREEN [phi:main::@5->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z screen
  lda #>SCREEN
  sta.z screen+1
  // [4] phi main::y#4 = -$c [phi:main::@5->main::@1#1] -- vbsz1=vbsc1 
  lda #-$c
  sta.z y
  // [4] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [4] phi main::screen#4 = main::screen#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [4] phi main::y#4 = main::y#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [5] phi main::screen#2 = main::screen#4 [phi:main::@1->main::@2#0] -- register_copy 
  // [5] phi main::x#2 = -$13 [phi:main::@1->main::@2#1] -- vbsz1=vbsc1 
  lda #-$13
  sta.z x
  // [5] phi from main::@6 to main::@2 [phi:main::@6->main::@2]
  // [5] phi main::screen#2 = main::screen#1 [phi:main::@6->main::@2#0] -- register_copy 
  // [5] phi main::x#2 = main::x#1 [phi:main::@6->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [6] main::xw#0 = (char)main::x#2 w= 0 -- vwuz1=vbuz2_word_vbuc1 
  lda #0
  ldy.z x
  sty.z xw+1
  sta.z xw
  // [7] main::yw#0 = (char)main::y#4 w= 0 -- vwuz1=vbuz2_word_vbuc1 
  ldy.z y
  sty.z yw+1
  sta.z yw
  // [8] atan2_16::x#0 = (int)main::xw#0
  // [9] atan2_16::y#0 = (int)main::yw#0
  // [10] call atan2_16
  jsr atan2_16
  // [11] atan2_16::return#2 = atan2_16::return#0
  // main::@6
  // [12] main::angle_w#0 = atan2_16::return#2
  // [13] main::$5 = main::angle_w#0 + $80 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$80
  clc
  adc.z main__5
  sta.z main__5
  bcc !+
  inc.z main__5+1
!:
  // [14] main::ang_w#0 = byte1  main::$5 -- vbuaa=_byte1_vwuz1 
  lda.z main__5+1
  // [15] *main::screen#2 = main::ang_w#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [16] main::screen#1 = ++ main::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [17] main::x#1 = ++ main::x#2 -- vbsz1=_inc_vbsz1 
  inc.z x
  // [18] if(main::x#1!=$15) goto main::@2 -- vbsz1_neq_vbsc1_then_la1 
  lda #$15
  cmp.z x
  bne __b2
  // main::@3
  // [19] main::y#1 = ++ main::y#4 -- vbsz1=_inc_vbsz1 
  inc.z y
  // [20] if(main::y#1!=$d) goto main::@1 -- vbsz1_neq_vbsc1_then_la1 
  lda #$d
  cmp.z y
  bne __b1
  // main::@4
__b4:
  // [21] *main::col00 = ++ *main::col00 -- _deref_pbuc1=_inc__deref_pbuc1 
  inc col00
  jmp __b4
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


