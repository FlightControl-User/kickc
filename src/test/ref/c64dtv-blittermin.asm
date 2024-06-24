  // Commodore 64 PRG executable file
.file [name="c64dtv-blittermin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// C64 DTV version 2 Registers and Constants
///
/// Sources
/// (J) https://www.c64-wiki.com/wiki/C64DTV_Programming_Guide
/// (H) http://dtvhacking.cbm8bit.com/dtv_wiki/images/d/d9/Dtv_registers_full.txt
  // Global constants and variables

    // constants
  .label DTV_FEATURE_ENABLE = 1
  /// Bit[0] Force Start Strobe when set
  .label DTV_BLIT_FORCE_START = 1
  /// Bit[1] Source A Direction Positive when set
  .label DTV_BLIT_SRCA_FWD = 2
  /// Bit[2] Source B Direction Positive when set
  .label DTV_BLIT_SRCB_FWD = 4
  /// Bit[3] Destination Direction Positive when set
  .label DTV_BLIT_DEST_FWD = 8
  /// No transparancy
  /// Bit[2]==Bit[1]==0: write in any case
  .label DTV_BLIT_TRANSPARANCY_NONE = 0
  .label DTV_BLIT_ADD = $30
  /// Bit[0] Clear Blitter IRQ
  .label DTV_BLIT_CLEAR_IRQ = 1
  /// Bit[3] Destination Continue
  .label DTV_BLIT_DEST_CONT = 8
  /// Bit[0] Busy when set (When reading)
  .label DTV_BLIT_STATUS_BUSY = 1
  .label SRCA_LEN = 9
  /// Feature enables or disables the extra C64 DTV features
  .label DTV_FEATURE = $d03f
  /// Blitter Source A Start
  .label DTV_BLITTER_SRCA_LO = $d320
  .label DTV_BLITTER_SRCA_MI = $d321
  .label DTV_BLITTER_SRCA_HI = $d322
  /// Blitter Source A Modulo
  .label DTV_BLITTER_SRCA_MOD_LO = $d323
  .label DTV_BLITTER_SRCA_MOD_HI = $d324
  /// Blitter Source A Line Length
  .label DTV_BLITTER_SRCA_LIN_LO = $d325
  .label DTV_BLITTER_SRCA_LIN_HI = $d326
  /// Blitter Source A Step ([7:4] integral part, [3:0] fractional part)
  .label DTV_BLITTER_SRCA_STEP = $d327
  /// Blitter Source B Start
  .label DTV_BLITTER_SRCB_LO = $d328
  .label DTV_BLITTER_SRCB_MI = $d329
  .label DTV_BLITTER_SRCB_HI = $d32a
  /// Blitter Source B Modulo
  .label DTV_BLITTER_SRCB_MOD_LO = $d32b
  .label DTV_BLITTER_SRCB_MOD_HI = $d32c
  /// Blitter Source B Line Length
  .label DTV_BLITTER_SRCB_LIN_LO = $d32d
  .label DTV_BLITTER_SRCB_LIN_HI = $d32e
  /// Blitter Source B Step ([7:4] integral part, [3:0] fractional part)
  .label DTV_BLITTER_SRCB_STEP = $d32f
  /// Blitter Destination Start
  .label DTV_BLITTER_DEST_LO = $d330
  .label DTV_BLITTER_DEST_MI = $d331
  .label DTV_BLITTER_DEST_HI = $d332
  /// Blitter Source B Modulo
  .label DTV_BLITTER_DEST_MOD_LO = $d333
  .label DTV_BLITTER_DEST_MOD_HI = $d334
  /// Blitter Source B Line Length
  .label DTV_BLITTER_DEST_LIN_LO = $d335
  .label DTV_BLITTER_DEST_LIN_HI = $d336
  /// Blitter Source B Step ([7:4] integral part, [3:0] fractional part)
  .label DTV_BLITTER_DEST_STEP = $d337
  /// Blitter Blit Length
  .label DTV_BLITTER_LEN_LO = $d338
  .label DTV_BLITTER_LEN_HI = $d339
  /// Blitter Control
  .label DTV_BLITTER_CONTROL = $d33a
  /// Blitter Transparency
  .label DTV_BLITTER_TRANSPARANCY = $d33b
  /// Blitter Control 2
  .label DTV_BLITTER_CONTROL2 = $d33f
  .label SCREEN = $400
  /// Controls the ALU operation
  .label DTV_BLITTER_ALU = $d33e

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *DTV_FEATURE = DTV_FEATURE_ENABLE -- _deref_pbuc1=vbuc2 
  lda #DTV_FEATURE_ENABLE
  sta DTV_FEATURE
  // [1] *DTV_BLITTER_CONTROL2 = DTV_BLIT_CLEAR_IRQ -- _deref_pbuc1=vbuc2 
  // Instruct blitter not to continue previous blit
  lda #DTV_BLIT_CLEAR_IRQ
  sta DTV_BLITTER_CONTROL2
  // [2] *DTV_BLITTER_SRCA_LO = byte0 SRCA -- _deref_pbuc1=vbuc2 
  lda #<SRCA
  sta DTV_BLITTER_SRCA_LO
  // [3] *DTV_BLITTER_SRCA_MI = byte1 SRCA -- _deref_pbuc1=vbuc2 
  lda #>SRCA
  sta DTV_BLITTER_SRCA_MI
  // [4] *DTV_BLITTER_SRCA_HI = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_BLITTER_SRCA_HI
  // [5] *DTV_BLITTER_SRCA_MOD_LO = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_SRCA_MOD_LO
  // [6] *DTV_BLITTER_SRCA_MOD_HI = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_SRCA_MOD_HI
  // [7] *DTV_BLITTER_SRCA_LIN_LO = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_SRCA_LIN_LO
  // [8] *DTV_BLITTER_SRCA_LIN_HI = byte1 $100 -- _deref_pbuc1=vbuc2 
  lda #>$100
  sta DTV_BLITTER_SRCA_LIN_HI
  // [9] *DTV_BLITTER_SRCA_STEP = $10 -- _deref_pbuc1=vbuc2 
  lda #$10
  sta DTV_BLITTER_SRCA_STEP
  // [10] *DTV_BLITTER_SRCB_LO = byte0 SRCB -- _deref_pbuc1=vbuc2 
  // Step 1.0
  lda #<SRCB
  sta DTV_BLITTER_SRCB_LO
  // [11] *DTV_BLITTER_SRCB_MI = byte1 SRCB -- _deref_pbuc1=vbuc2 
  lda #>SRCB
  sta DTV_BLITTER_SRCB_MI
  // [12] *DTV_BLITTER_SRCB_HI = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_BLITTER_SRCB_HI
  // [13] *DTV_BLITTER_SRCB_MOD_LO = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_SRCB_MOD_LO
  // [14] *DTV_BLITTER_SRCB_MOD_HI = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_SRCB_MOD_HI
  // [15] *DTV_BLITTER_SRCB_LIN_LO = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_SRCB_LIN_LO
  // [16] *DTV_BLITTER_SRCB_LIN_HI = byte1 $100 -- _deref_pbuc1=vbuc2 
  lda #>$100
  sta DTV_BLITTER_SRCB_LIN_HI
  // [17] *DTV_BLITTER_SRCB_STEP = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_BLITTER_SRCB_STEP
  // [18] *DTV_BLITTER_DEST_LO = 0 -- _deref_pbuc1=vbuc2 
  // Step 0.0
  sta DTV_BLITTER_DEST_LO
  // [19] *DTV_BLITTER_DEST_MI = byte1 SCREEN -- _deref_pbuc1=vbuc2 
  lda #>SCREEN
  sta DTV_BLITTER_DEST_MI
  // [20] *DTV_BLITTER_DEST_HI = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_BLITTER_DEST_HI
  // [21] *DTV_BLITTER_DEST_MOD_LO = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_DEST_MOD_LO
  // [22] *DTV_BLITTER_DEST_MOD_HI = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_DEST_MOD_HI
  // [23] *DTV_BLITTER_DEST_LIN_LO = 0 -- _deref_pbuc1=vbuc2 
  sta DTV_BLITTER_DEST_LIN_LO
  // [24] *DTV_BLITTER_DEST_LIN_HI = byte1 $100 -- _deref_pbuc1=vbuc2 
  lda #>$100
  sta DTV_BLITTER_DEST_LIN_HI
  // [25] *DTV_BLITTER_DEST_STEP = $10 -- _deref_pbuc1=vbuc2 
  lda #$10
  sta DTV_BLITTER_DEST_STEP
  // [26] *DTV_BLITTER_LEN_LO = SRCA_LEN -- _deref_pbuc1=vbuc2 
  // Step 1.0
  lda #SRCA_LEN
  sta DTV_BLITTER_LEN_LO
  // [27] *DTV_BLITTER_LEN_HI = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta DTV_BLITTER_LEN_HI
  // [28] *DTV_BLITTER_ALU = DTV_BLIT_ADD -- _deref_pbuc1=vbuc2 
  lda #DTV_BLIT_ADD
  sta DTV_BLITTER_ALU
  // [29] *DTV_BLITTER_TRANSPARANCY = DTV_BLIT_TRANSPARANCY_NONE -- _deref_pbuc1=vbuc2 
  lda #DTV_BLIT_TRANSPARANCY_NONE
  sta DTV_BLITTER_TRANSPARANCY
  // [30] *DTV_BLITTER_CONTROL = DTV_BLIT_FORCE_START|DTV_BLIT_SRCA_FWD|DTV_BLIT_SRCB_FWD|DTV_BLIT_DEST_FWD -- _deref_pbuc1=vbuc2 
  // Start blitter
  lda #DTV_BLIT_FORCE_START|DTV_BLIT_SRCA_FWD|DTV_BLIT_SRCB_FWD|DTV_BLIT_DEST_FWD
  sta DTV_BLITTER_CONTROL
  // [31] *DTV_BLITTER_CONTROL2 = DTV_BLIT_DEST_CONT -- _deref_pbuc1=vbuc2 
  // Instruct blitter to continue at DEST and restart SRC A/B
  lda #DTV_BLIT_DEST_CONT
  sta DTV_BLITTER_CONTROL2
  // [32] phi from main to main::@1 [phi:main->main::@1]
  // [32] phi main::r#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// wait til blitter is ready
  // [32] phi from main::@1 main::@2 to main::@1 [phi:main::@1/main::@2->main::@1]
  // [32] phi main::r#2 = main::r#2 [phi:main::@1/main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [33] main::$0 = *DTV_BLITTER_CONTROL2 & DTV_BLIT_STATUS_BUSY -- vbuaa=_deref_pbuc1_band_vbuc2 
  lda #DTV_BLIT_STATUS_BUSY
  and DTV_BLITTER_CONTROL2
  // [34] if(main::$0!=0) goto main::@1 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b1
  // main::@2
  // [35] *DTV_BLITTER_CONTROL = DTV_BLIT_FORCE_START|DTV_BLIT_SRCA_FWD|DTV_BLIT_SRCB_FWD|DTV_BLIT_DEST_FWD -- _deref_pbuc1=vbuc2 
  // restart
  lda #DTV_BLIT_FORCE_START|DTV_BLIT_SRCA_FWD|DTV_BLIT_SRCB_FWD|DTV_BLIT_DEST_FWD
  sta DTV_BLITTER_CONTROL
  // [36] main::r#1 = ++ main::r#2 -- vbuxx=_inc_vbuxx 
  inx
  // [37] if(main::r#1!=8) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // main::@return
  // [38] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  SRCA: .byte 'c', 'a', 'm', 'e', 'l', 'o', 't', '!', ' '
.segment Data
  SRCB: .byte $80

