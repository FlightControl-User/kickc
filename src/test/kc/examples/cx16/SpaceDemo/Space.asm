// Example program for the Commander X16
.cpu _65c02
  // Create a D64 disk containing the program and a sprite file
.file [name="Space.prg", type="prg", segments="Program"]
.file [name="SPRITES", type="bin", segments="Sprites"]
.file [name="TILES", type="bin", segments="TileS"]
.file [name="TILEB", type="bin", segments="TileB"]
.file [name="PALETTES", type="bin", segments="Palettes"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
.segmentdef Sprites
.segmentdef TileS
.segmentdef TileB
.segmentdef Palettes

  // The colors of the CX16
  .const BLACK = 0
  .const WHITE = 1
  .const BLUE = 6
  .const VERA_INC_1 = $10
  .const VERA_DCSEL = 2
  .const VERA_ADDRSEL = 1
  .const VERA_VSYNC = 1
  .const VERA_SPRITES_ENABLE = $40
  .const VERA_LAYER1_ENABLE = $20
  .const VERA_LAYER0_ENABLE = $10
  .const VERA_LAYER_WIDTH_64 = $10
  .const VERA_LAYER_WIDTH_128 = $20
  .const VERA_LAYER_WIDTH_256 = $30
  .const VERA_LAYER_WIDTH_MASK = $30
  .const VERA_LAYER_HEIGHT_64 = $40
  .const VERA_LAYER_HEIGHT_128 = $80
  .const VERA_LAYER_HEIGHT_256 = $c0
  .const VERA_LAYER_HEIGHT_MASK = $c0
  // Bit 0-1: Color Depth (0: 1 bpp, 1: 2 bpp, 2: 4 bpp, 3: 8 bpp)
  .const VERA_LAYER_COLOR_DEPTH_1BPP = 0
  .const VERA_LAYER_COLOR_DEPTH_2BPP = 1
  .const VERA_LAYER_COLOR_DEPTH_4BPP = 2
  .const VERA_LAYER_COLOR_DEPTH_8BPP = 3
  .const VERA_LAYER_CONFIG_256C = 8
  .const VERA_TILEBASE_WIDTH_16 = 1
  .const VERA_TILEBASE_HEIGHT_16 = 2
  .const VERA_LAYER_TILEBASE_MASK = $fc
  // VERA Palette address in VRAM  $1FA00 - $1FBFF
  // 256 entries of 2 bytes
  // byte 0 bits 4-7: Green
  // byte 0 bits 0-3: Blue
  // byte 1 bits 0-3: Red
  .const VERA_PALETTE = $1fa00
  // Sprite Attributes address in VERA VRAM $1FC00 - $1FFFF
  .const VERA_SPRITE_ATTR = $1fc00
  .const VERA_SPRITE_8BPP = $8000
  .const NUM_SPRITES = $c
  .const NUM_TILES_SMALL = 4
  .const NUM_TILES_LARGE = 4
  // Addressed used for graphics in main banked memory.
  .const BANK_SPRITES = $2000
  .const BANK_TILES_SMALL = $14000
  .const BANK_TILES_LARGE = $16000
  .const BANK_PALETTE = $18000
  // Addresses used to store graphics in VERA VRAM.
  .const VRAM_SPRITES = 0
  .const VRAM_TILES_SMALL = $14000
  .const VRAM_TILES_LARGE = $14800
  .const SIZEOF_POINTER = 2
  .const SIZEOF_STRUCT_VERA_SPRITE = 8
  .const OFFSET_STRUCT_VERA_SPRITE_X = 2
  .const OFFSET_STRUCT_VERA_SPRITE_Y = 4
  // $9F20 VRAM Address (7:0)
  .label VERA_ADDRX_L = $9f20
  // $9F21 VRAM Address (15:8)
  .label VERA_ADDRX_M = $9f21
  // $9F22 VRAM Address (7:0)
  // Bit 4-7: Address Increment  The following is the amount incremented per value value:increment
  //                             0:0, 1:1, 2:2, 3:4, 4:8, 5:16, 6:32, 7:64, 8:128, 9:256, 10:512, 11:40, 12:80, 13:160, 14:320, 15:640
  // Bit 3: DECR Setting the DECR bit, will decrement instead of increment by the value set by the 'Address Increment' field.
  // Bit 0: VRAM Address (16)
  .label VERA_ADDRX_H = $9f22
  // $9F23	DATA0	VRAM Data port 0
  .label VERA_DATA0 = $9f23
  // $9F24	DATA1	VRAM Data port 1
  .label VERA_DATA1 = $9f24
  // $9F25	CTRL Control
  // Bit 7: Reset
  // Bit 1: DCSEL
  // Bit 2: ADDRSEL
  .label VERA_CTRL = $9f25
  // $9F26	IEN		Interrupt Enable
  // Bit 7: IRQ line (8)
  // Bit 3: AFLOW
  // Bit 2: SPRCOL
  // Bit 1: LINE
  // Bit 0: VSYNC
  .label VERA_IEN = $9f26
  // $9F27	ISR     Interrupt Status
  // Interrupts will be generated for the interrupt sources set in the lower 4 bits of IEN. ISR will indicate the interrupts that have occurred.
  // Writing a 1 to one of the lower 3 bits in ISR will clear that interrupt status. AFLOW can only be cleared by filling the audio FIFO for at least 1/4.
  // Bit 4-7: Sprite Collisions. This field indicates which groups of sprites have collided.
  // Bit 3: AFLOW
  // Bit 2: SPRCOL
  // Bit 1: LINE
  // Bit 0: VSYNC
  .label VERA_ISR = $9f27
  // $9F29	DC_VIDEO (DCSEL=0)
  // Bit 7: Current Field     Read-only bit which reflects the active interlaced field in composite and RGB modes. (0: even, 1: odd)
  // Bit 6: Sprites Enable	Enable output from the Sprites renderer
  // Bit 5: Layer1 Enable	    Enable output from the Layer1 renderer
  // Bit 4: Layer0 Enable	    Enable output from the Layer0 renderer
  // Bit 2: Chroma Disable    Setting 'Chroma Disable' disables output of chroma in NTSC composite mode and will give a better picture on a monochrome display. (Setting this bit will also disable the chroma output on the S-video output.)
  // Bit 0-1: Output Mode     0: Video disabled, 1: VGA output, 2: NTSC composite, 3: RGB interlaced, composite sync (via VGA connector)
  .label VERA_DC_VIDEO = $9f29
  // $9F2A	DC_HSCALE (DCSEL=0)	Active Display H-Scale
  .label VERA_DC_HSCALE = $9f2a
  // $9F2B	DC_VSCALE (DCSEL=0)	Active Display V-Scale
  .label VERA_DC_VSCALE = $9f2b
  // $9F2D	L0_CONFIG   Layer 0 Configuration
  .label VERA_L0_CONFIG = $9f2d
  // $9F2E	L0_MAPBASE	    Layer 0 Map Base Address (16:9)
  .label VERA_L0_MAPBASE = $9f2e
  // Bit 0:	Tile Width (0:8 pixels, 1:16 pixels)
  .label VERA_L0_TILEBASE = $9f2f
  // $9F32	L0_VSCROLL_L	Layer 0 V-Scroll (7:0)
  .label VERA_L0_VSCROLL_L = $9f32
  // $9F33	L0_VSCROLL_H    Layer 0 V-Scroll (11:8)
  .label VERA_L0_VSCROLL_H = $9f33
  // $9F34	L1_CONFIG   Layer 1 Configuration
  .label VERA_L1_CONFIG = $9f34
  // $9F35	L1_MAPBASE	    Layer 1 Map Base Address (16:9)
  .label VERA_L1_MAPBASE = $9f35
  // $9F36	L1_TILEBASE	    Layer 1 Tile Base
  // Bit 2-7: Tile Base Address (16:11)
  // Bit 1:   Tile Height (0:8 pixels, 1:16 pixels)
  // Bit 0:	Tile Width (0:8 pixels, 1:16 pixels)
  .label VERA_L1_TILEBASE = $9f36
  // $9F39	L1_VSCROLL_L	Layer 1 V-Scroll (7:0)
  .label VERA_L1_VSCROLL_L = $9f39
  // $9F3A	L1_VSCROLL_H	Layer 1 V-Scroll (11:8)
  .label VERA_L1_VSCROLL_H = $9f3a
  // $0314	(RAM) IRQ vector - The vector used when the KERNAL serves IRQ interrupts
  .label KERNEL_IRQ = $314
  .label GETIN = $ffe4
  .label PALETTES = 0
  // Variable holding the screen width;
  .label conio_screen_width = $30
  // Variable holding the screen height;
  .label conio_screen_height = $31
  // Variable holding the screen layer on the VERA card with which conio interacts;
  .label conio_screen_layer = $32
  // Variables holding the current map width and map height of the layer.
  .label conio_width = $33
  .label conio_height = $35
  .label conio_rowshift = $37
  .label conio_rowskip = $38
  .label i = $3a
  .label a = $3b
  .label vscroll = $3c
  .label scroll_action = $3e
  .label sprite_offset = $b
  .label CONIO_SCREEN_BANK = $48
  // The screen width
  // The screen height
  // The text screen base address, which is a 16:0 bit value in VERA VRAM.
  // That is 128KB addressable space, thus 17 bits in total.
  // CONIO_SCREEN_TEXT contains bits 15:0 of the address.
  // CONIO_SCREEN_BANK contains bit 16, the the 64K memory bank in VERA VRAM (the upper 17th bit).
  // !!! note that these values are not const for the cx16!
  // This conio implements the two layers of VERA, which can be layer 0 or layer 1.
  // Configuring conio to output to a different layer, will change these fields to the address base
  // configured using VERA_L0_MAPBASE = 0x9f2e or VERA_L1_MAPBASE = 0x9f35.
  // Using the function setscreenlayer(layer) will re-calculate using CONIO_SCREEN_TEXT and CONIO_SCREEN_BASE
  // based on the values of VERA_L0_MAPBASE or VERA_L1_MAPBASE, mapping the base address of the selected layer.
  // The function setscreenlayermapbase(layer,mapbase) allows to configure bit 16:9 of the
  // mapbase address of the time map in VRAM of the selected layer VERA_L0_MAPBASE or VERA_L1_MAPBASE.
  .label CONIO_SCREEN_TEXT = $49
.segment Code
__start: {
    lda #0
    sta.z conio_screen_width
    sta.z conio_screen_height
    lda #1
    sta.z conio_screen_layer
    lda #<0
    sta.z conio_width
    sta.z conio_width+1
    sta.z conio_height
    sta.z conio_height+1
    sta.z conio_rowshift
    sta.z conio_rowskip
    sta.z conio_rowskip+1
    sta.z i
    lda #4
    sta.z a
    lda #<0
    sta.z vscroll
    sta.z vscroll+1
    lda #<2
    sta.z scroll_action
    lda #>2
    sta.z scroll_action+1
    jsr conio_x16_init
    jsr main
    rts
}
// VSYNC Interrupt Routine
irq_vsync: {
    .const vram_sprite_attr_bank = VERA_SPRITE_ATTR>>$10
    .label __2 = $40
    .label __9 = $44
    .label __10 = $44
    .label __12 = $46
    .label __13 = $46
    .label __21 = 6
    .label __22 = $44
    .label __23 = $46
    .label x = 6
    .label vram_sprite_attr = 4
    .label s = 2
    .label vera_layer_set_vertical_scroll1_scroll = $42
    .label __25 = 6
    dec.z a
    lda.z a
    cmp #0
    bne __b1
    lda #4
    sta.z a
    lda #<VERA_SPRITE_ATTR&$ffff
    sta.z vram_sprite_attr
    lda #>VERA_SPRITE_ATTR&$ffff
    sta.z vram_sprite_attr+1
    lda #<0
    sta.z s
    sta.z s+1
  __b6:
    lda.z s+1
    bne !+
    lda.z s
    cmp #NUM_SPRITES
    bcc __b7
  !:
    inc.z i
    lda.z i
    cmp #NUM_SPRITES
    bcc __b1
    lda #0
    sta.z i
  __b1:
    lda.z scroll_action
    sta.z __2
    lda.z scroll_action+1
    sta.z __2+1
    lda.z scroll_action
    bne !+
    dec.z scroll_action+1
  !:
    dec.z scroll_action
    lda.z __2
    ora.z __2+1
    beq __b2
    lda #<2
    sta.z scroll_action
    lda #>2
    sta.z scroll_action+1
    inc.z vscroll
    bne !+
    inc.z vscroll+1
  !:
    lda.z vscroll+1
    bne !+
    lda.z vscroll
    cmp #($20+$40)*2-1+1
    bcc __b12
  !:
    lda #<0
    sta.z vscroll
    sta.z vscroll+1
  __b12:
    lda.z vscroll
    sta.z vera_layer_set_vertical_scroll1_scroll
    lda.z vscroll+1
    sta.z vera_layer_set_vertical_scroll1_scroll+1
    lda.z vera_layer_set_vertical_scroll1_scroll
    ldy vera_layer_vscroll_l
    sty.z $fe
    ldy vera_layer_vscroll_l+1
    sty.z $ff
    ldy #0
    sta ($fe),y
    lda.z vera_layer_set_vertical_scroll1_scroll+1
    ldy vera_layer_vscroll_h
    sty.z $fe
    ldy vera_layer_vscroll_h+1
    sty.z $ff
    ldy #0
    sta ($fe),y
  __b2:
    // Reset the VSYNC interrupt
    lda #VERA_VSYNC
    sta VERA_ISR
    jmp $e034
  __b7:
    lda.z i
    clc
    adc.z s
    sta.z x
    lda #0
    adc.z s+1
    sta.z x+1
    bne !+
    lda.z x
    cmp #NUM_SPRITES
    bcc __b9
  !:
    sec
    lda.z x
    sbc #NUM_SPRITES
    sta.z x
    lda.z x+1
    sbc #0
    sta.z x+1
  __b9:
    asl.z __21
    rol.z __21+1
    clc
    lda.z __25
    adc #<sprites
    sta.z __25
    lda.z __25+1
    adc #>sprites
    sta.z __25+1
    ldy #0
    lda (__25),y
    sta SPRITE_ATTR
    iny
    lda (__25),y
    sta SPRITE_ATTR+1
    lda #3
    and.z s
    sta.z __22
    lda #0
    sta.z __22+1
    lda.z __9+1
    lsr
    lda.z __9
    ror
    sta.z __9+1
    lda #0
    ror
    sta.z __9
    clc
    lda.z __10
    adc #<$28
    sta.z __10
    lda.z __10+1
    adc #>$28
    sta.z __10+1
    lda.z __10
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X
    lda.z __10+1
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X+1
    lda.z s+1
    lsr
    sta.z __23+1
    lda.z s
    ror
    sta.z __23
    lsr.z __23+1
    ror.z __23
    lda.z __12+1
    lsr
    lda.z __12
    ror
    sta.z __12+1
    lda #0
    ror
    sta.z __12
    clc
    lda.z __13
    adc #<$64
    sta.z __13
    lda.z __13+1
    adc #>$64
    sta.z __13+1
    lda.z __13
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y
    lda.z __13+1
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y+1
    lda.z vram_sprite_attr
    sta.z memcpy_to_vram.vdest
    lda.z vram_sprite_attr+1
    sta.z memcpy_to_vram.vdest+1
  // Copy sprite positions to VRAM (the 4 relevant bytes in VERA_SPRITE_ATTR)
    lda #<6
    sta.z memcpy_to_vram.num
    lda #>6
    sta.z memcpy_to_vram.num+1
    ldx #vram_sprite_attr_bank
    jsr memcpy_to_vram
    lda #SIZEOF_STRUCT_VERA_SPRITE
    clc
    adc.z vram_sprite_attr
    sta.z vram_sprite_attr
    bcc !+
    inc.z vram_sprite_attr+1
  !:
    inc.z s
    bne !+
    inc.z s+1
  !:
    jmp __b6
}
// Set initial cursor position
conio_x16_init: {
    // Position cursor at current line
    .label BASIC_CURSOR_LINE = $d6
    .label line = 8
    lda BASIC_CURSOR_LINE
    sta.z line
    jsr vera_layer_mode_text
    jsr screensize
    jsr screenlayer
    ldx #1
    jsr vera_layer_set_textcolor
    lda #BLUE
    ldx #1
    jsr vera_layer_set_backcolor
    ldx #$20
    lda #0
    jsr vera_layer_set_mapbase
    ldx #0
    lda #1
    jsr vera_layer_set_mapbase
    lda.z line
    cmp.z conio_screen_height
    bcc __b1
    ldx.z conio_screen_height
    dex
    stx.z line
  __b1:
    ldx.z line
    jsr gotoxy
    rts
}
main: {
    .const vera_vram_address01_bankaddr = $10000
    .label j = $f
    .label r = 9
    .label j1 = $10
    // Copy sprite palette to VRAM
    // Copy 8* sprite attributes to VRAM    
    .label vram_sprite_attr = $d
    .label s = $a
    jsr memcpy_in_vram
  // We copy the 128 character set of 8 bytes each.
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    sta.z vera_layer_mode_tile.tilewidth
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    lda #<$1a000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$1a000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$1a000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$1a000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    lda #1
    sta.z vera_layer_mode_tile.layer
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    ldx #1
    jsr vera_layer_mode_tile
    jsr screenlayer
    ldx.z conio_screen_layer
    jsr vera_layer_set_textcolor
    ldx.z conio_screen_layer
    lda #BLACK
    jsr vera_layer_set_backcolor
    jsr clrscr
    lda #<BANK_SPRITES
    sta.z LoadFileBanked.address
    lda #>BANK_SPRITES
    sta.z LoadFileBanked.address+1
    lda #<BANK_SPRITES>>$10
    sta.z LoadFileBanked.address+2
    lda #>BANK_SPRITES>>$10
    sta.z LoadFileBanked.address+3
    lda #<filename
    sta.z LoadFileBanked.filename
    lda #>filename
    sta.z LoadFileBanked.filename+1
    jsr LoadFileBanked
    lda #<BANK_TILES_SMALL
    sta.z LoadFileBanked.address
    lda #>BANK_TILES_SMALL
    sta.z LoadFileBanked.address+1
    lda #<BANK_TILES_SMALL>>$10
    sta.z LoadFileBanked.address+2
    lda #>BANK_TILES_SMALL>>$10
    sta.z LoadFileBanked.address+3
    lda #<filename1
    sta.z LoadFileBanked.filename
    lda #>filename1
    sta.z LoadFileBanked.filename+1
    jsr LoadFileBanked
    lda #<BANK_TILES_LARGE
    sta.z LoadFileBanked.address
    lda #>BANK_TILES_LARGE
    sta.z LoadFileBanked.address+1
    lda #<BANK_TILES_LARGE>>$10
    sta.z LoadFileBanked.address+2
    lda #>BANK_TILES_LARGE>>$10
    sta.z LoadFileBanked.address+3
    lda #<filename2
    sta.z LoadFileBanked.filename
    lda #>filename2
    sta.z LoadFileBanked.filename+1
    jsr LoadFileBanked
    lda #<BANK_PALETTE
    sta.z LoadFileBanked.address
    lda #>BANK_PALETTE
    sta.z LoadFileBanked.address+1
    lda #<BANK_PALETTE>>$10
    sta.z LoadFileBanked.address+2
    lda #>BANK_PALETTE>>$10
    sta.z LoadFileBanked.address+3
    lda #<filename3
    sta.z LoadFileBanked.filename
    lda #>filename3
    sta.z LoadFileBanked.filename+1
    jsr LoadFileBanked
  // Copy graphics to the VERA VRAM.
    lda #<$40*$40*NUM_SPRITES/2
    sta.z bnkcpy_vram_address.num
    lda #>$40*$40*NUM_SPRITES/2
    sta.z bnkcpy_vram_address.num+1
    lda #<$40*$40*NUM_SPRITES/2>>$10
    sta.z bnkcpy_vram_address.num+2
    lda #>$40*$40*NUM_SPRITES/2>>$10
    sta.z bnkcpy_vram_address.num+3
    lda #<BANK_SPRITES-2
    sta.z bnkcpy_vram_address.beg
    lda #>BANK_SPRITES-2
    sta.z bnkcpy_vram_address.beg+1
    lda #<BANK_SPRITES-2>>$10
    sta.z bnkcpy_vram_address.beg+2
    lda #>BANK_SPRITES-2>>$10
    sta.z bnkcpy_vram_address.beg+3
    lda #<VRAM_SPRITES
    sta.z bnkcpy_vram_address.vdest
    lda #>VRAM_SPRITES
    sta.z bnkcpy_vram_address.vdest+1
    lda #<VRAM_SPRITES>>$10
    sta.z bnkcpy_vram_address.vdest+2
    lda #>VRAM_SPRITES>>$10
    sta.z bnkcpy_vram_address.vdest+3
    jsr bnkcpy_vram_address
    lda #<$20*$20*NUM_TILES_SMALL/2
    sta.z bnkcpy_vram_address.num
    lda #>$20*$20*NUM_TILES_SMALL/2
    sta.z bnkcpy_vram_address.num+1
    lda #<$20*$20*NUM_TILES_SMALL/2>>$10
    sta.z bnkcpy_vram_address.num+2
    lda #>$20*$20*NUM_TILES_SMALL/2>>$10
    sta.z bnkcpy_vram_address.num+3
    lda #<BANK_TILES_SMALL-2
    sta.z bnkcpy_vram_address.beg
    lda #>BANK_TILES_SMALL-2
    sta.z bnkcpy_vram_address.beg+1
    lda #<BANK_TILES_SMALL-2>>$10
    sta.z bnkcpy_vram_address.beg+2
    lda #>BANK_TILES_SMALL-2>>$10
    sta.z bnkcpy_vram_address.beg+3
    lda #<VRAM_TILES_SMALL
    sta.z bnkcpy_vram_address.vdest
    lda #>VRAM_TILES_SMALL
    sta.z bnkcpy_vram_address.vdest+1
    lda #<VRAM_TILES_SMALL>>$10
    sta.z bnkcpy_vram_address.vdest+2
    lda #>VRAM_TILES_SMALL>>$10
    sta.z bnkcpy_vram_address.vdest+3
    jsr bnkcpy_vram_address
    lda #<$40*$40*NUM_TILES_LARGE/2
    sta.z bnkcpy_vram_address.num
    lda #>$40*$40*NUM_TILES_LARGE/2
    sta.z bnkcpy_vram_address.num+1
    lda #<$40*$40*NUM_TILES_LARGE/2>>$10
    sta.z bnkcpy_vram_address.num+2
    lda #>$40*$40*NUM_TILES_LARGE/2>>$10
    sta.z bnkcpy_vram_address.num+3
    lda #<BANK_TILES_LARGE-2
    sta.z bnkcpy_vram_address.beg
    lda #>BANK_TILES_LARGE-2
    sta.z bnkcpy_vram_address.beg+1
    lda #<BANK_TILES_LARGE-2>>$10
    sta.z bnkcpy_vram_address.beg+2
    lda #>BANK_TILES_LARGE-2>>$10
    sta.z bnkcpy_vram_address.beg+3
    lda #<VRAM_TILES_LARGE
    sta.z bnkcpy_vram_address.vdest
    lda #>VRAM_TILES_LARGE
    sta.z bnkcpy_vram_address.vdest+1
    lda #<VRAM_TILES_LARGE>>$10
    sta.z bnkcpy_vram_address.vdest+2
    lda #>VRAM_TILES_LARGE>>$10
    sta.z bnkcpy_vram_address.vdest+3
    jsr bnkcpy_vram_address
  // Load the palette in VERA palette registers, but keep the first 16 colors untouched.
    lda #<$20*3
    sta.z bnkcpy_vram_address.num
    lda #>$20*3
    sta.z bnkcpy_vram_address.num+1
    lda #<$20*3>>$10
    sta.z bnkcpy_vram_address.num+2
    lda #>$20*3>>$10
    sta.z bnkcpy_vram_address.num+3
    lda #<BANK_PALETTE-2
    sta.z bnkcpy_vram_address.beg
    lda #>BANK_PALETTE-2
    sta.z bnkcpy_vram_address.beg+1
    lda #<BANK_PALETTE-2>>$10
    sta.z bnkcpy_vram_address.beg+2
    lda #>BANK_PALETTE-2>>$10
    sta.z bnkcpy_vram_address.beg+3
    lda #<VERA_PALETTE+$20
    sta.z bnkcpy_vram_address.vdest
    lda #>VERA_PALETTE+$20
    sta.z bnkcpy_vram_address.vdest+1
    lda #<VERA_PALETTE+$20>>$10
    sta.z bnkcpy_vram_address.vdest+2
    lda #>VERA_PALETTE+$20>>$10
    sta.z bnkcpy_vram_address.vdest+3
    jsr bnkcpy_vram_address
  // Now we activate the tile mode.
    lda #$10
    sta.z vera_layer_mode_tile.tileheight
    sta.z vera_layer_mode_tile.tilewidth
    lda #<VRAM_TILES_SMALL
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>VRAM_TILES_SMALL
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<VRAM_TILES_SMALL>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>VRAM_TILES_SMALL>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    lda #<$10000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$10000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$10000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$10000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    lda #0
    sta.z vera_layer_mode_tile.layer
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    ldx #4
    jsr vera_layer_mode_tile
    lda #0
    sta $9f61
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    lda #0
    sta VERA_ADDRX_L
    sta VERA_ADDRX_M
    lda #(<(vera_vram_address01_bankaddr>>$10))|VERA_INC_1
    sta VERA_ADDRX_H
    lda #0
    sta.z r
  __b1:
    lda.z r
    cmp #$2a
    bcc __b4
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    lda #<VERA_SPRITE_ATTR&$ffff
    sta.z vram_sprite_attr
    lda #>VERA_SPRITE_ATTR&$ffff
    sta.z vram_sprite_attr+1
    lda #<0
    sta.z sprite_offset
    sta.z sprite_offset+1
    sta.z s
  __b15:
    lda.z s
    cmp #NUM_SPRITES
    bcc __b16
    // Enable sprites
    lda #VERA_DCSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    lda #VERA_SPRITES_ENABLE
    ora VERA_DC_VIDEO
    sta VERA_DC_VIDEO
    sei
    lda #<irq_vsync
    sta KERNEL_IRQ
    lda #>irq_vsync
    sta KERNEL_IRQ+1
    lda #VERA_VSYNC
    sta VERA_IEN
    cli
  __b18:
    jsr fgetc
    cmp #0
    beq __b18
    rts
  __b16:
    lda.z s
    asl
    tay
    lda.z sprite_offset
    sta sprites,y
    lda.z sprite_offset+1
    sta sprites+1,y
    lda.z sprite_offset
    sta SPRITE_ATTR
    lda.z sprite_offset+1
    sta SPRITE_ATTR+1
    lda #<$44
    clc
    adc SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X
    lda #>$44
    adc SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X+1
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X+1
    lda #0
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y+1
    lda #<$64
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y
    lda.z vram_sprite_attr
    sta.z memcpy_to_vram.vdest
    lda.z vram_sprite_attr+1
    sta.z memcpy_to_vram.vdest+1
    lda #<SIZEOF_STRUCT_VERA_SPRITE
    sta.z memcpy_to_vram.num
    lda #>SIZEOF_STRUCT_VERA_SPRITE
    sta.z memcpy_to_vram.num+1
    ldx #VERA_SPRITE_ATTR>>$10
    jsr memcpy_to_vram
    lda #SIZEOF_STRUCT_VERA_SPRITE
    clc
    adc.z vram_sprite_attr
    sta.z vram_sprite_attr
    bcc !+
    inc.z vram_sprite_attr+1
  !:
    lda #$40
    clc
    adc.z sprite_offset
    sta.z sprite_offset
    bcc !+
    inc.z sprite_offset+1
  !:
    inc.z s
    jmp __b15
  __b4:
    lda #0
    sta.z j
  __b2:
    lda.z j
    cmp #$10
    bcc __b11
    lda #0
    sta.z j1
  __b8:
    lda.z j1
    cmp #$40
    bcc __b7
    lda #$c
    clc
    adc.z r
    sta.z r
    jmp __b1
  __b7:
    ldy #0
  __b10:
    cpy #$10
    bcc __b9
    lda #$20
    clc
    adc.z j1
    sta.z j1
    jmp __b8
  __b9:
    ldx #0
  __b12:
    cpx #$80
    bcc __b13
    tya
    clc
    adc #4
    tay
    jmp __b10
  __b13:
    tya
    clc
    adc #$10
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    tya
    clc
    adc #$11
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    tya
    clc
    adc #$12
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    tya
    clc
    adc #$13
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    tya
    clc
    adc #$20
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    tya
    clc
    adc #$21
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    tya
    clc
    adc #$22
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    tya
    clc
    adc #$23
    clc
    adc.z j1
    sta VERA_DATA0
    lda #$30
    sta VERA_DATA0
    txa
    clc
    adc #8
    tax
    jmp __b12
  __b11:
    ldy #0
  __b3:
    cpy #4
    bcc __b14
    lda #8
    clc
    adc.z j
    sta.z j
    jmp __b2
  __b14:
    ldx #0
  __b5:
    cpx #$80
    bcc __b6
    iny
    iny
    jmp __b3
  __b6:
    tya
    clc
    adc.z j
    sta VERA_DATA0
    lda #$20
    sta VERA_DATA0
    tya
    clc
    adc #1
    clc
    adc.z j
    sta VERA_DATA0
    lda #$20
    sta VERA_DATA0
    tya
    clc
    adc #4
    clc
    adc.z j
    sta VERA_DATA0
    lda #$20
    sta VERA_DATA0
    tya
    clc
    adc #5
    clc
    adc.z j
    sta VERA_DATA0
    lda #$20
    sta VERA_DATA0
    txa
    clc
    adc #4
    tax
    jmp __b5
  .segment Data
    filename: .text "SPRITES"
    .byte 0
    filename1: .text "TILES"
    .byte 0
    filename2: .text "TILEB"
    .byte 0
    filename3: .text "PALETTES"
    .byte 0
}
.segment Code
// Copy block of memory (from RAM to VRAM)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination in VRAM.
// - vbank: Which 64K VRAM bank to put data into (0/1)
// - vdest: The destination address in VRAM
// - src: The source address in RAM
// - num: The number of bytes to copy
// memcpy_to_vram(byte register(X) vbank, void* zp($11) vdest, word zp($13) num)
memcpy_to_vram: {
    .label end = $13
    .label s = $15
    .label vdest = $11
    .label num = $13
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    lda.z vdest
    // Set address
    sta VERA_ADDRX_L
    lda.z vdest+1
    sta VERA_ADDRX_M
    txa
    ora #VERA_INC_1
    sta VERA_ADDRX_H
    clc
    lda.z end
    adc #<SPRITE_ATTR
    sta.z end
    lda.z end+1
    adc #>SPRITE_ATTR
    sta.z end+1
    lda #<SPRITE_ATTR
    sta.z s
    lda #>SPRITE_ATTR
    sta.z s+1
  __b1:
    lda.z s+1
    cmp.z end+1
    bne __b2
    lda.z s
    cmp.z end
    bne __b2
    rts
  __b2:
    ldy #0
    lda (s),y
    sta VERA_DATA0
    inc.z s
    bne !+
    inc.z s+1
  !:
    jmp __b1
}
// Set a vera layer in text mode and configure the:
// - layer: Value of 0 or 1.
// - mapbase_address: A dword typed address (4 bytes), that specifies the full address of the map base.
//   The function does the translation from the dword that contains the 17 bit address,
//   to the respective mapbase vera register.
//   Note that the register only specifies bits 16:9 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 512 bytes.
// - tilebase_address: A dword typed address (4 bytes), that specifies the base address of the tile map.
//   The function does the translation from the dword that contains the 17 bit address,
//   to the respective tilebase vera register.
//   Note that the resulting vera register holds only specifies bits 16:11 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 2048 bytes!
// - mapwidth: The width of the map in number of tiles.
// - mapheight: The height of the map in number of tiles.
// - tilewidth: The width of a tile, which can be 8 or 16 pixels.
// - tileheight: The height of a tile, which can be 8 or 16 pixels.
// - color_mode: The color mode, which can be 16 or 256.
vera_layer_mode_text: {
    .const mapbase_address = 0
    .const tilebase_address = $f800
    .const mapwidth = $80
    .const mapheight = $40
    .const tilewidth = 8
    .const tileheight = 8
    .label layer = 1
    lda #tileheight
    sta.z vera_layer_mode_tile.tileheight
    lda #tilewidth
    sta.z vera_layer_mode_tile.tilewidth
    lda #<tilebase_address
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>tilebase_address
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<tilebase_address>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>tilebase_address>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    lda #<mapbase_address
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>mapbase_address
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<mapbase_address>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>mapbase_address>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    lda #<mapheight
    sta.z vera_layer_mode_tile.mapheight
    lda #>mapheight
    sta.z vera_layer_mode_tile.mapheight+1
    lda #layer
    sta.z vera_layer_mode_tile.layer
    lda #<mapwidth
    sta.z vera_layer_mode_tile.mapwidth
    lda #>mapwidth
    sta.z vera_layer_mode_tile.mapwidth+1
    ldx #1
    jsr vera_layer_mode_tile
    jsr vera_layer_set_text_color_mode
    rts
}
// Return the current screen size.
screensize: {
    .label x = conio_screen_width
    .label y = conio_screen_height
    lda VERA_DC_HSCALE
    rol
    rol
    and #1
    tay
    lda #$28
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    sta.z x
    lda VERA_DC_VSCALE
    rol
    rol
    and #1
    tay
    lda #$1e
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    sta.z y
    rts
}
// Set the layer with which the conio will interact.
// - layer: value of 0 or 1.
screenlayer: {
    .label __2 = $55
    .label __4 = $4d
    .label __5 = $52
    .label vera_layer_get_width1_config = $4b
    .label vera_layer_get_width1_return = $55
    .label vera_layer_get_height1_config = $4f
    .label vera_layer_get_height1_return = $52
    lda #1
    sta.z conio_screen_layer
    tax
    jsr vera_layer_get_mapbase_bank
    sta.z CONIO_SCREEN_BANK
    lda.z conio_screen_layer
    jsr vera_layer_get_mapbase_offset
    lda.z vera_layer_get_mapbase_offset.return
    sta.z CONIO_SCREEN_TEXT
    lda.z vera_layer_get_mapbase_offset.return+1
    sta.z CONIO_SCREEN_TEXT+1
    lda.z conio_screen_layer
    asl
    tay
    lda vera_layer_config,y
    sta.z vera_layer_get_width1_config
    lda vera_layer_config+1,y
    sta.z vera_layer_get_width1_config+1
    lda #VERA_LAYER_WIDTH_MASK
    ldy #0
    and (vera_layer_get_width1_config),y
    lsr
    lsr
    lsr
    lsr
    asl
    tay
    lda VERA_LAYER_WIDTH,y
    sta.z vera_layer_get_width1_return
    lda VERA_LAYER_WIDTH+1,y
    sta.z vera_layer_get_width1_return+1
    lda.z __2
    sta.z conio_width
    lda.z __2+1
    sta.z conio_width+1
    ldx.z conio_screen_layer
    jsr vera_layer_get_rowshift
    sta.z conio_rowshift
    lda.z conio_screen_layer
    jsr vera_layer_get_rowskip
    lda.z __4
    sta.z conio_rowskip
    lda.z __4+1
    sta.z conio_rowskip+1
    lda.z conio_screen_layer
    asl
    tay
    lda vera_layer_config,y
    sta.z vera_layer_get_height1_config
    lda vera_layer_config+1,y
    sta.z vera_layer_get_height1_config+1
    lda #VERA_LAYER_HEIGHT_MASK
    ldy #0
    and (vera_layer_get_height1_config),y
    rol
    rol
    rol
    and #3
    asl
    tay
    lda VERA_LAYER_HEIGHT,y
    sta.z vera_layer_get_height1_return
    lda VERA_LAYER_HEIGHT+1,y
    sta.z vera_layer_get_height1_return+1
    lda.z __5
    sta.z conio_height
    lda.z __5+1
    sta.z conio_height+1
    rts
}
// Set the front color for text output. The old front text color setting is returned.
// - layer: Value of 0 or 1.
// - color: a 4 bit value ( decimal between 0 and 15) when the VERA works in 16x16 color text mode.
//   An 8 bit value (decimal between 0 and 255) when the VERA works in 256 text mode.
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_set_textcolor(byte register(X) layer)
vera_layer_set_textcolor: {
    lda #WHITE
    sta vera_layer_textcolor,x
    rts
}
// Set the back color for text output. The old back text color setting is returned.
// - layer: Value of 0 or 1.
// - color: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_set_backcolor(byte register(X) layer, byte register(A) color)
vera_layer_set_backcolor: {
    sta vera_layer_backcolor,x
    rts
}
// Set the base of the map layer with which the conio will interact.
// - layer: Value of 0 or 1.
// - mapbase: Specifies the base address of the tile map.
//   Note that the register only specifies bits 16:9 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 512 bytes.
// vera_layer_set_mapbase(byte register(A) layer, byte register(X) mapbase)
vera_layer_set_mapbase: {
    .label addr = $55
    asl
    tay
    lda vera_layer_mapbase,y
    sta.z addr
    lda vera_layer_mapbase+1,y
    sta.z addr+1
    txa
    ldy #0
    sta (addr),y
    rts
}
// Set the cursor to the specified position
// gotoxy(byte register(X) y)
gotoxy: {
    .label __6 = $4d
    .label line_offset = $4d
    lda.z conio_screen_height
    stx.z $ff
    cmp.z $ff
    bcs __b1
    ldx #0
  __b1:
    lda.z conio_screen_width
    lda #0
    ldy.z conio_screen_layer
    sta conio_cursor_x,y
    txa
    sta conio_cursor_y,y
    txa
    sta.z __6
    lda #0
    sta.z __6+1
    ldy.z conio_rowshift
    beq !e+
  !:
    asl.z line_offset
    rol.z line_offset+1
    dey
    bne !-
  !e:
    lda.z conio_screen_layer
    asl
    tay
    lda.z line_offset
    sta conio_line_text,y
    lda.z line_offset+1
    sta conio_line_text+1,y
    rts
}
// Copy block of memory (from VRAM to VRAM)
// Copies the values from the location pointed by src to the location pointed by dest.
// The method uses the VERA access ports 0 and 1 to copy data from and to in VRAM.
// - src_bank:  64K VRAM bank number to copy from (0/1).
// - src: pointer to the location to copy from. Note that the address is a 16 bit value!
// - src_increment: the increment indicator, VERA needs this because addressing increment is automated by VERA at each access.
// - dest_bank:  64K VRAM bank number to copy to (0/1).
// - dest: pointer to the location to copy to. Note that the address is a 16 bit value!
// - dest_increment: the increment indicator, VERA needs this because addressing increment is automated by VERA at each access.
// - num: The number of bytes to copy
memcpy_in_vram: {
    .const dest_bank = 1
    .const num = $100*8
    .label dest = $f000
    .label src = $f800
    .label i = $2e
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // Set address
    lda #0
    sta VERA_ADDRX_L
    lda #>src
    sta VERA_ADDRX_M
    lda #VERA_INC_1
    sta VERA_ADDRX_H
    // Select DATA1
    lda #VERA_ADDRSEL
    ora VERA_CTRL
    sta VERA_CTRL
    // Set address
    lda #0
    sta VERA_ADDRX_L
    lda #>dest
    sta VERA_ADDRX_M
    lda #VERA_INC_1|dest_bank
    sta VERA_ADDRX_H
    lda #<0
    sta.z i
    sta.z i+1
  // Transfer the data
  __b1:
    lda.z i+1
    cmp #>num
    bcc __b2
    bne !+
    lda.z i
    cmp #<num
    bcc __b2
  !:
    rts
  __b2:
    lda VERA_DATA0
    sta VERA_DATA1
    inc.z i
    bne !+
    inc.z i+1
  !:
    jmp __b1
}
// Set a vera layer in tile mode and configure the:
// - layer: Value of 0 or 1.
// - mapbase_address: A dword typed address (4 bytes), that specifies the full address of the map base.
//   The function does the translation from the dword that contains the 17 bit address,
//   to the respective mapbase vera register.
//   Note that the register only specifies bits 16:9 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 512 bytes.
// - tilebase_address: A dword typed address (4 bytes), that specifies the base address of the tile map.
//   The function does the translation from the dword that contains the 17 bit address,
//   to the respective tilebase vera register.
//   Note that the resulting vera register holds only specifies bits 16:11 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 2048 bytes!
// - mapwidth: The width of the map in number of tiles.
// - mapheight: The height of the map in number of tiles.
// - tilewidth: The width of a tile, which can be 8 or 16 pixels.
// - tileheight: The height of a tile, which can be 8 or 16 pixels.
// - color_depth: The color depth in bits per pixel (BPP), which can be 1, 2, 4 or 8.
// vera_layer_mode_tile(byte zp($17) layer, dword zp($18) mapbase_address, dword zp($1c) tilebase_address, word zp($4d) mapwidth, word zp($4b) mapheight, byte zp($20) tilewidth, byte zp($21) tileheight, byte register(X) color_depth)
vera_layer_mode_tile: {
    .label __1 = $4f
    .label __2 = $52
    .label __4 = $73
    .label __7 = $55
    .label __8 = $57
    .label __10 = $59
    .label __19 = $51
    .label __20 = $54
    .label mapbase_address = $18
    .label tilebase_address = $1c
    .label layer = $17
    .label mapwidth = $4d
    .label mapheight = $4b
    .label tilewidth = $20
    .label tileheight = $21
    cpx #1
    beq __b1
    cpx #2
    beq __b2
    cpx #4
    beq __b3
    cpx #8
    bne __b4
    ldx #VERA_LAYER_COLOR_DEPTH_8BPP
    jmp __b5
  __b1:
    ldx #VERA_LAYER_COLOR_DEPTH_1BPP
    jmp __b5
  __b2:
    ldx #VERA_LAYER_COLOR_DEPTH_2BPP
    jmp __b5
  __b3:
    ldx #VERA_LAYER_COLOR_DEPTH_4BPP
    jmp __b5
  __b4:
    ldx #0
  __b5:
    lda #$20
    cmp.z mapwidth
    bne !+
    lda.z mapwidth+1
    bne !+
    jmp __b9
  !:
    lda #$40
    cmp.z mapwidth
    bne !+
    lda.z mapwidth+1
    bne !+
    jmp __b10
  !:
    lda #$80
    cmp.z mapwidth
    bne !+
    lda.z mapwidth+1
    bne !+
    jmp __b11
  !:
    lda.z mapwidth+1
    cmp #>$100
    bne __b13
    lda.z mapwidth
    cmp #<$100
    bne __b13
    txa
    ora #VERA_LAYER_WIDTH_256
    tax
    lda #9
    ldy.z layer
    sta vera_layer_rowshift,y
    tya
    asl
    tay
    lda #<$200
    sta vera_layer_rowskip,y
    lda #>$200
    sta vera_layer_rowskip+1,y
  __b13:
    lda #$20
    cmp.z mapheight
    bne !+
    lda.z mapheight+1
    bne !+
    jmp __b20
  !:
    lda #$40
    cmp.z mapheight
    bne !+
    lda.z mapheight+1
    bne !+
    jmp __b17
  !:
    lda #$80
    cmp.z mapheight
    bne !+
    lda.z mapheight+1
    bne !+
    jmp __b18
  !:
    lda.z mapheight+1
    cmp #>$100
    bne __b20
    lda.z mapheight
    cmp #<$100
    bne __b20
    txa
    ora #VERA_LAYER_HEIGHT_256
    tax
  __b20:
    lda.z layer
    jsr vera_layer_set_config
    lda.z mapbase_address
    sta.z __1
    lda.z mapbase_address+1
    sta.z __1+1
    lda.z layer
    asl
    sta.z __19
    // mapbase
    tay
    lda.z __1
    sta vera_mapbase_offset,y
    lda.z __1+1
    sta vera_mapbase_offset+1,y
    lda.z mapbase_address+2
    sta.z __2
    lda.z mapbase_address+3
    sta.z __2+1
    ldy.z layer
    lda.z __2
    sta vera_mapbase_bank,y
    tya
    asl
    asl
    sta.z __20
    tay
    lda.z mapbase_address
    sta vera_mapbase_address,y
    lda.z mapbase_address+1
    sta vera_mapbase_address+1,y
    lda.z mapbase_address+2
    sta vera_mapbase_address+2,y
    lda.z mapbase_address+3
    sta vera_mapbase_address+3,y
    lsr.z mapbase_address+3
    ror.z mapbase_address+2
    ror.z mapbase_address+1
    ror.z mapbase_address
    lda.z mapbase_address
    sta.z __4
    lda.z mapbase_address+1
    sta.z __4+1
    tax
    lda.z layer
    jsr vera_layer_set_mapbase
    lda.z tilebase_address
    sta.z __7
    lda.z tilebase_address+1
    sta.z __7+1
    // tilebase
    ldy.z __19
    lda.z __7
    sta vera_tilebase_offset,y
    lda.z __7+1
    sta vera_tilebase_offset+1,y
    lda.z tilebase_address+2
    sta.z __8
    lda.z tilebase_address+3
    sta.z __8+1
    ldy.z layer
    lda.z __8
    sta vera_tilebase_bank,y
    ldy.z __20
    lda.z tilebase_address
    sta vera_tilebase_address,y
    lda.z tilebase_address+1
    sta vera_tilebase_address+1,y
    lda.z tilebase_address+2
    sta vera_tilebase_address+2,y
    lda.z tilebase_address+3
    sta vera_tilebase_address+3,y
    lsr.z tilebase_address+3
    ror.z tilebase_address+2
    ror.z tilebase_address+1
    ror.z tilebase_address
    lda.z tilebase_address
    sta.z __10
    lda.z tilebase_address+1
    sta.z __10+1
    and #VERA_LAYER_TILEBASE_MASK
    tax
    lda #8
    cmp.z tilewidth
    beq __b23
    lda #$10
    cmp.z tilewidth
    bne __b23
    txa
    ora #VERA_TILEBASE_WIDTH_16
    tax
  __b23:
    lda #8
    cmp.z tileheight
    beq __b26
    lda #$10
    cmp.z tileheight
    bne __b26
    txa
    ora #VERA_TILEBASE_HEIGHT_16
    tax
  __b26:
    lda.z layer
    jsr vera_layer_set_tilebase
    rts
  __b18:
    txa
    ora #VERA_LAYER_HEIGHT_128
    tax
    jmp __b20
  __b17:
    txa
    ora #VERA_LAYER_HEIGHT_64
    tax
    jmp __b20
  __b11:
    txa
    ora #VERA_LAYER_WIDTH_128
    tax
    lda #8
    ldy.z layer
    sta vera_layer_rowshift,y
    tya
    asl
    tay
    lda #<$100
    sta vera_layer_rowskip,y
    lda #>$100
    sta vera_layer_rowskip+1,y
    jmp __b13
  __b10:
    txa
    ora #VERA_LAYER_WIDTH_64
    tax
    lda #7
    ldy.z layer
    sta vera_layer_rowshift,y
    tya
    asl
    tay
    lda #$80
    sta vera_layer_rowskip,y
    lda #0
    sta vera_layer_rowskip+1,y
    jmp __b13
  __b9:
    lda #6
    ldy.z layer
    sta vera_layer_rowshift,y
    tya
    asl
    tay
    lda #$40
    sta vera_layer_rowskip,y
    lda #0
    sta vera_layer_rowskip+1,y
    jmp __b13
}
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
clrscr: {
    .label __1 = $5b
    .label line_text = $2e
    .label color = $5b
    lda.z CONIO_SCREEN_TEXT
    sta.z line_text
    lda.z CONIO_SCREEN_TEXT+1
    sta.z line_text+1
    ldx.z conio_screen_layer
    jsr vera_layer_get_backcolor
    asl
    asl
    asl
    asl
    sta.z __1
    ldx.z conio_screen_layer
    jsr vera_layer_get_textcolor
    ora.z color
    sta.z color
    ldx #0
  __b1:
    lda.z conio_height+1
    bne __b2
    cpx.z conio_height
    bcc __b2
    lda #0
    ldy.z conio_screen_layer
    sta conio_cursor_x,y
    sta conio_cursor_y,y
    tya
    asl
    tay
    lda #0
    sta conio_line_text,y
    sta conio_line_text+1,y
    rts
  __b2:
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    lda.z line_text
    // Set address
    sta VERA_ADDRX_L
    lda.z line_text+1
    sta VERA_ADDRX_M
    lda #VERA_INC_1
    ora.z CONIO_SCREEN_BANK
    sta VERA_ADDRX_H
    ldy #0
  __b4:
    lda.z conio_width+1
    bne __b5
    cpy.z conio_width
    bcc __b5
    lda.z line_text
    clc
    adc.z conio_rowskip
    sta.z line_text
    lda.z line_text+1
    adc.z conio_rowskip+1
    sta.z line_text+1
    inx
    jmp __b1
  __b5:
    lda #' '
    sta VERA_DATA0
    lda.z color
    sta VERA_DATA0
    iny
    jmp __b4
}
// Load a file to memory
// Returns a status:
// - 0xff: Success
// - other: Kernal Error Code (https://commodore.ca/manuals/pdfs/commodore_error_messages.pdf)
// LoadFileBanked(byte* zp($2e) filename, dword zp($22) address)
LoadFileBanked: {
    .label __2 = $6a
    .label __3 = $6a
    .label __5 = $6c
    .label __7 = $62
    .label __8 = $62
    .label __9 = $64
    .label __10 = $64
    .label __12 = $62
    .label __13 = $68
    .label __16 = $62
    .label __17 = $66
    .label addr = $68
    .label filename = $2e
    .label address = $22
    lda.z filename
    sta.z setnam.filename
    lda.z filename+1
    sta.z setnam.filename+1
    jsr setnam
    lda #8
    sta.z setlfs.device
    jsr setlfs
    lda.z address+2
    sta.z __2
    lda.z address+3
    sta.z __2+1
    lda.z __3
    sta.z __3+1
    lda #0
    sta.z __3
    tax
    lda.z address
    sta.z __5
    lda.z address+1
    sta.z __5+1
    tay
    txa
    sta.z __16
    sta.z __16+1
    tya
    ora.z __7
    sta.z __7
    lsr.z __8+1
    ror.z __8
    lsr.z __8+1
    ror.z __8
    lsr.z __8+1
    ror.z __8
    lsr.z __8+1
    ror.z __8
    lsr.z __8+1
    ror.z __8
    lda.z address+2
    sta.z __9
    lda.z address+3
    sta.z __9+1
    asl.z __10
    rol.z __10+1
    asl.z __10
    rol.z __10+1
    asl.z __10
    rol.z __10+1
    lda.z __10
    sta.z __17
    txa
    sta.z __17+1
    lda.z __12
    clc
    adc.z __17
    sta.z __12
    lda.z __12+1
    adc.z __17+1
    sta.z __12+1
    lda.z __12
    tax
    lda.z address
    sta.z __13
    lda.z address+1
    sta.z __13+1
    lda.z addr
    and #<$1fff
    sta.z addr
    lda.z addr+1
    and #>$1fff
    sta.z addr+1
    // stip off the top 3 bits, which are representing the bank of the word!
    clc
    lda.z addr
    adc #<$a000
    sta.z addr
    lda.z addr+1
    adc #>$a000
    sta.z addr+1
    stx $9f61
    lda.z addr
    sta.z load.address
    lda.z addr+1
    sta.z load.address+1
    lda #0
    sta.z load.verify
    jsr load
    rts
}
// Copy block of banked internal memory (256 banks at A000-BFFF) to VERA VRAM.
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination in VRAM.
// - vdest: dword of the destination address in VRAM
// - src: dword of source banked address in RAM. This address is a linair project of the banked memory of 512K to 2048K.
// - num: dword of the number of bytes to copy
// bnkcpy_vram_address(dword zp($22) vdest, dword zp($26) num)
bnkcpy_vram_address: {
    .label __0 = $62
    .label __2 = $64
    .label __4 = $66
    .label __7 = $68
    .label __8 = $68
    .label __10 = $6a
    .label __12 = $6c
    .label __13 = $6c
    .label __14 = $6e
    .label __15 = $6e
    .label __17 = $6c
    .label __18 = $2e
    .label __23 = $6c
    .label __24 = $70
    .label beg = $2a
    .label end = $26
    // select the bank
    .label addr = $2e
    .label pos = $2a
    .label vdest = $22
    .label num = $26
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    lda.z vdest
    sta.z __0
    lda.z vdest+1
    sta.z __0+1
    lda.z __0
    // Set address
    sta VERA_ADDRX_L
    lda.z vdest
    sta.z __2
    lda.z vdest+1
    sta.z __2+1
    sta VERA_ADDRX_M
    lda.z vdest+2
    sta.z __4
    lda.z vdest+3
    sta.z __4+1
    lda.z __4
    sta VERA_ADDRX_H
    lda #VERA_INC_1
    ora VERA_ADDRX_H
    sta VERA_ADDRX_H
    lda.z end
    clc
    adc.z beg
    sta.z end
    lda.z end+1
    adc.z beg+1
    sta.z end+1
    lda.z end+2
    adc.z beg+2
    sta.z end+2
    lda.z end+3
    adc.z beg+3
    sta.z end+3
    lda.z beg+2
    sta.z __7
    lda.z beg+3
    sta.z __7+1
    lda.z __8
    sta.z __8+1
    lda #0
    sta.z __8
    tay
    lda.z beg
    sta.z __10
    lda.z beg+1
    sta.z __10+1
    tax
    tya
    sta.z __23
    sta.z __23+1
    txa
    ora.z __12
    sta.z __12
    lsr.z __13+1
    ror.z __13
    lsr.z __13+1
    ror.z __13
    lsr.z __13+1
    ror.z __13
    lsr.z __13+1
    ror.z __13
    lsr.z __13+1
    ror.z __13
    lda.z beg+2
    sta.z __14
    lda.z beg+3
    sta.z __14+1
    asl.z __15
    rol.z __15+1
    asl.z __15
    rol.z __15+1
    asl.z __15
    rol.z __15+1
    lda.z __15
    sta.z __24
    tya
    sta.z __24+1
    lda.z __17
    clc
    adc.z __24
    sta.z __17
    lda.z __17+1
    adc.z __24+1
    sta.z __17+1
    lda.z __17
    tax
    lda.z beg
    sta.z __18
    lda.z beg+1
    sta.z __18+1
    lda.z addr
    and #<$1fff
    sta.z addr
    lda.z addr+1
    and #>$1fff
    sta.z addr+1
    // stip off the top 3 bits, which are representing the bank of the word!
    clc
    lda.z addr
    adc #<$a000
    sta.z addr
    lda.z addr+1
    adc #>$a000
    sta.z addr+1
    stx $9f61
  __b1:
  // select the bank
    lda.z pos+3
    cmp.z end+3
    bcc __b2
    bne !+
    lda.z pos+2
    cmp.z end+2
    bcc __b2
    bne !+
    lda.z pos+1
    cmp.z end+1
    bcc __b2
    bne !+
    lda.z pos
    cmp.z end
    bcc __b2
  !:
    rts
  __b2:
    lda.z addr+1
    cmp #>$c000
    bne __b3
    lda.z addr
    cmp #<$c000
    bne __b3
    inx
    stx $9f61
    lda #<$a000
    sta.z addr
    lda #>$a000
    sta.z addr+1
  __b3:
    ldy #0
    lda (addr),y
    sta VERA_DATA0
    inc.z addr
    bne !+
    inc.z addr+1
  !:
    inc.z pos
    bne !+
    inc.z pos+1
    bne !+
    inc.z pos+2
    bne !+
    inc.z pos+3
  !:
    jmp __b1
}
fgetc: {
    .label ch = $72
    lda #0
    sta.z ch
    jsr GETIN
    sta ch
    rts
}
// Set the configuration of the layer text color mode.
// - layer: Value of 0 or 1.
// - color_mode: Specifies the color mode to be VERA_LAYER_CONFIG_16 or VERA_LAYER_CONFIG_256 for text mode.
vera_layer_set_text_color_mode: {
    .label addr = $73
    lda vera_layer_config+vera_layer_mode_text.layer*SIZEOF_POINTER
    sta.z addr
    lda vera_layer_config+vera_layer_mode_text.layer*SIZEOF_POINTER+1
    sta.z addr+1
    lda #VERA_LAYER_CONFIG_256C^$ff
    ldy #0
    and (addr),y
    sta (addr),y
    lda (addr),y
    sta (addr),y
    rts
}
// Get the map base bank of the tiles for the layer.
// - layer: Value of 0 or 1.
// - return: Bank in vera vram.
// vera_layer_get_mapbase_bank(byte register(X) layer)
vera_layer_get_mapbase_bank: {
    lda vera_mapbase_bank,x
    rts
}
// Get the map base lower 16-bit address (offset) of the tiles for the layer.
// - layer: Value of 0 or 1.
// - return: Offset in vera vram of the specified bank.
// vera_layer_get_mapbase_offset(byte register(A) layer)
vera_layer_get_mapbase_offset: {
    .label return = $4d
    asl
    tay
    lda vera_mapbase_offset,y
    sta.z return
    lda vera_mapbase_offset+1,y
    sta.z return+1
    rts
}
// Get the bit shift value required to skip a whole line fast.
// - layer: Value of 0 or 1.
// - return: Rowshift value to calculate fast from a y value to line offset in tile mode.
// vera_layer_get_rowshift(byte register(X) layer)
vera_layer_get_rowshift: {
    lda vera_layer_rowshift,x
    rts
}
// Get the value required to skip a whole line fast.
// - layer: Value of 0 or 1.
// - return: Skip value to calculate fast from a y value to line offset in tile mode.
// vera_layer_get_rowskip(byte register(A) layer)
vera_layer_get_rowskip: {
    .label return = $4d
    asl
    tay
    lda vera_layer_rowskip,y
    sta.z return
    lda vera_layer_rowskip+1,y
    sta.z return+1
    rts
}
// Set the configuration of the layer.
// - layer: Value of 0 or 1.
// - config: Specifies the modes which are specified using T256C / 'Bitmap Mode' / 'Color Depth'.
// vera_layer_set_config(byte register(A) layer, byte register(X) config)
vera_layer_set_config: {
    .label addr = $75
    asl
    tay
    lda vera_layer_config,y
    sta.z addr
    lda vera_layer_config+1,y
    sta.z addr+1
    txa
    ldy #0
    sta (addr),y
    rts
}
// Set the base of the tiles for the layer with which the conio will interact.
// - layer: Value of 0 or 1.
// - tilebase: Specifies the base address of the tile map.
//   Note that the register only specifies bits 16:11 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 2048 bytes!
// vera_layer_set_tilebase(byte register(A) layer, byte register(X) tilebase)
vera_layer_set_tilebase: {
    .label addr = $75
    asl
    tay
    lda vera_layer_tilebase,y
    sta.z addr
    lda vera_layer_tilebase+1,y
    sta.z addr+1
    txa
    ldy #0
    sta (addr),y
    rts
}
// Get the back color for text output. The old back text color setting is returned.
// - layer: Value of 0 or 1.
// - return: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_get_backcolor(byte register(X) layer)
vera_layer_get_backcolor: {
    lda vera_layer_backcolor,x
    rts
}
// Get the front color for text output. The old front text color setting is returned.
// - layer: Value of 0 or 1.
// - return: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_get_textcolor(byte register(X) layer)
vera_layer_get_textcolor: {
    lda vera_layer_textcolor,x
    rts
}
// Kernal SETNAM function
// SETNAM. Set file name parameters.
// setnam(byte* zp($5c) filename)
setnam: {
    .label filename = $5c
    .label filename_len = $77
    .label __0 = $6c
    lda.z filename
    sta.z strlen.str
    lda.z filename+1
    sta.z strlen.str+1
    jsr strlen
    lda.z __0
    sta.z filename_len
    ldx filename
    ldy filename+1
    jsr $ffbd
    rts
}
// SETLFS. Set file parameters.
// setlfs(byte zp($5e) device)
setlfs: {
    .label device = $5e
    ldx device
    lda #1
    ldy #0
    jsr $ffba
    rts
}
// LOAD. Load or verify file. (Must call SETLFS and SETNAM beforehands.)
// - verify: 0 = Load, 1-255 = Verify
//
// Returns a status, 0xff: Success other: Kernal Error Code
// load(byte* zp($5f) address, byte zp($61) verify)
load: {
    .label address = $5f
    .label verify = $61
    .label status = $78
    lda #0
    sta.z status
    ldx address
    ldy address+1
    lda verify
    jsr $ffd5
    bcs error
    lda #$ff
  error:
    sta status
    rts
}
// Computes the length of the string str up to but not including the terminating null character.
// strlen(byte* zp($6a) str)
strlen: {
    .label str = $6a
    .label return = $6c
    .label len = $6c
    lda #<0
    sta.z len
    sta.z len+1
  __b1:
    ldy #0
    lda (str),y
    cmp #0
    bne __b2
    rts
  __b2:
    inc.z len
    bne !+
    inc.z len+1
  !:
    inc.z str
    bne !+
    inc.z str+1
  !:
    jmp __b1
}
.segment Data
  VERA_LAYER_WIDTH: .word $20, $40, $80, $100
  VERA_LAYER_HEIGHT: .word $20, $40, $80, $100
  // --- VERA function encapsulation ---
  vera_mapbase_offset: .word 0, 0
  vera_mapbase_bank: .byte 0, 0
  vera_mapbase_address: .dword 0, 0
  vera_tilebase_offset: .word 0, 0
  vera_tilebase_bank: .byte 0, 0
  vera_tilebase_address: .dword 0, 0
  vera_layer_rowshift: .byte 0, 0
  vera_layer_rowskip: .word 0, 0
  vera_layer_config: .word VERA_L0_CONFIG, VERA_L1_CONFIG
  vera_layer_enable: .byte VERA_LAYER0_ENABLE, VERA_LAYER1_ENABLE
  vera_layer_mapbase: .word VERA_L0_MAPBASE, VERA_L1_MAPBASE
  vera_layer_tilebase: .word VERA_L0_TILEBASE, VERA_L1_TILEBASE
  vera_layer_vscroll_l: .word VERA_L0_VSCROLL_L, VERA_L1_VSCROLL_L
  vera_layer_vscroll_h: .word VERA_L0_VSCROLL_H, VERA_L1_VSCROLL_H
  vera_layer_textcolor: .byte WHITE, WHITE
  vera_layer_backcolor: .byte BLUE, BLUE
  // The number of bytes on the screen
  // The current cursor x-position
  conio_cursor_x: .byte 0, 0
  // The current cursor y-position
  conio_cursor_y: .byte 0, 0
  // The current text cursor line start
  conio_line_text: .word 0, 0
.segment Sprites
SPRITE_PIXELS:
.var pic = LoadPicture("Ship_1/ship_1_360_1.png")
    // palette: rgb->idx
    .var palette = Hashtable()
    // RGB value for each palette index
    .var palList = List()
    // Next palette index
    .var nxt_idx = 0;
    // Extract palette while outputting pixels as palete index values
    .for (var y=0; y<64; y++) {
        .for (var x=0;x<64; x++) {
            // Find palette index (add if not known)
            .var rgb = pic.getPixel(x,y);
            .var idx = palette.get(rgb)
            .if(idx==null) {
                .eval idx = nxt_idx++;
                .eval palette.put(rgb,idx);
                .eval palList.add(rgb)
            }
        }
    }
    .if(nxt_idx>16) .error "Image has too many colours "+nxt_idx
    
    .segment Palettes    
    .for(var i=0;i<16;i++) {
        .var rgb = palList.get(i)
        .var red = floor(rgb / [256*256])
        .var green = floor(rgb/256) & 255
        .var blue = rgb & 255
        // bits 4-8: green, bits 0-3 blue
        .byte green&$f0  | blue/16
        // bits bits 0-3 red
        .byte red/16
    }

    .segment Sprites
    .for(var p=1;p<=NUM_SPRITES;p++) {
        .var pic = LoadPicture("Ship_1/ship_1_360_" + p + ".png")
        .for (var y=0; y<64; y++) {
            .for (var x=0;x<64; x+=2) {
                // Find palette index (add if not known)
                .var rgb = pic.getPixel(x,y);
                .var idx1 = palette.get(rgb)
                .if(idx1==null) {
                    .printnow "unknown rgb value!"
                }
                // Find palette index (add if not known)
                .eval rgb = pic.getPixel(x+1,y);
                .var idx2 = palette.get(rgb)
                .if(idx2==null) {
                    .printnow "unknown rgb value!"
                }
                .byte idx1*16+idx2;
            }
        }
    }

.segment TileS
TILE_PIXELS_SMALL:
// palette: rgb->idx
    .var palette2 = Hashtable()
    // RGB value for each palette index
    .var palList2 = List()
    // Next palette index
    // Extract palette while outputting pixels as palete index values
    .var nxt_idx2 = 0;
    .for(var p=1;p<=NUM_TILES_SMALL;p++) {
        .var pic = LoadPicture("Metal_1/frame_" + p + ".png")
        .for (var y=0; y<32; y++) {
            .for (var x=0;x<32; x++) {
                // Find palette index (add if not known)
                .var rgb = pic.getPixel(x,y);
                .var idx = palette2.get(rgb)
                .if(idx==null) {
                    .eval idx = nxt_idx2++;
                    .eval palette2.put(rgb,idx);
                    .eval palList2.add(rgb)
                }
            }
        }
    }
    .if(nxt_idx2>16) .error "Image has too many colours "+nxt_idx2
    
    .segment Palettes    
    .for(var i=0;i<16;i++) {
        .var rgb = 16*256*256+16*256+16
        .if(i<palList2.size())
            .eval rgb = palList2.get(i)
        .var red = floor(rgb / [256*256])
        .var green = floor(rgb/256) & 255
        .var blue = rgb & 255
        // bits 4-8: green, bits 0-3 blue
        .byte green&$f0  | blue/16
        // bits bits 0-3 red
        .byte red/16
        .printnow "tile small: rgb = " + rgb + ", i = " + i
    }

    .segment TileS
    .var count = 0
    .for(var p=1;p<=NUM_TILES_SMALL;p++) {
        .var pic = LoadPicture("Metal_1/frame_" + p + ".png")
        .for(var j=0; j<32; j+=16) {
            .for(var i=0; i<32; i+=16) {
                .for (var y=j; y<j+16; y++) {
                    .for (var x=i; x<i+16; x+=2) {
                        // .printnow "j="+j+",y="+y+",i="+i+",x="+x
                        // Find palette index (add if not known)
                        .var rgb = pic.getPixel(x,y);
                        .var idx1 = palette2.get(rgb)
                        .if(idx1==null) {
                            .error "unknown rgb value!"
                        }
                        // Find palette index (add if not known)
                        .eval rgb = pic.getPixel(x+1,y);
                        .var idx2 = palette2.get(rgb)
                        .if(idx2==null) {
                            .error "unknown rgb value!"
                        }
                        .byte idx1*16+idx2;
                        .eval count++;
                    }
                }
            }
        }
    }
    .printnow "small count = " + count

.segment TileB
TILE_PIXELS_LARGE:
.var pic3 = LoadPicture("Metal_1/metal_1.png")
    // palette: rgb->idx
    .var palette3 = Hashtable()
    // RGB value for each palette index
    .var palList3 = List()
    // Next palette index
    .var nxt_idx3 = 0;
    // Extract palette while outputting pixels as palete index values
    .for (var y=0; y<64; y++) {
        .for (var x=0;x<64; x++) {
            // Find palette index (add if not known)
            .var rgb = pic3.getPixel(x,y);
            .var idx = palette3.get(rgb)
            .if(idx==null) {
                .eval idx = nxt_idx3++;
                .eval palette3.put(rgb,idx);
                .eval palList3.add(rgb)
            }
        }
    }
    .if(nxt_idx3>16) .error "Image has too many colours "+nxt_idx3

    .segment Palettes    
    .for(var i=0;i<16;i++) {
        .var rgb = 0
        .if(i<palList3.size())
            .eval rgb = palList3.get(i)
        .var red = floor(rgb / [256*256])
        .var green = floor(rgb/256) & 255
        .var blue = rgb & 255
        // bits 4-8: green, bits 0-3 blue
        .byte green&$f0  | blue/16
        // bits bits 0-3 red
        .byte red/16
        // .printnow "tile large: rgb = " + rgb + ", i = " + i
    }

    .segment TileB
    .eval count = 0
    .for(var p=1;p<=NUM_TILES_LARGE;p++) {
        .var pic = LoadPicture("Metal_1/metal_" + p + ".png")
        .for(var j=0; j<64; j+=16) {
            .for(var i=0; i<64; i+=16) {
                .for (var y=j; y<j+16; y++) {
                    .for (var x=i; x<i+16; x+=2) {
                        // Find palette index (add if not known)
                        .var rgb = pic.getPixel(x,y);
                        .var idx1 = palette3.get(rgb)
                        .if(idx1==null) {
                            .error "unknown rgb value!"
                        }
                        // Find palette index (add if not known)
                        .eval rgb = pic.getPixel(x+1,y);
                        .var idx2 = palette3.get(rgb)
                        .if(idx2==null) {
                            .error "unknown rgb value!"
                        }
                        .byte idx1*16+idx2;
                        .eval count++;
                    }
                }
            }
        }
    }
    .printnow "count = " + count

.segment Data
  sprites: .fill 2*NUM_SPRITES, 0
  // Sprite attributes: 8bpp, in front, 64x64, address SPRITE_PIXELS_VRAM
  SPRITE_ATTR: .word VERA_SPRITE_8BPP, $140-$20, $f0-$20
  .byte $c, $f1
