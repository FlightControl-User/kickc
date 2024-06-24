  // Commodore 64 PRG executable file
.file [name="bitmap-circle.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Plots a circle on a bitmap using Bresenham's Circle algorithm
// Coded by Richard-William Loerakker
// Original Source https://bcaorganizer.blogspot.com/p/c-program-for_21.html?fbclid=IwAR0iL8pYcCqhCPa6LmtQ9qej-YonYVepY2cBegYRIWO0l8RPeOnTVniMAac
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

    // [1] call fill
  // [9] phi from main to fill [phi:main->fill]
  // [9] phi fill::val#4 = 0 [phi:main->fill#0] -- vbuxx=vbuc1 
  ldx #0
  // [9] phi fill::size#2 = (int)$28*$19*8 [phi:main->fill#1] -- vwsz1=vwsc1 
  lda #<$28*$19*8
  sta.z fill.size
  lda #>$28*$19*8
  sta.z fill.size+1
  // [9] phi fill::addr#0 = BITMAP [phi:main->fill#2] -- pbuz1=pbuc1 
  lda #<BITMAP
  sta.z fill.addr
  lda #>BITMAP
  sta.z fill.addr+1
  jsr fill
  // [2] phi from main to main::@2 [phi:main->main::@2]
  // main::@2
  // [3] call fill
  // [9] phi from main::@2 to fill [phi:main::@2->fill]
  // [9] phi fill::val#4 = $16 [phi:main::@2->fill#0] -- vbuxx=vbuc1 
  ldx #$16
  // [9] phi fill::size#2 = (int)$28*$19 [phi:main::@2->fill#1] -- vwsz1=vwsc1 
  lda #<$28*$19
  sta.z fill.size
  lda #>$28*$19
  sta.z fill.size+1
  // [9] phi fill::addr#0 = SCREEN [phi:main::@2->fill#2] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z fill.addr
  lda #>SCREEN
  sta.z fill.addr+1
  jsr fill
  // main::@3
  // [4] *BORDER_COLOR = BLUE -- _deref_pbuc1=vbuc2 
  lda #BLUE
  sta BORDER_COLOR
  // [5] *D011 = VICII_BMM|VICII_DEN|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_BMM|VICII_DEN|VICII_RSEL|3
  sta D011
  // [6] *VICII_MEMORY = (char)(unsigned int)SCREEN&$3fff/$40|(unsigned int)BITMAP&$3fff/$400 -- _deref_pbuc1=vbuc2 
  lda #(SCREEN&$3fff)/$40|(BITMAP&$3fff)/$400
  sta VICII_MEMORY
  // [7] call circle
  // [16] phi from main::@3 to circle [phi:main::@3->circle]
  jsr circle
  // [8] phi from main::@1 main::@3 to main::@1 [phi:main::@1/main::@3->main::@1]
  // main::@1
__b1:
  jmp __b1
}

    // code segment
.segment Code
  // circle
// void circle(int xc, int yc, int r)
circle: {

    // constants
  .const xc = $64
  .const yc = $64
  .const r = $32

    // variables

  .label circle__9 = 4
  .label p = $e
  .label circle__10 = $e
  .label y = $c
  .label x1 = $a
  .label circle__5 = 8
  .label circle__7 = $e
  .label circle__6 = 8
    // [17] phi from circle to circle::@1 [phi:circle->circle::@1]
  // [17] phi circle::p#3 = 3-circle::r#0<<1 [phi:circle->circle::@1#0] -- vwsz1=vwsc1 
  lda #<3-(r<<1)
  sta.z p
  lda #>3-(r<<1)
  sta.z p+1
  // [17] phi circle::y#13 = circle::r#0 [phi:circle->circle::@1#1] -- vwsz1=vwsc1 
  lda #<r
  sta.z y
  lda #>r
  sta.z y+1
  // [17] phi circle::x1#10 = 0 [phi:circle->circle::@1#2] -- vwsz1=vwsc1 
  lda #<0
  sta.z x1
  sta.z x1+1
  // circle::@1
__b1:
  // [18] if(circle::x1#10<=circle::y#13) goto circle::@2 -- vwsz1_le_vwsz2_then_la1 
  lda.z y
  cmp.z x1
  lda.z y+1
  sbc.z x1+1
  bvc !+
  eor #$80
!:
  bpl __b2
  // circle::@return
  // [19] return 
  rts
  // circle::@2
__b2:
  // [20] if(circle::p#3<0) goto circle::@3 -- vwsz1_lt_0_then_la1 
  lda.z p+1
  bpl !__b3+
  jmp __b3
!__b3:
  // circle::@5
  // [21] circle::y#1 = circle::y#13 - 1 -- vwsz1=vwsz1_minus_1 
  sec
  lda.z y
  sbc #1
  sta.z y
  bcs !+
  dec.z y+1
!:
  // [22] circle::$5 = circle::x1#10 - circle::y#1 -- vwsz1=vwsz2_minus_vwsz3 
  lda.z x1
  sec
  sbc.z y
  sta.z circle__5
  lda.z x1+1
  sbc.z y+1
  sta.z circle__5+1
  // [23] circle::$6 = circle::$5 << 2 -- vwsz1=vwsz1_rol_2 
  asl.z circle__6
  rol.z circle__6+1
  asl.z circle__6
  rol.z circle__6+1
  // [24] circle::$7 = circle::p#3 + circle::$6 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z circle__7
  adc.z circle__6
  sta.z circle__7
  lda.z circle__7+1
  adc.z circle__6+1
  sta.z circle__7+1
  // [25] circle::p#2 = circle::$7 + $a -- vwsz1=vwsz1_plus_vbsc1 
  lda.z p
  clc
  adc #<$a
  sta.z p
  lda.z p+1
  adc #>$a
  sta.z p+1
  // [26] phi from circle::@3 circle::@5 to circle::@4 [phi:circle::@3/circle::@5->circle::@4]
  // [26] phi circle::p#10 = circle::p#1 [phi:circle::@3/circle::@5->circle::@4#0] -- register_copy 
  // [26] phi circle::y#10 = circle::y#13 [phi:circle::@3/circle::@5->circle::@4#1] -- register_copy 
  // circle::@4
__b4:
  // [27] plot::x#0 = circle::xc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<xc
  sta.z plot.x
  lda.z x1+1
  adc #>xc
  sta.z plot.x+1
  // [28] plot::y#0 = circle::yc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z y
  sta.z plot.y
  lda #>yc
  sbc.z y+1
  sta.z plot.y+1
  // [29] call plot
  // [55] phi from circle::@4 to plot [phi:circle::@4->plot]
  // [55] phi plot::y#8 = plot::y#0 [phi:circle::@4->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#0 [phi:circle::@4->plot#1] -- register_copy 
  jsr plot
  // circle::@6
  // [30] plot::x#1 = circle::xc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z x1
  sta.z plot.x
  lda #>xc
  sbc.z x1+1
  sta.z plot.x+1
  // [31] plot::y#1 = circle::yc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z y
  sta.z plot.y
  lda #>yc
  sbc.z y+1
  sta.z plot.y+1
  // [32] call plot
  // [55] phi from circle::@6 to plot [phi:circle::@6->plot]
  // [55] phi plot::y#8 = plot::y#1 [phi:circle::@6->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#1 [phi:circle::@6->plot#1] -- register_copy 
  jsr plot
  // circle::@7
  // [33] plot::x#2 = circle::xc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<xc
  sta.z plot.x
  lda.z x1+1
  adc #>xc
  sta.z plot.x+1
  // [34] plot::y#2 = circle::yc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<yc
  sta.z plot.y
  lda.z y+1
  adc #>yc
  sta.z plot.y+1
  // [35] call plot
  // [55] phi from circle::@7 to plot [phi:circle::@7->plot]
  // [55] phi plot::y#8 = plot::y#2 [phi:circle::@7->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#2 [phi:circle::@7->plot#1] -- register_copy 
  jsr plot
  // circle::@8
  // [36] plot::x#3 = circle::xc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z x1
  sta.z plot.x
  lda #>xc
  sbc.z x1+1
  sta.z plot.x+1
  // [37] plot::y#3 = circle::yc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<yc
  sta.z plot.y
  lda.z y+1
  adc #>yc
  sta.z plot.y+1
  // [38] call plot
  // [55] phi from circle::@8 to plot [phi:circle::@8->plot]
  // [55] phi plot::y#8 = plot::y#3 [phi:circle::@8->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#3 [phi:circle::@8->plot#1] -- register_copy 
  jsr plot
  // circle::@9
  // [39] plot::x#4 = circle::xc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<xc
  sta.z plot.x
  lda.z y+1
  adc #>xc
  sta.z plot.x+1
  // [40] plot::y#4 = circle::yc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z x1
  sta.z plot.y
  lda #>yc
  sbc.z x1+1
  sta.z plot.y+1
  // [41] call plot
  // [55] phi from circle::@9 to plot [phi:circle::@9->plot]
  // [55] phi plot::y#8 = plot::y#4 [phi:circle::@9->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#4 [phi:circle::@9->plot#1] -- register_copy 
  jsr plot
  // circle::@10
  // [42] plot::x#5 = circle::xc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z y
  sta.z plot.x
  lda #>xc
  sbc.z y+1
  sta.z plot.x+1
  // [43] plot::y#5 = circle::yc#0 - circle::x1#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<yc
  sec
  sbc.z x1
  sta.z plot.y
  lda #>yc
  sbc.z x1+1
  sta.z plot.y+1
  // [44] call plot
  // [55] phi from circle::@10 to plot [phi:circle::@10->plot]
  // [55] phi plot::y#8 = plot::y#5 [phi:circle::@10->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#5 [phi:circle::@10->plot#1] -- register_copy 
  jsr plot
  // circle::@11
  // [45] plot::x#6 = circle::xc#0 + circle::y#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z y
  adc #<xc
  sta.z plot.x
  lda.z y+1
  adc #>xc
  sta.z plot.x+1
  // [46] plot::y#6 = circle::yc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<yc
  sta.z plot.y
  lda.z x1+1
  adc #>yc
  sta.z plot.y+1
  // [47] call plot
  // [55] phi from circle::@11 to plot [phi:circle::@11->plot]
  // [55] phi plot::y#8 = plot::y#6 [phi:circle::@11->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#6 [phi:circle::@11->plot#1] -- register_copy 
  jsr plot
  // circle::@12
  // [48] plot::x#7 = circle::xc#0 - circle::y#10 -- vwsz1=vwsc1_minus_vwsz2 
  lda #<xc
  sec
  sbc.z y
  sta.z plot.x
  lda #>xc
  sbc.z y+1
  sta.z plot.x+1
  // [49] plot::y#7 = circle::yc#0 + circle::x1#10 -- vwsz1=vwsc1_plus_vwsz2 
  clc
  lda.z x1
  adc #<yc
  sta.z plot.y
  lda.z x1+1
  adc #>yc
  sta.z plot.y+1
  // [50] call plot
  // [55] phi from circle::@12 to plot [phi:circle::@12->plot]
  // [55] phi plot::y#8 = plot::y#7 [phi:circle::@12->plot#0] -- register_copy 
  // [55] phi plot::x#8 = plot::x#7 [phi:circle::@12->plot#1] -- register_copy 
  jsr plot
  // circle::@13
  // [51] circle::x1#1 = ++ circle::x1#10 -- vwsz1=_inc_vwsz1 
  inc.z x1
  bne !+
  inc.z x1+1
!:
  // [17] phi from circle::@13 to circle::@1 [phi:circle::@13->circle::@1]
  // [17] phi circle::p#3 = circle::p#10 [phi:circle::@13->circle::@1#0] -- register_copy 
  // [17] phi circle::y#13 = circle::y#10 [phi:circle::@13->circle::@1#1] -- register_copy 
  // [17] phi circle::x1#10 = circle::x1#1 [phi:circle::@13->circle::@1#2] -- register_copy 
  jmp __b1
  // circle::@3
__b3:
  // [52] circle::$9 = circle::x1#10 << 2 -- vwsz1=vwsz2_rol_2 
  lda.z x1
  asl
  sta.z circle__9
  lda.z x1+1
  rol
  sta.z circle__9+1
  asl.z circle__9
  rol.z circle__9+1
  // [53] circle::$10 = circle::p#3 + circle::$9 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z circle__10
  adc.z circle__9
  sta.z circle__10
  lda.z circle__10+1
  adc.z circle__9+1
  sta.z circle__10+1
  // [54] circle::p#1 = circle::$10 + 6 -- vwsz1=vwsz1_plus_vbsc1 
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
  .label plot__7 = 2
  .label plot__3 = 2
  .label plot__2 = 4
  .label plot__0 = 6
  .label x = 8
  .label y = 4
  .label location = 6
    // [56] plot::$0 = plot::x#8 & $fff8 -- vwsz1=vwsz2_band_vdsc1 
  lda.z x
  and #<$fff8
  sta.z plot__0
  lda.z x+1
  and #>$fff8
  sta.z plot__0+1
  // [57] plot::location#1 = BITMAP + plot::$0 -- pbuz1=pbuc1_plus_vwsz1 
  lda #<BITMAP
  clc
  adc.z location
  sta.z location
  lda #>BITMAP
  adc.z location+1
  sta.z location+1
  // [58] plot::$6 = (char)plot::y#8 -- vbuaa=_byte_vwsz1 
  lda.z y
  // [59] plot::$1 = plot::$6 & 7 -- vbuaa=vbuaa_band_vbuc1 
  and #7
  // [60] plot::location#2 = plot::location#1 + plot::$1 -- pbuz1=pbuz1_plus_vbuaa 
  clc
  adc.z location
  sta.z location
  bcc !+
  inc.z location+1
!:
  // [61] plot::$2 = plot::y#8 >> 3 -- vwsz1=vwsz1_ror_3 
  lda.z plot__2+1
  cmp #$80
  ror.z plot__2+1
  ror.z plot__2
  lda.z plot__2+1
  cmp #$80
  ror.z plot__2+1
  ror.z plot__2
  lda.z plot__2+1
  cmp #$80
  ror.z plot__2+1
  ror.z plot__2
  // [62] plot::$7 = plot::$2 << 2 -- vwsz1=vwsz2_rol_2 
  lda.z plot__2
  asl
  sta.z plot__7
  lda.z plot__2+1
  rol
  sta.z plot__7+1
  asl.z plot__7
  rol.z plot__7+1
  // [63] plot::$8 = plot::$7 + plot::$2 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z plot__8
  adc.z plot__2
  sta.z plot__8
  lda.z plot__8+1
  adc.z plot__2+1
  sta.z plot__8+1
  // [64] plot::$3 = plot::$8 << 6 -- vwsz1=vwsz1_rol_6 
  lda.z plot__3+1
  sta.z $ff
  lda.z plot__3
  sta.z plot__3+1
  lda #0
  sta.z plot__3
  lsr.z $ff
  ror.z plot__3+1
  ror.z plot__3
  lsr.z $ff
  ror.z plot__3+1
  ror.z plot__3
  // [65] plot::location#3 = plot::location#2 + plot::$3 -- pbuz1=pbuz1_plus_vwsz2 
  clc
  lda.z location
  adc.z plot__3
  sta.z location
  lda.z location+1
  adc.z plot__3+1
  sta.z location+1
  // [66] plot::$4 = plot::x#8 & 7 -- vbsaa=vwsz1_band_vbsc1 
  lda #7
  and.z x
  // [67] plot::$5 = *plot::location#3 | bitmask[plot::$4] -- vbuaa=_deref_pbuz1_bor_pbuc1_derefidx_vbsaa 
  tay
  lda bitmask,y
  ldy #0
  ora (location),y
  // [68] *plot::location#3 = plot::$5 -- _deref_pbuz1=vbuaa 
  sta (location),y
  // plot::@return
  // [69] return 
  rts
}

    // code segment
.segment Code
  // fill
// Fill some memory with a value
// void fill(char *start, __zp($e) int size, __register(X) char val)
fill: {

    // constants

    // variables

  .label size = $a
  .label end = $a
  .label addr = $c
    // [10] fill::end#0 = fill::addr#0 + fill::size#2 -- pbuz1=pbuz2_plus_vwsz1 
  clc
  lda.z end
  adc.z addr
  sta.z end
  lda.z end+1
  adc.z addr+1
  sta.z end+1
  // [11] phi from fill fill::@2 to fill::@1 [phi:fill/fill::@2->fill::@1]
  // [11] phi fill::addr#2 = fill::addr#0 [phi:fill/fill::@2->fill::@1#0] -- register_copy 
  // fill::@1
__b1:
  // [12] if(fill::addr#2!=fill::end#0) goto fill::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z addr+1
  cmp.z end+1
  bne __b2
  lda.z addr
  cmp.z end
  bne __b2
  // fill::@return
  // [13] return 
  rts
  // fill::@2
__b2:
  // [14] *fill::addr#2 = fill::val#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (addr),y
  // [15] fill::addr#1 = ++ fill::addr#2 -- pbuz1=_inc_pbuz1 
  inc.z addr
  bne !+
  inc.z addr+1
!:
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  bitmask: .byte $80, $40, $20, $10, 8, 4, 2, 1

