  // Commodore 64 PRG executable file
.file [name="signed-words.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  .label WHITE = 1
  .label g = -5
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite X position MSB register
  .label SPRITES_XMSB = $d010
  /// Sprite colors register for sprite #0
  .label SPRITES_COLOR = $d027
  /// Sprite enable register
  .label SPRITES_ENABLE = $d015
  /// Sprite expand Y register
  .label SPRITES_EXPAND_Y = $d017
  /// Sprite expand X register
  .label SPRITES_EXPAND_X = $d01d
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
  .label SCREEN = $400
  .label SPRITES_PTR = SCREEN+$3f8
  .label SPRITE = $2000

    // variables

  .label xpos = 2
  .label xvel = 4
  .label ypos = 6
  .label yvel = 8
  .label yvel_1 = $a
  .label yvel_init = $c
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call init
  jsr init
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi yvel_init#15 = $64 [phi:main->main::@1#0] -- vwsz1=vwsc1 
  lda #<$64
  sta.z yvel_init
  lda #>$64
  sta.z yvel_init+1
  // [2] phi xvel#14 = $c8 [phi:main->main::@1#1] -- vwsz1=vwsc1 
  lda #<$c8
  sta.z xvel
  lda #>$c8
  sta.z xvel+1
  // [2] phi ypos#15 = 0 [phi:main->main::@1#2] -- vwsz1=vwsc1 
  lda #<0
  sta.z ypos
  sta.z ypos+1
  // [2] phi xpos#14 = 0 [phi:main->main::@1#3] -- vwsz1=vwsc1 
  sta.z xpos
  sta.z xpos+1
  // [2] phi yvel#14 = $64 [phi:main->main::@1#4] -- vwsz1=vwsc1 
  lda #<$64
  sta.z yvel_1
  lda #>$64
  sta.z yvel_1+1
  // [2] phi from main::@1 main::@2 to main::@1 [phi:main::@1/main::@2->main::@1]
  // [2] phi yvel_init#15 = yvel_init#15 [phi:main::@1/main::@2->main::@1#0] -- register_copy 
  // [2] phi xvel#14 = xvel#14 [phi:main::@1/main::@2->main::@1#1] -- register_copy 
  // [2] phi ypos#15 = ypos#15 [phi:main::@1/main::@2->main::@1#2] -- register_copy 
  // [2] phi xpos#14 = xpos#14 [phi:main::@1/main::@2->main::@1#3] -- register_copy 
  // [2] phi yvel#14 = yvel#14 [phi:main::@1/main::@2->main::@1#4] -- register_copy 
  // main::@1
__b1:
  // [3] if(*RASTER!=$ff) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b1
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call anim
  jsr anim
  jmp __b1
}

    // code segment
.segment Code
  // init
// Fill and show a sprite, clear the screen
// void init()
init: {

    // constants

    // variables

  .label sc = $e
    // [6] *SPRITES_ENABLE = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta SPRITES_ENABLE
  // [7] *SPRITES_EXPAND_X = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SPRITES_EXPAND_X
  // [8] *SPRITES_EXPAND_Y = 0 -- _deref_pbuc1=vbuc2 
  sta SPRITES_EXPAND_Y
  // [9] *SPRITES_XPOS = $64 -- _deref_pbuc1=vbuc2 
  lda #$64
  sta SPRITES_XPOS
  // [10] *SPRITES_YPOS = $64 -- _deref_pbuc1=vbuc2 
  sta SPRITES_YPOS
  // [11] *SPRITES_COLOR = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta SPRITES_COLOR
  // [12] *SPRITES_PTR = (char)SPRITE/$40 -- _deref_pbuc1=vbuc2 
  lda #SPRITE/$40
  sta SPRITES_PTR
  // [13] phi from init to init::@1 [phi:init->init::@1]
  // [13] phi init::sc#2 = SCREEN [phi:init->init::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z sc
  lda #>SCREEN
  sta.z sc+1
  // init::@1
__b1:
  // [14] if(init::sc#2!=SCREEN+$3e8) goto init::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z sc+1
  cmp #>SCREEN+$3e8
  bne __b2
  lda.z sc
  cmp #<SCREEN+$3e8
  bne __b2
  // [15] phi from init::@1 to init::@3 [phi:init::@1->init::@3]
  // [15] phi init::i#2 = 0 [phi:init::@1->init::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // [15] phi from init::@3 to init::@3 [phi:init::@3->init::@3]
  // [15] phi init::i#2 = init::i#1 [phi:init::@3->init::@3#0] -- register_copy 
  // init::@3
__b3:
  // [16] SPRITE[init::i#2] = $ff -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #$ff
  sta SPRITE,x
  // [17] init::i#1 = ++ init::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [18] if(init::i#1!=$40) goto init::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$40
  bne __b3
  // init::@return
  // [19] return 
  rts
  // init::@2
__b2:
  // [20] *init::sc#2 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (sc),y
  // [21] init::sc#1 = ++ init::sc#2 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [13] phi from init::@2 to init::@1 [phi:init::@2->init::@1]
  // [13] phi init::sc#2 = init::sc#1 [phi:init::@2->init::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // anim
// void anim()
anim: {

    // constants

    // variables

  .label anim__5 = $10
  .label anim__7 = $12
  .label sprite_x = $10
  .label sprite_y = $12
    // [22] if(ypos#15>=0) goto anim::@1 -- vwsz1_ge_0_then_la1 
  lda.z ypos+1
  bpl __b1
  // anim::@2
  // [23] xvel#16 = - xvel#14 -- vwsz1=_neg_vwsz1 
  lda #0
  sec
  sbc.z xvel
  sta.z xvel
  lda #0
  sbc.z xvel+1
  sta.z xvel+1
  // [24] yvel_init#2 = yvel_init#15 - $a -- vwsz1=vwsz1_minus_vbsc1 
  lda.z yvel_init
  sec
  sbc #$a
  sta.z yvel_init
  lda.z yvel_init+1
  sbc #>$a
  sta.z yvel_init+1
  // [25] if(yvel_init#2>=-$c8) goto anim::@4 -- vwsz1_ge_vwsc1_then_la1 
  lda.z yvel_init
  cmp #<-$c8
  lda.z yvel_init+1
  sbc #>-$c8
  bvc !+
  eor #$80
!:
  bpl __b3
  // [27] phi from anim::@2 to anim::@3 [phi:anim::@2->anim::@3]
  // [27] phi yvel#3 = $c8 [phi:anim::@2->anim::@3#0] -- vwsz1=vwsc1 
  lda #<$c8
  sta.z yvel
  lda #>$c8
  sta.z yvel+1
  // [26] phi from anim::@2 to anim::@4 [phi:anim::@2->anim::@4]
  // anim::@4
  // [27] phi from anim::@4 to anim::@3 [phi:anim::@4->anim::@3]
  // [27] phi yvel#3 = yvel_init#2 [phi:anim::@4->anim::@3#0] -- register_copy 
  // anim::@3
__b3:
  // [28] yvel#23 = yvel#3 -- vwsz1=vwsz2 
  lda.z yvel
  sta.z yvel_1
  lda.z yvel+1
  sta.z yvel_1+1
  // [29] phi from anim::@3 to anim::@1 [phi:anim::@3->anim::@1]
  // [29] phi yvel_init#12 = yvel#3 [phi:anim::@3->anim::@1#0] -- register_copy 
  // [29] phi ypos#11 = 0 [phi:anim::@3->anim::@1#1] -- vwsz1=vbsc1 
  lda #<0
  sta.z ypos
  sta.z ypos+1
  // [29] phi xvel#11 = xvel#16 [phi:anim::@3->anim::@1#2] -- register_copy 
  // [29] phi xpos#10 = 0 [phi:anim::@3->anim::@1#3] -- vwsz1=vbsc1 
  sta.z xpos
  sta.z xpos+1
  // [29] phi yvel#10 = yvel#23 [phi:anim::@3->anim::@1#4] -- register_copy 
  // [29] phi from anim to anim::@1 [phi:anim->anim::@1]
  // [29] phi yvel_init#12 = yvel_init#15 [phi:anim->anim::@1#0] -- register_copy 
  // [29] phi ypos#11 = ypos#15 [phi:anim->anim::@1#1] -- register_copy 
  // [29] phi xvel#11 = xvel#14 [phi:anim->anim::@1#2] -- register_copy 
  // [29] phi xpos#10 = xpos#14 [phi:anim->anim::@1#3] -- register_copy 
  // [29] phi yvel#10 = yvel#14 [phi:anim->anim::@1#4] -- register_copy 
  // anim::@1
__b1:
  // [30] yvel#11 = yvel#10 + g -- vwsz1=vwsz1_plus_vwsc1 
  clc
  lda.z yvel_1
  adc #<g
  sta.z yvel_1
  lda.z yvel_1+1
  adc #>g
  sta.z yvel_1+1
  // [31] xpos#11 = xpos#10 + xvel#11 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z xpos
  adc.z xvel
  sta.z xpos
  lda.z xpos+1
  adc.z xvel+1
  sta.z xpos+1
  // [32] ypos#12 = ypos#11 + yvel#11 -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z ypos
  adc.z yvel_1
  sta.z ypos
  lda.z ypos+1
  adc.z yvel_1+1
  sta.z ypos+1
  // [33] anim::$5 = xpos#11 >> 7 -- vwsz1=vwsz2_ror_7 
  lda.z xpos+1
  sta.z anim__5
  and #$80
  beq !+
  lda #$ff
!:
  sta.z anim__5+1
  lda.z xpos
  rol
  rol.z anim__5
  rol.z anim__5+1
  // [34] anim::sprite_x#0 = anim::$5 + $a0 -- vwsz1=vwsz1_plus_vwsc1 
  clc
  lda.z sprite_x
  adc #<$a0
  sta.z sprite_x
  lda.z sprite_x+1
  adc #>$a0
  sta.z sprite_x+1
  // [35] anim::$7 = ypos#12 >> 5 -- vwsz1=vwsz2_ror_5 
  lda.z ypos
  sta.z $ff
  lda.z ypos+1
  sta.z anim__7
  lda #0
  bit.z ypos+1
  bpl !+
  lda #$ff
!:
  sta.z anim__7+1
  rol.z $ff
  rol.z anim__7
  rol.z anim__7+1
  rol.z $ff
  rol.z anim__7
  rol.z anim__7+1
  rol.z $ff
  rol.z anim__7
  rol.z anim__7+1
  // [36] anim::sprite_y#0 = $e6 - anim::$7 -- vwsz1=vwsc1_minus_vwsz1 
  lda #<$e6
  sec
  sbc.z sprite_y
  sta.z sprite_y
  lda #>$e6
  sbc.z sprite_y+1
  sta.z sprite_y+1
  // [37] *SPRITES_XPOS = (char)anim::sprite_x#0 -- _deref_pbuc1=_byte_vwsz1 
  lda.z sprite_x
  sta SPRITES_XPOS
  // [38] *SPRITES_YPOS = (char)anim::sprite_y#0 -- _deref_pbuc1=_byte_vwsz1 
  lda.z sprite_y
  sta SPRITES_YPOS
  // [39] anim::$9 = byte1  anim::sprite_x#0 -- vbuaa=_byte1_vwsz1 
  lda.z sprite_x+1
  // [40] *SPRITES_XMSB = anim::$9 -- _deref_pbuc1=vbuaa 
  sta SPRITES_XMSB
  // anim::@return
  // [41] return 
  rts
}

    // File Data Internal or Ignore

