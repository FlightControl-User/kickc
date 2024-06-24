  // Commodore 64 PRG executable file
.file [name="cordic-atan2.prg", type="prg", segments="Program"]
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
  // The number of iterations performed during 8-bit CORDIC atan2 calculation
  .label CORDIC_ITERATIONS_8 = 8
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
// void init_font_hex(__zp(6) char *charset)
init_font_hex: {

    // constants

    // variables

  .label proto_lo = 2
  .label charset = 4
  .label proto_hi = 6
  .label init_font_hex__0 = 8
  .label c = 9
  .label idx = $a
  .label c1 = $b
    // [19] phi from init_font_hex to init_font_hex::@1 [phi:init_font_hex->init_font_hex::@1]
  // [19] phi init_font_hex::c#6 = 0 [phi:init_font_hex->init_font_hex::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c
  // [19] phi init_font_hex::proto_hi#6 = FONT_HEX_PROTO [phi:init_font_hex->init_font_hex::@1#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_hi
  lda #>FONT_HEX_PROTO
  sta.z proto_hi+1
  // [19] phi init_font_hex::charset#5 = CHARSET [phi:init_font_hex->init_font_hex::@1#2] -- pbuz1=pbuc1 
  lda #<CHARSET
  sta.z charset
  lda #>CHARSET
  sta.z charset+1
  // [19] phi from init_font_hex::@5 to init_font_hex::@1 [phi:init_font_hex::@5->init_font_hex::@1]
  // [19] phi init_font_hex::c#6 = init_font_hex::c#1 [phi:init_font_hex::@5->init_font_hex::@1#0] -- register_copy 
  // [19] phi init_font_hex::proto_hi#6 = init_font_hex::proto_hi#1 [phi:init_font_hex::@5->init_font_hex::@1#1] -- register_copy 
  // [19] phi init_font_hex::charset#5 = init_font_hex::charset#0 [phi:init_font_hex::@5->init_font_hex::@1#2] -- register_copy 
  // init_font_hex::@1
__b1:
  // [20] phi from init_font_hex::@1 to init_font_hex::@2 [phi:init_font_hex::@1->init_font_hex::@2]
  // [20] phi init_font_hex::c1#4 = 0 [phi:init_font_hex::@1->init_font_hex::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c1
  // [20] phi init_font_hex::proto_lo#4 = FONT_HEX_PROTO [phi:init_font_hex::@1->init_font_hex::@2#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_lo
  lda #>FONT_HEX_PROTO
  sta.z proto_lo+1
  // [20] phi init_font_hex::charset#2 = init_font_hex::charset#5 [phi:init_font_hex::@1->init_font_hex::@2#2] -- register_copy 
  // [20] phi from init_font_hex::@4 to init_font_hex::@2 [phi:init_font_hex::@4->init_font_hex::@2]
  // [20] phi init_font_hex::c1#4 = init_font_hex::c1#1 [phi:init_font_hex::@4->init_font_hex::@2#0] -- register_copy 
  // [20] phi init_font_hex::proto_lo#4 = init_font_hex::proto_lo#1 [phi:init_font_hex::@4->init_font_hex::@2#1] -- register_copy 
  // [20] phi init_font_hex::charset#2 = init_font_hex::charset#0 [phi:init_font_hex::@4->init_font_hex::@2#2] -- register_copy 
  // init_font_hex::@2
__b2:
  // [21] *init_font_hex::charset#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (charset),y
  // [22] phi from init_font_hex::@2 to init_font_hex::@3 [phi:init_font_hex::@2->init_font_hex::@3]
  // [22] phi init_font_hex::idx#5 = 1 [phi:init_font_hex::@2->init_font_hex::@3#0] -- vbuz1=vbuc1 
  lda #1
  sta.z idx
  // [22] phi init_font_hex::i#2 = 0 [phi:init_font_hex::@2->init_font_hex::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [22] phi from init_font_hex::@3 to init_font_hex::@3 [phi:init_font_hex::@3->init_font_hex::@3]
  // [22] phi init_font_hex::idx#5 = init_font_hex::idx#2 [phi:init_font_hex::@3->init_font_hex::@3#0] -- register_copy 
  // [22] phi init_font_hex::i#2 = init_font_hex::i#1 [phi:init_font_hex::@3->init_font_hex::@3#1] -- register_copy 
  // init_font_hex::@3
__b3:
  // [23] init_font_hex::$0 = init_font_hex::proto_hi#6[init_font_hex::i#2] << 4 -- vbuz1=pbuz2_derefidx_vbuxx_rol_4 
  txa
  tay
  lda (proto_hi),y
  asl
  asl
  asl
  asl
  sta.z init_font_hex__0
  // [24] init_font_hex::$1 = init_font_hex::proto_lo#4[init_font_hex::i#2] << 1 -- vbuaa=pbuz1_derefidx_vbuxx_rol_1 
  txa
  tay
  lda (proto_lo),y
  asl
  // [25] init_font_hex::$2 = init_font_hex::$0 | init_font_hex::$1 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z init_font_hex__0
  // [26] init_font_hex::charset#2[init_font_hex::idx#5] = init_font_hex::$2 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z idx
  sta (charset),y
  // [27] init_font_hex::idx#2 = ++ init_font_hex::idx#5 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [28] init_font_hex::i#1 = ++ init_font_hex::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [29] if(init_font_hex::i#1!=5) goto init_font_hex::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #5
  bne __b3
  // init_font_hex::@4
  // [30] init_font_hex::charset#2[init_font_hex::idx#2] = 0 -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #0
  ldy.z idx
  sta (charset),y
  // [31] init_font_hex::idx#3 = ++ init_font_hex::idx#2 -- vbuyy=_inc_vbuz1 
  iny
  // [32] init_font_hex::charset#2[init_font_hex::idx#3] = 0 -- pbuz1_derefidx_vbuyy=vbuc1 
  sta (charset),y
  // [33] init_font_hex::proto_lo#1 = init_font_hex::proto_lo#4 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_lo
  sta.z proto_lo
  bcc !+
  inc.z proto_lo+1
!:
  // [34] init_font_hex::charset#0 = init_font_hex::charset#2 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z charset
  sta.z charset
  bcc !+
  inc.z charset+1
!:
  // [35] init_font_hex::c1#1 = ++ init_font_hex::c1#4 -- vbuz1=_inc_vbuz1 
  inc.z c1
  // [36] if(init_font_hex::c1#1!=$10) goto init_font_hex::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c1
  bne __b2
  // init_font_hex::@5
  // [37] init_font_hex::proto_hi#1 = init_font_hex::proto_hi#6 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_hi
  sta.z proto_hi
  bcc !+
  inc.z proto_hi+1
!:
  // [38] init_font_hex::c#1 = ++ init_font_hex::c#6 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [39] if(init_font_hex::c#1!=$10) goto init_font_hex::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c
  bne __b1
  // init_font_hex::@return
  // [40] return 
  rts
}

    // code segment
.segment Code
  // atan2_8
// Find the atan2(x, y) - which is the angle of the line from (0,0) to (x,y)
// Finding the angle requires a binary search using CORDIC_ITERATIONS_8
// Returns the angle in hex-degrees (0=0, 0x80=PI, 0x100=2*PI)
// __register(A) char atan2_8(__zp($c) signed char x, __zp($d) signed char y)
atan2_8: {

    // constants

    // variables

  .label atan2_8__7 = 9
  .label xi = 9
  .label x = $c
  .label angle = $a
  .label i = $b
  .label y = $d
  .label xd = 8
    // [41] if(atan2_8::y#0>0) goto atan2_8::@1 -- vbsz1_gt_0_then_la1 
  lda.z y
  cmp #0
  beq !+
  bmi !__b1+
  jmp __b1
!__b1:
!:
  // atan2_8::@2
  // [42] atan2_8::$2 = - atan2_8::y#0 -- vbsxx=_neg_vbsz1 
  lda.z y
  eor #$ff
  clc
  adc #1
  tax
  // [43] phi from atan2_8::@1 atan2_8::@2 to atan2_8::@3 [phi:atan2_8::@1/atan2_8::@2->atan2_8::@3]
  // [43] phi atan2_8::yi#0 = atan2_8::yi#11 [phi:atan2_8::@1/atan2_8::@2->atan2_8::@3#0] -- register_copy 
  // atan2_8::@3
__b3:
  // [44] if(atan2_8::x#0>0) goto atan2_8::@4 -- vbsz1_gt_0_then_la1 
  lda.z x
  cmp #0
  beq !+
  bmi !__b4+
  jmp __b4
!__b4:
!:
  // atan2_8::@5
  // [45] atan2_8::$7 = - atan2_8::x#0 -- vbsz1=_neg_vbsz2 
  lda.z x
  eor #$ff
  clc
  adc #1
  sta.z atan2_8__7
  // [46] phi from atan2_8::@4 atan2_8::@5 to atan2_8::@6 [phi:atan2_8::@4/atan2_8::@5->atan2_8::@6]
  // [46] phi atan2_8::xi#0 = atan2_8::xi#8 [phi:atan2_8::@4/atan2_8::@5->atan2_8::@6#0] -- register_copy 
  // atan2_8::@6
__b6:
  // [47] phi from atan2_8::@6 to atan2_8::@10 [phi:atan2_8::@6->atan2_8::@10]
  // [47] phi atan2_8::angle#12 = 0 [phi:atan2_8::@6->atan2_8::@10#0] -- vbuz1=vbuc1 
  lda #0
  sta.z angle
  // [47] phi atan2_8::i#2 = 0 [phi:atan2_8::@6->atan2_8::@10#1] -- vbuz1=vbuc1 
  sta.z i
  // [47] phi atan2_8::xi#3 = atan2_8::xi#0 [phi:atan2_8::@6->atan2_8::@10#2] -- register_copy 
  // [47] phi atan2_8::yi#3 = atan2_8::yi#0 [phi:atan2_8::@6->atan2_8::@10#3] -- register_copy 
  // atan2_8::@10
__b10:
  // [48] if(atan2_8::yi#3!=0) goto atan2_8::@11 -- vbsxx_neq_0_then_la1 
  cpx #0
  bne __b11
  // [49] phi from atan2_8::@10 atan2_8::@14 to atan2_8::@12 [phi:atan2_8::@10/atan2_8::@14->atan2_8::@12]
  // [49] phi atan2_8::angle#6 = atan2_8::angle#12 [phi:atan2_8::@10/atan2_8::@14->atan2_8::@12#0] -- register_copy 
  // atan2_8::@12
__b12:
  // [50] atan2_8::angle#1 = atan2_8::angle#6 >> 1 -- vbuxx=vbuz1_ror_1 
  lda.z angle
  lsr
  tax
  // [51] if(atan2_8::x#0>=0) goto atan2_8::@7 -- vbsz1_ge_0_then_la1 
  lda.z x
  cmp #0
  bpl __b7
  // atan2_8::@16
  // [52] atan2_8::angle#4 = $80 - atan2_8::angle#1 -- vbuxx=vbuc1_minus_vbuxx 
  txa
  eor #$ff
  tax
  axs #-$80-1
  // [53] phi from atan2_8::@12 atan2_8::@16 to atan2_8::@7 [phi:atan2_8::@12/atan2_8::@16->atan2_8::@7]
  // [53] phi atan2_8::angle#11 = atan2_8::angle#1 [phi:atan2_8::@12/atan2_8::@16->atan2_8::@7#0] -- register_copy 
  // atan2_8::@7
__b7:
  // [54] if(atan2_8::y#0>=0) goto atan2_8::@8 -- vbsz1_ge_0_then_la1 
  lda.z y
  cmp #0
  bpl __b8
  // atan2_8::@9
  // [55] atan2_8::angle#5 = - atan2_8::angle#11 -- vbuxx=_neg_vbuxx 
  dex
  txa
  eor #$ff
  tax
  // [56] phi from atan2_8::@7 atan2_8::@9 to atan2_8::@8 [phi:atan2_8::@7/atan2_8::@9->atan2_8::@8]
  // [56] phi atan2_8::return#0 = atan2_8::angle#11 [phi:atan2_8::@7/atan2_8::@9->atan2_8::@8#0] -- register_copy 
  // atan2_8::@8
__b8:
  // atan2_8::@return
  // [57] return 
  rts
  // atan2_8::@11
__b11:
  // [58] atan2_8::xd#0 = atan2_8::xi#3 >> atan2_8::i#2 -- vbsz1=vbsz2_ror_vbuz3 
  lda.z xi
  ldy.z i
  cpy #0
  beq !e+
!l:
  cmp #$80
  ror
  dey
  bne !l-
!e:
  sta.z xd
  // [59] atan2_8::yd#0 = atan2_8::yi#3 >> atan2_8::i#2 -- vbsyy=vbsxx_ror_vbuz1 
  ldy.z i
  txa
  cpy #0
  beq !e+
!l:
  cmp #$80
  ror
  dey
  bne !l-
!e:
  tay
  // [60] if(atan2_8::yi#3>0) goto atan2_8::@13 -- vbsxx_gt_0_then_la1 
  txa
  cmp #0
  beq !+
  bpl __b13
!:
  // atan2_8::@15
  // [61] atan2_8::xi#2 = atan2_8::xi#3 - atan2_8::yd#0 -- vbsz1=vbsz1_minus_vbsyy 
  tya
  eor #$ff
  sec
  adc.z xi
  sta.z xi
  // [62] atan2_8::yi#2 = atan2_8::yi#3 + atan2_8::xd#0 -- vbsxx=vbsxx_plus_vbsz1 
  txa
  clc
  adc.z xd
  tax
  // [63] atan2_8::angle#3 = atan2_8::angle#12 - CORDIC_ATAN2_ANGLES_8[atan2_8::i#2] -- vbuz1=vbuz1_minus_pbuc1_derefidx_vbuz2 
  lda.z angle
  ldy.z i
  sec
  sbc CORDIC_ATAN2_ANGLES_8,y
  sta.z angle
  // [64] phi from atan2_8::@13 atan2_8::@15 to atan2_8::@14 [phi:atan2_8::@13/atan2_8::@15->atan2_8::@14]
  // [64] phi atan2_8::xi#7 = atan2_8::xi#1 [phi:atan2_8::@13/atan2_8::@15->atan2_8::@14#0] -- register_copy 
  // [64] phi atan2_8::angle#13 = atan2_8::angle#2 [phi:atan2_8::@13/atan2_8::@15->atan2_8::@14#1] -- register_copy 
  // [64] phi atan2_8::yi#7 = atan2_8::yi#1 [phi:atan2_8::@13/atan2_8::@15->atan2_8::@14#2] -- register_copy 
  // atan2_8::@14
__b14:
  // [65] atan2_8::i#1 = ++ atan2_8::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [66] if(atan2_8::i#1==CORDIC_ITERATIONS_8-1+1) goto atan2_8::@12 -- vbuz1_eq_vbuc1_then_la1 
  lda #CORDIC_ITERATIONS_8-1+1
  cmp.z i
  beq __b12
  // [47] phi from atan2_8::@14 to atan2_8::@10 [phi:atan2_8::@14->atan2_8::@10]
  // [47] phi atan2_8::angle#12 = atan2_8::angle#13 [phi:atan2_8::@14->atan2_8::@10#0] -- register_copy 
  // [47] phi atan2_8::i#2 = atan2_8::i#1 [phi:atan2_8::@14->atan2_8::@10#1] -- register_copy 
  // [47] phi atan2_8::xi#3 = atan2_8::xi#7 [phi:atan2_8::@14->atan2_8::@10#2] -- register_copy 
  // [47] phi atan2_8::yi#3 = atan2_8::yi#7 [phi:atan2_8::@14->atan2_8::@10#3] -- register_copy 
  jmp __b10
  // atan2_8::@13
__b13:
  // [67] atan2_8::xi#1 = atan2_8::xi#3 + atan2_8::yd#0 -- vbsz1=vbsz1_plus_vbsyy 
  tya
  clc
  adc.z xi
  sta.z xi
  // [68] atan2_8::yi#1 = atan2_8::yi#3 - atan2_8::xd#0 -- vbsxx=vbsxx_minus_vbsz1 
  txa
  sec
  sbc.z xd
  tax
  // [69] atan2_8::angle#2 = atan2_8::angle#12 + CORDIC_ATAN2_ANGLES_8[atan2_8::i#2] -- vbuz1=vbuz1_plus_pbuc1_derefidx_vbuz2 
  lda.z angle
  ldy.z i
  clc
  adc CORDIC_ATAN2_ANGLES_8,y
  sta.z angle
  jmp __b14
  // atan2_8::@4
__b4:
  // [70] atan2_8::xi#8 = atan2_8::x#0 -- vbsz1=vbsz2 
  lda.z x
  sta.z xi
  jmp __b6
  // atan2_8::@1
__b1:
  // [71] atan2_8::yi#11 = atan2_8::y#0 -- vbsxx=vbsz1 
  ldx.z y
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

  .label x = $c
  .label screen = $e
  .label y = $d
    // [1] call init_font_hex
  // [18] phi from main to init_font_hex [phi:main->init_font_hex]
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
  // [6] atan2_8::x#0 = main::x#2
  // [7] atan2_8::y#0 = main::y#4
  // [8] call atan2_8
  jsr atan2_8
  // [9] atan2_8::return#2 = atan2_8::return#0 -- vbuaa=vbuxx 
  txa
  // main::@6
  // [10] main::angle#0 = atan2_8::return#2
  // [11] *main::screen#2 = main::angle#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [12] main::screen#1 = ++ main::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [13] main::x#1 = ++ main::x#2 -- vbsz1=_inc_vbsz1 
  inc.z x
  // [14] if(main::x#1!=$15) goto main::@2 -- vbsz1_neq_vbsc1_then_la1 
  lda #$15
  cmp.z x
  bne __b2
  // main::@3
  // [15] main::y#1 = ++ main::y#4 -- vbsz1=_inc_vbsz1 
  inc.z y
  // [16] if(main::y#1!=$d) goto main::@1 -- vbsz1_neq_vbsc1_then_la1 
  lda #$d
  cmp.z y
  bne __b1
  // main::@4
__b4:
  // [17] *main::col00 = ++ *main::col00 -- _deref_pbuc1=_inc__deref_pbuc1 
  inc col00
  jmp __b4
}

    // File Data Internal or Ignore
.segment Data
  // Bit patterns for symbols 0-f (3x5 pixels) used in font hex
  FONT_HEX_PROTO: .byte 2, 5, 5, 5, 2, 6, 2, 2, 2, 7, 6, 1, 2, 4, 7, 6, 1, 2, 1, 6, 5, 5, 7, 1, 1, 7, 4, 6, 1, 6, 3, 4, 6, 5, 2, 7, 1, 1, 1, 1, 2, 5, 2, 5, 2, 2, 5, 3, 1, 1, 2, 5, 7, 5, 5, 6, 5, 6, 5, 6, 2, 5, 4, 5, 2, 6, 5, 5, 5, 6, 7, 4, 6, 4, 7, 7, 4, 6, 4, 4
.segment Data
// Angles representing ATAN(0.5), ATAN(0.25), ATAN(0.125), ...
CORDIC_ATAN2_ANGLES_8:
.fill CORDIC_ITERATIONS_8, 2*256*atan(1/pow(2,i))/PI/2


