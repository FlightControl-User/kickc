  // Commodore 64 PRG executable file
.file [name="roll-sprite-msb.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests rolling sprite MSB by variable amount
  // Global constants and variables

    // constants
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite X position MSB register
  .label SPRITES_XMSB = $d010

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label xpos = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::xpos#2 = $c8 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<$c8
  sta.z xpos
  lda #>$c8
  sta.z xpos+1
  // [1] phi main::s#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::xpos#2 = main::xpos#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::s#2 = main::s#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] position_sprite::spriteno#0 = main::s#2 -- vbuz1=vbuxx 
  stx.z position_sprite.spriteno
  // [3] position_sprite::x#0 = main::xpos#2
  // [4] call position_sprite
  jsr position_sprite
  // main::@2
  // [5] main::xpos#1 = main::xpos#2 + $a -- vwuz1=vwuz1_plus_vbuc1 
  lda #$a
  clc
  adc.z xpos
  sta.z xpos
  bcc !+
  inc.z xpos+1
!:
  // [6] main::s#1 = ++ main::s#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::s#1!=8) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // position_sprite
// void position_sprite(__zp(4) char spriteno, __zp(2) unsigned int x, char y)
position_sprite: {

    // constants
  .const y = $32

    // variables

  .label spriteno = 2
  .label x = 3
    // [9] position_sprite::$1 = position_sprite::spriteno#0 << 1 -- vbuyy=vbuz1_rol_1 
  lda.z spriteno
  asl
  tay
  // [10] SPRITES_YPOS[position_sprite::$1] = position_sprite::y#0 -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #y
  sta SPRITES_YPOS,y
  // [11] position_sprite::$2 = byte0  position_sprite::x#0 -- vbuaa=_byte0_vwuz1 
  lda.z x
  // [12] SPRITES_XPOS[position_sprite::$1] = position_sprite::$2 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta SPRITES_XPOS,y
  // [13] if(position_sprite::x#0>$ff) goto position_sprite::@1 -- vwuz1_gt_vbuc1_then_la1 
  lda.z x+1
  bne __b1
  lda #$ff
  cmp.z x
  bcc __b1
  // position_sprite::@2
  // [14] position_sprite::$4 = 1 << position_sprite::spriteno#0 -- vbuaa=vbuc1_rol_vbuz1 
  lda #1
  ldy.z spriteno
  cpy #0
  beq !e+
!:
  asl
  dey
  bne !-
!e:
  // [15] position_sprite::$5 = position_sprite::$4 ^ $ff -- vbuaa=vbuaa_bxor_vbuc1 
  eor #$ff
  // [16] *SPRITES_XMSB = *SPRITES_XMSB & position_sprite::$5 -- _deref_pbuc1=_deref_pbuc1_band_vbuaa 
  and SPRITES_XMSB
  sta SPRITES_XMSB
  // position_sprite::@return
  // [17] return 
  rts
  // position_sprite::@1
__b1:
  // [18] position_sprite::$6 = 1 << position_sprite::spriteno#0 -- vbuaa=vbuc1_rol_vbuz1 
  lda #1
  ldy.z spriteno
  cpy #0
  beq !e+
!:
  asl
  dey
  bne !-
!e:
  // [19] *SPRITES_XMSB = *SPRITES_XMSB | position_sprite::$6 -- _deref_pbuc1=_deref_pbuc1_bor_vbuaa 
  ora SPRITES_XMSB
  sta SPRITES_XMSB
  rts
}

    // File Data Internal or Ignore

