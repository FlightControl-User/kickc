  // Commodore 64 PRG executable file
.file [name="c64dtv-8bppchunkystretch.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// C64DTV 8bpp charmode stretcher
/// @file
/// C64 DTV version 2 Registers and Constants
///
/// Sources
/// (J) https://www.c64-wiki.com/wiki/C64DTV_Programming_Guide
/// (H) http://dtvhacking.cbm8bit.com/dtv_wiki/images/d/d9/Dtv_registers_full.txt
  // Global constants and variables

    // constants
  /// $D011 Control Register #1 Bit#6: ECM Turn Extended Color Mode on/off
  .label VICII_ECM = $40
  /// $D011 Control Register #1  Bit#4: DEN Switch VIC-II output on/off
  .label VICII_DEN = $10
  /// $D011 Control Register #1  Bit#3: RSEL Switch betweem 25 or 24 visible rows
  ///          RSEL|  Display window height   | First line  | Last line
  ///          ----+--------------------------+-------------+----------
  ///            0 | 24 text lines/192 pixels |   55 ($37)  | 246 ($f6)
  ///            1 | 25 text lines/200 pixels |   51 ($33)  | 250 ($fa)
  .label VICII_RSEL = 8
  /// $D016 Control register #2 Bit#4: MCM Turn Multicolor Mode on/off
  .label VICII_MCM = $10
  /// $D016 Control register #2 Bit#3: CSEL Switch betweem 40 or 38 visible columns
  ///           CSEL|   Display window width   | First X coo. | Last X coo.
  ///           ----+--------------------------+--------------+------------
  ///             0 | 38 characters/304 pixels |   31 ($1f)   |  334 ($14e)
  ///             1 | 40 characters/320 pixels |   24 ($18)   |  343 ($157)
  .label VICII_CSEL = 8
  /// Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  /// RAM in 0xA000, 0xE000 I/O in 0xD000
  .label PROCPORT_RAM_IO = 5
  .label DTV_FEATURE_ENABLE = 1
  .label DTV_LINEAR = 1
  .label DTV_HIGHCOLOR = 4
  .label DTV_COLORRAM_OFF = $10
  .label DTV_BADLINE_OFF = $20
  .label DTV_CHUNKY = $40
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR = 2
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
  /// $D020 Border Color
  .label BORDER_COLOR = $d020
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
  /// $D016 Control register 2
  /// -  Bit#0-#2: XSCROLL Screen Soft Scroll Horizontal
  /// -  Bit#3: CSEL Switch betweem 40 or 38 visible columns
  ///           CSEL|   Display window width   | First X coo. | Last X coo.
  ///           ----+--------------------------+--------------+------------
  ///             0 | 38 characters/304 pixels |   31 ($1f)   |  334 ($14e)
  ///             1 | 40 characters/320 pixels |   24 ($18)   |  343 ($157)
  /// -  Bit#4: MCM Turn Multicolor Mode on/off
  /// -  Bit#5-#7: not used
  /// Initial Value: %00001000
  .label VICII_CONTROL2 = $d016
  /// $D018 VIC-II base addresses
  /// - Bit#0: not used
  /// - Bit#1-#3: CB Address Bits 11-13 of the Character Set (*2048)
  /// - Bit#4-#7: VM Address Bits 10-13 of the Screen RAM (*1024)
  /// Initial Value: %00010100
  .label VICII_MEMORY = $d018
  /// Processor port data direction register
  .label PROCPORT_DDR = 0
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The CIA#2: Serial bus, RS-232, VIC memory bank
  .label CIA2 = $dd00
  /// Feature enables or disables the extra C64 DTV features
  .label DTV_FEATURE = $d03f
  /// Controls the graphics modes of the C64 DTV
  .label DTV_CONTROL = $d03c
  /// Defines colors for the 16 first colors ($00-$0f)
  .label DTV_PALETTE = $d200
  /// Linear Graphics Plane B Counter Control
  .label DTV_PLANEB_START_LO = $d049
  .label DTV_PLANEB_START_MI = $d04a
  .label DTV_PLANEB_START_HI = $d04b
  .label DTV_PLANEB_STEP = $d04c
  .label DTV_PLANEB_MODULO_LO = $d047
  .label DTV_PLANEB_MODULO_HI = $d048
  // Plane with all pixels
  .label CHUNKY = $8000

    // variables

    // code segment
.segment Code
  // dtvSetCpuBankSegment1
// Set the memory pointed to by CPU BANK 1 SEGMENT ($4000-$7fff)
// This sets which actual memory is addressed when the CPU reads/writes to $4000-$7fff
// The actual memory addressed will be $4000*cpuSegmentIdx
// void dtvSetCpuBankSegment1(__register(A) char cpuBankIdx)
dtvSetCpuBankSegment1: {

    // constants
  // Move CPU BANK 1 SEGMENT ($4000-$7fff)
  .label cpuBank = $ff

    // variables

    // [55] *dtvSetCpuBankSegment1::cpuBank = dtvSetCpuBankSegment1::cpuBankIdx#3 -- _deref_pbuc1=vbuaa 
  sta.z cpuBank
  // asm { .byte$32,$dd lda$ff .byte$32,$00  }
  .byte $32, $dd
  lda.z $ff
  .byte $32, 0
  // dtvSetCpuBankSegment1::@return
  // [57] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // [1] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // Disable normal interrupt (prevent keyboard reading glitches and allows to hide basic/kernal)
  // Disable kernal & basic
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z PROCPORT_DDR
  // [2] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_IO
  sta.z PROCPORT
  // [3] call gfx_init_chunky
  // [34] phi from main to gfx_init_chunky [phi:main->gfx_init_chunky]
  jsr gfx_init_chunky
  // main::@6
  // [4] *DTV_FEATURE = DTV_FEATURE_ENABLE -- _deref_pbuc1=vbuc2 
  // Enable DTV extended modes
  lda #DTV_FEATURE_ENABLE
  sta DTV_FEATURE
  // [5] *DTV_CONTROL = DTV_HIGHCOLOR|DTV_LINEAR|DTV_COLORRAM_OFF|DTV_CHUNKY|DTV_BADLINE_OFF -- _deref_pbuc1=vbuc2 
  // 8BPP Pixel Cell Mode
  lda #DTV_HIGHCOLOR|DTV_LINEAR|DTV_COLORRAM_OFF|DTV_CHUNKY|DTV_BADLINE_OFF
  sta DTV_CONTROL
  // [6] *VICII_CONTROL1 = VICII_DEN|VICII_ECM|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_DEN|VICII_ECM|VICII_RSEL|3
  sta VICII_CONTROL1
  // [7] *VICII_CONTROL2 = VICII_MCM|VICII_CSEL -- _deref_pbuc1=vbuc2 
  lda #VICII_MCM|VICII_CSEL
  sta VICII_CONTROL2
  // [8] *DTV_PLANEB_START_LO = 0 -- _deref_pbuc1=vbuc2 
  // Plane B: CHUNKY
  lda #0
  sta DTV_PLANEB_START_LO
  // [9] *DTV_PLANEB_START_MI = byte1 CHUNKY -- _deref_pbuc1=vbuc2 
  lda #>CHUNKY
  sta DTV_PLANEB_START_MI
  // [10] *DTV_PLANEB_START_HI = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_PLANEB_START_HI
  // [11] *DTV_PLANEB_STEP = 8 -- _deref_pbuc1=vbuc2 
  lda #8
  sta DTV_PLANEB_STEP
  // [12] *DTV_PLANEB_MODULO_LO = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_PLANEB_MODULO_LO
  // [13] *DTV_PLANEB_MODULO_HI = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_PLANEB_MODULO_HI
  // [14] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR) = 3 -- _deref_pbuc1=vbuc2 
  // VIC Graphics Bank
  lda #3
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR
  // [15] *((char *)CIA2) = 3^(char)(unsigned int)CHUNKY/$4000 -- _deref_pbuc1=vbuc2 
  // Set VIC Bank bits to output - all others to input
  lda #3^CHUNKY/$4000
  sta CIA2
  // [16] *VICII_MEMORY = 0 -- _deref_pbuc1=vbuc2 
  // Set VIC Bank
  // VIC memory
  lda #0
  sta VICII_MEMORY
  // [17] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [17] phi main::j#2 = 0 [phi:main::@6->main::@1#0] -- vbuxx=vbuc1 
  tax
// DTV Palette - Grey Tones
  // [17] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [17] phi main::j#2 = main::j#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [18] DTV_PALETTE[main::j#2] = main::j#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta DTV_PALETTE,x
  // [19] main::j#1 = ++ main::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [20] if(main::j#1!=$10) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$10
  bne __b1
  // main::@2
__b2:
  // asm { ldx#$ff rff: cpxRASTER bnerff stabilize: nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop cpxRASTER beqeat+0 eat: inx cpx#$08 bnestabilize  }
  // Stabilize Raster
  ldx #$ff
rff:
  cpx RASTER
  bne rff
stabilize:
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  cpx RASTER
  beq eat+0
eat:
  inx
  cpx #8
  bne stabilize
  // [22] *VICII_CONTROL1 = VICII_DEN|VICII_ECM|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_DEN|VICII_ECM|VICII_RSEL|3
  sta VICII_CONTROL1
  // [23] *BORDER_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta BORDER_COLOR
  // main::@3
__b3:
  // [24] if(*RASTER!=$42) goto main::@3 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$42
  cmp RASTER
  bne __b3
  // main::@4
  // asm { nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop  }
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  // main::@5
__b5:
  // [26] main::rst#1 = *RASTER -- vbuxx=_deref_pbuc1 
  ldx RASTER
  // [27] main::$3 = main::rst#1 & 7 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #7
  // [28] main::$4 = VICII_DEN|VICII_ECM|VICII_RSEL | main::$3 -- vbuaa=vbuc1_bor_vbuaa 
  ora #VICII_DEN|VICII_ECM|VICII_RSEL
  // [29] *VICII_CONTROL1 = main::$4 -- _deref_pbuc1=vbuaa 
  sta VICII_CONTROL1
  // [30] main::$5 = main::rst#1 << 4 -- vbuaa=vbuxx_rol_4 
  txa
  asl
  asl
  asl
  asl
  // [31] *BORDER_COLOR = main::$5 -- _deref_pbuc1=vbuaa 
  sta BORDER_COLOR
  // asm { nop nop nop nop nop nop nop nop nop nop nop nop nop nop nop  }
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  nop
  // [33] if(main::rst#1!=$f2) goto main::@5 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$f2
  bne __b5
  jmp __b2
}

    // code segment
.segment Code
  // gfx_init_chunky
// Initialize Plane with 8bpp chunky
// void gfx_init_chunky()
gfx_init_chunky: {

    // constants

    // variables

  .label x = 2
  .label gfxb = 4
  .label y = 6
  .label gfx_init_chunky__5 = 7
    // [35] call dtvSetCpuBankSegment1
  // [54] phi from gfx_init_chunky to dtvSetCpuBankSegment1 [phi:gfx_init_chunky->dtvSetCpuBankSegment1]
  // [54] phi dtvSetCpuBankSegment1::cpuBankIdx#3 = (char)CHUNKY/$4000 [phi:gfx_init_chunky->dtvSetCpuBankSegment1#0] -- vbuaa=vbuc1 
  lda #CHUNKY/$4000
  jsr dtvSetCpuBankSegment1
  // [36] phi from gfx_init_chunky to gfx_init_chunky::@1 [phi:gfx_init_chunky->gfx_init_chunky::@1]
  // [36] phi gfx_init_chunky::gfxbCpuBank#7 = ++(char)CHUNKY/$4000 [phi:gfx_init_chunky->gfx_init_chunky::@1#0] -- vbuxx=vbuc1 
  ldx #($ff&CHUNKY/$4000)+1
  // [36] phi gfx_init_chunky::y#6 = 0 [phi:gfx_init_chunky->gfx_init_chunky::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [36] phi gfx_init_chunky::gfxb#5 = (char *) 16384 [phi:gfx_init_chunky->gfx_init_chunky::@1#2] -- pbuz1=pbuc1 
  lda #<$4000
  sta.z gfxb
  lda #>$4000
  sta.z gfxb+1
  // [36] phi from gfx_init_chunky::@5 to gfx_init_chunky::@1 [phi:gfx_init_chunky::@5->gfx_init_chunky::@1]
  // [36] phi gfx_init_chunky::gfxbCpuBank#7 = gfx_init_chunky::gfxbCpuBank#8 [phi:gfx_init_chunky::@5->gfx_init_chunky::@1#0] -- register_copy 
  // [36] phi gfx_init_chunky::y#6 = gfx_init_chunky::y#1 [phi:gfx_init_chunky::@5->gfx_init_chunky::@1#1] -- register_copy 
  // [36] phi gfx_init_chunky::gfxb#5 = gfx_init_chunky::gfxb#1 [phi:gfx_init_chunky::@5->gfx_init_chunky::@1#2] -- register_copy 
  // gfx_init_chunky::@1
__b1:
  // [37] phi from gfx_init_chunky::@1 to gfx_init_chunky::@2 [phi:gfx_init_chunky::@1->gfx_init_chunky::@2]
  // [37] phi gfx_init_chunky::gfxbCpuBank#4 = gfx_init_chunky::gfxbCpuBank#7 [phi:gfx_init_chunky::@1->gfx_init_chunky::@2#0] -- register_copy 
  // [37] phi gfx_init_chunky::x#2 = 0 [phi:gfx_init_chunky::@1->gfx_init_chunky::@2#1] -- vwuz1=vwuc1 
  lda #<0
  sta.z x
  sta.z x+1
  // [37] phi gfx_init_chunky::gfxb#3 = gfx_init_chunky::gfxb#5 [phi:gfx_init_chunky::@1->gfx_init_chunky::@2#2] -- register_copy 
  // [37] phi from gfx_init_chunky::@3 to gfx_init_chunky::@2 [phi:gfx_init_chunky::@3->gfx_init_chunky::@2]
  // [37] phi gfx_init_chunky::gfxbCpuBank#4 = gfx_init_chunky::gfxbCpuBank#8 [phi:gfx_init_chunky::@3->gfx_init_chunky::@2#0] -- register_copy 
  // [37] phi gfx_init_chunky::x#2 = gfx_init_chunky::x#1 [phi:gfx_init_chunky::@3->gfx_init_chunky::@2#1] -- register_copy 
  // [37] phi gfx_init_chunky::gfxb#3 = gfx_init_chunky::gfxb#1 [phi:gfx_init_chunky::@3->gfx_init_chunky::@2#2] -- register_copy 
  // gfx_init_chunky::@2
__b2:
  // [38] if(gfx_init_chunky::gfxb#3!=$8000) goto gfx_init_chunky::@3 -- pbuz1_neq_vwuc1_then_la1 
  lda.z gfxb+1
  cmp #>$8000
  bne __b3
  lda.z gfxb
  cmp #<$8000
  bne __b3
  // gfx_init_chunky::@4
  // [39] dtvSetCpuBankSegment1::cpuBankIdx#1 = gfx_init_chunky::gfxbCpuBank#4 -- vbuaa=vbuxx 
  txa
  // [40] call dtvSetCpuBankSegment1
  // [54] phi from gfx_init_chunky::@4 to dtvSetCpuBankSegment1 [phi:gfx_init_chunky::@4->dtvSetCpuBankSegment1]
  // [54] phi dtvSetCpuBankSegment1::cpuBankIdx#3 = dtvSetCpuBankSegment1::cpuBankIdx#1 [phi:gfx_init_chunky::@4->dtvSetCpuBankSegment1#0] -- register_copy 
  jsr dtvSetCpuBankSegment1
  // gfx_init_chunky::@7
  // [41] gfx_init_chunky::gfxbCpuBank#2 = ++ gfx_init_chunky::gfxbCpuBank#4 -- vbuxx=_inc_vbuxx 
  inx
  // [42] phi from gfx_init_chunky::@7 to gfx_init_chunky::@3 [phi:gfx_init_chunky::@7->gfx_init_chunky::@3]
  // [42] phi gfx_init_chunky::gfxbCpuBank#8 = gfx_init_chunky::gfxbCpuBank#2 [phi:gfx_init_chunky::@7->gfx_init_chunky::@3#0] -- register_copy 
  // [42] phi gfx_init_chunky::gfxb#4 = (char *) 16384 [phi:gfx_init_chunky::@7->gfx_init_chunky::@3#1] -- pbuz1=pbuc1 
  lda #<$4000
  sta.z gfxb
  lda #>$4000
  sta.z gfxb+1
  // [42] phi from gfx_init_chunky::@2 to gfx_init_chunky::@3 [phi:gfx_init_chunky::@2->gfx_init_chunky::@3]
  // [42] phi gfx_init_chunky::gfxbCpuBank#8 = gfx_init_chunky::gfxbCpuBank#4 [phi:gfx_init_chunky::@2->gfx_init_chunky::@3#0] -- register_copy 
  // [42] phi gfx_init_chunky::gfxb#4 = gfx_init_chunky::gfxb#3 [phi:gfx_init_chunky::@2->gfx_init_chunky::@3#1] -- register_copy 
  // gfx_init_chunky::@3
__b3:
  // [43] gfx_init_chunky::$5 = gfx_init_chunky::x#2 + gfx_init_chunky::y#6 -- vwuz1=vwuz2_plus_vbuz3 
  lda.z y
  clc
  adc.z x
  sta.z gfx_init_chunky__5
  lda #0
  adc.z x+1
  sta.z gfx_init_chunky__5+1
  // [44] gfx_init_chunky::c#0 = (char)gfx_init_chunky::$5 -- vbuaa=_byte_vwuz1 
  lda.z gfx_init_chunky__5
  // [45] *gfx_init_chunky::gfxb#4 = gfx_init_chunky::c#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (gfxb),y
  // [46] gfx_init_chunky::gfxb#1 = ++ gfx_init_chunky::gfxb#4 -- pbuz1=_inc_pbuz1 
  inc.z gfxb
  bne !+
  inc.z gfxb+1
!:
  // [47] gfx_init_chunky::x#1 = ++ gfx_init_chunky::x#2 -- vwuz1=_inc_vwuz1 
  inc.z x
  bne !+
  inc.z x+1
!:
  // [48] if(gfx_init_chunky::x#1!=$140) goto gfx_init_chunky::@2 -- vwuz1_neq_vwuc1_then_la1 
  lda.z x+1
  cmp #>$140
  bne __b2
  lda.z x
  cmp #<$140
  bne __b2
  // gfx_init_chunky::@5
  // [49] gfx_init_chunky::y#1 = ++ gfx_init_chunky::y#6 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [50] if(gfx_init_chunky::y#1!=$33) goto gfx_init_chunky::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$33
  cmp.z y
  bne __b1
  // [51] phi from gfx_init_chunky::@5 to gfx_init_chunky::@6 [phi:gfx_init_chunky::@5->gfx_init_chunky::@6]
  // gfx_init_chunky::@6
  // [52] call dtvSetCpuBankSegment1
// Reset CPU BANK segment to $4000
  // [54] phi from gfx_init_chunky::@6 to dtvSetCpuBankSegment1 [phi:gfx_init_chunky::@6->dtvSetCpuBankSegment1]
  // [54] phi dtvSetCpuBankSegment1::cpuBankIdx#3 = (char)$4000/$4000 [phi:gfx_init_chunky::@6->dtvSetCpuBankSegment1#0] -- vbuaa=vbuc1 
  lda #$4000/$4000
  jsr dtvSetCpuBankSegment1
  // gfx_init_chunky::@return
  // [53] return 
  rts
}

    // File Data Internal or Ignore

