  // Atari XL/XE executable XEX file with a single segment
// https://www.atarimax.com/jindroush.atari.org/afmtexe.html
.plugin "dk.camelot64.kickass.xexplugin.AtariXex"
.file [name="atarixl-rasterbars.xex", type="bin", segments="XexFile"]
.segmentdef XexFile [segments="Program", modify="XexFormat", _RunAddr=main]
.segmentdef Program [segments="Code, Data"]
.segmentdef Code [start=$2000]
.segmentdef Data [startAfter="Code"]
    // File Comments
// Raster Bars for Atari XL / XE
  // Global constants and variables

    // constants
  /// 2: High Resolution Text Mode. 8 scanlines per char, 32/40/48 chars wide.  bit 7 controls inversion or blinking, based on modes in CHACTL.
  .label MODE2 = 2
  /// 7:  Single color text in five colors. 16 scanlines per char, 16/20/24 chars wide.  the upper two bits are used to select the foreground color used by 1 bits, with 00-11 producing PF0-PF3.
  .label MODE7 = 7
  /// Load memory scan counter (LMS operation) - Load memory scan counter with new 16-bit address. Can be combined with mode instructions by OR.
  .label LMS = $40
  /// Jump and wait for Vertical Blank - suspends the display list until vertical blank and then jumps. This is usually used to terminate the display list and restart it for the next frame.
  .label JVB = $41
  /// Blank 4 lines
  .label BLANK4 = $30
  /// Blank 8 lines
  .label BLANK8 = $70
  .label OFFSET_STRUCT_ATARI_ANTIC_DLIST = 2
  .label OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF0 = $16
  .label OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF1 = $17
  .label OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF2 = $18
  .label OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF3 = $19
  .label OFFSET_STRUCT_ATARI_ANTIC_VCOUNT = $b
  .label OFFSET_STRUCT_ATARI_ANTIC_WSYNC = $a
  .label OFFSET_STRUCT_ATARI_GTIA_WRITE_COLBK = $1a
  /// Atari GTIA write registers
  .label GTIA = $d000
  /// Atari ANTIC registers
  .label ANTIC = $d400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  // Disable IRQ
  sei
  // [1] *((char *)ANTIC) = $21 -- _deref_pbuc1=vbuc2 
  // Enable DMA, Narrow Playfield - ANTIC Direct Memory Access Control
  lda #$21
  sta ANTIC
  // [2] *((char **)ANTIC+OFFSET_STRUCT_ATARI_ANTIC_DLIST) = DISPLAY_LIST -- _deref_qbuc1=pbuc2 
  // Set ANTIC Display List Pointer
  lda #<DISPLAY_LIST
  sta ANTIC+OFFSET_STRUCT_ATARI_ANTIC_DLIST
  lda #>DISPLAY_LIST
  sta ANTIC+OFFSET_STRUCT_ATARI_ANTIC_DLIST+1
  // [3] *((char *)GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF0) = $28 -- _deref_pbuc1=vbuc2 
  // Set colors
  lda #$28
  sta GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF0
  // [4] *((char *)GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF1) = $48 -- _deref_pbuc1=vbuc2 
  lda #$48
  sta GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF1
  // [5] *((char *)GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF2) = $80 -- _deref_pbuc1=vbuc2 
  lda #$80
  sta GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF2
  // [6] *((char *)GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF3) = $c8 -- _deref_pbuc1=vbuc2 
  lda #$c8
  sta GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLPF3
  // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi main::col#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [7] phi from main::@1 main::@5 to main::@1 [phi:main::@1/main::@5->main::@1]
  // [7] phi main::col#2 = main::col#2 [phi:main::@1/main::@5->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [8] if(*((char *)ANTIC+OFFSET_STRUCT_ATARI_ANTIC_VCOUNT)!=$28) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$28
  cmp ANTIC+OFFSET_STRUCT_ATARI_ANTIC_VCOUNT
  bne __b1
  // main::@2
  // [9] main::col#1 = ++ main::col#2 -- vbuxx=_inc_vbuyy 
  tya
  tax
  inx
  // [10] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [10] phi main::c#2 = main::col#2 [phi:main::@2->main::@3#0] -- register_copy 
  // [10] phi main::l#2 = 0 [phi:main::@2->main::@3#1] -- vbuaa=vbuc1 
  lda #0
  // main::@3
__b3:
  // [11] if(main::l#2<$64) goto main::@4 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$64
  bcc __b4
  // main::@5
  // [12] *((char *)GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLBK) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLBK
  // [13] main::col#8 = main::col#1 -- vbuyy=vbuxx 
  txa
  tay
  jmp __b1
  // main::@4
__b4:
  // [14] *((char *)ANTIC+OFFSET_STRUCT_ATARI_ANTIC_WSYNC) = main::c#2 -- _deref_pbuc1=vbuyy 
  sty ANTIC+OFFSET_STRUCT_ATARI_ANTIC_WSYNC
  // [15] *((char *)GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLBK) = main::c#2 -- _deref_pbuc1=vbuyy 
  sty GTIA+OFFSET_STRUCT_ATARI_GTIA_WRITE_COLBK
  // [16] main::c#1 = ++ main::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [17] main::l#1 = ++ main::l#2 -- vbuaa=_inc_vbuaa 
  clc
  adc #1
  // [10] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [10] phi main::c#2 = main::c#1 [phi:main::@4->main::@3#0] -- register_copy 
  // [10] phi main::l#2 = main::l#1 [phi:main::@4->main::@3#1] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
  // Message to show
.encoding "ascii"
  TEXT: .text @"\$28\$25\$2c\$2c\$2f\$00atari\$00\$18\$22\$29\$34\$24emonstrates\$00\$21\$2e\$34\$29\$23\$00display\$00list\$01"
  .byte 0
.segment Data
  // ANTIC Display List Program
  // https://en.wikipedia.org/wiki/ANTIC
  DISPLAY_LIST: .byte BLANK8, BLANK8, BLANK8, LMS|MODE7, <TEXT, >TEXT, BLANK4, MODE2, JVB, <DISPLAY_LIST, >DISPLAY_LIST

