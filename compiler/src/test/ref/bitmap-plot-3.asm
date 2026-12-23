  // Commodore 64 PRG executable file
.file [name="bitmap-plot-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the simple bitmap plotter
// Plots a few lines using the bresenham line algorithm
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
  /// $D011 Control Register #1
  /// @see #VICII_CONTROL1
  .label D011 = $d011
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  .label BITMAP = $2000
  .label SCREEN = $400
  .label COSTAB = SINTAB+$40

    // variables

    // code segment
.segment Code
  // bitmap_init
// Initialize bitmap plotting tables
// void bitmap_init(char *gfx, char *screen)
bitmap_init: {

    // constants

    // variables

  .label bitmap_init__7 = $10
  .label yoffs = $11
    // [20] phi from bitmap_init to bitmap_init::@1 [phi:bitmap_init->bitmap_init::@1]
  // [20] phi bitmap_init::x#2 = 0 [phi:bitmap_init->bitmap_init::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [20] phi bitmap_init::bits#3 = $80 [phi:bitmap_init->bitmap_init::@1#1] -- vbuaa=vbuc1 
  lda #$80
  // [20] phi from bitmap_init::@2 to bitmap_init::@1 [phi:bitmap_init::@2->bitmap_init::@1]
  // [20] phi bitmap_init::x#2 = bitmap_init::x#1 [phi:bitmap_init::@2->bitmap_init::@1#0] -- register_copy 
  // [20] phi bitmap_init::bits#3 = bitmap_init::bits#4 [phi:bitmap_init::@2->bitmap_init::@1#1] -- register_copy 
  // bitmap_init::@1
__b1:
  // [21] bitmap_plot_bit[bitmap_init::x#2] = bitmap_init::bits#3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_bit,x
  // [22] bitmap_init::bits#1 = bitmap_init::bits#3 >> 1 -- vbuaa=vbuaa_ror_1 
  lsr
  // [23] if(bitmap_init::bits#1!=0) goto bitmap_init::@6 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b2
  // [25] phi from bitmap_init::@1 to bitmap_init::@2 [phi:bitmap_init::@1->bitmap_init::@2]
  // [25] phi bitmap_init::bits#4 = $80 [phi:bitmap_init::@1->bitmap_init::@2#0] -- vbuaa=vbuc1 
  lda #$80
  // [24] phi from bitmap_init::@1 to bitmap_init::@6 [phi:bitmap_init::@1->bitmap_init::@6]
  // bitmap_init::@6
  // [25] phi from bitmap_init::@6 to bitmap_init::@2 [phi:bitmap_init::@6->bitmap_init::@2]
  // [25] phi bitmap_init::bits#4 = bitmap_init::bits#1 [phi:bitmap_init::@6->bitmap_init::@2#0] -- register_copy 
  // bitmap_init::@2
__b2:
  // [26] bitmap_init::x#1 = ++ bitmap_init::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [27] if(bitmap_init::x#1!=0) goto bitmap_init::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [28] phi from bitmap_init::@2 to bitmap_init::@3 [phi:bitmap_init::@2->bitmap_init::@3]
  // [28] phi bitmap_init::yoffs#2 = BITMAP [phi:bitmap_init::@2->bitmap_init::@3#0] -- pbuz1=pbuc1 
  lda #<BITMAP
  sta.z yoffs
  lda #>BITMAP
  sta.z yoffs+1
  // [28] phi bitmap_init::y#2 = 0 [phi:bitmap_init::@2->bitmap_init::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [28] phi from bitmap_init::@4 to bitmap_init::@3 [phi:bitmap_init::@4->bitmap_init::@3]
  // [28] phi bitmap_init::yoffs#2 = bitmap_init::yoffs#4 [phi:bitmap_init::@4->bitmap_init::@3#0] -- register_copy 
  // [28] phi bitmap_init::y#2 = bitmap_init::y#1 [phi:bitmap_init::@4->bitmap_init::@3#1] -- register_copy 
  // bitmap_init::@3
__b3:
  // [29] bitmap_init::$7 = bitmap_init::y#2 & 7 -- vbuz1=vbuxx_band_vbuc1 
  lda #7
  sax.z bitmap_init__7
  // [30] bitmap_init::$4 = byte0  bitmap_init::yoffs#2 -- vbuaa=_byte0_pbuz1 
  lda.z yoffs
  // [31] bitmap_init::$5 = bitmap_init::$7 | bitmap_init::$4 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z bitmap_init__7
  // [32] bitmap_plot_ylo[bitmap_init::y#2] = bitmap_init::$5 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_ylo,x
  // [33] bitmap_init::$6 = byte1  bitmap_init::yoffs#2 -- vbuaa=_byte1_pbuz1 
  lda.z yoffs+1
  // [34] bitmap_plot_yhi[bitmap_init::y#2] = bitmap_init::$6 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_yhi,x
  // [35] if(bitmap_init::$7!=7) goto bitmap_init::@4 -- vbuz1_neq_vbuc1_then_la1 
  lda #7
  cmp.z bitmap_init__7
  bne __b4
  // bitmap_init::@5
  // [36] bitmap_init::yoffs#1 = bitmap_init::yoffs#2 + (unsigned int)$28*8 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z yoffs
  clc
  adc #<$28*8
  sta.z yoffs
  lda.z yoffs+1
  adc #>$28*8
  sta.z yoffs+1
  // [37] phi from bitmap_init::@3 bitmap_init::@5 to bitmap_init::@4 [phi:bitmap_init::@3/bitmap_init::@5->bitmap_init::@4]
  // [37] phi bitmap_init::yoffs#4 = bitmap_init::yoffs#2 [phi:bitmap_init::@3/bitmap_init::@5->bitmap_init::@4#0] -- register_copy 
  // bitmap_init::@4
__b4:
  // [38] bitmap_init::y#1 = ++ bitmap_init::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [39] if(bitmap_init::y#1!=0) goto bitmap_init::@3 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b3
  // bitmap_init::@return
  // [40] return 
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

    // [42] call memset
  // [97] phi from bitmap_clear to memset [phi:bitmap_clear->memset]
  // [97] phi memset::c#4 = bitmap_clear::col#0 [phi:bitmap_clear->memset#0] -- vbuxx=vbuc1 
  ldx #col
  // [97] phi memset::str#3 = (void *)SCREEN [phi:bitmap_clear->memset#1] -- pvoz1=pvoc1 
  lda #<SCREEN
  sta.z memset.str
  lda #>SCREEN
  sta.z memset.str+1
  // [97] phi memset::num#2 = $3e8 [phi:bitmap_clear->memset#2] -- vwuz1=vwuc1 
  lda #<$3e8
  sta.z memset.num
  lda #>$3e8
  sta.z memset.num+1
  jsr memset
  // [43] phi from bitmap_clear to bitmap_clear::@1 [phi:bitmap_clear->bitmap_clear::@1]
  // bitmap_clear::@1
  // [44] call memset
  // [97] phi from bitmap_clear::@1 to memset [phi:bitmap_clear::@1->memset]
  // [97] phi memset::c#4 = 0 [phi:bitmap_clear::@1->memset#0] -- vbuxx=vbuc1 
  ldx #0
  // [97] phi memset::str#3 = (void *)BITMAP [phi:bitmap_clear::@1->memset#1] -- pvoz1=pvoc1 
  lda #<BITMAP
  sta.z memset.str
  lda #>BITMAP
  sta.z memset.str+1
  // [97] phi memset::num#2 = $1f40 [phi:bitmap_clear::@1->memset#2] -- vwuz1=vwuc1 
  lda #<$1f40
  sta.z memset.num
  lda #>$1f40
  sta.z memset.num+1
  jsr memset
  // bitmap_clear::@return
  // [45] return 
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

  .label bitmap_plot__1 = $c
  .label plotter = $a
  .label x = $e
    // [121] bitmap_plot::plotter#0 = bitmap_plot_yhi[bitmap_plot::y#4] w= bitmap_plot_ylo[bitmap_plot::y#4] -- vwuz1=pbuc1_derefidx_vbuxx_word_pbuc2_derefidx_vbuxx 
  lda bitmap_plot_yhi,x
  sta.z plotter+1
  lda bitmap_plot_ylo,x
  sta.z plotter
  // [122] bitmap_plot::$1 = bitmap_plot::x#4 & $fff8 -- vwuz1=vwuz2_band_vwuc1 
  lda.z x
  and #<$fff8
  sta.z bitmap_plot__1
  lda.z x+1
  and #>$fff8
  sta.z bitmap_plot__1+1
  // [123] bitmap_plot::plotter#1 = (char *)bitmap_plot::plotter#0 + bitmap_plot::$1 -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z plotter
  adc.z bitmap_plot__1
  sta.z plotter
  lda.z plotter+1
  adc.z bitmap_plot__1+1
  sta.z plotter+1
  // [124] bitmap_plot::$2 = byte0  bitmap_plot::x#4 -- vbuxx=_byte0_vwuz1 
  ldx.z x
  // [125] *bitmap_plot::plotter#1 = *bitmap_plot::plotter#1 | bitmap_plot_bit[bitmap_plot::$2] -- _deref_pbuz1=_deref_pbuz1_bor_pbuc1_derefidx_vbuxx 
  lda bitmap_plot_bit,x
  ldy #0
  ora (plotter),y
  sta (plotter),y
  // bitmap_plot::@return
  // [126] return 
  rts
}

    // code segment
.segment Code
  // bitmap_line
// Draw a line on the bitmap using bresenhams algorithm
// void bitmap_line(__zp(6) unsigned int x1, __zp($a) unsigned int y1, __zp($16) unsigned int x2, __zp($18) unsigned int y2)
bitmap_line: {

    // constants

    // variables

  .label dx = $13
  .label dy = 6
  .label e = $11
  .label e1 = 2
  .label sx = $15
  .label sy = 8
  .label x = $e
  .label x1 = $e
  .label x2 = $17
  .label y = 4
  .label y1 = 4
  .label y2 = $19
    // [46] abs_u16::w#0 = bitmap_line::x2#0 - bitmap_line::x1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z x2
  sec
  sbc.z x1
  sta.z abs_u16.w
  lda.z x2+1
  sbc.z x1+1
  sta.z abs_u16.w+1
  // [47] call abs_u16
  // [106] phi from bitmap_line to abs_u16 [phi:bitmap_line->abs_u16]
  // [106] phi abs_u16::w#2 = abs_u16::w#0 [phi:bitmap_line->abs_u16#0] -- register_copy 
  jsr abs_u16
  // [48] abs_u16::return#0 = abs_u16::return#4
  // bitmap_line::@12
  // [49] bitmap_line::dx#0 = abs_u16::return#0 -- vwuz1=vwuz2 
  lda.z abs_u16.return
  sta.z dx
  lda.z abs_u16.return+1
  sta.z dx+1
  // [50] abs_u16::w#1 = bitmap_line::y2#0 - bitmap_line::y1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z y2
  sec
  sbc.z y1
  sta.z abs_u16.w
  lda.z y2+1
  sbc.z y1+1
  sta.z abs_u16.w+1
  // [51] call abs_u16
  // [106] phi from bitmap_line::@12 to abs_u16 [phi:bitmap_line::@12->abs_u16]
  // [106] phi abs_u16::w#2 = abs_u16::w#1 [phi:bitmap_line::@12->abs_u16#0] -- register_copy 
  jsr abs_u16
  // [52] abs_u16::return#1 = abs_u16::return#4
  // bitmap_line::@13
  // [53] bitmap_line::dy#0 = abs_u16::return#1
  // [54] if(bitmap_line::dx#0!=0) goto bitmap_line::@1 -- vwuz1_neq_0_then_la1 
  lda.z dx
  ora.z dx+1
  bne __b1
  // bitmap_line::@18
  // [55] if(bitmap_line::dy#0==0) goto bitmap_line::@4 -- vwuz1_eq_0_then_la1 
  lda.z dy
  ora.z dy+1
  bne !__b4+
  jmp __b4
!__b4:
  // bitmap_line::@1
__b1:
  // [56] sgn_u16::w#0 = bitmap_line::x2#0 - bitmap_line::x1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z x2
  sec
  sbc.z x1
  sta.z sgn_u16.w
  lda.z x2+1
  sbc.z x1+1
  sta.z sgn_u16.w+1
  // [57] call sgn_u16
  // [113] phi from bitmap_line::@1 to sgn_u16 [phi:bitmap_line::@1->sgn_u16]
  // [113] phi sgn_u16::w#2 = sgn_u16::w#0 [phi:bitmap_line::@1->sgn_u16#0] -- register_copy 
  jsr sgn_u16
  // [58] sgn_u16::return#0 = sgn_u16::return#4
  // bitmap_line::@14
  // [59] bitmap_line::sx#0 = sgn_u16::return#0 -- vwuz1=vwuz2 
  lda.z sgn_u16.return
  sta.z sx
  lda.z sgn_u16.return+1
  sta.z sx+1
  // [60] sgn_u16::w#1 = bitmap_line::y2#0 - bitmap_line::y1#0 -- vwuz1=vwuz2_minus_vwuz3 
  lda.z y2
  sec
  sbc.z y1
  sta.z sgn_u16.w
  lda.z y2+1
  sbc.z y1+1
  sta.z sgn_u16.w+1
  // [61] call sgn_u16
  // [113] phi from bitmap_line::@14 to sgn_u16 [phi:bitmap_line::@14->sgn_u16]
  // [113] phi sgn_u16::w#2 = sgn_u16::w#1 [phi:bitmap_line::@14->sgn_u16#0] -- register_copy 
  jsr sgn_u16
  // [62] sgn_u16::return#1 = sgn_u16::return#4
  // bitmap_line::@15
  // [63] bitmap_line::sy#0 = sgn_u16::return#1
  // [64] if(bitmap_line::dx#0>bitmap_line::dy#0) goto bitmap_line::@2 -- vwuz1_gt_vwuz2_then_la1 
  lda.z dy+1
  cmp.z dx+1
  bcc __b2
  bne !+
  lda.z dy
  cmp.z dx
  bcc __b2
!:
  // bitmap_line::@5
  // [65] bitmap_line::e#0 = bitmap_line::dx#0 >> 1 -- vwuz1=vwuz2_ror_1 
  // Y is the driver
  lda.z dx+1
  lsr
  sta.z e+1
  lda.z dx
  ror
  sta.z e
  // [66] phi from bitmap_line::@5 bitmap_line::@7 to bitmap_line::@6 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6]
  // [66] phi bitmap_line::e#3 = bitmap_line::e#0 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6#0] -- register_copy 
  // [66] phi bitmap_line::y#4 = bitmap_line::y1#0 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6#1] -- register_copy 
  // [66] phi bitmap_line::x#13 = bitmap_line::x1#0 [phi:bitmap_line::@5/bitmap_line::@7->bitmap_line::@6#2] -- register_copy 
  // bitmap_line::@6
__b6:
  // [67] bitmap_plot::x#1 = bitmap_line::x#13
  // [68] bitmap_plot::y#1 = (char)bitmap_line::y#4 -- vbuxx=_byte_vwuz1 
  ldx.z y
  // [69] call bitmap_plot
  // [120] phi from bitmap_line::@6 to bitmap_plot [phi:bitmap_line::@6->bitmap_plot]
  // [120] phi bitmap_plot::x#4 = bitmap_plot::x#1 [phi:bitmap_line::@6->bitmap_plot#0] -- register_copy 
  // [120] phi bitmap_plot::y#4 = bitmap_plot::y#1 [phi:bitmap_line::@6->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  // bitmap_line::@16
  // [70] bitmap_line::y#1 = bitmap_line::y#4 + bitmap_line::sy#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z y
  adc.z sy
  sta.z y
  lda.z y+1
  adc.z sy+1
  sta.z y+1
  // [71] bitmap_line::e#1 = bitmap_line::e#3 + bitmap_line::dx#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z e
  adc.z dx
  sta.z e
  lda.z e+1
  adc.z dx+1
  sta.z e+1
  // [72] if(bitmap_line::dy#0>=bitmap_line::e#1) goto bitmap_line::@7 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z dy+1
  bne !+
  lda.z e
  cmp.z dy
  beq __b7
!:
  bcc __b7
  // bitmap_line::@8
  // [73] bitmap_line::x#1 = bitmap_line::x#13 + bitmap_line::sx#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z x
  adc.z sx
  sta.z x
  lda.z x+1
  adc.z sx+1
  sta.z x+1
  // [74] bitmap_line::e#2 = bitmap_line::e#1 - bitmap_line::dy#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z e
  sec
  sbc.z dy
  sta.z e
  lda.z e+1
  sbc.z dy+1
  sta.z e+1
  // [75] phi from bitmap_line::@16 bitmap_line::@8 to bitmap_line::@7 [phi:bitmap_line::@16/bitmap_line::@8->bitmap_line::@7]
  // [75] phi bitmap_line::e#6 = bitmap_line::e#1 [phi:bitmap_line::@16/bitmap_line::@8->bitmap_line::@7#0] -- register_copy 
  // [75] phi bitmap_line::x#12 = bitmap_line::x#13 [phi:bitmap_line::@16/bitmap_line::@8->bitmap_line::@7#1] -- register_copy 
  // bitmap_line::@7
__b7:
  // [76] if(bitmap_line::y#1!=bitmap_line::y2#0) goto bitmap_line::@6 -- vwuz1_neq_vwuz2_then_la1 
  lda.z y+1
  cmp.z y2+1
  bne __b6
  lda.z y
  cmp.z y2
  bne __b6
  // [77] phi from bitmap_line::@10 bitmap_line::@7 to bitmap_line::@3 [phi:bitmap_line::@10/bitmap_line::@7->bitmap_line::@3]
  // [77] phi bitmap_line::y#7 = bitmap_line::y#13 [phi:bitmap_line::@10/bitmap_line::@7->bitmap_line::@3#0] -- register_copy 
  // [77] phi bitmap_line::x#6 = bitmap_line::x#15 [phi:bitmap_line::@10/bitmap_line::@7->bitmap_line::@3#1] -- register_copy 
  // bitmap_line::@3
__b3:
  // [78] bitmap_plot::x#2 = bitmap_line::x#6
  // [79] bitmap_plot::y#2 = (char)bitmap_line::y#7 -- vbuxx=_byte_vwuz1 
  ldx.z y
  // [80] call bitmap_plot
  // [120] phi from bitmap_line::@3 to bitmap_plot [phi:bitmap_line::@3->bitmap_plot]
  // [120] phi bitmap_plot::x#4 = bitmap_plot::x#2 [phi:bitmap_line::@3->bitmap_plot#0] -- register_copy 
  // [120] phi bitmap_plot::y#4 = bitmap_plot::y#2 [phi:bitmap_line::@3->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  // bitmap_line::@return
  // [81] return 
  rts
  // bitmap_line::@2
__b2:
  // [82] bitmap_line::e1#0 = bitmap_line::dy#0 >> 1 -- vwuz1=vwuz2_ror_1 
  // X is the driver
  lda.z dy+1
  lsr
  sta.z e1+1
  lda.z dy
  ror
  sta.z e1
  // [83] phi from bitmap_line::@10 bitmap_line::@2 to bitmap_line::@9 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9]
  // [83] phi bitmap_line::e1#3 = bitmap_line::e1#6 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9#0] -- register_copy 
  // [83] phi bitmap_line::y#15 = bitmap_line::y#13 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9#1] -- register_copy 
  // [83] phi bitmap_line::x#7 = bitmap_line::x#15 [phi:bitmap_line::@10/bitmap_line::@2->bitmap_line::@9#2] -- register_copy 
  // bitmap_line::@9
__b9:
  // [84] bitmap_plot::x#3 = bitmap_line::x#7
  // [85] bitmap_plot::y#3 = (char)bitmap_line::y#15 -- vbuxx=_byte_vwuz1 
  ldx.z y
  // [86] call bitmap_plot
  // [120] phi from bitmap_line::@9 to bitmap_plot [phi:bitmap_line::@9->bitmap_plot]
  // [120] phi bitmap_plot::x#4 = bitmap_plot::x#3 [phi:bitmap_line::@9->bitmap_plot#0] -- register_copy 
  // [120] phi bitmap_plot::y#4 = bitmap_plot::y#3 [phi:bitmap_line::@9->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  // bitmap_line::@17
  // [87] bitmap_line::x#15 = bitmap_line::x#7 + bitmap_line::sx#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z x
  adc.z sx
  sta.z x
  lda.z x+1
  adc.z sx+1
  sta.z x+1
  // [88] bitmap_line::e1#1 = bitmap_line::e1#3 + bitmap_line::dy#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z e1
  adc.z dy
  sta.z e1
  lda.z e1+1
  adc.z dy+1
  sta.z e1+1
  // [89] if(bitmap_line::dx#0>=bitmap_line::e1#1) goto bitmap_line::@10 -- vwuz1_ge_vwuz2_then_la1 
  cmp.z dx+1
  bne !+
  lda.z e1
  cmp.z dx
  beq __b10
!:
  bcc __b10
  // bitmap_line::@11
  // [90] bitmap_line::y#2 = bitmap_line::y#15 + bitmap_line::sy#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z y
  adc.z sy
  sta.z y
  lda.z y+1
  adc.z sy+1
  sta.z y+1
  // [91] bitmap_line::e1#2 = bitmap_line::e1#1 - bitmap_line::dx#0 -- vwuz1=vwuz1_minus_vwuz2 
  lda.z e1
  sec
  sbc.z dx
  sta.z e1
  lda.z e1+1
  sbc.z dx+1
  sta.z e1+1
  // [92] phi from bitmap_line::@11 bitmap_line::@17 to bitmap_line::@10 [phi:bitmap_line::@11/bitmap_line::@17->bitmap_line::@10]
  // [92] phi bitmap_line::e1#6 = bitmap_line::e1#2 [phi:bitmap_line::@11/bitmap_line::@17->bitmap_line::@10#0] -- register_copy 
  // [92] phi bitmap_line::y#13 = bitmap_line::y#2 [phi:bitmap_line::@11/bitmap_line::@17->bitmap_line::@10#1] -- register_copy 
  // bitmap_line::@10
__b10:
  // [93] if(bitmap_line::x#15!=bitmap_line::x2#0) goto bitmap_line::@9 -- vwuz1_neq_vwuz2_then_la1 
  lda.z x+1
  cmp.z x2+1
  bne __b9
  lda.z x
  cmp.z x2
  bne __b9
  jmp __b3
  // bitmap_line::@4
__b4:
  // [94] bitmap_plot::x#0 = bitmap_line::x1#0
  // [95] bitmap_plot::y#0 = (char)bitmap_line::y1#0 -- vbuxx=_byte_vwuz1 
  ldx.z y1
  // [96] call bitmap_plot
  // [120] phi from bitmap_line::@4 to bitmap_plot [phi:bitmap_line::@4->bitmap_plot]
  // [120] phi bitmap_plot::x#4 = bitmap_plot::x#0 [phi:bitmap_line::@4->bitmap_plot#0] -- register_copy 
  // [120] phi bitmap_plot::y#4 = bitmap_plot::y#0 [phi:bitmap_line::@4->bitmap_plot#1] -- register_copy 
  jsr bitmap_plot
  rts
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(8) void *str, __register(X) char c, __zp($a) unsigned int num)
memset: {

    // constants

    // variables

  .label dst = 2
  .label end = 4
  .label num = 4
  .label str = 2
    // [98] if(memset::num#2<=0) goto memset::@return -- vwuz1_le_0_then_la1 
  lda.z num
  bne !+
  lda.z num+1
  beq __breturn
!:
  // memset::@1
  // [99] memset::end#0 = (char *)memset::str#3 + memset::num#2 -- pbuz1=pbuz2_plus_vwuz1 
  clc
  lda.z end
  adc.z str
  sta.z end
  lda.z end+1
  adc.z str+1
  sta.z end+1
  // [100] memset::dst#4 = (char *)memset::str#3
  // [101] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [101] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [102] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
__breturn:
  // [103] return 
  rts
  // memset::@3
__b3:
  // [104] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [105] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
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

  .label return = 6
  .label w = 6
    // [107] abs_u16::$0 = byte1  abs_u16::w#2 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [108] abs_u16::$1 = abs_u16::$0 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [109] if(0!=abs_u16::$1) goto abs_u16::@1 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b1
  // [111] phi from abs_u16 abs_u16::@1 to abs_u16::@return [phi:abs_u16/abs_u16::@1->abs_u16::@return]
  // [111] phi abs_u16::return#4 = abs_u16::w#2 [phi:abs_u16/abs_u16::@1->abs_u16::@return#0] -- register_copy 
  rts
  // abs_u16::@1
__b1:
  // [110] abs_u16::return#2 = - abs_u16::w#2 -- vwuz1=_neg_vwuz1 
  sec
  lda #0
  sbc.z return
  sta.z return
  lda #0
  sbc.z return+1
  sta.z return+1
  // abs_u16::@return
  // [112] return 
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

  .label return = 8
  .label w = $a
    // [114] sgn_u16::$0 = byte1  sgn_u16::w#2 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [115] sgn_u16::$1 = sgn_u16::$0 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [116] if(0!=sgn_u16::$1) goto sgn_u16::@1 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b1
  // [118] phi from sgn_u16 to sgn_u16::@return [phi:sgn_u16->sgn_u16::@return]
  // [118] phi sgn_u16::return#4 = 1 [phi:sgn_u16->sgn_u16::@return#0] -- vwuz1=vbuc1 
  lda #<1
  sta.z return
  lda #>1
  sta.z return+1
  rts
  // [117] phi from sgn_u16 to sgn_u16::@1 [phi:sgn_u16->sgn_u16::@1]
  // sgn_u16::@1
__b1:
  // [118] phi from sgn_u16::@1 to sgn_u16::@return [phi:sgn_u16::@1->sgn_u16::@return]
  // [118] phi sgn_u16::return#4 = -1 [phi:sgn_u16::@1->sgn_u16::@return#0] -- vwuz1=vbuc1 
  lda #<-1
  sta.z return
  sta.z return+1
  // sgn_u16::@return
  // [119] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = (>(SCREEN&$3fff)*4)|(>BITMAP)/4&$f

    // variables

  .label a = $1b
  .label i = $1c
  .label main__13 = $e
  .label main__14 = $17
    // [1] call bitmap_init
  // [19] phi from main to bitmap_init [phi:main->bitmap_init]
  jsr bitmap_init
  // [2] phi from main to main::@5 [phi:main->main::@5]
  // main::@5
  // [3] call bitmap_clear
  // [41] phi from main::@5 to bitmap_clear [phi:main::@5->bitmap_clear]
  jsr bitmap_clear
  // main::@6
  // [4] *D011 = VICII_BMM|VICII_DEN|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_BMM|VICII_DEN|VICII_RSEL|3
  sta D011
  // [5] phi from main::@6 to main::toD0181 [phi:main::@6->main::toD0181]
  // main::toD0181
  // main::@4
  // [6] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [7] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [7] phi main::a#2 = 0 [phi:main::@4->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z a
  // [7] phi main::i#2 = 0 [phi:main::@4->main::@1#1] -- vbuz1=vbuc1 
  sta.z i
  // main::@1
__b1:
  // [8] if(main::i#2!=8) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z i
  bne __b2
  // main::@3
__b3:
  // [9] *(SCREEN+$3e7) = ++ *(SCREEN+$3e7) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN+$3e7
  jmp __b3
  // main::@2
__b2:
  // [10] main::$13 = (unsigned int)COSTAB[main::a#2] -- vwuz1=_word_pbuc1_derefidx_vbuz2 
  ldy.z a
  lda COSTAB,y
  sta.z main__13
  lda #0
  sta.z main__13+1
  // [11] bitmap_line::x1#0 = main::$13 + $78 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$78
  clc
  adc.z bitmap_line.x1
  sta.z bitmap_line.x1
  bcc !+
  inc.z bitmap_line.x1+1
!:
  // [12] main::$14 = (unsigned int)(COSTAB+$20)[main::a#2] -- vwuz1=_word_pbuc1_derefidx_vbuz2 
  ldy.z a
  lda COSTAB+$20,y
  sta.z main__14
  lda #0
  sta.z main__14+1
  // [13] bitmap_line::x2#0 = main::$14 + $78 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$78
  clc
  adc.z bitmap_line.x2
  sta.z bitmap_line.x2
  bcc !+
  inc.z bitmap_line.x2+1
!:
  // [14] bitmap_line::y1#0 = (unsigned int)SINTAB[main::a#2] -- vwuz1=_word_pbuc1_derefidx_vbuz2 
  ldy.z a
  lda SINTAB,y
  sta.z bitmap_line.y1
  lda #0
  sta.z bitmap_line.y1+1
  // [15] bitmap_line::y2#0 = (unsigned int)(SINTAB+$20)[main::a#2] -- vwuz1=_word_pbuc1_derefidx_vbuz2 
  lda SINTAB+$20,y
  sta.z bitmap_line.y2
  lda #0
  sta.z bitmap_line.y2+1
  // [16] call bitmap_line
  jsr bitmap_line
  // main::@7
  // [17] main::a#1 = main::a#2 + $20 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z a
  axs #-[$20]
  stx.z a
  // [18] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [7] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [7] phi main::a#2 = main::a#1 [phi:main::@7->main::@1#0] -- register_copy 
  // [7] phi main::i#2 = main::i#1 [phi:main::@7->main::@1#1] -- register_copy 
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
  .align $100
SINTAB:
.fill $180, 99.5+99.5*sin(i*2*PI/256) 

