// Illustrates a problem with a missing fragment - pbuc1_derefidx_vwuz1=vbuz2
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Commodore 64 PRG executable file
.file [name="scan-desire-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  /// The colors of the C64
  .const BLACK = 0
  .const WHITE = 1
  .const RED = 2
  .const GREEN = 5
  .const BLUE = 6
  .const YELLOW = 7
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
.segment Code
main: {
    .label y = $14
    .label x = $15
    // init()
    jsr init
    lda #0
    sta.z x
  __b1:
    // for (byte x = 0; x < 16; x++ )
    lda.z x
    cmp #$10
    bcc __b4
  __b5:
    jmp __b5
  __b4:
    lda #0
    sta.z y
  __b2:
    // for (byte y = 0; y < 9; y++)
    lda.z y
    cmp #9
    bcc __b3
    // for (byte x = 0; x < 16; x++ )
    inc.z x
    jmp __b1
  __b3:
    // byte z = x+y
    lda.z x
    clc
    adc.z y
    // byte tile = level_address[z]
    tax
    ldy level_address,x
    // draw_block(tile,x,y,YELLOW)
    ldx.z x
    jsr draw_block
    // for (byte y = 0; y < 9; y++)
    inc.z y
    jmp __b2
}
init: {
    .const toD0181_return = (>(screen&$3fff)*4)|(>charset)/4&$f
    // init_sprites()
    jsr init_sprites
    // memset(screen, 0, 1000)
    ldx #0
    lda #<screen
    sta.z memset.str
    lda #>screen
    sta.z memset.str+1
    jsr memset
    // memset(colors, BLACK, 1000)
    ldx #BLACK
    lda #<colors
    sta.z memset.str
    lda #>colors
    sta.z memset.str+1
    jsr memset
    // *D018 = toD018(screen, charset)
    lda #toD0181_return
    sta D018
    // asm
    lda #$5b
    sta $d011
    // *BORDER_COLOR = BLACK
    lda #BLACK
    sta BORDER_COLOR
    // *BG_COLOR = BLACK
    sta BG_COLOR
    // *BG_COLOR1 = RED
    lda #RED
    sta BG_COLOR1
    // *BG_COLOR2 = BLUE
    lda #BLUE
    sta BG_COLOR2
    // *BG_COLOR3 = GREEN
    lda #GREEN
    sta BG_COLOR3
    // }
    rts
}
// void draw_block(__register(Y) char tileno, __register(X) char x, __zp($14) char y, char color)
draw_block: {
    .label draw_block__6 = 8
    .label draw_block__8 = $a
    .label draw_block__10 = 6
    .label y = $14
    .label x1 = 6
    .label z = 2
    .label z_1 = 6
    .label draw_block__11 = 4
    .label draw_block__12 = $c
    .label draw_block__13 = $e
    .label draw_block__14 = 8
    .label draw_block__15 = $10
    .label draw_block__16 = $a
    .label draw_block__17 = $12
    .label draw_block__18 = 6
    // tileno = tileno << 2
    tya
    asl
    asl
    tay
    // word x1 = x << 1
    txa
    asl
    sta.z x1
    lda #0
    rol
    sta.z x1+1
    // y = y << 1
    lda.z y
    asl
    // word z = mul8u(y,40)
    tax
    jsr mul8u
    // word z = mul8u(y,40)
    // z = z + x1
    clc
    lda.z z_1
    adc.z z
    sta.z z_1
    lda.z z_1+1
    adc.z z+1
    sta.z z_1+1
    // byte drawtile = tileset[tileno]
    ldx tileset,y
    // screen[z] = drawtile
    lda.z z_1
    clc
    adc #<screen
    sta.z draw_block__11
    lda.z z_1+1
    adc #>screen
    sta.z draw_block__11+1
    txa
    ldy #0
    sta (draw_block__11),y
    // colors[z] = YELLOW
    lda.z z_1
    clc
    adc #<colors
    sta.z draw_block__12
    lda.z z_1+1
    adc #>colors
    sta.z draw_block__12+1
    lda #YELLOW
    sta (draw_block__12),y
    // z+1
    clc
    lda.z z_1
    adc #1
    sta.z draw_block__6
    lda.z z_1+1
    adc #0
    sta.z draw_block__6+1
    // screen[z+1] = 1
    lda.z draw_block__6
    clc
    adc #<screen
    sta.z draw_block__13
    lda.z draw_block__6+1
    adc #>screen
    sta.z draw_block__13+1
    lda #1
    sta (draw_block__13),y
    // colors[z+1] = YELLOW
    lda.z draw_block__14
    clc
    adc #<colors
    sta.z draw_block__14
    lda.z draw_block__14+1
    adc #>colors
    sta.z draw_block__14+1
    lda #YELLOW
    sta (draw_block__14),y
    // z+40
    lda #$28
    clc
    adc.z z_1
    sta.z draw_block__8
    tya
    adc.z z_1+1
    sta.z draw_block__8+1
    // screen[z+40] = 2
    lda.z draw_block__8
    clc
    adc #<screen
    sta.z draw_block__15
    lda.z draw_block__8+1
    adc #>screen
    sta.z draw_block__15+1
    lda #2
    sta (draw_block__15),y
    // colors[z+40] = YELLOW
    lda.z draw_block__16
    clc
    adc #<colors
    sta.z draw_block__16
    lda.z draw_block__16+1
    adc #>colors
    sta.z draw_block__16+1
    lda #YELLOW
    sta (draw_block__16),y
    // z+41
    lda #$29
    clc
    adc.z draw_block__10
    sta.z draw_block__10
    bcc !+
    inc.z draw_block__10+1
  !:
    // screen[z+41] = 3
    lda.z draw_block__10
    clc
    adc #<screen
    sta.z draw_block__17
    lda.z draw_block__10+1
    adc #>screen
    sta.z draw_block__17+1
    lda #3
    ldy #0
    sta (draw_block__17),y
    // colors[z+41] = YELLOW
    lda.z draw_block__18
    clc
    adc #<colors
    sta.z draw_block__18
    lda.z draw_block__18+1
    adc #>colors
    sta.z draw_block__18+1
    lda #YELLOW
    sta (draw_block__18),y
    // }
    rts
}
init_sprites: {
    // *SPRITES_ENABLE = %00000001
    lda #1
    sta SPRITES_ENABLE
    // *SPRITES_EXPAND_X = 0
    // one sprite enabled
    lda #0
    sta SPRITES_EXPAND_X
    // *SPRITES_EXPAND_Y = 0
    sta SPRITES_EXPAND_Y
    // *SPRITES_XMSB = 0
    sta SPRITES_XMSB
    // *SPRITES_COLOR = WHITE
    lda #WHITE
    sta SPRITES_COLOR
    // *SPRITES_MC = 0
    lda #0
    sta SPRITES_MC
    // }
    rts
}
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, unsigned int num)
memset: {
    .label end = 6
    .label dst = 2
    .label str = 2
    // char* end = (char*)str + num
    lda.z str
    clc
    adc #<$3e8
    sta.z end
    lda.z str+1
    adc #>$3e8
    sta.z end+1
  __b2:
    // for(char* dst = str; dst!=end; dst++)
    lda.z dst+1
    cmp.z end+1
    bne __b3
    lda.z dst
    cmp.z end
    bne __b3
    // }
    rts
  __b3:
    // *dst = c
    txa
    ldy #0
    sta (dst),y
    // for(char* dst = str; dst!=end; dst++)
    inc.z dst
    bne !+
    inc.z dst+1
  !:
    jmp __b2
}
// Perform binary multiplication of two unsigned 8-bit chars into a 16-bit unsigned int
// __zp(2) unsigned int mul8u(__register(X) char a, char b)
mul8u: {
    .const b = $28
    .label mb = 4
    .label res = 2
    .label return = 2
    lda #<b
    sta.z mb
    lda #>b
    sta.z mb+1
    lda #<0
    sta.z res
    sta.z res+1
  __b1:
    // while(a!=0)
    cpx #0
    bne __b2
    // }
    rts
  __b2:
    // a&1
    txa
    and #1
    // if( (a&1) != 0)
    cmp #0
    beq __b3
    // res = res + mb
    clc
    lda.z res
    adc.z mb
    sta.z res
    lda.z res+1
    adc.z mb+1
    sta.z res+1
  __b3:
    // a = a>>1
    txa
    lsr
    tax
    // mb = mb<<1
    asl.z mb
    rol.z mb+1
    jmp __b1
}
