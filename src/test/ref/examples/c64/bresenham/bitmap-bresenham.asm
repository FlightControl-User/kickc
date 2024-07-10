  // Commodore 64 PRG executable file
.file [name="bitmap-bresenham.prg", type="prg", segments="Program"]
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
  .label WHITE = 1
  .label LINES = 8
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MOS6569_VICII_BG_COLOR = $21
  /// $D011 Control Register #1
  /// @see #VICII_CONTROL1
  .label D011 = $d011
  /// $D018 VIC-II base addresses
  /// - Bit#0: not used
  /// - Bit#1-#3: CB Address Bits 11-13 of the Character Set (*2048)
  /// - Bit#4-#7: VM Address Bits 10-13 of the Screen RAM (*1024)
  /// Initial Value: %00010100
  .label VICII_MEMORY = $d018
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  .label SCREEN = $400
  .label BITMAP = $2000

    // variables

    // code segment
.segment Code
  // bitmap_init
// Initialize bitmap plotting tables
// void bitmap_init(char *gfx, char *screen)
bitmap_init: {

    // constants

    // variables

  .label bitmap_init__7 = $1a
  .label yoffs = $c
    // [12] phi from bitmap_init to bitmap_init::@1 [phi:bitmap_init->bitmap_init::@1]
  // [12] phi bitmap_init::x#2 = 0 [phi:bitmap_init->bitmap_init::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [12] phi bitmap_init::bits#3 = $80 [phi:bitmap_init->bitmap_init::@1#1] -- vbuaa=vbuc1 
  lda #$80
  // [12] phi from bitmap_init::@2 to bitmap_init::@1 [phi:bitmap_init::@2->bitmap_init::@1]
  // [12] phi bitmap_init::x#2 = bitmap_init::x#1 [phi:bitmap_init::@2->bitmap_init::@1#0] -- register_copy 
  // [12] phi bitmap_init::bits#3 = bitmap_init::bits#4 [phi:bitmap_init::@2->bitmap_init::@1#1] -- register_copy 
  // bitmap_init::@1
__b1:
  // [13] bitmap_plot_bit[bitmap_init::x#2] = bitmap_init::bits#3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_bit,x
  // [14] bitmap_init::bits#1 = bitmap_init::bits#3 >> 1 -- vbuaa=vbuaa_ror_1 
  lsr
  // [15] if(bitmap_init::bits#1!=0) goto bitmap_init::@6 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b2
  // [17] phi from bitmap_init::@1 to bitmap_init::@2 [phi:bitmap_init::@1->bitmap_init::@2]
  // [17] phi bitmap_init::bits#4 = $80 [phi:bitmap_init::@1->bitmap_init::@2#0] -- vbuaa=vbuc1 
  lda #$80
  // [16] phi from bitmap_init::@1 to bitmap_init::@6 [phi:bitmap_init::@1->bitmap_init::@6]
  // bitmap_init::@6
  // [17] phi from bitmap_init::@6 to bitmap_init::@2 [phi:bitmap_init::@6->bitmap_init::@2]
  // [17] phi bitmap_init::bits#4 = bitmap_init::bits#1 [phi:bitmap_init::@6->bitmap_init::@2#0] -- register_copy 
  // bitmap_init::@2
__b2:
  // [18] bitmap_init::x#1 = ++ bitmap_init::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [19] if(bitmap_init::x#1!=0) goto bitmap_init::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [20] phi from bitmap_init::@2 to bitmap_init::@3 [phi:bitmap_init::@2->bitmap_init::@3]
  // [20] phi bitmap_init::yoffs#2 = BITMAP [phi:bitmap_init::@2->bitmap_init::@3#0] -- pbuz1=pbuc1 
  lda #<BITMAP
  sta.z yoffs
  lda #>BITMAP
  sta.z yoffs+1
  // [20] phi bitmap_init::y#2 = 0 [phi:bitmap_init::@2->bitmap_init::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [20] phi from bitmap_init::@4 to bitmap_init::@3 [phi:bitmap_init::@4->bitmap_init::@3]
  // [20] phi bitmap_init::yoffs#2 = bitmap_init::yoffs#4 [phi:bitmap_init::@4->bitmap_init::@3#0] -- register_copy 
  // [20] phi bitmap_init::y#2 = bitmap_init::y#1 [phi:bitmap_init::@4->bitmap_init::@3#1] -- register_copy 
  // bitmap_init::@3
__b3:
  // [21] bitmap_init::$7 = bitmap_init::y#2 & 7 -- vbuz1=vbuxx_band_vbuc1 
  lda #7
  sax.z bitmap_init__7
  // [22] bitmap_init::$4 = byte0  bitmap_init::yoffs#2 -- vbuaa=_byte0_pbuz1 
  lda.z yoffs
  // [23] bitmap_init::$5 = bitmap_init::$7 | bitmap_init::$4 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z bitmap_init__7
  // [24] bitmap_plot_ylo[bitmap_init::y#2] = bitmap_init::$5 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_ylo,x
  // [25] bitmap_init::$6 = byte1  bitmap_init::yoffs#2 -- vbuaa=_byte1_pbuz1 
  lda.z yoffs+1
  // [26] bitmap_plot_yhi[bitmap_init::y#2] = bitmap_init::$6 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_yhi,x
  // [27] if(bitmap_init::$7!=7) goto bitmap_init::@4 -- vbuz1_neq_vbuc1_then_la1 
  lda #7
  cmp.z bitmap_init__7
  bne __b4
  // bitmap_init::@5
  // [28] bitmap_init::yoffs#1 = bitmap_init::yoffs#2 + (unsigned int)$28*8 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z yoffs
  clc
  adc #<$28*8
  sta.z yoffs
  lda.z yoffs+1
  adc #>$28*8
  sta.z yoffs+1
  // [29] phi from bitmap_init::@3 bitmap_init::@5 to bitmap_init::@4 [phi:bitmap_init::@3/bitmap_init::@5->bitmap_init::@4]
  // [29] phi bitmap_init::yoffs#4 = bitmap_init::yoffs#2 [phi:bitmap_init::@3/bitmap_init::@5->bitmap_init::@4#0] -- register_copy 
  // bitmap_init::@4
__b4:
  // [30] bitmap_init::y#1 = ++ bitmap_init::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [31] if(bitmap_init::y#1!=0) goto bitmap_init::@3 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b3
  // bitmap_init::@return
  // [32] return 
  rts
}

    // code segment
.segment Code
  // bitmap_clear
// Clear all graphics on the bitmap
// bgcol - the background color to fill the screen with
// fgcol - the foreground color to fill the screen with
// void bitmap_clear(char bgcol, char fgcol)
bitmap_clear: {

    // constants
  .const col = WHITE*$10

    // variables

    // [34] call memset
  // [54] phi from bitmap_clear to memset [phi:bitmap_clear->memset]
  // [54] phi memset::c#4 = bitmap_clear::col#0 [phi:bitmap_clear->memset#0] -- vbuxx=vbuc1 
  ldx #col
  // [54] phi memset::str#3 = (void *)SCREEN [phi:bitmap_clear->memset#1] -- pvoz1=pvoc1 
  lda #<SCREEN
  sta.z memset.str
  lda #>SCREEN
  sta.z memset.str+1
  // [54] phi memset::num#2 = $3e8 [phi:bitmap_clear->memset#2] -- vwuz1=vwuc1 
  lda #<$3e8
  sta.z memset.num
  lda #>$3e8
  sta.z memset.num+1
  jsr memset
  // [35] phi from bitmap_clear to bitmap_clear::@1 [phi:bitmap_clear->bitmap_clear::@1]
  // bitmap_clear::@1
  // [36] call memset
  // [54] phi from bitmap_clear::@1 to memset [phi:bitmap_clear::@1->memset]
  // [54] phi memset::c#4 = 0 [phi:bitmap_clear::@1->memset#0] -- vbuxx=vbuc1 
  ldx #0
  // [54] phi memset::str#3 = (void *)BITMAP [phi:bitmap_clear::@1->memset#1] -- pvoz1=pvoc1 
  lda #<BITMAP
  sta.z memset.str
  lda #>BITMAP
  sta.z memset.str+1
  // [54] phi memset::num#2 = $1f40 [phi:bitmap_clear::@1->memset#2] -- vwuz1=vwuc1 
  lda #<$1f40
  sta.z memset.num
  lda #>$1f40
  sta.z memset.num+1
  jsr memset
  // bitmap_clear::@return
  // [37] return 
  rts
}

    // code segment
.segment Code
  // bitmap_plot
// Plot a single dot in the bitmap
// void bitmap_plot(__zp(6) unsigned int x, __register(X) char y)
bitmap_plot: {

    // constants

    // variables

  .label bitmap_plot__1 = 8
  .label plotter = 6
  .label x = $a
    // [129] bitmap_plot::plotter#0 = bitmap_plot_yhi[bitmap_plot::y#4] w= bitmap_plot_ylo[bitmap_plot::y#4] -- vwuz1=pbuc1_derefidx_vbuxx_word_pbuc2_derefidx_vbuxx 
  lda bitmap_plot_yhi,x
  sta.z plotter+1
  lda bitmap_plot_ylo,x
  sta.z plotter
  // [130] bitmap_plot::$1 = bitmap_plot::x#4 & $fff8 -- vwuz1=vwuz2_band_vwuc1 
  lda.z x
  and #<$fff8
  sta.z bitmap_plot__1
  lda.z x+1
  and #>$fff8
  sta.z bitmap_plot__1+1
  // [131] bitmap_plot::plotter#1 = (char *)bitmap_plot::plotter#0 + bitmap_plot::$1 -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z plotter
  adc.z bitmap_plot__1
  sta.z plotter
  lda.z plotter+1
  adc.z bitmap_plot__1+1
  sta.z plotter+1
  // [132] bitmap_plot::$2 = byte0  bitmap_plot::x#4 -- vbuxx=_byte0_vwuz1 
  ldx.z x
  // [133] *bitmap_plot::plotter#1 = *bitmap_plot::plotter#1 | bitmap_plot_bit[bitmap_plot::$2] -- _deref_pbuz1=_deref_pbuz1_bor_pbuc1_derefidx_vbuxx 
  lda bitmap_plot_bit,x
  ldy #0
  ora (plotter),y
  sta (plotter),y
  // bitmap_plot::@return
  // [134] return 
  rts
}

    // code segment
.segment Code
  // bitmap_line
// Draw a line on the bitmap using bresenhams algorithm
// void bitmap_line(__zp(6) unsigned int x1, __zp(8) unsigned int y1, __zp($18) unsigned int x2, __zp($16) unsigned int y2)
bitmap_line: {

    // constants

    // variables

  .label dx = $e
  .label dy = 2
  .label e = $c
  .label e1 = $10
  .label sx = $12
  .label sy = 4
  .label x = $a
  .label x1 = $a
  .label x2 = $14
  .label y = $16
  .label y1 = $16
  .label y2 = $18
    // [63] abs_u16::w#0 = bitmap_line::x2#0 - bitmap_line::x1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z x2
  sec
  sbc.z x1
  sta.z abs_u16.w
  lda.z x2+1
  sbc.z x1+1
  sta.z abs_u16.w+1
  // [64] call abs_u16
  // [114] phi from bitmap_line to abs_u16 [phi:bitmap_line->abs_u16]
  // [114] phi abs_u16::w#2 = abs_u16::w#0 [phi:bitmap_line->abs_u16#0] -- register_copy 
  jsr abs_u16
  // [65] abs_u16::return#0 = abs_u16::return#4
  // bitmap_line::@12
  // [66] bitmap_line::dx#0 = abs_u16::return#0 -- vwuz1=vwuz2 
  lda.z abs_u16.return
  sta.z dx
  lda.z abs_u16.return+1
  sta.z dx+1
  // [67] abs_u16::w#1 = bitmap_line::y2#0 - bitmap_line::y1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z y2
  sec
  sbc.z y1
  sta.z abs_u16.w
  lda.z y2+1
  sbc.z y1+1
  sta.z abs_u16.w+1
  // [68] call abs_u16
  // [114] phi from bitmap_line::@12 to abs_u16 [phi:bitmap_line::@12->abs_u16]
  // [114] phi abs_u16::w#2 = abs_u16::w#1 [phi:bitmap_line::@12->abs_u16#0] -- register_copy 
  jsr abs_u16
  // [69] abs_u16::return#1 = abs_u16::return#4
  // bitmap_line::@13
  // [70] bitmap_line::dy#0 = abs_u16::return#1
  // [71] if(bitmap_line::dx#0!=0) goto bitmap_line::@1 -- vwuz1_neq_0_then_la1 
  lda.z dx
  ora.z dx+1
  bne __b1
  // bitmap_line::@18
  // [72] if(bitmap_line::dy#0==0) goto bitmap_line::@4 -- vwuz1_eq_0_then_la1 
  lda.z dy
  ora.z dy+1
  bne !__b4+
  jmp __b4
!__b4:
  // bitmap_line::@1
__b1:
  // [73] sgn_u16::w#0 = bitmap_line::x2#0 - bitmap_line::x1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z x2
  sec
  sbc.z x1
  sta.z sgn_u16.w
  lda.z x2+1
  sbc.z x1+1
  sta.z sgn_u16.w+1
  // [74] call sgn_u16
  // [121] phi from bitmap_line::@1 to sgn_u16 [phi:bitmap_line::@1->sgn_u16]
  // [121] phi sgn_u16::w#2 = sgn_u16::w#0 [phi:bitmap_line::@1->sgn_u16#0] -- register_copy 
  jsr sgn_u16
  // [75] sgn_u16::return#0 = sgn_u16::return#4
  // bitmap_line::@14
  // [76] bitmap_line::sx#0 = sgn_u16::return#0 -- vwuz1=vwuz2 
  lda.z sgn_u16.return
  sta.z sx
  lda.z sgn_u16.return+1
  sta.z sx+1
  // [77] sgn_u16::w#1 = bitmap_line::y2#0 - bitmap_line::y1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z y2
  sec
  sbc.z y1
  sta.z sgn_u16.w
  lda.z y2+1
  sbc.z y1+1
  sta.z sgn_u16.w+1
  // [78] call sgn_u16
  // [121] phi from bitmap_line::@14 to sgn_u16 [phi:bitmap_line::@14->sgn_u16]
  // [121] phi sgn_u16::w#2 = sgn_u16::w#1 [phi:bitmap_line::@14->sgn_u16#0] -- register_copy 
  jsr sgn_u16
  // [79] sgn_u16::return#1 = sgn_u16::return#4
  // bitmap_line::@15
  // [80] bitmap_line::sy#0 = sgn_u16::return#1
  // [81] if(bitmap_line::dx#0>bitmap_line::dy#0) goto bitmap_line::@2 -- vwuz1_gt_vwuz2_then_la1 
  lda.z dy+1
  cmp.z dx+1
  bcc __b2
  bne !+
  lda.z dy
  cmp.z dx
  bcc __b2
!:
  // bitmap_line::@5
  // [82] bitmap_line::e#0 = bitmap_line::dx#0 >> 1 -- vwuz1=vwuz2_ror_1 
  // Y is the driver
  lda.z dx+1
  lsr
  sta.z e+1
  lda.z dx
  ror
  sta.z e
  // [83] phi from bitmap_line::@5 bitmap_line::@7 to bitmap_line::@6 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6]
  // [83] phi bitmap_line::e#3 = bitmap_line::e#0 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6#0] -- register_copy 
  // [83] phi bitmap_line::y#4 = bitmap_line::y1#0 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6#1] -- register_copy 
  // [83] phi bitmap_line::x#13 = bitmap_line::x1#0 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6#2] -- register_copy 
  // bitmap_line::@6
__b6:
  // [84] bitmap_plot::x#1 = bitmap_line::x#13
  // [85] bitmap_plot::y#1 = (char)bitmap_line::y#4 -- vbuxx=_byte_vwuz1 
  ldx.z y
  // [86] call bitmap_plot
  // [128] phi from bitmap_line::@6 to bitmap_plot [phi:bitmap_line::@6->bitmap_plot]
  // [128] phi bitmap_plot::x#4 = bitmap_plot::x#1 [phi:bitmap_line::@6->bitmap_plot#0] -- register_copy 
  // [128] phi bitmap_plot::y#4 = bitmap_plot::y#1 [phi:bitmap_line::@6->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  // bitmap_line::@16
  // [87] bitmap_line::y#1 = bitmap_line::y#4 + bitmap_line::sy#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z y
  adc.z sy
  sta.z y
  lda.z y+1
  adc.z sy+1
  sta.z y+1
  // [88] bitmap_line::e#1 = bitmap_line::e#3 + bitmap_line::dx#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z e
  adc.z dx
  sta.z e
  lda.z e+1
  adc.z dx+1
  sta.z e+1
  // [89] if(bitmap_line::dy#0>=bitmap_line::e#1) goto bitmap_line::@7 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z dy+1
  bne !+
  lda.z e
  cmp.z dy
  beq __b7
!:
  bcc __b7
  // bitmap_line::@8
  // [90] bitmap_line::x#1 = bitmap_line::x#13 + bitmap_line::sx#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z x
  adc.z sx
  sta.z x
  lda.z x+1
  adc.z sx+1
  sta.z x+1
  // [91] bitmap_line::e#2 = bitmap_line::e#1 - bitmap_line::dy#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z e
  sec
  sbc.z dy
  sta.z e
  lda.z e+1
  sbc.z dy+1
  sta.z e+1
  // [92] phi from bitmap_line::@16 bitmap_line::@8 to bitmap_line::@7 [phi:bitmap_line::@16/bitmap_line::@8->bitmap_line::@7]
  // [92] phi bitmap_line::e#6 = bitmap_line::e#1 [phi:bitmap_line::@16/bitmap_line::@8->bitmap_line::@7#0] -- register_copy 
  // [92] phi bitmap_line::x#12 = bitmap_line::x#13 [phi:bitmap_line::@16/bitmap_line::@8->bitmap_line::@7#1] -- register_copy 
  // bitmap_line::@7
__b7:
  // [93] if(bitmap_line::y#1!=bitmap_line::y2#0) goto bitmap_line::@6 -- vwuz1_neq_vwuz2_then_la1 
  lda.z y+1
  cmp.z y2+1
  bne __b6
  lda.z y
  cmp.z y2
  bne __b6
  // [94] phi from bitmap_line::@10 bitmap_line::@7 to bitmap_line::@3 [phi:bitmap_line::@10/bitmap_line::@7->bitmap_line::@3]
  // [94] phi bitmap_line::y#7 = bitmap_line::y#13 [phi:bitmap_line::@10/bitmap_line::@7->bitmap_line::@3#0] -- register_copy 
  // [94] phi bitmap_line::x#6 = bitmap_line::x#15 [phi:bitmap_line::@10/bitmap_line::@7->bitmap_line::@3#1] -- register_copy 
  // bitmap_line::@3
__b3:
  // [95] bitmap_plot::x#2 = bitmap_line::x#6
  // [96] bitmap_plot::y#2 = (char)bitmap_line::y#7 -- vbuxx=_byte_vwuz1 
  ldx.z y
  // [97] call bitmap_plot
  // [128] phi from bitmap_line::@3 to bitmap_plot [phi:bitmap_line::@3->bitmap_plot]
  // [128] phi bitmap_plot::x#4 = bitmap_plot::x#2 [phi:bitmap_line::@3->bitmap_plot#0] -- register_copy 
  // [128] phi bitmap_plot::y#4 = bitmap_plot::y#2 [phi:bitmap_line::@3->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  // bitmap_line::@return
  // [98] return 
  rts
  // bitmap_line::@2
__b2:
  // [99] bitmap_line::e1#0 = bitmap_line::dy#0 >> 1 -- vwuz1=vwuz2_ror_1 
  // X is the driver
  lda.z dy+1
  lsr
  sta.z e1+1
  lda.z dy
  ror
  sta.z e1
  // [100] phi from bitmap_line::@10 bitmap_line::@2 to bitmap_line::@9 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9]
  // [100] phi bitmap_line::e1#3 = bitmap_line::e1#6 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9#0] -- register_copy 
  // [100] phi bitmap_line::y#15 = bitmap_line::y#13 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9#1] -- register_copy 
  // [100] phi bitmap_line::x#7 = bitmap_line::x#15 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9#2] -- register_copy 
  // bitmap_line::@9
__b9:
  // [101] bitmap_plot::x#3 = bitmap_line::x#7
  // [102] bitmap_plot::y#3 = (char)bitmap_line::y#15 -- vbuxx=_byte_vwuz1 
  ldx.z y
  // [103] call bitmap_plot
  // [128] phi from bitmap_line::@9 to bitmap_plot [phi:bitmap_line::@9->bitmap_plot]
  // [128] phi bitmap_plot::x#4 = bitmap_plot::x#3 [phi:bitmap_line::@9->bitmap_plot#0] -- register_copy 
  // [128] phi bitmap_plot::y#4 = bitmap_plot::y#3 [phi:bitmap_line::@9->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  // bitmap_line::@17
  // [104] bitmap_line::x#15 = bitmap_line::x#7 + bitmap_line::sx#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z x
  adc.z sx
  sta.z x
  lda.z x+1
  adc.z sx+1
  sta.z x+1
  // [105] bitmap_line::e1#1 = bitmap_line::e1#3 + bitmap_line::dy#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z e1
  adc.z dy
  sta.z e1
  lda.z e1+1
  adc.z dy+1
  sta.z e1+1
  // [106] if(bitmap_line::dx#0>=bitmap_line::e1#1) goto bitmap_line::@10 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z dx+1
  bne !+
  lda.z e1
  cmp.z dx
  beq __b10
!:
  bcc __b10
  // bitmap_line::@11
  // [107] bitmap_line::y#2 = bitmap_line::y#15 + bitmap_line::sy#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z y
  adc.z sy
  sta.z y
  lda.z y+1
  adc.z sy+1
  sta.z y+1
  // [108] bitmap_line::e1#2 = bitmap_line::e1#1 - bitmap_line::dx#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z e1
  sec
  sbc.z dx
  sta.z e1
  lda.z e1+1
  sbc.z dx+1
  sta.z e1+1
  // [109] phi from bitmap_line::@11 bitmap_line::@17 to bitmap_line::@10 [phi:bitmap_line::@11/bitmap_line::@17->bitmap_line::@10]
  // [109] phi bitmap_line::e1#6 = bitmap_line::e1#2 [phi:bitmap_line::@11/bitmap_line::@17->bitmap_line::@10#0] -- register_copy 
  // [109] phi bitmap_line::y#13 = bitmap_line::y#2 [phi:bitmap_line::@11/bitmap_line::@17->bitmap_line::@10#1] -- register_copy 
  // bitmap_line::@10
__b10:
  // [110] if(bitmap_line::x#15!=bitmap_line::x2#0) goto bitmap_line::@9 -- vwuz1_neq_vwuz2_then_la1 
  lda.z x+1
  cmp.z x2+1
  bne __b9
  lda.z x
  cmp.z x2
  bne __b9
  jmp __b3
  // bitmap_line::@4
__b4:
  // [111] bitmap_plot::x#0 = bitmap_line::x1#0
  // [112] bitmap_plot::y#0 = (char)bitmap_line::y1#0 -- vbuxx=_byte_vwuz1 
  ldx.z y1
  // [113] call bitmap_plot
  // [128] phi from bitmap_line::@4 to bitmap_plot [phi:bitmap_line::@4->bitmap_plot]
  // [128] phi bitmap_plot::x#4 = bitmap_plot::x#0 [phi:bitmap_line::@4->bitmap_plot#0] -- register_copy 
  // [128] phi bitmap_plot::y#4 = bitmap_plot::y#0 [phi:bitmap_line::@4->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  rts
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(6) void *str, __register(X) char c, __zp($a) unsigned int num)
memset: {

    // constants

    // variables

  .label dst = $a
  .label end = $c
  .label num = $c
  .label str = $a
    // [55] if(memset::num#2<=0) goto memset::@return -- vwuz1_le_0_then_la1 
  lda.z num
  bne !+
  lda.z num+1
  beq __breturn
!:
  // memset::@1
  // [56] memset::end#0 = (char *)memset::str#3 + memset::num#2 -- pbuz1=pbuz2_plus_vwuz1 
  clc
  lda.z end
  adc.z str
  sta.z end
  lda.z end+1
  adc.z str+1
  sta.z end+1
  // [57] memset::dst#4 = (char *)memset::str#3
  // [58] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [58] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [59] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
__breturn:
  // [60] return 
  rts
  // memset::@3
__b3:
  // [61] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [62] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // abs_u16
// Get the absolute value of a 16-bit unsigned number treated as a signed number.
// __zp($e) unsigned int abs_u16(__zp($e) unsigned int w)
abs_u16: {

    // constants

    // variables

  .label return = 2
  .label w = 2
    // [115] abs_u16::$0 = byte1  abs_u16::w#2 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [116] abs_u16::$1 = abs_u16::$0 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [117] if(0!=abs_u16::$1) goto abs_u16::@1 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b1
  // [119] phi from abs_u16 abs_u16::@1 to abs_u16::@return [phi:abs_u16/abs_u16::@1->abs_u16::@return]
  // [119] phi abs_u16::return#4 = abs_u16::w#2 [phi:abs_u16/abs_u16::@1->abs_u16::@return#0] -- register_copy 
  rts
  // abs_u16::@1
__b1:
  // [118] abs_u16::return#2 = - abs_u16::w#2 -- vwuz1=_neg_vwuz1 
  sec
  lda #0
  sbc.z return
  sta.z return
  lda #0
  sbc.z return+1
  sta.z return+1
  // abs_u16::@return
  // [120] return 
  rts
}

    // code segment
.segment Code
  // sgn_u16
// Get the sign of a 16-bit unsigned number treated as a signed number.
// Returns unsigned -1 if the number is
// __zp($10) unsigned int sgn_u16(__zp(2) unsigned int w)
sgn_u16: {

    // constants

    // variables

  .label return = 4
  .label w = 6
    // [122] sgn_u16::$0 = byte1  sgn_u16::w#2 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [123] sgn_u16::$1 = sgn_u16::$0 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [124] if(0!=sgn_u16::$1) goto sgn_u16::@1 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b1
  // [126] phi from sgn_u16 to sgn_u16::@return [phi:sgn_u16->sgn_u16::@return]
  // [126] phi sgn_u16::return#4 = 1 [phi:sgn_u16->sgn_u16::@return#0] -- vwuz1=vbuc1 
  lda #<1
  sta.z return
  lda #>1
  sta.z return+1
  rts
  // [125] phi from sgn_u16 to sgn_u16::@1 [phi:sgn_u16->sgn_u16::@1]
  // sgn_u16::@1
__b1:
  // [126] phi from sgn_u16::@1 to sgn_u16::@return [phi:sgn_u16::@1->sgn_u16::@return]
  // [126] phi sgn_u16::return#4 = -1 [phi:sgn_u16::@1->sgn_u16::@return#0] -- vwuz1=vbuc1 
  lda #<-1
  sta.z return
  sta.z return+1
  // sgn_u16::@return
  // [127] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [1] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) = 0 -- _deref_pbuc1=vbuc2 
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR
  // [2] *D011 = VICII_BMM|VICII_DEN|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_BMM|VICII_DEN|VICII_RSEL|3
  sta D011
  // [3] *VICII_MEMORY = (char)(unsigned int)SCREEN&$3fff/$40|(unsigned int)BITMAP&$3fff/$400 -- _deref_pbuc1=vbuc2 
  lda #(SCREEN&$3fff)/$40|(BITMAP&$3fff)/$400
  sta VICII_MEMORY
  // [4] call bitmap_init
  // [11] phi from main to bitmap_init [phi:main->bitmap_init]
  jsr bitmap_init
  // [5] phi from main to main::@2 [phi:main->main::@2]
  // main::@2
  // [6] call bitmap_clear
  // [33] phi from main::@2 to bitmap_clear [phi:main::@2->bitmap_clear]
  jsr bitmap_clear
  // [7] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [8] call init_screen
  // [38] phi from main::@3 to init_screen [phi:main::@3->init_screen]
  jsr init_screen
  // [9] phi from main::@1 main::@3 to main::@1 [phi:main::@1/main::@3->main::@1]
  // main::@1
__b1:
  // [10] call lines
  // [44] phi from main::@1 to lines [phi:main::@1->lines]
  jsr lines
  jmp __b1
}

    // code segment
.segment Code
  // lines
// void lines()
lines: {

    // constants

    // variables

  .label l = $1a
    // [45] phi from lines to lines::@1 [phi:lines->lines::@1]
  // [45] phi lines::l#2 = 0 [phi:lines->lines::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z l
  // lines::@1
__b1:
  // [46] if(lines::l#2<LINES) goto lines::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z l
  cmp #LINES
  bcc __b2
  // lines::@return
  // [47] return 
  rts
  // lines::@2
__b2:
  // [48] bitmap_line::x1#0 = lines_x[lines::l#2] -- vwuz1=pbuc1_derefidx_vbuz2 
  ldy.z l
  lda lines_x,y
  sta.z bitmap_line.x1
  lda #0
  sta.z bitmap_line.x1+1
  // [49] bitmap_line::y1#0 = lines_y[lines::l#2] -- vwuz1=pbuc1_derefidx_vbuz2 
  lda lines_y,y
  sta.z bitmap_line.y1
  lda #0
  sta.z bitmap_line.y1+1
  // [50] bitmap_line::x2#0 = (lines_x+1)[lines::l#2] -- vwuz1=pbuc1_derefidx_vbuz2 
  lda lines_x+1,y
  sta.z bitmap_line.x2
  lda #0
  sta.z bitmap_line.x2+1
  // [51] bitmap_line::y2#0 = (lines_y+1)[lines::l#2] -- vwuz1=pbuc1_derefidx_vbuz2 
  lda lines_y+1,y
  sta.z bitmap_line.y2
  lda #0
  sta.z bitmap_line.y2+1
  // [52] call bitmap_line
  jsr bitmap_line
  // lines::@3
  // [53] lines::l#1 = ++ lines::l#2 -- vbuz1=_inc_vbuz1 
  inc.z l
  // [45] phi from lines::@3 to lines::@1 [phi:lines::@3->lines::@1]
  // [45] phi lines::l#2 = lines::l#1 [phi:lines::@3->lines::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // init_screen
// void init_screen()
init_screen: {

    // constants

    // variables

  .label c = $c
    // [39] phi from init_screen to init_screen::@1 [phi:init_screen->init_screen::@1]
  // [39] phi init_screen::c#2 = SCREEN [phi:init_screen->init_screen::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z c
  lda #>SCREEN
  sta.z c+1
  // init_screen::@1
__b1:
  // [40] if(init_screen::c#2!=SCREEN+$400) goto init_screen::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z c+1
  cmp #>SCREEN+$400
  bne __b2
  lda.z c
  cmp #<SCREEN+$400
  bne __b2
  // init_screen::@return
  // [41] return 
  rts
  // init_screen::@2
__b2:
  // [42] *init_screen::c#2 = $14 -- _deref_pbuz1=vbuc1 
  lda #$14
  ldy #0
  sta (c),y
  // [43] init_screen::c#1 = ++ init_screen::c#2 -- pbuz1=_inc_pbuz1 
  inc.z c
  bne !+
  inc.z c+1
!:
  // [39] phi from init_screen::@2 to init_screen::@1 [phi:init_screen::@2->init_screen::@1]
  // [39] phi init_screen::c#2 = init_screen::c#1 [phi:init_screen::@2->init_screen::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  // Tables for the plotter - initialized by calling bitmap_init();
  bitmap_plot_ylo: .fill $100, 0
.segment Data
  bitmap_plot_yhi: .fill $100, 0
.segment Data
  bitmap_plot_bit: .fill $100, 0
.segment Data
  lines_x: .byte $3c, $50, $6e, $50, $3c, $28, $a, $28, $3c
.segment Data
  lines_y: .byte $a, $28, $3c, $50, $6e, $50, $3c, $28, $a

