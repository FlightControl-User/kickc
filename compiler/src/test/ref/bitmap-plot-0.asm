  // Commodore 64 PRG executable file
.file [name="bitmap-plot-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests the simple bitmap plotter - and counts plots per frame in an IRQ
// Plots simple plots
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// Value that disables all CIA interrupts when stored to the CIA Interrupt registers
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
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
  /// VICII IRQ Status/Enable Raster
  // @see #IRQ_ENABLE #IRQ_STATUS
  ///  0 | RST| Reaching a certain raster line. The line is specified by writing
  ///    |    | to register 0xd012 and bit 7 of $d011 and internally stored by
  ///    |    | the VIC for the raster compare. The test for reaching the
  ///    |    | interrupt raster line is done in cycle 0 of every line (for line
  ///    |    | 0, in cycle 1).
  .label IRQ_RASTER = 1
  /// Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  /// RAM in 0xA000, 0xE000 I/O in 0xD000
  .label PROCPORT_RAM_IO = 5
  /// The colors of the C64
  .label BLACK = 0
  .label WHITE = 1
  .label OFFSET_STRUCT_MOS6526_CIA_INTERRUPT = $d
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
  /// $D021 Background Color 0
  .label BG_COLOR = $d021
  /// $D011 Control Register #1
  /// - Bit#0-#2: YSCROLL Screen Soft Scroll Vertical
  /// - Bit#3: RSEL Switch betweem 25 or 24 visible rows
  ///          RSEL|  Display window height   | First line  | Last line
  ///          ----+--------------------------+-------------+----------
  ///            0 | 24 text lines/192 pixels |   55 ($37)  | 246 ($f6)
  ///            1 | 25 text lines/200 pixels |   51 ($33)  | 250 ($fa)
  /// - Bit#4: DEN Switch VIC-II output on/off
  /// - Bit#5: BMM Turn Bitmap Mode on/off
  /// - Bit#6: ECM Turn Extended Color Mode on/off
  /// - Bit#7: RST8 9th Bit for $D012 Rasterline counter
  /// Initial Value: %10011011
  .label VICII_CONTROL1 = $d011
  /// $D011 Control Register #1
  /// @see #VICII_CONTROL1
  .label D011 = $d011
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  /// VIC II IRQ Status Register
  .label IRQ_STATUS = $d019
  /// VIC II IRQ Enable Register
  .label IRQ_ENABLE = $d01a
  /// Processor port data direction register
  .label PROCPORT_DDR = 0
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00
  /// The vector used when the HARDWARE serves IRQ interrupts
  .label HARDWARE_IRQ = $fffe
  .label BITMAP = $2000
  .label SCREEN = $400

    // variables

  .label frame_cnt = 2
    // code segment
.segment Code
  // bitmap_init
// Initialize bitmap plotting tables
// void bitmap_init(char *gfx, char *screen)
bitmap_init: {

    // constants

    // variables

  .label bitmap_init__7 = 7
  .label yoffs = 5
    // [35] phi from bitmap_init to bitmap_init::@1 [phi:bitmap_init->bitmap_init::@1]
  // [35] phi bitmap_init::x#2 = 0 [phi:bitmap_init->bitmap_init::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [35] phi bitmap_init::bits#3 = $80 [phi:bitmap_init->bitmap_init::@1#1] -- vbuaa=vbuc1 
  lda #$80
  // [35] phi from bitmap_init::@2 to bitmap_init::@1 [phi:bitmap_init::@2->bitmap_init::@1]
  // [35] phi bitmap_init::x#2 = bitmap_init::x#1 [phi:bitmap_init::@2->bitmap_init::@1#0] -- register_copy 
  // [35] phi bitmap_init::bits#3 = bitmap_init::bits#4 [phi:bitmap_init::@2->bitmap_init::@1#1] -- register_copy 
  // bitmap_init::@1
__b1:
  // [36] bitmap_plot_bit[bitmap_init::x#2] = bitmap_init::bits#3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_bit,x
  // [37] bitmap_init::bits#1 = bitmap_init::bits#3 >> 1 -- vbuaa=vbuaa_ror_1 
  lsr
  // [38] if(bitmap_init::bits#1!=0) goto bitmap_init::@6 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b2
  // [40] phi from bitmap_init::@1 to bitmap_init::@2 [phi:bitmap_init::@1->bitmap_init::@2]
  // [40] phi bitmap_init::bits#4 = $80 [phi:bitmap_init::@1->bitmap_init::@2#0] -- vbuaa=vbuc1 
  lda #$80
  // [39] phi from bitmap_init::@1 to bitmap_init::@6 [phi:bitmap_init::@1->bitmap_init::@6]
  // bitmap_init::@6
  // [40] phi from bitmap_init::@6 to bitmap_init::@2 [phi:bitmap_init::@6->bitmap_init::@2]
  // [40] phi bitmap_init::bits#4 = bitmap_init::bits#1 [phi:bitmap_init::@6->bitmap_init::@2#0] -- register_copy 
  // bitmap_init::@2
__b2:
  // [41] bitmap_init::x#1 = ++ bitmap_init::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [42] if(bitmap_init::x#1!=0) goto bitmap_init::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [43] phi from bitmap_init::@2 to bitmap_init::@3 [phi:bitmap_init::@2->bitmap_init::@3]
  // [43] phi bitmap_init::yoffs#2 = BITMAP [phi:bitmap_init::@2->bitmap_init::@3#0] -- pbuz1=pbuc1 
  lda #<BITMAP
  sta.z yoffs
  lda #>BITMAP
  sta.z yoffs+1
  // [43] phi bitmap_init::y#2 = 0 [phi:bitmap_init::@2->bitmap_init::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [43] phi from bitmap_init::@4 to bitmap_init::@3 [phi:bitmap_init::@4->bitmap_init::@3]
  // [43] phi bitmap_init::yoffs#2 = bitmap_init::yoffs#4 [phi:bitmap_init::@4->bitmap_init::@3#0] -- register_copy 
  // [43] phi bitmap_init::y#2 = bitmap_init::y#1 [phi:bitmap_init::@4->bitmap_init::@3#1] -- register_copy 
  // bitmap_init::@3
__b3:
  // [44] bitmap_init::$7 = bitmap_init::y#2 & 7 -- vbuz1=vbuxx_band_vbuc1 
  lda #7
  sax.z bitmap_init__7
  // [45] bitmap_init::$4 = byte0  bitmap_init::yoffs#2 -- vbuaa=_byte0_pbuz1 
  lda.z yoffs
  // [46] bitmap_init::$5 = bitmap_init::$7 | bitmap_init::$4 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z bitmap_init__7
  // [47] bitmap_plot_ylo[bitmap_init::y#2] = bitmap_init::$5 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_ylo,x
  // [48] bitmap_init::$6 = byte1  bitmap_init::yoffs#2 -- vbuaa=_byte1_pbuz1 
  lda.z yoffs+1
  // [49] bitmap_plot_yhi[bitmap_init::y#2] = bitmap_init::$6 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta bitmap_plot_yhi,x
  // [50] if(bitmap_init::$7!=7) goto bitmap_init::@4 -- vbuz1_neq_vbuc1_then_la1 
  lda #7
  cmp.z bitmap_init__7
  bne __b4
  // bitmap_init::@5
  // [51] bitmap_init::yoffs#1 = bitmap_init::yoffs#2 + (unsigned int)$28*8 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z yoffs
  clc
  adc #<$28*8
  sta.z yoffs
  lda.z yoffs+1
  adc #>$28*8
  sta.z yoffs+1
  // [52] phi from bitmap_init::@3 bitmap_init::@5 to bitmap_init::@4 [phi:bitmap_init::@3/bitmap_init::@5->bitmap_init::@4]
  // [52] phi bitmap_init::yoffs#4 = bitmap_init::yoffs#2 [phi:bitmap_init::@3/bitmap_init::@5->bitmap_init::@4#0] -- register_copy 
  // bitmap_init::@4
__b4:
  // [53] bitmap_init::y#1 = ++ bitmap_init::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [54] if(bitmap_init::y#1!=0) goto bitmap_init::@3 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b3
  // bitmap_init::@return
  // [55] return 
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

    // [57] call memset
  // [77] phi from bitmap_clear to memset [phi:bitmap_clear->memset]
  // [77] phi memset::c#4 = bitmap_clear::col#0 [phi:bitmap_clear->memset#0] -- vbuxx=vbuc1 
  ldx #col
  // [77] phi memset::str#3 = (void *)SCREEN [phi:bitmap_clear->memset#1] -- pvoz1=pvoc1 
  lda #<SCREEN
  sta.z memset.str
  lda #>SCREEN
  sta.z memset.str+1
  // [77] phi memset::num#2 = $3e8 [phi:bitmap_clear->memset#2] -- vwuz1=vwuc1 
  lda #<$3e8
  sta.z memset.num
  lda #>$3e8
  sta.z memset.num+1
  jsr memset
  // [58] phi from bitmap_clear to bitmap_clear::@1 [phi:bitmap_clear->bitmap_clear::@1]
  // bitmap_clear::@1
  // [59] call memset
  // [77] phi from bitmap_clear::@1 to memset [phi:bitmap_clear::@1->memset]
  // [77] phi memset::c#4 = 0 [phi:bitmap_clear::@1->memset#0] -- vbuxx=vbuc1 
  ldx #0
  // [77] phi memset::str#3 = (void *)BITMAP [phi:bitmap_clear::@1->memset#1] -- pvoz1=pvoc1 
  lda #<BITMAP
  sta.z memset.str
  lda #>BITMAP
  sta.z memset.str+1
  // [77] phi memset::num#2 = $1f40 [phi:bitmap_clear::@1->memset#2] -- vwuz1=vwuc1 
  lda #<$1f40
  sta.z memset.num
  lda #>$1f40
  sta.z memset.num+1
  jsr memset
  // bitmap_clear::@return
  // [60] return 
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

  .label bitmap_plot__1 = 5
  .label plotter = 3
  .label x = 8
    // [71] bitmap_plot::plotter#0 = bitmap_plot_yhi[bitmap_plot::y#0] w= bitmap_plot_ylo[bitmap_plot::y#0] -- vwuz1=pbuc1_derefidx_vbuxx_word_pbuc2_derefidx_vbuxx 
  lda bitmap_plot_yhi,x
  sta.z plotter+1
  lda bitmap_plot_ylo,x
  sta.z plotter
  // [72] bitmap_plot::$1 = bitmap_plot::x#0 & $fff8 -- vwuz1=vwuz2_band_vwuc1 
  lda.z x
  and #<$fff8
  sta.z bitmap_plot__1
  lda.z x+1
  and #>$fff8
  sta.z bitmap_plot__1+1
  // [73] bitmap_plot::plotter#1 = (char *)bitmap_plot::plotter#0 + bitmap_plot::$1 -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z plotter
  adc.z bitmap_plot__1
  sta.z plotter
  lda.z plotter+1
  adc.z bitmap_plot__1+1
  sta.z plotter+1
  // [74] bitmap_plot::$2 = byte0  bitmap_plot::x#0 -- vbuxx=_byte0_vwuz1 
  ldx.z x
  // [75] *bitmap_plot::plotter#1 = *bitmap_plot::plotter#1 | bitmap_plot_bit[bitmap_plot::$2] -- _deref_pbuz1=_deref_pbuz1_bor_pbuc1_derefidx_vbuxx 
  lda bitmap_plot_bit,x
  ldy #0
  ora (plotter),y
  sta (plotter),y
  // bitmap_plot::@return
  // [76] return 
  rts
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, __zp(4) unsigned int num)
memset: {

    // constants

    // variables

  .label dst = 3
  .label end = 5
  .label num = 5
  .label str = 3
    // [78] if(memset::num#2<=0) goto memset::@return -- vwuz1_le_0_then_la1 
  lda.z num
  bne !+
  lda.z num+1
  beq __breturn
!:
  // memset::@1
  // [79] memset::end#0 = (char *)memset::str#3 + memset::num#2 -- pbuz1=pbuz2_plus_vwuz1 
  clc
  lda.z end
  adc.z str
  sta.z end
  lda.z end+1
  adc.z str+1
  sta.z end+1
  // [80] memset::dst#4 = (char *)memset::str#3
  // [81] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [81] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [82] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
__breturn:
  // [83] return 
  rts
  // memset::@3
__b3:
  // [84] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [85] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = (>(SCREEN&$3fff)*4)|(>BITMAP)/4&$f

    // variables

  .label vx = $a
  .label vy = $c
  .label x = 8
  .label y = $d
    // [12] call bitmap_init
  // [34] phi from main to bitmap_init [phi:main->bitmap_init]
  jsr bitmap_init
  // [13] phi from main to main::@8 [phi:main->main::@8]
  // main::@8
  // [14] call bitmap_clear
  // [56] phi from main::@8 to bitmap_clear [phi:main::@8->bitmap_clear]
  jsr bitmap_clear
  // main::@9
  // [15] *D011 = VICII_BMM|VICII_DEN|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_BMM|VICII_DEN|VICII_RSEL|3
  sta D011
  // [16] phi from main::@9 to main::toD0181 [phi:main::@9->main::toD0181]
  // main::toD0181
  // main::@7
  // [17] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [18] call init_irq
  jsr init_irq
  // [19] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [19] phi main::vy#2 = 1 [phi:main::@7->main::@1#0] -- vbuz1=vbuc1 
  lda #1
  sta.z vy
  // [19] phi main::vx#2 = 1 [phi:main::@7->main::@1#1] -- vwuz1=vwuc1 
  sta.z vx
  lda #>1
  sta.z vx+1
  // [19] phi main::y#2 = 0 [phi:main::@7->main::@1#2] -- vbuz1=vbuc1 
  sta.z y
  // [19] phi main::x#2 = 0 [phi:main::@7->main::@1#3] -- vwuz1=vwuc1 
  sta.z x
  sta.z x+1
  // main::@1
  // main::@2
__b2:
  // [20] bitmap_plot::x#0 = main::x#2
  // [21] bitmap_plot::y#0 = main::y#2 -- vbuxx=vbuz1 
  ldx.z y
  // [22] call bitmap_plot
  jsr bitmap_plot
  // main::@10
  // [23] main::x#1 = main::x#2 + main::vx#2 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z x
  adc.z vx
  sta.z x
  lda.z x+1
  adc.z vx+1
  sta.z x+1
  // [24] main::y#1 = main::y#2 + main::vy#2 -- vbuz1=vbuz1_plus_vbuz2 
  lda.z y
  clc
  adc.z vy
  sta.z y
  // [25] if(main::x#1==$13f) goto main::@5 -- vwuz1_eq_vwuc1_then_la1 
  lda.z x
  cmp #<$13f
  bne !+
  lda.z x+1
  cmp #>$13f
  beq __b5
!:
  // main::@11
  // [26] if(main::x#1!=0) goto main::@3 -- vwuz1_neq_0_then_la1 
  lda.z x
  ora.z x+1
  bne __b3
  // main::@5
__b5:
  // [27] main::vx#1 = - main::vx#2 -- vwuz1=_neg_vwuz1 
  sec
  lda #0
  sbc.z vx
  sta.z vx
  lda #0
  sbc.z vx+1
  sta.z vx+1
  // [28] phi from main::@11 main::@5 to main::@3 [phi:main::@11/main::@5->main::@3]
  // [28] phi main::vx#6 = main::vx#2 [phi:main::@11/main::@5->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [29] if(main::y#1==$c7) goto main::@6 -- vbuz1_eq_vbuc1_then_la1 
  lda #$c7
  cmp.z y
  beq __b6
  // main::@12
  // [30] if(main::y#1!=0) goto main::@4 -- vbuz1_neq_0_then_la1 
  lda.z y
  bne __b4
  // main::@6
__b6:
  // [31] main::vy#1 = - main::vy#2 -- vbuz1=_neg_vbuz1 
  lda.z vy
  eor #$ff
  clc
  adc #1
  sta.z vy
  // [32] phi from main::@12 main::@6 to main::@4 [phi:main::@12/main::@6->main::@4]
  // [32] phi main::vy#8 = main::vy#2 [phi:main::@12/main::@6->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [33] plots_per_frame[frame_cnt] = ++ plots_per_frame[frame_cnt] -- pbuc1_derefidx_vbuz1=_inc_pbuc1_derefidx_vbuz1 
  ldx.z frame_cnt
  inc plots_per_frame,x
  // [19] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [19] phi main::vy#2 = main::vy#8 [phi:main::@4->main::@1#0] -- register_copy 
  // [19] phi main::vx#2 = main::vx#6 [phi:main::@4->main::@1#1] -- register_copy 
  // [19] phi main::y#2 = main::y#1 [phi:main::@4->main::@1#2] -- register_copy 
  // [19] phi main::x#2 = main::x#1 [phi:main::@4->main::@1#3] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // init_irq
// Setup the IRQ
// void init_irq()
init_irq: {

    // constants

    // variables

    // asm { sei  }
  sei
  // [62] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // Disable kernal & basic
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z PROCPORT_DDR
  // [63] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_IO
  sta.z PROCPORT
  // [64] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT) = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT
  // [65] *VICII_CONTROL1 = *VICII_CONTROL1 | $80 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Set raster line to $100
  lda #$80
  ora VICII_CONTROL1
  sta VICII_CONTROL1
  // [66] *RASTER = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta RASTER
  // [67] *IRQ_ENABLE = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  lda #IRQ_RASTER
  sta IRQ_ENABLE
  // [68] *HARDWARE_IRQ = &irq -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq
  sta HARDWARE_IRQ
  lda #>irq
  sta HARDWARE_IRQ+1
  // asm { cli  }
  cli
  // init_irq::@return
  // [70] return 
  rts
}

    // code segment
.segment Code
  // irq
// Interrupt Routine counting frames
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  sta rega+1
  // [5] *BG_COLOR = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta BG_COLOR
  // [6] if(0==frame_cnt) goto irq::@1 -- 0_eq_vbuz1_then_la1 
  lda.z frame_cnt
  beq __b1
  // irq::@2
  // [7] frame_cnt = ++ frame_cnt -- vbuz1=_inc_vbuz1 
  inc.z frame_cnt
  // irq::@1
__b1:
  // [8] *BG_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BG_COLOR
  // [9] *IRQ_STATUS = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Acknowledge the IRQ
  lda #IRQ_RASTER
  sta IRQ_STATUS
  // irq::@return
  // [10] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
rega:
  lda #0
  rti
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] frame_cnt = 1 -- vbuz1=vbuc1 
  lda #1
  sta.z frame_cnt
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [11] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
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
  plots_per_frame: .fill $100, 0

