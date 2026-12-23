  .cpu _45gs02// MEGA65 platform PRG executable starting in MEGA65 mode.
.file [name="test-vic4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$2001]
.segmentdef Code [start=$2017]
.segmentdef Data [startAfter="Code"]
.segment Basic
.byte $0a, $20, $0a, $00, $fe, $02, $20, $30, $00       // 10 BANK 0
.byte $15, $20, $14, $00, $9e, $20                      // 20 SYS 
.text toIntString(main)                                   //         NNNN
.byte $00, $00, $00                                     // 
    // File Comments
// Test a few VIC 3/4 features
/// @file
/// MEGA65 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// Map 2nd KB of colour RAM $DC00-$DFFF (hiding CIA's)
  .label CRAM2K = 1
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  /// I/O Personality selection
  .label IO_KEY = $d02f
  /// C65 Banking Register
  .label IO_BANK = $d030
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  .label SCREEN = $800
  .label COLORS = $d800

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label col = 0
  .label sc = 2
    // asm { sei lda#0 tax tay taz map eom  }
  // Map memory to BANK 0 : 0x00XXXX - giving access to I/O
  sei
  lda #0
  tax
  tay
  taz
  map
  eom
  // [1] *IO_KEY = $47 -- _deref_pbuc1=vbuc2 
  // Enable the VIC 4
  ldz #$47
  stz IO_KEY
  // [2] *IO_KEY = $53 -- _deref_pbuc1=vbuc2 
  ldz #$53
  stz IO_KEY
  // [3] *IO_BANK = *IO_BANK | CRAM2K -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Enable 2K Color RAM
  lda #CRAM2K
  ora IO_BANK
  sta IO_BANK
  // [4] phi from main to main::@1 [phi:main->main::@1]
  // [4] phi main::sc#2 = SCREEN [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z sc
  lda #>SCREEN
  sta.z sc+1
// Fill the screen with '*'
  // main::@1
__b1:
  // [5] if(main::sc#2<SCREEN+$7d0) goto main::@2 -- pbuz1_lt_pbuc1_then_la1 
  lda.z sc+1
  cmp #>SCREEN+$7d0
  bcc __b2
  bne !+
  lda.z sc
  cmp #<SCREEN+$7d0
  bcc __b2
!:
  // [6] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [6] phi main::col#2 = COLORS [phi:main::@1->main::@3#0] -- pbuz1=pbuc1 
  lda #<COLORS
  sta.z col
  lda #>COLORS
  sta.z col+1
// Fill the color memory
  // main::@3
__b3:
  // [7] if(main::col#2<COLORS+$7d0) goto main::@4 -- pbuz1_lt_pbuc1_then_la1 
  lda.z col+1
  cmp #>COLORS+$7d0
  bcc __b4
  bne !+
  lda.z col
  cmp #<COLORS+$7d0
  bcc __b4
!:
  // main::@5
__b5:
  // [8] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) -- _deref_pbuc1=_deref_pbuc2 
  lda VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  jmp __b5
  // main::@4
__b4:
  // [9] *main::col#2 = (char)main::col#2 -- _deref_pbuz1=_byte_pbuz1 
  lda.z col
  ldy #0
  sta (col),y
  // [10] main::col#1 = ++ main::col#2 -- pbuz1=_inc_pbuz1 
  inw.z col
  // [6] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [6] phi main::col#2 = main::col#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [11] *main::sc#2 = '*' -- _deref_pbuz1=vbuc1 
  lda #'*'
  ldy #0
  sta (sc),y
  // [12] main::sc#1 = ++ main::sc#2 -- pbuz1=_inc_pbuz1 
  inw.z sc
  // [4] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [4] phi main::sc#2 = main::sc#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

