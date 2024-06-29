  // Commodore 64 PRG executable file
.file [name="fire.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A KickC version of the fire routine from the CC65 samples
// (w)2002 by groepaz/hitmen
// Cleanup and porting to CC65 by Ullrich von Bassewitz and Greg King .
// Ported to KickC by Jesper Gravgaard.
// Original source https://github.com/cc65/cc65/blob/master/samples/fire.c
  // Global constants and variables

    // constants
  /// SID Channel Control Register Noise Waveform
  .label SID_CONTROL_NOISE = $80
  /// The colors of the C64
  .label BLACK = 0
  .label YELLOW = 7
  .label OFFSET_STRUCT_MOS6581_SID_CH3_FREQ = $e
  .label OFFSET_STRUCT_MOS6581_SID_CH3_CONTROL = $12
  .label OFFSET_STRUCT_MOS6581_SID_CH3_OSC = $1b
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MOS6569_VICII_BG_COLOR = $21
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  /// The SID MOS 6581/8580
  .label SID = $d400
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// Color Ram
  .label COLS = $d800
  .label SCREEN1 = $3800
  .label SCREEN2 = $3c00
  .label BUFFER = $4000
  .label CHARSET = $3000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = (>(SCREEN1&$3fff)*4)|(>CHARSET)/4&$f
  .const toD0182_return = (>(SCREEN2&$3fff)*4)|(>CHARSET)/4&$f

    // variables

    // asm { sei  }
  sei
  // [1] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [2] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) = BLACK -- _deref_pbuc1=vbuc2 
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR
  // [3] call fillscreen
  // [21] phi from main to fillscreen [phi:main->fillscreen]
  // [21] phi fillscreen::screen#6 = BUFFER [phi:main->fillscreen#0] -- pbuz1=pbuc1 
  lda #<BUFFER
  sta.z fillscreen.screen
  lda #>BUFFER
  sta.z fillscreen.screen+1
  // [21] phi fillscreen::fill#5 = 0 [phi:main->fillscreen#1] -- vbuxx=vbuc1 
  ldx #0
  jsr fillscreen
  // [4] phi from main to main::@5 [phi:main->main::@5]
  // main::@5
  // [5] call fillscreen
  // [21] phi from main::@5 to fillscreen [phi:main::@5->fillscreen]
  // [21] phi fillscreen::screen#6 = SCREEN1 [phi:main::@5->fillscreen#0] -- pbuz1=pbuc1 
  lda #<SCREEN1
  sta.z fillscreen.screen
  lda #>SCREEN1
  sta.z fillscreen.screen+1
  // [21] phi fillscreen::fill#5 = 0 [phi:main::@5->fillscreen#1] -- vbuxx=vbuc1 
  ldx #0
  jsr fillscreen
  // [6] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [7] call fillscreen
  // [21] phi from main::@6 to fillscreen [phi:main::@6->fillscreen]
  // [21] phi fillscreen::screen#6 = SCREEN2 [phi:main::@6->fillscreen#0] -- pbuz1=pbuc1 
  lda #<SCREEN2
  sta.z fillscreen.screen
  lda #>SCREEN2
  sta.z fillscreen.screen+1
  // [21] phi fillscreen::fill#5 = 0 [phi:main::@6->fillscreen#1] -- vbuxx=vbuc1 
  ldx #0
  jsr fillscreen
  // [8] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [9] call fillscreen
  // [21] phi from main::@7 to fillscreen [phi:main::@7->fillscreen]
  // [21] phi fillscreen::screen#6 = COLS [phi:main::@7->fillscreen#0] -- pbuz1=pbuc1 
  lda #<COLS
  sta.z fillscreen.screen
  lda #>COLS
  sta.z fillscreen.screen+1
  // [21] phi fillscreen::fill#5 = YELLOW [phi:main::@7->fillscreen#1] -- vbuxx=vbuc1 
  ldx #YELLOW
  jsr fillscreen
  // main::sid_rnd_init1
  // [10] *((unsigned int *)SID+OFFSET_STRUCT_MOS6581_SID_CH3_FREQ) = $ffff -- _deref_pwuc1=vwuc2 
  lda #<$ffff
  sta SID+OFFSET_STRUCT_MOS6581_SID_CH3_FREQ
  lda #>$ffff
  sta SID+OFFSET_STRUCT_MOS6581_SID_CH3_FREQ+1
  // [11] *((char *)SID+OFFSET_STRUCT_MOS6581_SID_CH3_CONTROL) = SID_CONTROL_NOISE -- _deref_pbuc1=vbuc2 
  lda #SID_CONTROL_NOISE
  sta SID+OFFSET_STRUCT_MOS6581_SID_CH3_CONTROL
  // [12] phi from main::sid_rnd_init1 to main::@2 [phi:main::sid_rnd_init1->main::@2]
  // main::@2
  // [13] call makecharset
  // [28] phi from main::@2 to makecharset [phi:main::@2->makecharset]
  jsr makecharset
  // [14] phi from main::@2 main::@4 to main::@1 [phi:main::@2/main::@4->main::@1]
  // main::@1
__b1:
  // [15] call fire
  // [60] phi from main::@1 to fire [phi:main::@1->fire]
  // [60] phi fire::screen#0 = SCREEN1 [phi:main::@1->fire#0] -- pbuz1=pbuc1 
  lda #<SCREEN1
  sta.z fire.screen
  lda #>SCREEN1
  sta.z fire.screen+1
  jsr fire
  // [16] phi from main::@1 to main::toD0181 [phi:main::@1->main::toD0181]
  // main::toD0181
  // main::@3
  // [17] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [18] call fire
  // [60] phi from main::@3 to fire [phi:main::@3->fire]
  // [60] phi fire::screen#0 = SCREEN2 [phi:main::@3->fire#0] -- pbuz1=pbuc1 
  lda #<SCREEN2
  sta.z fire.screen
  lda #>SCREEN2
  sta.z fire.screen+1
  jsr fire
  // [19] phi from main::@3 to main::toD0182 [phi:main::@3->main::toD0182]
  // main::toD0182
  // main::@4
  // [20] *D018 = main::toD0182_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0182_return
  sta D018
  jmp __b1
}

    // code segment
.segment Code
  // fire
// Animate the fire on the passed screen. Uses BUFFER to store the current values.
// void fire(char *screenbase)
fire: {

    // constants

    // variables

  .label buffer = 4
  .label buffer_1 = $c
  .label screen = $a
  .label screen_1 = 2
    // [61] fire::screen#12 = fire::screen#0 -- pbuz1=pbuz2 
  lda.z screen
  sta.z screen_1
  lda.z screen+1
  sta.z screen_1+1
  // [62] phi from fire to fire::@1 [phi:fire->fire::@1]
  // [62] phi fire::screen#4 = fire::screen#12 [phi:fire->fire::@1#0] -- register_copy 
  // [62] phi fire::buffer#4 = BUFFER [phi:fire->fire::@1#1] -- pbuz1=pbuc1 
  lda #<BUFFER
  sta.z buffer
  lda #>BUFFER
  sta.z buffer+1
  // fire::@1
__b1:
  // [63] if(fire::buffer#4!=BUFFER+(unsigned int)$18*$28) goto fire::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z buffer+1
  cmp #>BUFFER+$18*$28
  bne __b2
  lda.z buffer
  cmp #<BUFFER+$18*$28
  bne __b2
  // fire::@3
  // [64] fire::screen#1 = fire::screen#0 + (unsigned int)$18*$28 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z screen
  clc
  adc #<$18*$28
  sta.z screen
  lda.z screen+1
  adc #>$18*$28
  sta.z screen+1
  // [65] phi from fire::@3 to fire::@6 [phi:fire::@3->fire::@6]
  // [65] phi fire::screen#10 = fire::screen#1 [phi:fire::@3->fire::@6#0] -- register_copy 
  // [65] phi fire::buffer#10 = BUFFER+(unsigned int)$18*$28 [phi:fire::@3->fire::@6#1] -- pbuz1=pbuc1 
  lda #<BUFFER+$18*$28
  sta.z buffer_1
  lda #>BUFFER+$18*$28
  sta.z buffer_1+1
  // fire::@6
__b6:
  // [66] if(fire::buffer#10!=BUFFER+(unsigned int)$19*$28) goto fire::sid_rnd1 -- pbuz1_neq_pbuc1_then_la1 
  lda.z buffer_1+1
  cmp #>BUFFER+$19*$28
  bne sid_rnd1
  lda.z buffer_1
  cmp #<BUFFER+$19*$28
  bne sid_rnd1
  // fire::@return
  // [67] return 
  rts
  // fire::sid_rnd1
sid_rnd1:
  // [68] fire::sid_rnd1_return#0 = *((char *)SID+OFFSET_STRUCT_MOS6581_SID_CH3_OSC) -- vbuaa=_deref_pbuc1 
  lda SID+OFFSET_STRUCT_MOS6581_SID_CH3_OSC
  // fire::@7
  // [69] fire::$13 = fire::sid_rnd1_return#0 >> 4 -- vbuaa=vbuaa_ror_4 
  lsr
  lsr
  lsr
  lsr
  // [70] fire::$14 = $30 + fire::$13 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #$30
  // [71] *fire::buffer#10 = fire::$14 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (buffer_1),y
  // [72] *fire::screen#10 = *fire::buffer#10 -- _deref_pbuz1=_deref_pbuz2 
  lda (buffer_1),y
  sta (screen),y
  // [73] fire::screen#3 = ++ fire::screen#10 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [74] fire::buffer#3 = ++ fire::buffer#10 -- pbuz1=_inc_pbuz1 
  inc.z buffer_1
  bne !+
  inc.z buffer_1+1
!:
  // [65] phi from fire::@7 to fire::@6 [phi:fire::@7->fire::@6]
  // [65] phi fire::screen#10 = fire::screen#3 [phi:fire::@7->fire::@6#0] -- register_copy 
  // [65] phi fire::buffer#10 = fire::buffer#3 [phi:fire::@7->fire::@6#1] -- register_copy 
  jmp __b6
  // fire::@2
__b2:
  // [75] fire::$4 = fire::buffer#4[$28-1] + fire::buffer#4[$28-1] -- vbuaa=pbuz1_derefidx_vbuc1_plus_pbuz1_derefidx_vbuc1 
  ldy #$28-1
  lda (buffer),y
  clc
  adc (buffer),y
  // [76] fire::$5 = fire::$4 + fire::buffer#4[$28] -- vbuaa=vbuaa_plus_pbuz1_derefidx_vbuc1 
  ldy #$28
  clc
  adc (buffer),y
  // [77] fire::$6 = fire::$5 + fire::buffer#4[$29] -- vbuaa=vbuaa_plus_pbuz1_derefidx_vbuc1 
  ldy #$29
  clc
  adc (buffer),y
  // [78] fire::c#0 = fire::$6 >> 2 -- vbuaa=vbuaa_ror_2 
  lsr
  lsr
  // [79] if(fire::c#0<2+1) goto fire::@4 -- vbuaa_lt_vbuc1_then_la1 
  cmp #2+1
  bcc __b4
  // fire::@5
  // [80] fire::c#1 = fire::c#0 - 3 -- vbuaa=vbuaa_minus_vbuc1 
  sec
  sbc #3
  // [81] phi from fire::@2 fire::@5 to fire::@4 [phi:fire::@2/fire::@5->fire::@4]
  // [81] phi fire::c#2 = fire::c#0 [phi:fire::@2/fire::@5->fire::@4#0] -- register_copy 
  // fire::@4
__b4:
  // [82] *fire::buffer#4 = fire::c#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (buffer),y
  // [83] *fire::screen#4 = *fire::buffer#4 -- _deref_pbuz1=_deref_pbuz2 
  lda (buffer),y
  sta (screen_1),y
  // [84] fire::screen#2 = ++ fire::screen#4 -- pbuz1=_inc_pbuz1 
  inc.z screen_1
  bne !+
  inc.z screen_1+1
!:
  // [85] fire::buffer#2 = ++ fire::buffer#4 -- pbuz1=_inc_pbuz1 
  inc.z buffer
  bne !+
  inc.z buffer+1
!:
  // [62] phi from fire::@4 to fire::@1 [phi:fire::@4->fire::@1]
  // [62] phi fire::screen#4 = fire::screen#2 [phi:fire::@4->fire::@1#0] -- register_copy 
  // [62] phi fire::buffer#4 = fire::buffer#2 [phi:fire::@4->fire::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // makecharset
// Make a fire-friendly charset in chars $00-$3f of the passed charset
// void makecharset(char *charset)
makecharset: {

    // constants

    // variables

  .label c = 6
  .label font = 4
  .label font1 = 2
  .label i = 7
  .label ii = 8
  .label makecharset__13 = 9
  .label makecharset__15 = $a
  .label makecharset__16 = $a
  .label makecharset__17 = $a
  .label makecharset__18 = $a
    // [29] phi from makecharset to makecharset::@1 [phi:makecharset->makecharset::@1]
  // [29] phi makecharset::font#2 = CHARSET [phi:makecharset->makecharset::@1#0] -- pbuz1=pbuc1 
  lda #<CHARSET
  sta.z font
  lda #>CHARSET
  sta.z font+1
  // makecharset::@1
__b1:
  // [30] if(makecharset::font#2!=CHARSET+1*8) goto makecharset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z font+1
  cmp #>CHARSET+1*8
  beq !__b2+
  jmp __b2
!__b2:
  lda.z font
  cmp #<CHARSET+1*8
  beq !__b2+
  jmp __b2
!__b2:
  // [31] phi from makecharset::@1 to makecharset::@3 [phi:makecharset::@1->makecharset::@3]
  // [31] phi makecharset::font1#2 = CHARSET+(unsigned int)$40*8 [phi:makecharset::@1->makecharset::@3#0] -- pbuz1=pbuc1 
  lda #<CHARSET+$40*8
  sta.z font1
  lda #>CHARSET+$40*8
  sta.z font1+1
  // makecharset::@3
__b3:
  // [32] if(makecharset::font1#2!=CHARSET+$100*8) goto makecharset::@4 -- pbuz1_neq_pbuc1_then_la1 
  lda.z font1+1
  cmp #>CHARSET+$100*8
  beq !__b4+
  jmp __b4
!__b4:
  lda.z font1
  cmp #<CHARSET+$100*8
  beq !__b4+
  jmp __b4
!__b4:
  // [33] phi from makecharset::@3 to makecharset::@5 [phi:makecharset::@3->makecharset::@5]
  // [33] phi makecharset::c#2 = 0 [phi:makecharset::@3->makecharset::@5#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c
  // makecharset::@5
__b5:
  // [34] if(makecharset::c#2<$40) goto makecharset::@6 -- vbuz1_lt_vbuc1_then_la1 
  lda.z c
  cmp #$40
  bcc __b7
  // makecharset::@return
  // [35] return 
  rts
  // [36] phi from makecharset::@5 to makecharset::@6 [phi:makecharset::@5->makecharset::@6]
__b7:
  // [36] phi makecharset::bc#6 = 0 [phi:makecharset::@5->makecharset::@6#0] -- vbuxx=vbuc1 
  ldx #0
  // [36] phi makecharset::i#2 = 0 [phi:makecharset::@5->makecharset::@6#1] -- vbuz1=vbuc1 
  txa
  sta.z i
  // makecharset::@6
__b6:
  // [37] if(makecharset::i#2<8) goto makecharset::@8 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #8
  bcc __b10
  // makecharset::@7
  // [38] makecharset::c#1 = ++ makecharset::c#2 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [33] phi from makecharset::@7 to makecharset::@5 [phi:makecharset::@7->makecharset::@5]
  // [33] phi makecharset::c#2 = makecharset::c#1 [phi:makecharset::@7->makecharset::@5#0] -- register_copy 
  jmp __b5
  // [39] phi from makecharset::@6 to makecharset::@8 [phi:makecharset::@6->makecharset::@8]
__b10:
  // [39] phi makecharset::b#2 = 0 [phi:makecharset::@6->makecharset::@8#0] -- vbuyy=vbuc1 
  ldy #0
  // [39] phi makecharset::bc#3 = makecharset::bc#6 [phi:makecharset::@6->makecharset::@8#1] -- register_copy 
  // [39] phi makecharset::ii#2 = 0 [phi:makecharset::@6->makecharset::@8#2] -- vbuz1=vbuc1 
  tya
  sta.z ii
  // makecharset::@8
__b8:
  // [40] if(makecharset::ii#2<8) goto makecharset::@9 -- vbuz1_lt_vbuc1_then_la1 
  lda.z ii
  cmp #8
  bcc __b9
  // makecharset::@10
  // [41] makecharset::$17 = (unsigned int)makecharset::c#2 -- vwuz1=_word_vbuz2 
  lda.z c
  sta.z makecharset__17
  lda #0
  sta.z makecharset__17+1
  // [42] makecharset::$15 = makecharset::$17 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z makecharset__15
  rol.z makecharset__15+1
  asl.z makecharset__15
  rol.z makecharset__15+1
  asl.z makecharset__15
  rol.z makecharset__15+1
  // [43] makecharset::$16 = makecharset::$15 + makecharset::i#2 -- vwuz1=vwuz1_plus_vbuz2 
  lda.z i
  clc
  adc.z makecharset__16
  sta.z makecharset__16
  bcc !+
  inc.z makecharset__16+1
!:
  // [44] makecharset::$18 = CHARSET+1*8 + makecharset::$16 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z makecharset__18
  clc
  adc #<CHARSET+1*8
  sta.z makecharset__18
  lda.z makecharset__18+1
  adc #>CHARSET+1*8
  sta.z makecharset__18+1
  // [45] *makecharset::$18 = makecharset::b#2 -- _deref_pbuz1=vbuyy 
  tya
  ldy #0
  sta (makecharset__18),y
  // [46] makecharset::i#1 = ++ makecharset::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [36] phi from makecharset::@10 to makecharset::@6 [phi:makecharset::@10->makecharset::@6]
  // [36] phi makecharset::bc#6 = makecharset::bc#3 [phi:makecharset::@10->makecharset::@6#0] -- register_copy 
  // [36] phi makecharset::i#2 = makecharset::i#1 [phi:makecharset::@10->makecharset::@6#1] -- register_copy 
  jmp __b6
  // makecharset::@9
__b9:
  // [47] makecharset::bc#1 = makecharset::bc#3 + makecharset::c#2 -- vbuxx=vbuxx_plus_vbuz1 
  txa
  clc
  adc.z c
  tax
  // [48] if(makecharset::bc#1<$3f+1) goto makecharset::@11 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$3f+1
  bcc __b11
  // makecharset::@12
  // [49] makecharset::bc#2 = makecharset::bc#1 - $40 -- vbuxx=vbuxx_minus_vbuc1 
  txa
  axs #$40
  // [50] makecharset::$11 = makecharset::i#2 & 1 -- vbuaa=vbuz1_band_vbuc1 
  lda #1
  and.z i
  // [51] makecharset::$12 = makecharset::ii#2 + makecharset::$11 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z ii
  // [52] makecharset::$13 = makecharset::$12 & 7 -- vbuz1=vbuaa_band_vbuc1 
  and #7
  sta.z makecharset__13
  // [53] makecharset::b#1 = makecharset::b#2 + makecharset::bittab[makecharset::$13] -- vbuyy=vbuyy_plus_pbuc1_derefidx_vbuz1 
  tya
  ldy.z makecharset__13
  clc
  adc bittab,y
  tay
  // [54] phi from makecharset::@12 makecharset::@9 to makecharset::@11 [phi:makecharset::@12/makecharset::@9->makecharset::@11]
  // [54] phi makecharset::b#6 = makecharset::b#1 [phi:makecharset::@12/makecharset::@9->makecharset::@11#0] -- register_copy 
  // [54] phi makecharset::bc#7 = makecharset::bc#2 [phi:makecharset::@12/makecharset::@9->makecharset::@11#1] -- register_copy 
  // makecharset::@11
__b11:
  // [55] makecharset::ii#1 = ++ makecharset::ii#2 -- vbuz1=_inc_vbuz1 
  inc.z ii
  // [39] phi from makecharset::@11 to makecharset::@8 [phi:makecharset::@11->makecharset::@8]
  // [39] phi makecharset::b#2 = makecharset::b#6 [phi:makecharset::@11->makecharset::@8#0] -- register_copy 
  // [39] phi makecharset::bc#3 = makecharset::bc#7 [phi:makecharset::@11->makecharset::@8#1] -- register_copy 
  // [39] phi makecharset::ii#2 = makecharset::ii#1 [phi:makecharset::@11->makecharset::@8#2] -- register_copy 
  jmp __b8
  // makecharset::@4
__b4:
  // [56] *makecharset::font1#2 = $ff -- _deref_pbuz1=vbuc1 
  lda #$ff
  ldy #0
  sta (font1),y
  // [57] makecharset::font1#1 = ++ makecharset::font1#2 -- pbuz1=_inc_pbuz1 
  inc.z font1
  bne !+
  inc.z font1+1
!:
  // [31] phi from makecharset::@4 to makecharset::@3 [phi:makecharset::@4->makecharset::@3]
  // [31] phi makecharset::font1#2 = makecharset::font1#1 [phi:makecharset::@4->makecharset::@3#0] -- register_copy 
  jmp __b3
  // makecharset::@2
__b2:
  // [58] *makecharset::font#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (font),y
  // [59] makecharset::font#1 = ++ makecharset::font#2 -- pbuz1=_inc_pbuz1 
  inc.z font
  bne !+
  inc.z font+1
!:
  // [29] phi from makecharset::@2 to makecharset::@1 [phi:makecharset::@2->makecharset::@1]
  // [29] phi makecharset::font#2 = makecharset::font#1 [phi:makecharset::@2->makecharset::@1#0] -- register_copy 
  jmp __b1
.segment Data
  bittab: .byte 1, 2, 4, 8, $10, $20, $40, $80
}

    // code segment
.segment Code
  // fillscreen
// Fill a screen (1000 chars) with a specific char
// void fillscreen(__zp(2) char *screen, __register(X) char fill)
fillscreen: {

    // constants

    // variables

  .label i = 2
  .label screen = 4
    // [22] phi from fillscreen to fillscreen::@1 [phi:fillscreen->fillscreen::@1]
  // [22] phi fillscreen::i#2 = 0 [phi:fillscreen->fillscreen::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // [22] phi fillscreen::screen#5 = fillscreen::screen#6 [phi:fillscreen->fillscreen::@1#1] -- register_copy 
  // [22] phi from fillscreen::@1 to fillscreen::@1 [phi:fillscreen::@1->fillscreen::@1]
  // [22] phi fillscreen::i#2 = fillscreen::i#1 [phi:fillscreen::@1->fillscreen::@1#0] -- register_copy 
  // [22] phi fillscreen::screen#5 = fillscreen::screen#4 [phi:fillscreen::@1->fillscreen::@1#1] -- register_copy 
  // fillscreen::@1
__b1:
  // [23] *fillscreen::screen#5 = fillscreen::fill#5 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (screen),y
  // [24] fillscreen::screen#4 = ++ fillscreen::screen#5 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [25] fillscreen::i#1 = ++ fillscreen::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [26] if(fillscreen::i#1!=$3e8) goto fillscreen::@1 -- vwuz1_neq_vwuc1_then_la1 
  lda.z i+1
  cmp #>$3e8
  bne __b1
  lda.z i
  cmp #<$3e8
  bne __b1
  // fillscreen::@return
  // [27] return 
  rts
}

    // File Data Internal or Ignore

