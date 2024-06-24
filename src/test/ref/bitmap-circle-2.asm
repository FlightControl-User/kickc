  // Commodore 64 PRG executable file
.file [name="bitmap-circle-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// $D011 Control Register #1  Bit#5: BMM Turn Bitmap Mode on/off
  .label VICII_BMM = $20
  /// $D011 Control Register #1  Bit#4: DEN Switch VIC-II output on/off
  .label VICII_DEN = $10
  /// $D011 Control Register #1  Bit#3: RSEL Switch betweem 25 or 24 visible rows
  ///          RSEL|  Display window height   | First line  | Last line
  ///          ----+--------------------------+-------------+----------
  ///            0 | 24 text lines/192 pixels |   55 ($37)  | 246 ($f6)
  ///            1 | 25 text lines/200 pixels |   51 ($33)  | 250 ($fa)
  .label VICII_RSEL = 8
  .label BLUE = 6
  /// $D020 Border Color
  .label BORDER_COLOR = $d020
  /// $D011 Control Register #1
  /// @see #VICII_CONTROL1
  .label D011 = $d011
  /// $D018 VIC-II base addresses
  /// - Bit#0: not used
  /// - Bit#1-#3: CB Address Bits 11-13 of the Character Set (*2048)
  /// - Bit#4-#7: VM Address Bits 10-13 of the Screen RAM (*1024)
  /// Initial Value: %00010100
  .label VICII_MEMORY = $d018
  .label SCREEN = $400
  .label BITMAP = $2000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = $10
    // [1] call fill
  // [13] phi from main to fill [phi:main->fill]
  // [13] phi fill::val#4 = 0 [phi:main->fill#0] -- vbuxx=vbuc1 
  ldx #0
  // [13] phi fill::size#2 = (int)$28*$19*8 [phi:main->fill#1] -- vwsz1=vwsc1 
  lda #<$28*$19*8
  sta.z fill.size
  lda #>$28*$19*8
  sta.z fill.size+1
  // [13] phi fill::addr#0 = BITMAP [phi:main->fill#2] -- pbuz1=pbuc1 
  lda #<BITMAP
  sta.z fill.addr
  lda #>BITMAP
  sta.z fill.addr+1
  jsr fill
  // [2] phi from main to main::@4 [phi:main->main::@4]
  // main::@4
  // [3] call fill
  // [13] phi from main::@4 to fill [phi:main::@4->fill]
  // [13] phi fill::val#4 = $16 [phi:main::@4->fill#0] -- vbuxx=vbuc1 
  ldx #$16
  // [13] phi fill::size#2 = (int)$28*$19 [phi:main::@4->fill#1] -- vwsz1=vwsc1 
  lda #<$28*$19
  sta.z fill.size
  lda #>$28*$19
  sta.z fill.size+1
  // [13] phi fill::addr#0 = SCREEN [phi:main::@4->fill#2] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z fill.addr
  lda #>SCREEN
  sta.z fill.addr+1
  jsr fill
  // main::@5
  // [4] *BORDER_COLOR = BLUE -- _deref_pbuc1=vbuc2 
  lda #BLUE
  sta BORDER_COLOR
  // [5] *D011 = VICII_BMM|VICII_DEN|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_BMM|VICII_DEN|VICII_RSEL|3
  sta D011
  // [6] *VICII_MEMORY = (char)(unsigned int)SCREEN&$3fff/$40|(unsigned int)BITMAP&$3fff/$400 -- _deref_pbuc1=vbuc2 
  lda #(SCREEN&$3fff)/$40|(BITMAP&$3fff)/$400
  sta VICII_MEMORY
  // [7] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [7] phi main::i#2 = 1 [phi:main::@5->main::@1#0] -- vwsz1=vwsc1 
  lda #<1
  sta.z i
  lda #>1
  sta.z i+1
  // main::@1
__b1:
  // [8] if(main::i#2<$b4) goto main::@2 -- vwsz1_lt_vwsc1_then_la1 
  lda.z i
  cmp #<$b4
  lda.z i+1
  sbc #>$b4
  bvc !+
  eor #$80
!:
  bmi __b2
  // [9] phi from main::@1 main::@3 to main::@3 [phi:main::@1/main::@3->main::@3]
  // main::@3
__b3:
  jmp __b3
  // main::@2
__b2:
  // [10] circle::r#0 = main::i#2 -- vwsz1=vwsz2 
  lda.z i
  sta.z circle.r
  lda.z i+1
  sta.z circle.r+1
  // [11] call circle
  jsr circle
  // main::@6
  // [12] main::i#1 = main::i#2 + 5 -- vwsz1=vwsz1_plus_vbsc1 
  lda.z i
  clc
  adc #<5
  sta.z i
  lda.z i+1
  adc #>5
  sta.z i+1
  // [7] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [7] phi main::i#2 = main::i#1 [phi:main::@6->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // circle
// void circle(int xc, int yc, __zp($e) int r)
circle: {

    // constants
  .const xc = $a0
  .const yc = $64

    // variables

  .label circle__9 = 8
  .label p = $e
  .label circle__10 = $e
  .label r = $c
  .label circle__0 = $e
  .label y = $c
  .label x1 = $a
  .label circle__5 = 4
  .label circle__7 = $e
  .label circle__6 = 4
    // [20] circle::$0 = circle::r#0 << 1 -- vwsz1=vwsz2_rol_1 
  lda.z r
  asl
  sta.z circle__0
  lda.z r+1
  rol
  sta.z circle__0+1
  // [21] circle::p#0 = 3 - circle::$0 -- vwsz1=vwuc1_minus_vwsz1 
  lda #<3
  sec
  sbc.z p
  sta.z p
  lda #>3
  sbc.z p+1
  sta.z p+1
  // [22] phi from circle to circle::@1 [phi:circle->circle::@1]
  // [22] phi circle::p#3 = circle::p#0 [phi:circle->circle::@1#0] -- register_copy 
  // [22] phi circle::y#13 = circle::r#0 [phi:circle->circle::@1#1] -- register_copy 
  // [22] phi circle::x1#10 = 0 [phi:circle->circle::@1#2] -- vwsz1=vwsc1 
  lda #<0
  sta.z x1
  sta.z x1+1
  // circle::@1
__b1:
  // [23] if(circle::x1#10<=circle::y#13) goto circle::@2 -- vwsz1_le_vwsz2_then_la1 
  lda.z y
  cmp.z x1
  lda.z y+1
  sbc.z x1+1
  bvc !+
  eor #$80
!:
  bpl __b2
  // circle::@return
  // [24] return 
  rts
  // circle::@2
__b2:
  // [25] if(circle::p#3<0) goto circle::@3 -- vwsz1_lt_0_then_la1 
  lda.z p+1
  bpl !__b3+
  jmp __b3
!__b3:
  // circle::@5
  // [26] circle::y#1 = circle::y#13 - 1 -- vwsz1=vwsz1_minus_1 
  sec
  lda.z y
  sbc #1
  sta.z y
  bcs !+
  dec.z y+1
!:
  // [27] circle::$5 = circle::x1#10 - circle::y#1 -- vwsz1=vwsz2_minus_vwsz3 
  lda.z x1
  sec
  sbc.z y
  sta.z circle__5
  lda.z x1+1
  sbc.z y+1
  sta.z circle__5+1
  // [28] circle::$6 = circle::$5 << 2 -- vwsz1=vwsz1_rol_2 
  asl.z circle__6
  rol.z circle__6+1
  asl.z circle__6
  rol.z circle__6+1
  // [29] circle::$7 = circle::p#3 + circle::$6 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z circle__7
  adc.z circle__6
  sta.z circle__7
  lda.z circle__7+1
  adc.z circle__6+1
  sta.z circle__7+1
  // [30] circle::p#2 = circle::$7 + $a -- vwsz1=vwsz1_plus_vbsc1 
  lda.z p
  clc
  adc #<$a
  sta.z p
  lda.z p+1
  adc #>$a
  sta.z p+1
  // [31] phi from circle::@3 circle::@5 to circle::@4 [phi:circle::@3/circle::@5->circle::@4]
  // [31] phi circle::p#10 = circle::p#1 [phi:circle::@3/circle::@5->circle::@4#0] -- register_copy 
  // [31] phi circle::y#10 = circle::y#13 [phi:circle::@3/circle::@5->circle::@4#1] -- register_copy 
  // circle::@4
__b4:
  // [32] plot::x#0 = circle::xc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<xc
  sta.z plot.x
  lda.z x1+1
  adc #>xc
  sta.z plot.x+1
  // [33] plot::y#0 = circle::yc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z y
  sta.z plot.y
  lda #>yc
  sbc.z y+1
  sta.z plot.y+1
  // [34] call plot
  // [60] phi from circle::@4 to plot [phi:circle::@4->plot]
  // [60] phi plot::y#8 = plot::y#0 [phi:circle::@4->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#0 [phi:circle::@4->plot#1] -- register_copy 
  jsr plot
  // circle::@6
  // [35] plot::x#1 = circle::xc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z x1
  sta.z plot.x
  lda #>xc
  sbc.z x1+1
  sta.z plot.x+1
  // [36] plot::y#1 = circle::yc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z y
  sta.z plot.y
  lda #>yc
  sbc.z y+1
  sta.z plot.y+1
  // [37] call plot
  // [60] phi from circle::@6 to plot [phi:circle::@6->plot]
  // [60] phi plot::y#8 = plot::y#1 [phi:circle::@6->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#1 [phi:circle::@6->plot#1] -- register_copy 
  jsr plot
  // circle::@7
  // [38] plot::x#2 = circle::xc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<xc
  sta.z plot.x
  lda.z x1+1
  adc #>xc
  sta.z plot.x+1
  // [39] plot::y#2 = circle::yc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<yc
  sta.z plot.y
  lda.z y+1
  adc #>yc
  sta.z plot.y+1
  // [40] call plot
  // [60] phi from circle::@7 to plot [phi:circle::@7->plot]
  // [60] phi plot::y#8 = plot::y#2 [phi:circle::@7->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#2 [phi:circle::@7->plot#1] -- register_copy 
  jsr plot
  // circle::@8
  // [41] plot::x#3 = circle::xc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z x1
  sta.z plot.x
  lda #>xc
  sbc.z x1+1
  sta.z plot.x+1
  // [42] plot::y#3 = circle::yc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<yc
  sta.z plot.y
  lda.z y+1
  adc #>yc
  sta.z plot.y+1
  // [43] call plot
  // [60] phi from circle::@8 to plot [phi:circle::@8->plot]
  // [60] phi plot::y#8 = plot::y#3 [phi:circle::@8->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#3 [phi:circle::@8->plot#1] -- register_copy 
  jsr plot
  // circle::@9
  // [44] plot::x#4 = circle::xc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<xc
  sta.z plot.x
  lda.z y+1
  adc #>xc
  sta.z plot.x+1
  // [45] plot::y#4 = circle::yc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z x1
  sta.z plot.y
  lda #>yc
  sbc.z x1+1
  sta.z plot.y+1
  // [46] call plot
  // [60] phi from circle::@9 to plot [phi:circle::@9->plot]
  // [60] phi plot::y#8 = plot::y#4 [phi:circle::@9->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#4 [phi:circle::@9->plot#1] -- register_copy 
  jsr plot
  // circle::@10
  // [47] plot::x#5 = circle::xc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z y
  sta.z plot.x
  lda #>xc
  sbc.z y+1
  sta.z plot.x+1
  // [48] plot::y#5 = circle::yc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z x1
  sta.z plot.y
  lda #>yc
  sbc.z x1+1
  sta.z plot.y+1
  // [49] call plot
  // [60] phi from circle::@10 to plot [phi:circle::@10->plot]
  // [60] phi plot::y#8 = plot::y#5 [phi:circle::@10->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#5 [phi:circle::@10->plot#1] -- register_copy 
  jsr plot
  // circle::@11
  // [50] plot::x#6 = circle::xc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<xc
  sta.z plot.x
  lda.z y+1
  adc #>xc
  sta.z plot.x+1
  // [51] plot::y#6 = circle::yc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<yc
  sta.z plot.y
  lda.z x1+1
  adc #>yc
  sta.z plot.y+1
  // [52] call plot
  // [60] phi from circle::@11 to plot [phi:circle::@11->plot]
  // [60] phi plot::y#8 = plot::y#6 [phi:circle::@11->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#6 [phi:circle::@11->plot#1] -- register_copy 
  jsr plot
  // circle::@12
  // [53] plot::x#7 = circle::xc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z y
  sta.z plot.x
  lda #>xc
  sbc.z y+1
  sta.z plot.x+1
  // [54] plot::y#7 = circle::yc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<yc
  sta.z plot.y
  lda.z x1+1
  adc #>yc
  sta.z plot.y+1
  // [55] call plot
  // [60] phi from circle::@12 to plot [phi:circle::@12->plot]
  // [60] phi plot::y#8 = plot::y#7 [phi:circle::@12->plot#0] -- register_copy 
  // [60] phi plot::x#8 = plot::x#7 [phi:circle::@12->plot#1] -- register_copy 
  jsr plot
  // circle::@13
  // [56] circle::x1#1 = ++ circle::x1#10 -- vwsz1=_inc_vwsz1 
  inc.z x1
  bne !+
  inc.z x1+1
!:
  // [22] phi from circle::@13 to circle::@1 [phi:circle::@13->circle::@1]
  // [22] phi circle::p#3 = circle::p#10 [phi:circle::@13->circle::@1#0] -- register_copy 
  // [22] phi circle::y#13 = circle::y#10 [phi:circle::@13->circle::@1#1] -- register_copy 
  // [22] phi circle::x1#10 = circle::x1#1 [phi:circle::@13->circle::@1#2] -- register_copy 
  jmp __b1
  // circle::@3
__b3:
  // [57] circle::$9 = circle::x1#10 << 2 -- vwsz1=vwsz2_rol_2 
  lda.z x1
  asl
  sta.z circle__9
  lda.z x1+1
  rol
  sta.z circle__9+1
  asl.z circle__9
  rol.z circle__9+1
  // [58] circle::$10 = circle::p#3 + circle::$9 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z circle__10
  adc.z circle__9
  sta.z circle__10
  lda.z circle__10+1
  adc.z circle__9+1
  sta.z circle__10+1
  // [59] circle::p#1 = circle::$10 + 6 -- vwsz1=vwsz1_plus_vbsc1 
  lda.z p
  clc
  adc #<6
  sta.z p
  lda.z p+1
  adc #>6
  sta.z p+1
  jmp __b4
}

    // code segment
.segment Code
  // plot
// void plot(__zp(8) int x, __zp(6) int y)
plot: {

    // constants

    // variables

  .label plot__8 = 2
  .label x = 4
  .label plot__15 = 6
  .label y = 8
  .label location = 2
  .label plot__16 = 6
  .label plot__11 = 8
  .label plot__12 = 6
    // [61] if(plot::x#8<0) goto plot::@return -- vwsz1_lt_0_then_la1 
  lda.z x+1
  bpl !__breturn+
  jmp __breturn
!__breturn:
  // plot::@4
  // [62] if(plot::x#8>$13f) goto plot::@return -- vwsz1_gt_vwsc1_then_la1 
  lda #<$13f
  cmp.z x
  lda #>$13f
  sbc.z x+1
  bvc !+
  eor #$80
!:
  bpl !__breturn+
  jmp __breturn
!__breturn:
  // plot::@3
  // [63] if(plot::y#8<0) goto plot::@return -- vwsz1_lt_0_then_la1 
  lda.z y+1
  bpl !__breturn+
  jmp __breturn
!__breturn:
  // plot::@2
  // [64] if(plot::y#8>=$c7+1) goto plot::@return -- vwsz1_ge_vwsc1_then_la1 
  lda.z y
  cmp #<$c7+1
  lda.z y+1
  sbc #>$c7+1
  bvc !+
  eor #$80
!:
  bmi !__breturn+
  jmp __breturn
!__breturn:
  // plot::@1
  // [65] plot::$8 = plot::x#8 & $fff8 -- vwsz1=vwsz2_band_vdsc1 
  lda.z x
  and #<$fff8
  sta.z plot__8
  lda.z x+1
  and #>$fff8
  sta.z plot__8+1
  // [66] plot::location#1 = BITMAP + plot::$8 -- pbuz1=pbuc1_plus_vwsz1 
  lda #<BITMAP
  clc
  adc.z location
  sta.z location
  lda #>BITMAP
  adc.z location+1
  sta.z location+1
  // [67] plot::$9 = byte0  plot::y#8 -- vbuaa=_byte0_vwsz1 
  lda.z y
  // [68] plot::$10 = plot::$9 & 7 -- vbuaa=vbuaa_band_vbuc1 
  and #7
  // [69] plot::location#2 = plot::location#1 + plot::$10 -- pbuz1=pbuz1_plus_vbuaa 
  clc
  adc.z location
  sta.z location
  bcc !+
  inc.z location+1
!:
  // [70] plot::$11 = plot::y#8 >> 3 -- vwsz1=vwsz1_ror_3 
  lda.z plot__11+1
  cmp #$80
  ror.z plot__11+1
  ror.z plot__11
  lda.z plot__11+1
  cmp #$80
  ror.z plot__11+1
  ror.z plot__11
  lda.z plot__11+1
  cmp #$80
  ror.z plot__11+1
  ror.z plot__11
  // [71] plot::$15 = plot::$11 << 2 -- vwsz1=vwsz2_rol_2 
  lda.z plot__11
  asl
  sta.z plot__15
  lda.z plot__11+1
  rol
  sta.z plot__15+1
  asl.z plot__15
  rol.z plot__15+1
  // [72] plot::$16 = plot::$15 + plot::$11 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z plot__16
  adc.z plot__11
  sta.z plot__16
  lda.z plot__16+1
  adc.z plot__11+1
  sta.z plot__16+1
  // [73] plot::$12 = plot::$16 << 6 -- vwsz1=vwsz1_rol_6 
  lda.z plot__12+1
  sta.z $ff
  lda.z plot__12
  sta.z plot__12+1
  lda #0
  sta.z plot__12
  lsr.z $ff
  ror.z plot__12+1
  ror.z plot__12
  lsr.z $ff
  ror.z plot__12+1
  ror.z plot__12
  // [74] plot::location#3 = plot::location#2 + plot::$12 -- pbuz1=pbuz1_plus_vwsz2 
  clc
  lda.z location
  adc.z plot__12
  sta.z location
  lda.z location+1
  adc.z plot__12+1
  sta.z location+1
  // [75] plot::$13 = plot::x#8 & 7 -- vbsaa=vwsz1_band_vbsc1 
  lda #7
  and.z x
  // [76] plot::$14 = *plot::location#3 | bitmask[plot::$13] -- vbuaa=_deref_pbuz1_bor_pbuc1_derefidx_vbsaa 
  tay
  lda bitmask,y
  ldy #0
  ora (location),y
  // [77] *plot::location#3 = plot::$14 -- _deref_pbuz1=vbuaa 
  sta (location),y
  // plot::@return
__breturn:
  // [78] return 
  rts
}

    // code segment
.segment Code
  // fill
// Fill some memory with a value
// void fill(char *start, __zp($c) int size, __register(X) char val)
fill: {

    // constants

    // variables

  .label size = $a
  .label end = $a
  .label addr = $c
    // [14] fill::end#0 = fill::addr#0 + fill::size#2 -- pbuz1=pbuz2_plus_vwsz1 
  clc
  lda.z end
  adc.z addr
  sta.z end
  lda.z end+1
  adc.z addr+1
  sta.z end+1
  // [15] phi from fill fill::@2 to fill::@1 [phi:fill/fill::@2->fill::@1]
  // [15] phi fill::addr#2 = fill::addr#0 [phi:fill/fill::@2->fill::@1#0] -- register_copy 
  // fill::@1
__b1:
  // [16] if(fill::addr#2!=fill::end#0) goto fill::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z addr+1
  cmp.z end+1
  bne __b2
  lda.z addr
  cmp.z end
  bne __b2
  // fill::@return
  // [17] return 
  rts
  // fill::@2
__b2:
  // [18] *fill::addr#2 = fill::val#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (addr),y
  // [19] fill::addr#1 = ++ fill::addr#2 -- pbuz1=_inc_pbuz1 
  inc.z addr
  bne !+
  inc.z addr+1
!:
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  bitmask: .byte $80, $40, $20, $10, 8, 4, 2, 1

