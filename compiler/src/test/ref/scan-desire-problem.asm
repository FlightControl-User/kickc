  // Commodore 64 PRG executable file
.file [name="scan-desire-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem with a missing fragment - pbuc1_derefidx_vwuz1=vbuz2
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// The colors of the C64
  .label BLACK = 0
  .label WHITE = 1
  .label RED = 2
  .label GREEN = 5
  .label BLUE = 6
  .label YELLOW = 7
  /// Sprite X position MSB register
  .label SPRITES_XMSB = $d010
  /// Sprite colors register for sprite #0
  .label SPRITES_COLOR = $d027
  /// Sprite enable register
  .label SPRITES_ENABLE = $d015
  /// Sprite expand Y register
  .label SPRITES_EXPAND_Y = $d017
  /// Sprite multicolor enable register
  .label SPRITES_MC = $d01c
  /// Sprite expand X register
  .label SPRITES_EXPAND_X = $d01d
  /// $D020 Border Color
  .label BORDER_COLOR = $d020
  /// $D021 Background Color 0
  .label BG_COLOR = $d021
  /// $D022 Background Color 1
  .label BG_COLOR1 = $d022
  /// $D023 Background Color 2
  .label BG_COLOR2 = $d023
  /// $D024 Background Color 3
  .label BG_COLOR3 = $d024
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  .label screen = $400
  .label charset = $2000
  .label tileset = $2800
  .label colors = $d800
  .label level_address = $3000

    // variables

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = 2
  .label end = 4
  .label str = 2
    // memset::@1
  // [67] memset::end#0 = (char *)memset::str#3 + $3e8 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z str
  clc
  adc #<$3e8
  sta.z end
  lda.z str+1
  adc #>$3e8
  sta.z end+1
  // [68] memset::dst#4 = (char *)memset::str#3
  // [69] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [69] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [70] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [71] return 
  rts
  // memset::@3
__b3:
  // [72] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [73] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // mul8u
// Perform binary multiplication of two unsigned 8-bit chars into a 16-bit unsigned int
// __zp(2) unsigned int mul8u(__register(X) char a, char b)
mul8u: {

    // constants
  .const b = $28

    // variables

  .label mb = 6
  .label res = 2
  .label return = 2
    // [75] phi from mul8u to mul8u::@1 [phi:mul8u->mul8u::@1]
  // [75] phi mul8u::mb#2 = (unsigned int)mul8u::b#0 [phi:mul8u->mul8u::@1#0] -- vwuz1=vwuc1 
  lda #<b
  sta.z mb
  lda #>b
  sta.z mb+1
  // [75] phi mul8u::res#2 = 0 [phi:mul8u->mul8u::@1#1] -- vwuz1=vwuc1 
  lda #<0
  sta.z res
  sta.z res+1
  // [75] phi mul8u::a#2 = mul8u::a#1 [phi:mul8u->mul8u::@1#2] -- register_copy 
  // mul8u::@1
__b1:
  // [76] if(mul8u::a#2!=0) goto mul8u::@2 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b2
  // mul8u::@return
  // [77] return 
  rts
  // mul8u::@2
__b2:
  // [78] mul8u::$1 = mul8u::a#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [79] if(mul8u::$1==0) goto mul8u::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // mul8u::@4
  // [80] mul8u::res#1 = mul8u::res#2 + mul8u::mb#2 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z res
  adc.z mb
  sta.z res
  lda.z res+1
  adc.z mb+1
  sta.z res+1
  // [81] phi from mul8u::@2 mul8u::@4 to mul8u::@3 [phi:mul8u::@2/mul8u::@4->mul8u::@3]
  // [81] phi mul8u::res#6 = mul8u::res#2 [phi:mul8u::@2/mul8u::@4->mul8u::@3#0] -- register_copy 
  // mul8u::@3
__b3:
  // [82] mul8u::a#0 = mul8u::a#2 >> 1 -- vbuxx=vbuxx_ror_1 
  txa
  lsr
  tax
  // [83] mul8u::mb#1 = mul8u::mb#2 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z mb
  rol.z mb+1
  // [75] phi from mul8u::@3 to mul8u::@1 [phi:mul8u::@3->mul8u::@1]
  // [75] phi mul8u::mb#2 = mul8u::mb#1 [phi:mul8u::@3->mul8u::@1#0] -- register_copy 
  // [75] phi mul8u::res#2 = mul8u::res#6 [phi:mul8u::@3->mul8u::@1#1] -- register_copy 
  // [75] phi mul8u::a#2 = mul8u::a#0 [phi:mul8u::@3->mul8u::@1#2] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label x = $15
  .label y = $14
    // [1] call init
  // [15] phi from main to init [phi:main->init]
  jsr init
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@1
__b1:
  // [3] if(main::x#2<$10) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$10
  bcc __b4
  // [4] phi from main::@1 main::@5 to main::@5 [phi:main::@1/main::@5->main::@5]
  // main::@5
__b5:
  jmp __b5
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [5] phi main::y#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // main::@2
__b2:
  // [6] if(main::y#2<9) goto main::@3 -- vbuz1_lt_vbuc1_then_la1 
  lda.z y
  cmp #9
  bcc __b3
  // main::@4
  // [7] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [2] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [2] phi main::x#2 = main::x#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [8] main::z#0 = main::x#2 + main::y#2 -- vbuaa=vbuz1_plus_vbuz2 
  lda.z x
  clc
  adc.z y
  // [9] main::tile#0 = level_address[main::z#0] -- vbuyy=pbuc1_derefidx_vbuaa 
  tax
  ldy level_address,x
  // [10] draw_block::tileno#0 = main::tile#0
  // [11] draw_block::x#0 = main::x#2 -- vbuxx=vbuz1 
  ldx.z x
  // [12] draw_block::y#0 = main::y#2
  // [13] call draw_block
  jsr draw_block
  // main::@6
  // [14] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [5] phi from main::@6 to main::@2 [phi:main::@6->main::@2]
  // [5] phi main::y#2 = main::y#1 [phi:main::@6->main::@2#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // init
// void init()
init: {

    // constants
  .const toD0181_return = (>(screen&$3fff)*4)|(>charset)/4&$f

    // variables

    // [16] call init_sprites
  jsr init_sprites
  // [17] phi from init to init::@2 [phi:init->init::@2]
  // init::@2
  // [18] call memset
  // [66] phi from init::@2 to memset [phi:init::@2->memset]
  // [66] phi memset::c#4 = 0 [phi:init::@2->memset#0] -- vbuxx=vbuc1 
  ldx #0
  // [66] phi memset::str#3 = (void *)screen [phi:init::@2->memset#1] -- pvoz1=pvoc1 
  lda #<screen
  sta.z memset.str
  lda #>screen
  sta.z memset.str+1
  jsr memset
  // [19] phi from init::@2 to init::@3 [phi:init::@2->init::@3]
  // init::@3
  // [20] call memset
  // [66] phi from init::@3 to memset [phi:init::@3->memset]
  // [66] phi memset::c#4 = BLACK [phi:init::@3->memset#0] -- vbuxx=vbuc1 
  ldx #BLACK
  // [66] phi memset::str#3 = (void *)colors [phi:init::@3->memset#1] -- pvoz1=pvoc1 
  lda #<colors
  sta.z memset.str
  lda #>colors
  sta.z memset.str+1
  jsr memset
  // [21] phi from init::@3 to init::toD0181 [phi:init::@3->init::toD0181]
  // init::toD0181
  // init::@1
  // [22] *D018 = init::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // asm { lda#$5b sta$d011  }
  lda #$5b
  sta $d011
  // [24] *BORDER_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BORDER_COLOR
  // [25] *BG_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  sta BG_COLOR
  // [26] *BG_COLOR1 = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta BG_COLOR1
  // [27] *BG_COLOR2 = BLUE -- _deref_pbuc1=vbuc2 
  lda #BLUE
  sta BG_COLOR2
  // [28] *BG_COLOR3 = GREEN -- _deref_pbuc1=vbuc2 
  lda #GREEN
  sta BG_COLOR3
  // init::@return
  // [29] return 
  rts
}

    // code segment
.segment Code
  // init_sprites
// void init_sprites()
init_sprites: {

    // constants

    // variables

    // [59] *SPRITES_ENABLE = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta SPRITES_ENABLE
  // [60] *SPRITES_EXPAND_X = 0 -- _deref_pbuc1=vbuc2 
  // one sprite enabled
  lda #0
  sta SPRITES_EXPAND_X
  // [61] *SPRITES_EXPAND_Y = 0 -- _deref_pbuc1=vbuc2 
  sta SPRITES_EXPAND_Y
  // [62] *SPRITES_XMSB = 0 -- _deref_pbuc1=vbuc2 
  sta SPRITES_XMSB
  // [63] *SPRITES_COLOR = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta SPRITES_COLOR
  // [64] *SPRITES_MC = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SPRITES_MC
  // init_sprites::@return
  // [65] return 
  rts
}

    // code segment
.segment Code
  // draw_block
// void draw_block(__register(Y) char tileno, __register(X) char x, __zp($14) char y, char color)
draw_block: {

    // constants

    // variables

  .label draw_block__10 = 4
  .label draw_block__11 = 6
  .label draw_block__12 = 8
  .label draw_block__13 = $a
  .label draw_block__14 = $c
  .label draw_block__15 = $e
  .label draw_block__16 = $10
  .label draw_block__17 = $12
  .label draw_block__18 = 4
  .label draw_block__6 = $c
  .label draw_block__8 = $10
  .label x1 = 4
  .label y = $14
  .label z = 2
  .label z_1 = 4
    // [30] draw_block::tileno#1 = draw_block::tileno#0 << 2 -- vbuyy=vbuyy_rol_2 
  tya
  asl
  asl
  tay
  // [31] draw_block::x1#0 = draw_block::x#0 << 1 -- vwuz1=vbuxx_rol_1 
  txa
  asl
  sta.z x1
  lda #0
  rol
  sta.z x1+1
  // [32] draw_block::y#1 = draw_block::y#0 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z y
  asl
  // [33] mul8u::a#1 = draw_block::y#1 -- vbuxx=vbuaa 
  tax
  // [34] call mul8u
  // [74] phi from draw_block to mul8u [phi:draw_block->mul8u]
  jsr mul8u
  // [35] mul8u::return#2 = mul8u::res#2
  // draw_block::@1
  // [36] draw_block::z#0 = mul8u::return#2
  // [37] draw_block::z#1 = draw_block::z#0 + draw_block::x1#0 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z z_1
  adc.z z
  sta.z z_1
  lda.z z_1+1
  adc.z z+1
  sta.z z_1+1
  // [38] draw_block::drawtile#0 = tileset[draw_block::tileno#1] -- vbuxx=pbuc1_derefidx_vbuyy 
  ldx tileset,y
  // [39] draw_block::$11 = screen + draw_block::z#1 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z z_1
  clc
  adc #<screen
  sta.z draw_block__11
  lda.z z_1+1
  adc #>screen
  sta.z draw_block__11+1
  // [40] *draw_block::$11 = draw_block::drawtile#0 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (draw_block__11),y
  // [41] draw_block::$12 = colors + draw_block::z#1 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z z_1
  clc
  adc #<colors
  sta.z draw_block__12
  lda.z z_1+1
  adc #>colors
  sta.z draw_block__12+1
  // [42] *draw_block::$12 = YELLOW -- _deref_pbuz1=vbuc1 
  lda #YELLOW
  sta (draw_block__12),y
  // [43] draw_block::$6 = draw_block::z#1 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z z_1
  adc #1
  sta.z draw_block__6
  lda.z z_1+1
  adc #0
  sta.z draw_block__6+1
  // [44] draw_block::$13 = screen + draw_block::$6 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z draw_block__6
  clc
  adc #<screen
  sta.z draw_block__13
  lda.z draw_block__6+1
  adc #>screen
  sta.z draw_block__13+1
  // [45] *draw_block::$13 = 1 -- _deref_pbuz1=vbuc1 
  lda #1
  sta (draw_block__13),y
  // [46] draw_block::$14 = colors + draw_block::$6 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z draw_block__14
  clc
  adc #<colors
  sta.z draw_block__14
  lda.z draw_block__14+1
  adc #>colors
  sta.z draw_block__14+1
  // [47] *draw_block::$14 = YELLOW -- _deref_pbuz1=vbuc1 
  lda #YELLOW
  sta (draw_block__14),y
  // [48] draw_block::$8 = draw_block::z#1 + $28 -- vwuz1=vwuz2_plus_vbuc1 
  lda #$28
  clc
  adc.z z_1
  sta.z draw_block__8
  tya
  adc.z z_1+1
  sta.z draw_block__8+1
  // [49] draw_block::$15 = screen + draw_block::$8 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z draw_block__8
  clc
  adc #<screen
  sta.z draw_block__15
  lda.z draw_block__8+1
  adc #>screen
  sta.z draw_block__15+1
  // [50] *draw_block::$15 = 2 -- _deref_pbuz1=vbuc1 
  lda #2
  sta (draw_block__15),y
  // [51] draw_block::$16 = colors + draw_block::$8 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z draw_block__16
  clc
  adc #<colors
  sta.z draw_block__16
  lda.z draw_block__16+1
  adc #>colors
  sta.z draw_block__16+1
  // [52] *draw_block::$16 = YELLOW -- _deref_pbuz1=vbuc1 
  lda #YELLOW
  sta (draw_block__16),y
  // [53] draw_block::$10 = draw_block::z#1 + $29 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$29
  clc
  adc.z draw_block__10
  sta.z draw_block__10
  bcc !+
  inc.z draw_block__10+1
!:
  // [54] draw_block::$17 = screen + draw_block::$10 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z draw_block__10
  clc
  adc #<screen
  sta.z draw_block__17
  lda.z draw_block__10+1
  adc #>screen
  sta.z draw_block__17+1
  // [55] *draw_block::$17 = 3 -- _deref_pbuz1=vbuc1 
  lda #3
  ldy #0
  sta (draw_block__17),y
  // [56] draw_block::$18 = colors + draw_block::$10 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z draw_block__18
  clc
  adc #<colors
  sta.z draw_block__18
  lda.z draw_block__18+1
  adc #>colors
  sta.z draw_block__18+1
  // [57] *draw_block::$18 = YELLOW -- _deref_pbuz1=vbuc1 
  lda #YELLOW
  sta (draw_block__18),y
  // draw_block::@return
  // [58] return 
  rts
}

    // File Data Internal or Ignore

