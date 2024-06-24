  // Commodore 64 PRG executable file
.file [name="simple-multiplexer.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// A simple usage of the flexible sprite multiplexer routine
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// $D011 Control Register #1 Bit#7: RST8 9th Bit for $D012 Rasterline counter
  .label VICII_RST8 = $80
  /// $D011 Control Register #1  Bit#4: DEN Switch VIC-II output on/off
  .label VICII_DEN = $10
  /// $D011 Control Register #1  Bit#3: RSEL Switch betweem 25 or 24 visible rows
  ///          RSEL|  Display window height   | First line  | Last line
  ///          ----+--------------------------+-------------+----------
  ///            0 | 24 text lines/192 pixels |   55 ($37)  | 246 ($f6)
  ///            1 | 25 text lines/200 pixels |   51 ($33)  | 250 ($fa)
  .label VICII_RSEL = 8
  /// The colors of the C64
  .label BLACK = 0
  .label GREEN = 5
  // The number of sprites in the multiplexer
  .label PLEX_COUNT = $20
  .label OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE = $15
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite X position MSB register
  .label SPRITES_XMSB = $d010
  /// Sprite colors register for sprite #0
  .label SPRITES_COLOR = $d027
  /// $D011 Control Register #1
  /// @see #VICII_CONTROL1
  .label D011 = $d011
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  // Location of screen & sprites
  .label SCREEN = $400

    // variables

  .label plex_sprite_idx = 2
  .label plex_sprite_msb = 3
  .label plex_free_next = 4
  .label PLEX_SCREEN_PTR = 5
  .label plex_show_idx = 7
    // code segment
.segment Code
  // plexInit
// Initialize the multiplexer data structures
// void plexInit(char *screen)
plexInit: {

    // constants

    // variables

    // plexInit::plexSetScreen1
  // [55] PLEX_SCREEN_PTR = SCREEN+$3f8 -- pbuz1=pbuc1 
  lda #<SCREEN+$3f8
  sta.z PLEX_SCREEN_PTR
  lda #>SCREEN+$3f8
  sta.z PLEX_SCREEN_PTR+1
  // [56] phi from plexInit::plexSetScreen1 to plexInit::@1 [phi:plexInit::plexSetScreen1->plexInit::@1]
  // [56] phi plexInit::i#2 = 0 [phi:plexInit::plexSetScreen1->plexInit::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [56] phi from plexInit::@1 to plexInit::@1 [phi:plexInit::@1->plexInit::@1]
  // [56] phi plexInit::i#2 = plexInit::i#1 [phi:plexInit::@1->plexInit::@1#0] -- register_copy 
  // plexInit::@1
__b1:
  // [57] PLEX_SORTED_IDX[plexInit::i#2] = plexInit::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta PLEX_SORTED_IDX,x
  // [58] plexInit::i#1 = ++ plexInit::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [59] if(plexInit::i#1!=PLEX_COUNT-1+1) goto plexInit::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #PLEX_COUNT-1+1
  bne __b1
  // plexInit::@return
  // [60] return 
  rts
}

    // code segment
.segment Code
  // plexSort
// Ensure that the indices in PLEX_SORTED_IDX is sorted based on the y-positions in PLEX_YPOS
// Assumes that the positions are nearly sorted already (as each sprite just moves a bit)
// Uses an insertion sort:
// 1. Moves a marker (m) from the start to end of the array. Every time the marker moves forward all elements before the marker are sorted correctly.
// 2a. If the next element after the marker is larger that the current element
//     the marker can be moved forwards (as the sorting is correct).
// 2b. If the next element after the marker is smaller than the current element:
//     elements before the marker are shifted right one at a time until encountering one smaller than the current one.
//      It is then inserted at the spot. Now the marker can move forward.
// void plexSort()
plexSort: {

    // constants

    // variables

  .label nxt_y = 8
  .label nxt_idx = 9
  .label m = $a
    // [62] phi from plexSort to plexSort::@1 [phi:plexSort->plexSort::@1]
  // [62] phi plexSort::m#2 = 0 [phi:plexSort->plexSort::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z m
  // [62] phi from plexSort::@2 to plexSort::@1 [phi:plexSort::@2->plexSort::@1]
  // [62] phi plexSort::m#2 = plexSort::m#1 [phi:plexSort::@2->plexSort::@1#0] -- register_copy 
  // plexSort::@1
__b1:
  // [63] plexSort::nxt_idx#0 = (PLEX_SORTED_IDX+1)[plexSort::m#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z m
  lda PLEX_SORTED_IDX+1,y
  sta.z nxt_idx
  // [64] plexSort::nxt_y#0 = PLEX_YPOS[plexSort::nxt_idx#0] -- vbuz1=pbuc1_derefidx_vbuz2 
  tay
  lda PLEX_YPOS,y
  sta.z nxt_y
  // [65] if(plexSort::nxt_y#0>=PLEX_YPOS[PLEX_SORTED_IDX[plexSort::m#2]]) goto plexSort::@2 -- vbuz1_ge_pbuc1_derefidx_(pbuc2_derefidx_vbuz2)_then_la1 
  ldx.z m
  ldy PLEX_SORTED_IDX,x
  cmp PLEX_YPOS,y
  bcs __b2
  // plexSort::@5
  // [66] plexSort::s#6 = plexSort::m#2 -- vbuxx=vbuz1 
  // [67] phi from plexSort::@5 plexSort::@7 to plexSort::@3 [phi:plexSort::@5/plexSort::@7->plexSort::@3]
  // [67] phi plexSort::s#3 = plexSort::s#6 [phi:plexSort::@5/plexSort::@7->plexSort::@3#0] -- register_copy 
  // plexSort::@3
__b3:
  // [68] (PLEX_SORTED_IDX+1)[plexSort::s#3] = PLEX_SORTED_IDX[plexSort::s#3] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda PLEX_SORTED_IDX,x
  sta PLEX_SORTED_IDX+1,x
  // [69] plexSort::s#1 = -- plexSort::s#3 -- vbuxx=_dec_vbuxx 
  dex
  // [70] if(plexSort::s#1==$ff) goto plexSort::@4 -- vbuxx_eq_vbuc1_then_la1 
  cpx #$ff
  beq __b4
  // plexSort::@7
  // [71] if(plexSort::nxt_y#0<PLEX_YPOS[PLEX_SORTED_IDX[plexSort::s#1]]) goto plexSort::@3 -- vbuz1_lt_pbuc1_derefidx_(pbuc2_derefidx_vbuxx)_then_la1 
  lda.z nxt_y
  ldy PLEX_SORTED_IDX,x
  cmp PLEX_YPOS,y
  bcc __b3
  // plexSort::@4
__b4:
  // [72] plexSort::s#2 = ++ plexSort::s#1 -- vbuxx=_inc_vbuxx 
  inx
  // [73] PLEX_SORTED_IDX[plexSort::s#2] = plexSort::nxt_idx#0 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z nxt_idx
  sta PLEX_SORTED_IDX,x
  // plexSort::@2
__b2:
  // [74] plexSort::m#1 = ++ plexSort::m#2 -- vbuz1=_inc_vbuz1 
  inc.z m
  // [75] if(plexSort::m#1!=PLEX_COUNT-2+1) goto plexSort::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #PLEX_COUNT-2+1
  cmp.z m
  bne __b1
  // plexSort::@6
  // [76] plex_show_idx = 0 -- vbuz1=vbuc1 
  // Prepare for showing the sprites
  lda #0
  sta.z plex_show_idx
  // [77] plex_sprite_idx = 0 -- vbuz1=vbuc1 
  sta.z plex_sprite_idx
  // [78] plex_sprite_msb = 1 -- vbuz1=vbuc1 
  lda #1
  sta.z plex_sprite_msb
  // [79] phi from plexSort::@6 to plexSort::plexFreePrepare1 [phi:plexSort::@6->plexSort::plexFreePrepare1]
  // plexSort::plexFreePrepare1
  // [80] phi from plexSort::plexFreePrepare1 to plexSort::plexFreePrepare1_@1 [phi:plexSort::plexFreePrepare1->plexSort::plexFreePrepare1_@1]
  // [80] phi plexSort::plexFreePrepare1_s#2 = 0 [phi:plexSort::plexFreePrepare1->plexSort::plexFreePrepare1_@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [80] phi from plexSort::plexFreePrepare1_@1 to plexSort::plexFreePrepare1_@1 [phi:plexSort::plexFreePrepare1_@1->plexSort::plexFreePrepare1_@1]
  // [80] phi plexSort::plexFreePrepare1_s#2 = plexSort::plexFreePrepare1_s#1 [phi:plexSort::plexFreePrepare1_@1->plexSort::plexFreePrepare1_@1#0] -- register_copy 
  // plexSort::plexFreePrepare1_@1
plexFreePrepare1___b1:
  // [81] PLEX_FREE_YPOS[plexSort::plexFreePrepare1_s#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #0
  sta PLEX_FREE_YPOS,x
  // [82] plexSort::plexFreePrepare1_s#1 = ++ plexSort::plexFreePrepare1_s#2 -- vbuxx=_inc_vbuxx 
  inx
  // [83] if(plexSort::plexFreePrepare1_s#1!=8) goto plexSort::plexFreePrepare1_@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne plexFreePrepare1___b1
  // plexSort::plexFreePrepare1_@2
  // [84] plex_free_next = 0 -- vbuz1=vbuc1 
  sta.z plex_free_next
  // plexSort::@return
  // [85] return 
  rts
}

    // code segment
.segment Code
  // plexShowSprite
// Show the next sprite.
// plexSort() prepares showing the sprites
// void plexShowSprite()
plexShowSprite: {

    // constants

    // variables

  .label plex_sprite_idx2 = $a
    // [86] plexShowSprite::plex_sprite_idx2#0 = plex_sprite_idx << 1 -- vbuz1=vbuz2_rol_1 
  lda.z plex_sprite_idx
  asl
  sta.z plex_sprite_idx2
  // [87] plexShowSprite::plexFreeAdd1_ypos#0 = PLEX_YPOS[PLEX_SORTED_IDX[plex_show_idx]] -- vbuaa=pbuc1_derefidx_(pbuc2_derefidx_vbuz1) 
  ldx.z plex_show_idx
  ldy PLEX_SORTED_IDX,x
  lda PLEX_YPOS,y
  // [88] SPRITES_YPOS[plexShowSprite::plex_sprite_idx2#0] = plexShowSprite::plexFreeAdd1_ypos#0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z plex_sprite_idx2
  sta SPRITES_YPOS,y
  // plexShowSprite::plexFreeAdd1
  // [89] plexShowSprite::plexFreeAdd1_$0 = plexShowSprite::plexFreeAdd1_ypos#0 + $16 -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #$16
  // [90] PLEX_FREE_YPOS[plex_free_next] = plexShowSprite::plexFreeAdd1_$0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z plex_free_next
  sta PLEX_FREE_YPOS,y
  // [91] plexShowSprite::plexFreeAdd1_$1 = plex_free_next + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z plex_free_next
  inx
  // [92] plexShowSprite::plexFreeAdd1_$2 = plexShowSprite::plexFreeAdd1_$1 & 7 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #7
  // [93] plex_free_next = plexShowSprite::plexFreeAdd1_$2 -- vbuz1=vbuaa 
  sta.z plex_free_next
  // plexShowSprite::@5
  // [94] PLEX_SCREEN_PTR[plex_sprite_idx] = PLEX_PTR[PLEX_SORTED_IDX[plex_show_idx]] -- pbuz1_derefidx_vbuz2=pbuc1_derefidx_(pbuc2_derefidx_vbuz3) 
  ldx.z plex_show_idx
  ldy PLEX_SORTED_IDX,x
  lda PLEX_PTR,y
  ldy.z plex_sprite_idx
  sta (PLEX_SCREEN_PTR),y
  // [95] plexShowSprite::xpos_idx#0 = PLEX_SORTED_IDX[plex_show_idx] -- vbuaa=pbuc1_derefidx_vbuz1 
  ldy.z plex_show_idx
  lda PLEX_SORTED_IDX,y
  // [96] plexShowSprite::$10 = plexShowSprite::xpos_idx#0 << 1 -- vbuxx=vbuaa_rol_1 
  asl
  tax
  // [97] SPRITES_XPOS[plexShowSprite::plex_sprite_idx2#0] = (char)PLEX_XPOS[plexShowSprite::$10] -- pbuc1_derefidx_vbuz1=_byte_pwuc2_derefidx_vbuxx 
  ldy.z plex_sprite_idx2
  lda PLEX_XPOS,x
  sta SPRITES_XPOS,y
  // [98] plexShowSprite::$2 = byte1  PLEX_XPOS[plexShowSprite::$10] -- vbuaa=_byte1_pwuc1_derefidx_vbuxx 
  lda PLEX_XPOS+1,x
  // [99] if(plexShowSprite::$2!=0) goto plexShowSprite::@1 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b1
  // plexShowSprite::@3
  // [100] plexShowSprite::$8 = $ff ^ plex_sprite_msb -- vbuaa=vbuc1_bxor_vbuz1 
  lda #$ff
  eor.z plex_sprite_msb
  // [101] *SPRITES_XMSB = *SPRITES_XMSB & plexShowSprite::$8 -- _deref_pbuc1=_deref_pbuc1_band_vbuaa 
  and SPRITES_XMSB
  sta SPRITES_XMSB
  // plexShowSprite::@2
__b2:
  // [102] plexShowSprite::$4 = plex_sprite_idx + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z plex_sprite_idx
  inx
  // [103] plexShowSprite::$5 = plexShowSprite::$4 & 7 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #7
  // [104] plex_sprite_idx = plexShowSprite::$5 -- vbuz1=vbuaa 
  sta.z plex_sprite_idx
  // [105] plex_show_idx = ++ plex_show_idx -- vbuz1=_inc_vbuz1 
  inc.z plex_show_idx
  // [106] plex_sprite_msb = plex_sprite_msb << 1 -- vbuz1=vbuz1_rol_1 
  asl.z plex_sprite_msb
  // [107] if(plex_sprite_msb!=0) goto plexShowSprite::@return -- vbuz1_neq_0_then_la1 
  lda.z plex_sprite_msb
  bne __breturn
  // plexShowSprite::@4
  // [108] plex_sprite_msb = 1 -- vbuz1=vbuc1 
  lda #1
  sta.z plex_sprite_msb
  // plexShowSprite::@return
__breturn:
  // [109] return 
  rts
  // plexShowSprite::@1
__b1:
  // [110] *SPRITES_XMSB = *SPRITES_XMSB | plex_sprite_msb -- _deref_pbuc1=_deref_pbuc1_bor_vbuz1 
  lda SPRITES_XMSB
  ora.z plex_sprite_msb
  sta SPRITES_XMSB
  jmp __b2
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
  // [10] call init
  jsr init
  // [11] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [12] call loop
  // [29] phi from main::@1 to loop [phi:main::@1->loop]
  jsr loop
  // main::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // init
// Initialize the program
// void init()
init: {

    // constants

    // variables

  .label xp = $b
    // [14] *D011 = VICII_DEN|VICII_RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #VICII_DEN|VICII_RSEL|3
  sta D011
  // [15] call plexInit
// Initialize the multiplexer
  // [54] phi from init to plexInit [phi:init->plexInit]
  jsr plexInit
  // [16] phi from init to init::@1 [phi:init->init::@1]
  // [16] phi init::xp#2 = $20 [phi:init->init::@1#0] -- vwuz1=vwuc1 
  lda #<$20
  sta.z xp
  lda #>$20
  sta.z xp+1
  // [16] phi init::sx#2 = 0 [phi:init->init::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [16] phi from init::@1 to init::@1 [phi:init::@1->init::@1]
  // [16] phi init::xp#2 = init::xp#1 [phi:init::@1->init::@1#0] -- register_copy 
  // [16] phi init::sx#2 = init::sx#1 [phi:init::@1->init::@1#1] -- register_copy 
  // init::@1
__b1:
  // [17] PLEX_PTR[init::sx#2] = (char)SPRITE/$40 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #$ff&SPRITE/$40
  sta PLEX_PTR,x
  // [18] init::$3 = init::sx#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [19] PLEX_XPOS[init::$3] = init::xp#2 -- pwuc1_derefidx_vbuaa=vwuz1 
  tay
  lda.z xp
  sta PLEX_XPOS,y
  lda.z xp+1
  sta PLEX_XPOS+1,y
  // [20] init::xp#1 = init::xp#2 + 9 -- vwuz1=vwuz1_plus_vbuc1 
  lda #9
  clc
  adc.z xp
  sta.z xp
  bcc !+
  inc.z xp+1
!:
  // [21] init::sx#1 = ++ init::sx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [22] if(init::sx#1!=PLEX_COUNT-1+1) goto init::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #PLEX_COUNT-1+1
  bne __b1
  // init::@2
  // [23] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE) = $ff -- _deref_pbuc1=vbuc2 
  // Enable & initialize sprites
  lda #$ff
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_SPRITES_ENABLE
  // [24] phi from init::@2 to init::@3 [phi:init::@2->init::@3]
  // [24] phi init::ss#2 = 0 [phi:init::@2->init::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // [24] phi from init::@3 to init::@3 [phi:init::@3->init::@3]
  // [24] phi init::ss#2 = init::ss#1 [phi:init::@3->init::@3#0] -- register_copy 
  // init::@3
__b3:
  // [25] SPRITES_COLOR[init::ss#2] = GREEN -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #GREEN
  sta SPRITES_COLOR,x
  // [26] init::ss#1 = ++ init::ss#2 -- vbuxx=_inc_vbuxx 
  inx
  // [27] if(init::ss#1!=8) goto init::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b3
  // init::@return
  // [28] return 
  rts
}

    // code segment
.segment Code
  // loop
// The raster loop
// void loop()
loop: {

    // constants

    // variables

  .label ss = $d
  .label sin_idx = $e
    // [30] phi from loop to loop::@1 [phi:loop->loop::@1]
  // [30] phi loop::sin_idx#6 = 0 [phi:loop->loop::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z sin_idx
  // loop::@1
  // loop::@2
__b2:
  // [31] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)!=$ff) goto loop::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  bne __b2
  // loop::@3
  // [32] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [33] loop::y_idx#3 = loop::sin_idx#6 -- vbuxx=vbuz1 
  ldx.z sin_idx
  // [34] phi from loop::@3 to loop::@4 [phi:loop::@3->loop::@4]
  // [34] phi loop::sy#2 = 0 [phi:loop::@3->loop::@4#0] -- vbuyy=vbuc1 
  ldy #0
  // [34] phi loop::y_idx#2 = loop::y_idx#3 [phi:loop::@3->loop::@4#1] -- register_copy 
  // [34] phi from loop::@4 to loop::@4 [phi:loop::@4->loop::@4]
  // [34] phi loop::sy#2 = loop::sy#1 [phi:loop::@4->loop::@4#0] -- register_copy 
  // [34] phi loop::y_idx#2 = loop::y_idx#1 [phi:loop::@4->loop::@4#1] -- register_copy 
  // loop::@4
__b4:
  // [35] PLEX_YPOS[loop::sy#2] = YSIN[loop::y_idx#2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda YSIN,x
  sta PLEX_YPOS,y
  // [36] loop::y_idx#1 = loop::y_idx#2 + 8 -- vbuxx=vbuxx_plus_vbuc1 
  txa
  axs #-[8]
  // [37] loop::sy#1 = ++ loop::sy#2 -- vbuyy=_inc_vbuyy 
  iny
  // [38] if(loop::sy#1!=PLEX_COUNT-1+1) goto loop::@4 -- vbuyy_neq_vbuc1_then_la1 
  cpy #PLEX_COUNT-1+1
  bne __b4
  // loop::@5
  // [39] loop::sin_idx#1 = loop::sin_idx#6 + 1 -- vbuz1=vbuz1_plus_1 
  inc.z sin_idx
  // [40] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [41] call plexSort
  // [61] phi from loop::@5 to plexSort [phi:loop::@5->plexSort]
  jsr plexSort
  // loop::@11
  // [42] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // loop::@6
__b6:
  // [43] loop::$5 = *D011 & VICII_RST8 -- vbuaa=_deref_pbuc1_band_vbuc2 
  lda #VICII_RST8
  and D011
  // [44] if(loop::$5!=0) goto loop::@6 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b6
  // [45] phi from loop::@6 to loop::@7 [phi:loop::@6->loop::@7]
  // [45] phi loop::ss#5 = 0 [phi:loop::@6->loop::@7#0] -- vbuz1=vbuc1 
  lda #0
  sta.z ss
// Show the sprites
  // [45] phi from loop::@12 to loop::@7 [phi:loop::@12->loop::@7]
  // [45] phi loop::ss#5 = loop::ss#1 [phi:loop::@12->loop::@7#0] -- register_copy 
  // loop::@7
__b7:
  // [46] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // loop::plexFreeNextYpos1
  // [47] loop::plexFreeNextYpos1_return#0 = PLEX_FREE_YPOS[plex_free_next] -- vbuaa=pbuc1_derefidx_vbuz1 
  ldy.z plex_free_next
  lda PLEX_FREE_YPOS,y
  // loop::@8
__b8:
  // [48] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)<loop::plexFreeNextYpos1_return#0) goto loop::@8 -- _deref_pbuc1_lt_vbuaa_then_la1 
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  beq !+
  bcs __b8
!:
  // loop::@9
  // [49] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [50] call plexShowSprite
  jsr plexShowSprite
  // loop::@12
  // [51] loop::ss#1 = ++ loop::ss#5 -- vbuz1=_inc_vbuz1 
  inc.z ss
  // [52] if(loop::ss#1!=PLEX_COUNT-1+1) goto loop::@7 -- vbuz1_neq_vbuc1_then_la1 
  lda #PLEX_COUNT-1+1
  cmp.z ss
  bne __b7
  // loop::@10
  // [53] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [30] phi from loop::@10 to loop::@1 [phi:loop::@10->loop::@1]
  // [30] phi loop::sin_idx#6 = loop::sin_idx#1 [phi:loop::@10->loop::@1#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] PLEX_SCREEN_PTR = (char *) 1024+$3f8 -- pbuz1=pbuc1 
  lda #<$400+$3f8
  sta.z PLEX_SCREEN_PTR
  lda #>$400+$3f8
  sta.z PLEX_SCREEN_PTR+1
  // [2] plex_show_idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z plex_show_idx
  // [3] plex_sprite_idx = 0 -- vbuz1=vbuc1 
  sta.z plex_sprite_idx
  // [4] plex_sprite_msb = 1 -- vbuz1=vbuc1 
  lda #1
  sta.z plex_sprite_msb
  // [5] plex_free_next = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z plex_free_next
  // [6] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [7] call main
  jsr main
  // __start::@return
  // [8] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
  // The x-positions of the multiplexer sprites (0x000-0x1ff)
  PLEX_XPOS: .fill 2*PLEX_COUNT, 0
.segment Data
  // The y-positions of the multiplexer sprites.
  PLEX_YPOS: .fill PLEX_COUNT, 0
.segment Data
  // The sprite pointers for the multiplexed sprites
  PLEX_PTR: .fill PLEX_COUNT, 0
.segment Data
  // Indexes of the plex-sprites sorted by sprite y-position. Each call to plexSort() will fix the sorting if changes to the Y-positions have ruined it.
  PLEX_SORTED_IDX: .fill PLEX_COUNT, 0
.segment Data
  // Contains the Y-position where each sprite is free again. PLEX_FREE_YPOS[s] holds the Y-position where sprite s is free to use again.
  PLEX_FREE_YPOS: .fill 8, 0
.segment Data
  .align $100
YSIN:
.var min = 50
    .var max = 250-21
    .var ampl = max-min;
    .for(var i=0;i<256;i++)
        .byte round(min+(ampl/2)+(ampl/2)*sin(toRadians(360*i/256)))

.segment Data
.pc = $2000 "SPRITE"
SPRITE:
.var pic = LoadPicture("balloon.png", List().add($000000, $ffffff))
    .for (var y=0; y<21; y++)
        .for (var x=0;x<3; x++)
            .byte pic.getSinglecolorByte(x,y)


