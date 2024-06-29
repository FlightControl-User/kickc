  // Commodore 64 PRG executable file
.file [name="c64dtv-8bppcharstretch.prg", type="prg", segments="Program"]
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
  /// RAM in 0xA000, 0xE000 CHAR ROM in 0xD000
  .label PROCPORT_RAM_CHARROM = 1
  .label DTV_FEATURE_ENABLE = 1
  .label DTV_LINEAR = 1
  .label DTV_HIGHCOLOR = 4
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
  /// The address of the CHARGEN character set
  .label CHARGEN = $d000
  /// The CIA#2: Serial bus, RS-232, VIC memory bank
  .label CIA2 = $dd00
  /// Feature enables or disables the extra C64 DTV features
  .label DTV_FEATURE = $d03f
  /// Controls the graphics modes of the C64 DTV
  .label DTV_CONTROL = $d03c
  /// Defines colors for the 16 first colors ($00-$0f)
  .label DTV_PALETTE = $d200
  /// Linear Graphics Plane A Counter Control
  .label DTV_PLANEA_START_LO = $d03a
  .label DTV_PLANEA_START_MI = $d03b
  .label DTV_PLANEA_START_HI = $d045
  .label DTV_PLANEA_STEP = $d046
  .label DTV_PLANEA_MODULO_LO = $d038
  .label DTV_PLANEA_MODULO_HI = $d039
  /// Linear Graphics Plane B Counter Control
  .label DTV_PLANEB_START_LO = $d049
  .label DTV_PLANEB_START_MI = $d04a
  .label DTV_PLANEB_START_HI = $d04b
  .label DTV_PLANEB_STEP = $d04c
  .label DTV_PLANEB_MODULO_LO = $d047
  .label DTV_PLANEB_MODULO_HI = $d048
  // Plane with the screen
  .label SCREEN = $7c00
  // Plane with all pixels
  .label CHARSET8 = $8000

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

    // [85] *dtvSetCpuBankSegment1::cpuBank = dtvSetCpuBankSegment1::cpuBankIdx#2 -- _deref_pbuc1=vbuaa 
  sta.z cpuBank
  // asm { .byte$32,$dd lda$ff .byte$32,$00  }
  .byte $32, $dd
  lda.z $ff
  .byte $32, 0
  // dtvSetCpuBankSegment1::@return
  // [87] return 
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
  // [3] call gfx_init
  // [40] phi from main to gfx_init [phi:main->gfx_init]
  jsr gfx_init
  // main::@6
  // [4] *DTV_FEATURE = DTV_FEATURE_ENABLE -- _deref_pbuc1=vbuc2 
  // Enable DTV extended modes
  lda #DTV_FEATURE_ENABLE
  sta DTV_FEATURE
  // [5] *DTV_CONTROL = DTV_HIGHCOLOR|DTV_LINEAR|DTV_CHUNKY|DTV_BADLINE_OFF -- _deref_pbuc1=vbuc2 
  // 8BPP Pixel Cell Mode
  lda #DTV_HIGHCOLOR|DTV_LINEAR|DTV_CHUNKY|DTV_BADLINE_OFF
  sta DTV_CONTROL
  // [6] *VICII_CONTROL1 = VICII_DEN|VICII_ECM|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_DEN|VICII_ECM|VICII_RSEL|3
  sta VICII_CONTROL1
  // [7] *VICII_CONTROL2 = VICII_MCM|VICII_CSEL -- _deref_pbuc1=vbuc2 
  lda #VICII_MCM|VICII_CSEL
  sta VICII_CONTROL2
  // [8] *DTV_PLANEA_START_LO = 0 -- _deref_pbuc1=vbuc2 
  // Plane A: SCREEN
  lda #0
  sta DTV_PLANEA_START_LO
  // [9] *DTV_PLANEA_START_MI = byte1 SCREEN -- _deref_pbuc1=vbuc2 
  lda #>SCREEN
  sta DTV_PLANEA_START_MI
  // [10] *DTV_PLANEA_START_HI = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_PLANEA_START_HI
  // [11] *DTV_PLANEA_STEP = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta DTV_PLANEA_STEP
  // [12] *DTV_PLANEA_MODULO_LO = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_PLANEA_MODULO_LO
  // [13] *DTV_PLANEA_MODULO_HI = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_PLANEA_MODULO_HI
  // [14] *DTV_PLANEB_START_LO = 0 -- _deref_pbuc1=vbuc2 
  // Plane B: CHARSET8
  sta DTV_PLANEB_START_LO
  // [15] *DTV_PLANEB_START_MI = byte1 CHARSET8 -- _deref_pbuc1=vbuc2 
  lda #>CHARSET8
  sta DTV_PLANEB_START_MI
  // [16] *DTV_PLANEB_START_HI = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_PLANEB_START_HI
  // [17] *DTV_PLANEB_STEP = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_PLANEB_STEP
  // [18] *DTV_PLANEB_MODULO_LO = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_PLANEB_MODULO_LO
  // [19] *DTV_PLANEB_MODULO_HI = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_PLANEB_MODULO_HI
  // [20] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR) = 3 -- _deref_pbuc1=vbuc2 
  // VIC Graphics Bank
  lda #3
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR
  // [21] *((char *)CIA2) = 3^(char)(unsigned int)SCREEN/$4000 -- _deref_pbuc1=vbuc2 
  // Set VIC Bank bits to output - all others to input
  lda #3^SCREEN/$4000
  sta CIA2
  // [22] *VICII_MEMORY = (char)(unsigned int)SCREEN&$3fff/$40|byte1 (unsigned int)SCREEN&$3fff/4 -- _deref_pbuc1=vbuc2 
  // Set VIC Bank
  // VIC memory
  lda #(SCREEN&$3fff)/$40|(>SCREEN&$3fff)/4
  sta VICII_MEMORY
  // [23] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [23] phi main::j#2 = 0 [phi:main::@6->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// DTV Palette - Grey Tones
  // [23] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [23] phi main::j#2 = main::j#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [24] DTV_PALETTE[main::j#2] = main::j#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta DTV_PALETTE,x
  // [25] main::j#1 = ++ main::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [26] if(main::j#1!=$10) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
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
  // [28] *VICII_CONTROL1 = VICII_DEN|VICII_ECM|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_DEN|VICII_ECM|VICII_RSEL|3
  sta VICII_CONTROL1
  // [29] *BORDER_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta BORDER_COLOR
  // main::@3
__b3:
  // [30] if(*RASTER!=$42) goto main::@3 -- _deref_pbuc1_neq_vbuc2_then_la1 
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
  // [32] main::rst#1 = *RASTER -- vbuxx=_deref_pbuc1 
  ldx RASTER
  // [33] main::$3 = main::rst#1 & 7 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #7
  // [34] main::$4 = VICII_DEN|VICII_ECM|VICII_RSEL | main::$3 -- vbuaa=vbuc1_bor_vbuaa 
  ora #VICII_DEN|VICII_ECM|VICII_RSEL
  // [35] *VICII_CONTROL1 = main::$4 -- _deref_pbuc1=vbuaa 
  sta VICII_CONTROL1
  // [36] main::$5 = main::rst#1 << 4 -- vbuaa=vbuxx_rol_4 
  txa
  asl
  asl
  asl
  asl
  // [37] *BORDER_COLOR = main::$5 -- _deref_pbuc1=vbuaa 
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
  // [39] if(main::rst#1!=$f2) goto main::@5 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$f2
  bne __b5
  jmp __b2
}

    // code segment
.segment Code
  // gfx_init
// Initialize the different graphics in the memory
// void gfx_init()
gfx_init: {

    // constants

    // variables

    // [41] call gfx_init_screen0
  // [45] phi from gfx_init to gfx_init_screen0 [phi:gfx_init->gfx_init_screen0]
  jsr gfx_init_screen0
  // [42] phi from gfx_init to gfx_init::@1 [phi:gfx_init->gfx_init::@1]
  // gfx_init::@1
  // [43] call gfx_init_plane_charset8
  // [59] phi from gfx_init::@1 to gfx_init_plane_charset8 [phi:gfx_init::@1->gfx_init_plane_charset8]
  jsr gfx_init_plane_charset8
  // gfx_init::@return
  // [44] return 
  rts
}

    // code segment
.segment Code
  // gfx_init_screen0
// Initialize VIC screen 0 ( value is %yyyyxxxx where yyyy is ypos and xxxx is xpos)
// void gfx_init_screen0()
gfx_init_screen0: {

    // constants

    // variables

  .label ch = 2
  .label cy = 4
  .label gfx_init_screen0__1 = 5
    // [46] phi from gfx_init_screen0 to gfx_init_screen0::@1 [phi:gfx_init_screen0->gfx_init_screen0::@1]
  // [46] phi gfx_init_screen0::ch#3 = SCREEN [phi:gfx_init_screen0->gfx_init_screen0::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z ch
  lda #>SCREEN
  sta.z ch+1
  // [46] phi gfx_init_screen0::cy#4 = 0 [phi:gfx_init_screen0->gfx_init_screen0::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z cy
  // [46] phi from gfx_init_screen0::@3 to gfx_init_screen0::@1 [phi:gfx_init_screen0::@3->gfx_init_screen0::@1]
  // [46] phi gfx_init_screen0::ch#3 = gfx_init_screen0::ch#1 [phi:gfx_init_screen0::@3->gfx_init_screen0::@1#0] -- register_copy 
  // [46] phi gfx_init_screen0::cy#4 = gfx_init_screen0::cy#1 [phi:gfx_init_screen0::@3->gfx_init_screen0::@1#1] -- register_copy 
  // gfx_init_screen0::@1
__b1:
  // [47] phi from gfx_init_screen0::@1 to gfx_init_screen0::@2 [phi:gfx_init_screen0::@1->gfx_init_screen0::@2]
  // [47] phi gfx_init_screen0::ch#2 = gfx_init_screen0::ch#3 [phi:gfx_init_screen0::@1->gfx_init_screen0::@2#0] -- register_copy 
  // [47] phi gfx_init_screen0::cx#2 = 0 [phi:gfx_init_screen0::@1->gfx_init_screen0::@2#1] -- vbuxx=vbuc1 
  ldx #0
  // [47] phi from gfx_init_screen0::@2 to gfx_init_screen0::@2 [phi:gfx_init_screen0::@2->gfx_init_screen0::@2]
  // [47] phi gfx_init_screen0::ch#2 = gfx_init_screen0::ch#1 [phi:gfx_init_screen0::@2->gfx_init_screen0::@2#0] -- register_copy 
  // [47] phi gfx_init_screen0::cx#2 = gfx_init_screen0::cx#1 [phi:gfx_init_screen0::@2->gfx_init_screen0::@2#1] -- register_copy 
  // gfx_init_screen0::@2
__b2:
  // [48] gfx_init_screen0::$0 = gfx_init_screen0::cy#4 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z cy
  // [49] gfx_init_screen0::$1 = gfx_init_screen0::$0 << 4 -- vbuz1=vbuaa_rol_4 
  asl
  asl
  asl
  asl
  sta.z gfx_init_screen0__1
  // [50] gfx_init_screen0::$2 = gfx_init_screen0::cx#2 & $f -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$f
  // [51] gfx_init_screen0::$3 = gfx_init_screen0::$1 | gfx_init_screen0::$2 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z gfx_init_screen0__1
  // [52] *gfx_init_screen0::ch#2 = gfx_init_screen0::$3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (ch),y
  // [53] gfx_init_screen0::ch#1 = ++ gfx_init_screen0::ch#2 -- pbuz1=_inc_pbuz1 
  inc.z ch
  bne !+
  inc.z ch+1
!:
  // [54] gfx_init_screen0::cx#1 = ++ gfx_init_screen0::cx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [55] if(gfx_init_screen0::cx#1!=$28) goto gfx_init_screen0::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b2
  // gfx_init_screen0::@3
  // [56] gfx_init_screen0::cy#1 = ++ gfx_init_screen0::cy#4 -- vbuz1=_inc_vbuz1 
  inc.z cy
  // [57] if(gfx_init_screen0::cy#1!=$19) goto gfx_init_screen0::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z cy
  bne __b1
  // gfx_init_screen0::@return
  // [58] return 
  rts
}

    // code segment
.segment Code
  // gfx_init_plane_charset8
// Initialize Plane with 8bpp charset
// void gfx_init_plane_charset8()
gfx_init_plane_charset8: {

    // constants
  // 8bpp cells for Plane B (charset) - ROM charset with 256 colors
  .const gfxbCpuBank = $ff&CHARSET8/$4000

    // variables

  .label bits = 6
  .label ch = 4
  .label chargen = 2
  .label col = 7
  .label cr = 5
  .label gfxa = 8
    // [60] call dtvSetCpuBankSegment1
  // [84] phi from gfx_init_plane_charset8 to dtvSetCpuBankSegment1 [phi:gfx_init_plane_charset8->dtvSetCpuBankSegment1]
  // [84] phi dtvSetCpuBankSegment1::cpuBankIdx#2 = gfx_init_plane_charset8::gfxbCpuBank#0 [phi:gfx_init_plane_charset8->dtvSetCpuBankSegment1#0] -- vbuaa=vbuc1 
  lda #gfxbCpuBank
  jsr dtvSetCpuBankSegment1
  // gfx_init_plane_charset8::@9
  // [61] *PROCPORT = PROCPORT_RAM_CHARROM -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_CHARROM
  sta.z PROCPORT
  // [62] phi from gfx_init_plane_charset8::@9 to gfx_init_plane_charset8::@1 [phi:gfx_init_plane_charset8::@9->gfx_init_plane_charset8::@1]
  // [62] phi gfx_init_plane_charset8::ch#8 = 0 [phi:gfx_init_plane_charset8::@9->gfx_init_plane_charset8::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z ch
  // [62] phi gfx_init_plane_charset8::col#6 = 0 [phi:gfx_init_plane_charset8::@9->gfx_init_plane_charset8::@1#1] -- vbuz1=vbuc1 
  sta.z col
  // [62] phi gfx_init_plane_charset8::gfxa#6 = (char *) 16384 [phi:gfx_init_plane_charset8::@9->gfx_init_plane_charset8::@1#2] -- pbuz1=pbuc1 
  lda #<$4000
  sta.z gfxa
  lda #>$4000
  sta.z gfxa+1
  // [62] phi gfx_init_plane_charset8::chargen#3 = CHARGEN+1 [phi:gfx_init_plane_charset8::@9->gfx_init_plane_charset8::@1#3] -- pbuz1=pbuc1 
  lda #<CHARGEN+1
  sta.z chargen
  lda #>CHARGEN+1
  sta.z chargen+1
  // [62] phi from gfx_init_plane_charset8::@7 to gfx_init_plane_charset8::@1 [phi:gfx_init_plane_charset8::@7->gfx_init_plane_charset8::@1]
  // [62] phi gfx_init_plane_charset8::ch#8 = gfx_init_plane_charset8::ch#1 [phi:gfx_init_plane_charset8::@7->gfx_init_plane_charset8::@1#0] -- register_copy 
  // [62] phi gfx_init_plane_charset8::col#6 = gfx_init_plane_charset8::col#1 [phi:gfx_init_plane_charset8::@7->gfx_init_plane_charset8::@1#1] -- register_copy 
  // [62] phi gfx_init_plane_charset8::gfxa#6 = gfx_init_plane_charset8::gfxa#1 [phi:gfx_init_plane_charset8::@7->gfx_init_plane_charset8::@1#2] -- register_copy 
  // [62] phi gfx_init_plane_charset8::chargen#3 = gfx_init_plane_charset8::chargen#1 [phi:gfx_init_plane_charset8::@7->gfx_init_plane_charset8::@1#3] -- register_copy 
  // gfx_init_plane_charset8::@1
__b1:
  // [63] phi from gfx_init_plane_charset8::@1 to gfx_init_plane_charset8::@2 [phi:gfx_init_plane_charset8::@1->gfx_init_plane_charset8::@2]
  // [63] phi gfx_init_plane_charset8::cr#6 = 0 [phi:gfx_init_plane_charset8::@1->gfx_init_plane_charset8::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z cr
  // [63] phi gfx_init_plane_charset8::col#5 = gfx_init_plane_charset8::col#6 [phi:gfx_init_plane_charset8::@1->gfx_init_plane_charset8::@2#1] -- register_copy 
  // [63] phi gfx_init_plane_charset8::gfxa#5 = gfx_init_plane_charset8::gfxa#6 [phi:gfx_init_plane_charset8::@1->gfx_init_plane_charset8::@2#2] -- register_copy 
  // [63] phi gfx_init_plane_charset8::chargen#2 = gfx_init_plane_charset8::chargen#3 [phi:gfx_init_plane_charset8::@1->gfx_init_plane_charset8::@2#3] -- register_copy 
  // [63] phi from gfx_init_plane_charset8::@6 to gfx_init_plane_charset8::@2 [phi:gfx_init_plane_charset8::@6->gfx_init_plane_charset8::@2]
  // [63] phi gfx_init_plane_charset8::cr#6 = gfx_init_plane_charset8::cr#1 [phi:gfx_init_plane_charset8::@6->gfx_init_plane_charset8::@2#0] -- register_copy 
  // [63] phi gfx_init_plane_charset8::col#5 = gfx_init_plane_charset8::col#1 [phi:gfx_init_plane_charset8::@6->gfx_init_plane_charset8::@2#1] -- register_copy 
  // [63] phi gfx_init_plane_charset8::gfxa#5 = gfx_init_plane_charset8::gfxa#1 [phi:gfx_init_plane_charset8::@6->gfx_init_plane_charset8::@2#2] -- register_copy 
  // [63] phi gfx_init_plane_charset8::chargen#2 = gfx_init_plane_charset8::chargen#1 [phi:gfx_init_plane_charset8::@6->gfx_init_plane_charset8::@2#3] -- register_copy 
  // gfx_init_plane_charset8::@2
__b2:
  // [64] gfx_init_plane_charset8::bits#0 = *gfx_init_plane_charset8::chargen#2 -- vbuz1=_deref_pbuz2 
  ldy #0
  lda (chargen),y
  sta.z bits
  // [65] gfx_init_plane_charset8::chargen#1 = ++ gfx_init_plane_charset8::chargen#2 -- pbuz1=_inc_pbuz1 
  inc.z chargen
  bne !+
  inc.z chargen+1
!:
  // [66] phi from gfx_init_plane_charset8::@2 to gfx_init_plane_charset8::@3 [phi:gfx_init_plane_charset8::@2->gfx_init_plane_charset8::@3]
  // [66] phi gfx_init_plane_charset8::cp#2 = 0 [phi:gfx_init_plane_charset8::@2->gfx_init_plane_charset8::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // [66] phi gfx_init_plane_charset8::col#2 = gfx_init_plane_charset8::col#5 [phi:gfx_init_plane_charset8::@2->gfx_init_plane_charset8::@3#1] -- register_copy 
  // [66] phi gfx_init_plane_charset8::gfxa#2 = gfx_init_plane_charset8::gfxa#5 [phi:gfx_init_plane_charset8::@2->gfx_init_plane_charset8::@3#2] -- register_copy 
  // [66] phi gfx_init_plane_charset8::bits#2 = gfx_init_plane_charset8::bits#0 [phi:gfx_init_plane_charset8::@2->gfx_init_plane_charset8::@3#3] -- register_copy 
  // [66] phi from gfx_init_plane_charset8::@4 to gfx_init_plane_charset8::@3 [phi:gfx_init_plane_charset8::@4->gfx_init_plane_charset8::@3]
  // [66] phi gfx_init_plane_charset8::cp#2 = gfx_init_plane_charset8::cp#1 [phi:gfx_init_plane_charset8::@4->gfx_init_plane_charset8::@3#0] -- register_copy 
  // [66] phi gfx_init_plane_charset8::col#2 = gfx_init_plane_charset8::col#1 [phi:gfx_init_plane_charset8::@4->gfx_init_plane_charset8::@3#1] -- register_copy 
  // [66] phi gfx_init_plane_charset8::gfxa#2 = gfx_init_plane_charset8::gfxa#1 [phi:gfx_init_plane_charset8::@4->gfx_init_plane_charset8::@3#2] -- register_copy 
  // [66] phi gfx_init_plane_charset8::bits#2 = gfx_init_plane_charset8::bits#1 [phi:gfx_init_plane_charset8::@4->gfx_init_plane_charset8::@3#3] -- register_copy 
  // gfx_init_plane_charset8::@3
__b3:
  // [67] gfx_init_plane_charset8::$2 = gfx_init_plane_charset8::bits#2 & $80 -- vbuaa=vbuz1_band_vbuc1 
  lda #$80
  and.z bits
  // [68] if(gfx_init_plane_charset8::$2==0) goto gfx_init_plane_charset8::@4 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b5
  // gfx_init_plane_charset8::@5
  // [69] gfx_init_plane_charset8::c#3 = gfx_init_plane_charset8::col#2 -- vbuaa=vbuz1 
  lda.z col
  // [70] phi from gfx_init_plane_charset8::@5 to gfx_init_plane_charset8::@4 [phi:gfx_init_plane_charset8::@5->gfx_init_plane_charset8::@4]
  // [70] phi gfx_init_plane_charset8::c#2 = gfx_init_plane_charset8::c#3 [phi:gfx_init_plane_charset8::@5->gfx_init_plane_charset8::@4#0] -- register_copy 
  jmp __b4
  // [70] phi from gfx_init_plane_charset8::@3 to gfx_init_plane_charset8::@4 [phi:gfx_init_plane_charset8::@3->gfx_init_plane_charset8::@4]
__b5:
  // [70] phi gfx_init_plane_charset8::c#2 = 0 [phi:gfx_init_plane_charset8::@3->gfx_init_plane_charset8::@4#0] -- vbuaa=vbuc1 
  lda #0
  // gfx_init_plane_charset8::@4
__b4:
  // [71] *gfx_init_plane_charset8::gfxa#2 = gfx_init_plane_charset8::c#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (gfxa),y
  // [72] gfx_init_plane_charset8::gfxa#1 = ++ gfx_init_plane_charset8::gfxa#2 -- pbuz1=_inc_pbuz1 
  inc.z gfxa
  bne !+
  inc.z gfxa+1
!:
  // [73] gfx_init_plane_charset8::bits#1 = gfx_init_plane_charset8::bits#2 << 1 -- vbuz1=vbuz1_rol_1 
  asl.z bits
  // [74] gfx_init_plane_charset8::col#1 = ++ gfx_init_plane_charset8::col#2 -- vbuz1=_inc_vbuz1 
  inc.z col
  // [75] gfx_init_plane_charset8::cp#1 = ++ gfx_init_plane_charset8::cp#2 -- vbuxx=_inc_vbuxx 
  inx
  // [76] if(gfx_init_plane_charset8::cp#1!=8) goto gfx_init_plane_charset8::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b3
  // gfx_init_plane_charset8::@6
  // [77] gfx_init_plane_charset8::cr#1 = ++ gfx_init_plane_charset8::cr#6 -- vbuz1=_inc_vbuz1 
  inc.z cr
  // [78] if(gfx_init_plane_charset8::cr#1!=8) goto gfx_init_plane_charset8::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z cr
  bne __b2
  // gfx_init_plane_charset8::@7
  // [79] gfx_init_plane_charset8::ch#1 = ++ gfx_init_plane_charset8::ch#8 -- vbuz1=_inc_vbuz1 
  inc.z ch
  // [80] if(gfx_init_plane_charset8::ch#1!=0) goto gfx_init_plane_charset8::@1 -- vbuz1_neq_0_then_la1 
  lda.z ch
  bne __b1
  // gfx_init_plane_charset8::@8
  // [81] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_IO
  sta.z PROCPORT
  // [82] call dtvSetCpuBankSegment1
// Reset CPU BANK segment to $4000
  // [84] phi from gfx_init_plane_charset8::@8 to dtvSetCpuBankSegment1 [phi:gfx_init_plane_charset8::@8->dtvSetCpuBankSegment1]
  // [84] phi dtvSetCpuBankSegment1::cpuBankIdx#2 = (char)$4000/$4000 [phi:gfx_init_plane_charset8::@8->dtvSetCpuBankSegment1#0] -- vbuaa=vbuc1 
  lda #$4000/$4000
  jsr dtvSetCpuBankSegment1
  // gfx_init_plane_charset8::@return
  // [83] return 
  rts
}

    // File Data Internal or Ignore

