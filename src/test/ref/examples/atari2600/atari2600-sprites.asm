  // Atari 2600 VCS 2K ROM in A26 executable file
.file [name="atari2600-sprites.a26", type="bin", segments="Code, Data, Vectors"]
.segmentdef Code [start=$f800,min=$f800,max=$fff9]
.segmentdef Data [startAfter="Code",max=$fff9]
.segmentdef Vectors [start=$fffa,max=$ffff]
.segment Vectors
.word __start // NMI
.word __start // RESET
.word __start // IRQ
    // File Comments
// Minimal Atari 2600 VCS Program using Sprites
// Source: https://atariage.com/forums/blogs/entry/11109-step-1-generate-a-stable-display/
/// @file
/// Atari 2600 Registers and Constants
///
/// https://web.archive.org/web/20170215054248/http://www.atariguide.com/pdfs/Atari_2600_VCS_Domestic_Field_Service_Manual.pdf
  // Global constants and variables

    // constants
  /// The number of CPU cycles per scanline
  .label CYCLES_PER_SCANLINE = $4c
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_COLUP0 = 6
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_GRP0 = $1b
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_NUSIZ0 = 4
  .label OFFSET_STRUCT_MOS6532_RIOT_TIM64T = $16
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC = 2
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_HMOVE = $2a
  .label OFFSET_STRUCT_MOS6532_RIOT_INTIM = 4
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK = 1
  .label OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK = 9
  /// The TIA WSYNC register (for access from inline ASM)
  .label TIA_WSYNC = 2
  /// The TIA RESP0 register (for access from inline ASM)
  .label TIA_RESP0 = $10
  /// The TIA HMP0 register (for access from inline ASM)
  .label TIA_HMP0 = $20
  /// Atari TIA write registers
  .label TIA = 0
  /// Atari RIOT registers
  .label RIOT = $280

    // variables

  .label idx = $80
  .label idx2 = $81
  .label p0_xpos = $82
  .label p0_ypos = $83
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { cld  }
  cld
  // [6] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUP0) = $f0 -- _deref_pbuc1=vbuc2 
  // Player 0
  // - Color
  lda #$f0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUP0
  // [7] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_GRP0) = $af -- _deref_pbuc1=vbuc2 
  // - Graphics
  lda #$af
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_GRP0
  // [8] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_NUSIZ0) = 5 -- _deref_pbuc1=vbuc2 
  // - Size
  lda #5
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_NUSIZ0
  // [9] phi from main to main::@1 [phi:main->main::@1]
  // [9] phi idx2#1 = $39 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #$39
  sta.z idx2
  // [9] phi idx#1 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // main::@1
  // main::@2
__b2:
  // [10] *((char *)TIA) = 2 -- _deref_pbuc1=vbuc2 
  // Vertical Sync
  // here we generate the signal that tells the TV to move the beam to the top of
  // the screen so we can start the next frame of video.
  // The Sync Signal must be on for 3 scanlines.
  lda #2
  sta.z TIA
  // [11] *((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T) = $29*CYCLES_PER_SCANLINE/$40 -- _deref_pbuc1=vbuc2 
  // D1=1, turns on Vertical Sync signal
  lda #$29*CYCLES_PER_SCANLINE/$40
  sta RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T
  // [12] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Set timer to wait 41 lines
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [13] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Wait for Sync - halts CPU until end of 1st scanline of VSYNC
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [14] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // wait until end of 2nd scanline of VSYNC
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [15] *((char *)TIA) = 0 -- _deref_pbuc1=vbuc2 
  // wait until end of 3rd scanline of VSYNC
  sta.z TIA
  // asm { ldap0_xpos staTIA_WSYNC sec !: sbc#$f bcs!- eor#7 asl asl asl asl staTIA_HMP0 staTIA_RESP0  }
  // Vertical Sprite Position Player 0 - inline ASM to achieve cycle exact code
  lda p0_xpos
  sta TIA_WSYNC
  sec
!:
  sbc #$f
  bcs !-
  eor #7
  asl
  asl
  asl
  asl
  sta TIA_HMP0
  sta TIA_RESP0
  // [17] p0_xpos = SINTABLE_160[idx#1] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z idx
  lda SINTABLE_160,y
  sta.z p0_xpos
  // [18] idx#0 = ++ idx#1 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [19] p0_ypos#0 = SINTABLE_160[idx2#1] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z idx2
  lda SINTABLE_160,y
  sta.z p0_ypos
  // [20] idx2#0 = ++ idx2#1 -- vbuz1=_inc_vbuz1 
  inc.z idx2
  // [21] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Execute horisontal movement
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [22] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_HMOVE) = 0 -- _deref_pbuc1=vbuc2 
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_HMOVE
// Wait for the timer to run out
  // main::@3
__b3:
  // [23] if(0!=*((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM)) goto main::@4 -- 0_neq__deref_pbuc1_then_la1 
  lda RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM
  bne __b4
  // main::@5
  // [24] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK) = 0 -- _deref_pbuc1=vbuc2 
  // Screen - display logic
  // Update the registers in TIA (the video chip) in order to generate what the player sees.
  // For now we're just going to output 192 colored scanlines lines so we have something to see.
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK
  // [25] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK) = 0 -- _deref_pbuc1=vbuc2 
  // D1=1, turns off Vertical Blank signal (image output on)
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK
  // [26] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // [26] phi main::p0_idx#4 = 0 [phi:main::@5->main::@6#0] -- vbuyy=vbuc1 
  tay
  // [26] phi main::i#2 = 1 [phi:main::@5->main::@6#1] -- vbuxx=vbuc1 
  ldx #1
  // main::@6
__b6:
  // [27] if(main::i#2<$c0) goto main::@7 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$c0
  bcc __b7
  // main::@8
  // [28] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Start OverScan
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [29] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK) = 2 -- _deref_pbuc1=vbuc2 
  // Wait for SYNC (halts CPU until end of scanline)
  lda #2
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_VBLANK
  // [30] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK) = 0 -- _deref_pbuc1=vbuc2 
  // D1=1 turns image output off
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK
  // [31] *((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T) = $1b*CYCLES_PER_SCANLINE/$40 -- _deref_pbuc1=vbuc2 
  // Set background color to black
  lda #$1b*CYCLES_PER_SCANLINE/$40
  sta RIOT+OFFSET_STRUCT_MOS6532_RIOT_TIM64T
// Wait for the timer to run out
  // main::@13
__b13:
  // [32] if(0!=*((char *)RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM)) goto main::@14 -- 0_neq__deref_pbuc1_then_la1 
  lda RIOT+OFFSET_STRUCT_MOS6532_RIOT_INTIM
  bne __b14
  // [9] phi from main::@13 to main::@1 [phi:main::@13->main::@1]
  // [9] phi idx2#1 = idx2#0 [phi:main::@13->main::@1#0] -- register_copy 
  // [9] phi idx#1 = idx#0 [phi:main::@13->main::@1#1] -- register_copy 
  jmp __b2
  // main::@14
__b14:
  // [33] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  jmp __b13
  // main::@7
__b7:
  // [34] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  // Wait for SYNC (halts CPU until end of scanline)
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  // [35] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK) = main::i#2 -- _deref_pbuc1=vbuxx 
  stx.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_COLUBK
  // [36] if(0!=main::p0_idx#4) goto main::@9 -- 0_neq_vbuyy_then_la1 
  cpy #0
  bne __b9
  // main::@11
  // [37] if(p0_ypos#0!=main::i#2) goto main::@15 -- vbuz1_neq_vbuxx_then_la1 
  cpx.z p0_ypos
  bne __b10
  // [39] phi from main::@11 to main::@10 [phi:main::@11->main::@10]
  // [39] phi main::p0_idx#8 = 1 [phi:main::@11->main::@10#0] -- vbuyy=vbuc1 
  ldy #1
  jmp __b10
  // [38] phi from main::@11 to main::@15 [phi:main::@11->main::@15]
  // main::@15
  // [39] phi from main::@12 main::@15 to main::@10 [phi:main::@12/main::@15->main::@10]
  // [39] phi main::p0_idx#8 = main::p0_idx#3 [phi:main::@12/main::@15->main::@10#0] -- register_copy 
  // [39] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
__b1:
  // [39] phi main::p0_idx#8 = 0 [phi:main::@9->main::@10#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@10
__b10:
  // [40] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [26] phi from main::@10 to main::@6 [phi:main::@10->main::@6]
  // [26] phi main::p0_idx#4 = main::p0_idx#8 [phi:main::@10->main::@6#0] -- register_copy 
  // [26] phi main::i#2 = main::i#1 [phi:main::@10->main::@6#1] -- register_copy 
  jmp __b6
  // main::@9
__b9:
  // [41] main::gfx#0 = SPRITE_C[main::p0_idx#4] -- vbuaa=pbuc1_derefidx_vbuyy 
  // Player 0 is active - show it
  lda SPRITE_C,y
  // [42] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_GRP0) = main::gfx#0 -- _deref_pbuc1=vbuaa 
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_GRP0
  // [43] if(main::gfx#0==0) goto main::@10 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b1
  // main::@12
  // [44] main::p0_idx#3 = ++ main::p0_idx#4 -- vbuyy=_inc_vbuyy 
  iny
  jmp __b10
  // main::@4
__b4:
  // [45] *((char *)TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta.z TIA+OFFSET_STRUCT_ATARI_TIA_WRITE_WSYNC
  jmp __b3
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] p0_xpos = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z p0_xpos
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Sine table
SINTABLE_160:
.fill $100, 10+round(64.5+64.5*sin(2*PI*i/256))

.segment Data
  // The letter C
  SPRITE_C: .byte 0, $18, $18, $18, $18, $3c, $3c, $3c, $3c, $66, $66, $66, $66, $c0, $c0, $c0, $c0, $c0, $c0, $c0, $c0, $66, $66, $66, $66, $3c, $3c, $3c, $3c, $18, $18, $18, $18, 0

