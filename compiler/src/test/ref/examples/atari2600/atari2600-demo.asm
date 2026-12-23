  // Atari 2600 VCS 2K ROM in A26 executable file
.file [name="atari2600-demo.a26", type="bin", segments="Code, Data, Vectors"]
.segmentdef Code [start=$f800,min=$f800,max=$fff9]
.segmentdef Data [startAfter="Code",max=$fff9]
.segmentdef Vectors [start=$fffa,max=$ffff]
.segment Vectors
.word main // NMI
.word main // RESET
.word main // IRQ
    // File Comments
// Minimal Atari 2600 VCS Program
// Source: https://atariage.com/forums/blogs/entry/11109-step-1-generate-a-stable-display/
/// @file
/// Atari 2600 Registers and Constants
///
/// https://web.archive.org/web/20170215054248/http://www.atariguide.com/pdfs/Atari_2600_VCS_Domestic_Field_Service_Manual.pdf
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_PF0 = $d
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_PF1 = $e
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_PF2 = $f
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_COLUPF = 8
  .label OFFSET_STRUCT_MOS6532_RIOT_TIM64T = $16
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC = 2
  .label OFFSET_STRUCT_MOS6532_RIOT_INTIM = 4
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK = 1
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK = 9
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_HMOVE = $2a
  /// Atari TIA write registers
  .label TIA = 0
  /// Atari RIOT registers
  .label RIOT = $280

    // variables

  .label idx = $80
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF0) = $a0 -- _deref_pbuc1=vbuc2 
  lda #$a0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF0
  // [1] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF1) = $55 -- _deref_pbuc1=vbuc2 
  lda #$55
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF1
  // [2] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF2) = $aa -- _deref_pbuc1=vbuc2 
  lda #$aa
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF2
  // [3] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUPF) = $55 -- _deref_pbuc1=vbuc2 
  lda #$55
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUPF
  // [4] phi from main to main::@1 [phi:main->main::@1]
  // [4] phi idx#1 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // main::@1
  // main::@2
__b2:
  // [5] *((char *)TIA) = 2 -- _deref_pbuc1=vbuc2 
  // Vertical Sync
  // here we generate the signal that tells the TV to move the beam to the top of
  // the screen so we can start the next frame of video.
  // The Sync Signal must be on for 3 scanlines.
  lda #2
  sta.z TIA
  // [6] *((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T) = $29*$4c/$40 -- _deref_pbuc1=vbuc2 
  // D1=1, turns on Vertical Sync signal
  lda #$29*$4c/$40
  sta RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T
  // [7] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Set timer to wait 41 lines
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [8] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Wait for Sync - halts CPU until end of 1st scanline of VSYNC
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [9] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // wait until end of 2nd scanline of VSYNC
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [10] *((char *)TIA) = 0 -- _deref_pbuc1=vbuc2 
  // wait until end of 3rd scanline of VSYNC
  sta.z TIA
// Wait for the timer to run out
  // main::@3
__b3:
  // [11] if(0!=*((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM)) goto main::@4 -- 0_neq__deref_pbuc1_then_la1 
  lda RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM
  bne __b4
  // main::@5
  // [12] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK) = 0 -- _deref_pbuc1=vbuc2 
  // Screen - display logic
  // Update the registers in TIA (the video chip) in order to generate what the player sees.
  // For now we're just going to output 192 colored scanlines lines so we have something to see.
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK
  // [13] main::c#0 = SINTABLE[idx#1] -- vbuxx=pbuc1_derefidx_vbuz1 
  // D1=1, turns off Vertical Blank signal (image output on)
  ldy.z idx
  ldx SINTABLE,y
  // [14] idx#0 = ++ idx#1 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [15] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // [15] phi main::c#2 = main::c#0 [phi:main::@5->main::@6#0] -- register_copy 
  // [15] phi main::i#2 = 0 [phi:main::@5->main::@6#1] -- vbuyy=vbuc1 
  tay
  // main::@6
__b6:
  // [16] if(main::i#2<$c0) goto main::@7 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$c0
  bcc __b7
  // main::@8
  // [17] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Start OverScan
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [18] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK) = 2 -- _deref_pbuc1=vbuc2 
  // Wait for SYNC (halts CPU until end of scanline)
  lda #2
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK
  // [19] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK) = 0 -- _deref_pbuc1=vbuc2 
  // D1=1 turns image output off
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK
  // [20] *((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T) = $1b*$4c/$40 -- _deref_pbuc1=vbuc2 
  // Set background color to black
  lda #$1b*$4c/$40
  sta RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T
// Wait for the timer to run out
  // main::@9
__b9:
  // [21] if(0!=*((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM)) goto main::@10 -- 0_neq__deref_pbuc1_then_la1 
  lda RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM
  bne __b10
  // [4] phi from main::@9 to main::@1 [phi:main::@9->main::@1]
  // [4] phi idx#1 = idx#0 [phi:main::@9->main::@1#0] -- register_copy 
  jmp __b2
  // main::@10
__b10:
  // [22] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  jmp __b9
  // main::@7
__b7:
  // [23] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [24] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK) = main::c#2 -- _deref_pbuc1=vbuxx 
  // Wait for SYNC (halts CPU until end of scanline)
  stx.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK
  // [25] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF0) = main::c#2 -- _deref_pbuc1=vbuxx 
  // Set background color
  stx.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF0
  // [26] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF1) = main::c#2 -- _deref_pbuc1=vbuxx 
  stx.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF1
  // [27] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF2) = main::c#2 -- _deref_pbuc1=vbuxx 
  stx.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_PF2
  // [28] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_HMOVE) = main::c#2 -- _deref_pbuc1=vbuxx 
  stx.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_HMOVE
  // [29] main::c#1 = ++ main::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [30] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [15] phi from main::@7 to main::@6 [phi:main::@7->main::@6]
  // [15] phi main::c#2 = main::c#1 [phi:main::@7->main::@6#0] -- register_copy 
  // [15] phi main::i#2 = main::i#1 [phi:main::@7->main::@6#1] -- register_copy 
  jmp __b6
  // main::@4
__b4:
  // [31] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
// Sine table
SINTABLE:
.fill $100, round(127.5+127.5*sin(2*PI*i/256))


