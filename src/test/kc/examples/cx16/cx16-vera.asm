  // File Comments
// Example program for the Commander X16.
// Demonstrates the usage of the VERA tile map modes and layering.
  // Upstart
.cpu _65c02
  // Commodore 64 PRG executable file
.file [name="cx16-vera.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
  // Global Constants & labels
  // The colors of the CX16
  .const BLACK = 0
  .const WHITE = 1
  .const BLUE = 6
  .const YELLOW = 7
  .const VERA_INC_1 = $10
  .const VERA_ADDRSEL = 1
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
  .const VERA_LAYER_COLOR_DEPTH_MASK = 3
  .const VERA_LAYER_CONFIG_MODE_BITMAP = 4
  // Bit 3: T256C	        (0: tiles use a 16-color foreground and background color, 1: tiles use a 256-color foreground color) (only relevant in 1bpp modes)
  .const VERA_LAYER_CONFIG_16C = 0
  .const VERA_LAYER_CONFIG_256C = 8
  .const VERA_TILEBASE_WIDTH_16 = 1
  .const VERA_TILEBASE_HEIGHT_16 = 2
  .const VERA_LAYER_TILEBASE_MASK = $fc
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
  // $9F34	L1_CONFIG   Layer 1 Configuration
  .label VERA_L1_CONFIG = $9f34
  // $9F35	L1_MAPBASE	    Layer 1 Map Base Address (16:9)
  .label VERA_L1_MAPBASE = $9f35
  // $9F36	L1_TILEBASE	    Layer 1 Tile Base
  // Bit 2-7: Tile Base Address (16:11)
  // Bit 1:   Tile Height (0:8 pixels, 1:16 pixels)
  // Bit 0:	Tile Width (0:8 pixels, 1:16 pixels)
  .label VERA_L1_TILEBASE = $9f36
  .label GETIN = $ffe4
  // Variable holding the screen width;
  .label conio_screen_width = $5c
  // Variable holding the screen height;
  .label conio_screen_height = $5d
  // Variable holding the screen layer on the VERA card with which conio interacts;
  .label conio_screen_layer = $5e
  // Variables holding the current map width and map height of the layer.
  .label conio_width = $5f
  .label conio_height = $61
  .label conio_rowshift = $63
  .label conio_rowskip = $64
  .label __bitmap_address = $66
  .label __bitmap_layer = $6a
  .label __bitmap_hscale = $6b
  .label __bitmap_vscale = $6c
  .label __bitmap_color_depth = $6d
  // The random state variable
  .label rand_state = $b0
  // The random state variable
  .label rand_state_1 = $4c
  .label CONIO_SCREEN_BANK = $6e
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
  .label CONIO_SCREEN_TEXT = $6f
.segment Code
  // __start
__start: {
    // __start::__init1
    // conio_screen_width = 0
    // [1] conio_screen_width = 0 -- vbuz1=vbuc1 
    lda #0
    sta.z conio_screen_width
    // conio_screen_height = 0
    // [2] conio_screen_height = 0 -- vbuz1=vbuc1 
    sta.z conio_screen_height
    // conio_screen_layer = 1
    // [3] conio_screen_layer = 1 -- vbuz1=vbuc1 
    lda #1
    sta.z conio_screen_layer
    // conio_width = 0
    // [4] conio_width = 0 -- vwuz1=vwuc1 
    lda #<0
    sta.z conio_width
    sta.z conio_width+1
    // conio_height = 0
    // [5] conio_height = 0 -- vwuz1=vwuc1 
    sta.z conio_height
    sta.z conio_height+1
    // conio_rowshift = 0
    // [6] conio_rowshift = 0 -- vbuz1=vbuc1 
    sta.z conio_rowshift
    // conio_rowskip = 0
    // [7] conio_rowskip = 0 -- vwuz1=vwuc1 
    sta.z conio_rowskip
    sta.z conio_rowskip+1
    // __bitmap_address = 0
    // [8] __bitmap_address = 0 -- vduz1=vduc1 
    sta.z __bitmap_address
    sta.z __bitmap_address+1
    lda #<0>>$10
    sta.z __bitmap_address+2
    lda #>0>>$10
    sta.z __bitmap_address+3
    // __bitmap_layer = 0
    // [9] __bitmap_layer = 0 -- vbuz1=vbuc1 
    lda #0
    sta.z __bitmap_layer
    // __bitmap_hscale = 0
    // [10] __bitmap_hscale = 0 -- vbuz1=vbuc1 
    sta.z __bitmap_hscale
    // __bitmap_vscale = 0
    // [11] __bitmap_vscale = 0 -- vbuz1=vbuc1 
    sta.z __bitmap_vscale
    // __bitmap_color_depth = 0
    // [12] __bitmap_color_depth = 0 -- vbuz1=vbuc1 
    sta.z __bitmap_color_depth
    // #pragma constructor_for(conio_x16_init, cputc, clrscr, cscroll)
    // [13] call conio_x16_init 
    jsr conio_x16_init
    // [14] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
    // __start::@1
    // [15] call main 
    // [37] phi from __start::@1 to main [phi:__start::@1->main]
    jsr main
    // __start::@return
    // [16] return 
    rts
}
  // conio_x16_init
// Set initial cursor position
conio_x16_init: {
    // Position cursor at current line
    .label BASIC_CURSOR_LINE = $d6
    .label line = 2
    // line = *BASIC_CURSOR_LINE
    // [17] conio_x16_init::line#0 = *conio_x16_init::BASIC_CURSOR_LINE -- vbuz1=_deref_pbuc1 
    lda BASIC_CURSOR_LINE
    sta.z line
    // vera_layer_mode_text(1,(dword)0x00000,(dword)0x0F800,128,64,8,8,16)
    // [18] call vera_layer_mode_text 
    // [153] phi from conio_x16_init to vera_layer_mode_text [phi:conio_x16_init->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $10 [phi:conio_x16_init->vera_layer_mode_text#0] -- vwuz1=vbuc1 
    lda #<$10
    sta.z vera_layer_mode_text.color_mode
    lda #>$10
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $40 [phi:conio_x16_init->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_text.mapheight
    lda #>$40
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:conio_x16_init->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // [19] phi from conio_x16_init to conio_x16_init::@3 [phi:conio_x16_init->conio_x16_init::@3]
    // conio_x16_init::@3
    // screensize(&conio_screen_width, &conio_screen_height)
    // [20] call screensize 
    jsr screensize
    // [21] phi from conio_x16_init::@3 to conio_x16_init::@4 [phi:conio_x16_init::@3->conio_x16_init::@4]
    // conio_x16_init::@4
    // screenlayer(1)
    // [22] call screenlayer 
    jsr screenlayer
    // [23] phi from conio_x16_init::@4 to conio_x16_init::@5 [phi:conio_x16_init::@4->conio_x16_init::@5]
    // conio_x16_init::@5
    // vera_layer_set_textcolor(1, WHITE)
    // [24] call vera_layer_set_textcolor 
    // [211] phi from conio_x16_init::@5 to vera_layer_set_textcolor [phi:conio_x16_init::@5->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:conio_x16_init::@5->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = 1 [phi:conio_x16_init::@5->vera_layer_set_textcolor#1] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_set_textcolor
    // [25] phi from conio_x16_init::@5 to conio_x16_init::@6 [phi:conio_x16_init::@5->conio_x16_init::@6]
    // conio_x16_init::@6
    // vera_layer_set_backcolor(1, BLUE)
    // [26] call vera_layer_set_backcolor 
    // [214] phi from conio_x16_init::@6 to vera_layer_set_backcolor [phi:conio_x16_init::@6->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLUE [phi:conio_x16_init::@6->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLUE
    // [214] phi vera_layer_set_backcolor::layer#27 = 1 [phi:conio_x16_init::@6->vera_layer_set_backcolor#1] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_set_backcolor
    // [27] phi from conio_x16_init::@6 to conio_x16_init::@7 [phi:conio_x16_init::@6->conio_x16_init::@7]
    // conio_x16_init::@7
    // vera_layer_set_mapbase(0,0x20)
    // [28] call vera_layer_set_mapbase 
    // [217] phi from conio_x16_init::@7 to vera_layer_set_mapbase [phi:conio_x16_init::@7->vera_layer_set_mapbase]
    // [217] phi vera_layer_set_mapbase::mapbase#3 = $20 [phi:conio_x16_init::@7->vera_layer_set_mapbase#0] -- vbuxx=vbuc1 
    ldx #$20
    // [217] phi vera_layer_set_mapbase::layer#3 = 0 [phi:conio_x16_init::@7->vera_layer_set_mapbase#1] -- vbuaa=vbuc1 
    lda #0
    jsr vera_layer_set_mapbase
    // [29] phi from conio_x16_init::@7 to conio_x16_init::@8 [phi:conio_x16_init::@7->conio_x16_init::@8]
    // conio_x16_init::@8
    // vera_layer_set_mapbase(1,0x00)
    // [30] call vera_layer_set_mapbase 
    // [217] phi from conio_x16_init::@8 to vera_layer_set_mapbase [phi:conio_x16_init::@8->vera_layer_set_mapbase]
    // [217] phi vera_layer_set_mapbase::mapbase#3 = 0 [phi:conio_x16_init::@8->vera_layer_set_mapbase#0] -- vbuxx=vbuc1 
    ldx #0
    // [217] phi vera_layer_set_mapbase::layer#3 = 1 [phi:conio_x16_init::@8->vera_layer_set_mapbase#1] -- vbuaa=vbuc1 
    lda #1
    jsr vera_layer_set_mapbase
    // conio_x16_init::@9
    // if(line>=CONIO_HEIGHT)
    // [31] if(conio_x16_init::line#0<conio_screen_height) goto conio_x16_init::@1 -- vbuz1_lt_vbuz2_then_la1 
    lda.z line
    cmp.z conio_screen_height
    bcc __b1
    // conio_x16_init::@2
    // line=CONIO_HEIGHT-1
    // [32] conio_x16_init::line#1 = conio_screen_height - 1 -- vbuz1=vbuz2_minus_1 
    ldx.z conio_screen_height
    dex
    stx.z line
    // [33] phi from conio_x16_init::@2 conio_x16_init::@9 to conio_x16_init::@1 [phi:conio_x16_init::@2/conio_x16_init::@9->conio_x16_init::@1]
    // [33] phi conio_x16_init::line#3 = conio_x16_init::line#1 [phi:conio_x16_init::@2/conio_x16_init::@9->conio_x16_init::@1#0] -- register_copy 
    // conio_x16_init::@1
  __b1:
    // gotoxy(0, line)
    // [34] gotoxy::y#0 = conio_x16_init::line#3 -- vbuxx=vbuz1 
    ldx.z line
    // [35] call gotoxy 
    // [222] phi from conio_x16_init::@1 to gotoxy [phi:conio_x16_init::@1->gotoxy]
    // [222] phi gotoxy::y#35 = gotoxy::y#0 [phi:conio_x16_init::@1->gotoxy#0] -- register_copy 
    jsr gotoxy
    // conio_x16_init::@return
    // }
    // [36] return 
    rts
}
  // main
main: {
    .const vera_layer_show1_layer = 1
    .const vera_layer_show2_layer = 1
    .label menu = 3
    // [38] phi from main to main::@1 [phi:main->main::@1]
    // [38] phi rand_state#307 = 1 [phi:main->main::@1#0] -- vwuz1=vwuc1 
    lda #<1
    sta.z rand_state_1
    lda #>1
    sta.z rand_state_1+1
    // [38] phi from main::@32 to main::@1 [phi:main::@32->main::@1]
    // [38] phi rand_state#307 = rand_state#10 [phi:main::@32->main::@1#0] -- register_copy 
    // main::@1
  __b1:
    // vera_layer_mode_text(1, 0x00000, 0x0f800, 64, 64, 8, 8, 4)
    // [39] call vera_layer_mode_text 
    // [153] phi from main::@1 to vera_layer_mode_text [phi:main::@1->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = 4 [phi:main::@1->vera_layer_mode_text#0] -- vwuz1=vbuc1 
    lda #<4
    sta.z vera_layer_mode_text.color_mode
    lda #>4
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $40 [phi:main::@1->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_text.mapheight
    lda #>$40
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $40 [phi:main::@1->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_text.mapwidth
    lda #>$40
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // main::vera_display_set_scale_double1
    // *VERA_DC_HSCALE = 64
    // [40] *VERA_DC_HSCALE = $40 -- _deref_pbuc1=vbuc2 
    lda #$40
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 64
    // [41] *VERA_DC_VSCALE = $40 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // main::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [42] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *(vera_layer_enable+main::vera_layer_show1_layer#0) -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable+vera_layer_show1_layer
    sta VERA_DC_VIDEO
    // [43] phi from main::vera_layer_show1 to main::@33 [phi:main::vera_layer_show1->main::@33]
    // main::@33
    // screenlayer(1)
    // [44] call screenlayer 
    jsr screenlayer
    // main::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [45] vera_layer_set_textcolor::layer#1 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [46] call vera_layer_set_textcolor 
    // [211] phi from main::textcolor1 to vera_layer_set_textcolor [phi:main::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:main::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#1 [phi:main::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // main::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [47] vera_layer_set_backcolor::layer#1 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [48] call vera_layer_set_backcolor 
    // [214] phi from main::bgcolor1 to vera_layer_set_backcolor [phi:main::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLUE [phi:main::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLUE
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#1 [phi:main::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [49] phi from main::bgcolor1 to main::@34 [phi:main::bgcolor1->main::@34]
    // main::@34
    // clrscr()
    // [50] call clrscr 
    jsr clrscr
    // [51] phi from main::@34 to main::@39 [phi:main::@34->main::@39]
    // main::@39
    // printf( "\n *** vera demo ***\n\n" )
    // [52] call cputs 
    // [267] phi from main::@39 to cputs [phi:main::@39->cputs]
    // [267] phi cputs::s#124 = main::s [phi:main::@39->cputs#0] -- pbuz1=pbuc1 
    lda #<s
    sta.z cputs.s
    lda #>s
    sta.z cputs.s+1
    jsr cputs
    // [53] phi from main::@39 to main::@40 [phi:main::@39->main::@40]
    // main::@40
    // printf( "1. bitmap - 320x240 - 1 bpp.\n")
    // [54] call cputs 
    // [267] phi from main::@40 to cputs [phi:main::@40->cputs]
    // [267] phi cputs::s#124 = main::s1 [phi:main::@40->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [55] phi from main::@40 to main::@41 [phi:main::@40->main::@41]
    // main::@41
    // printf( "2. bitmap - 640x480 - 1 bpp.\n")
    // [56] call cputs 
    // [267] phi from main::@41 to cputs [phi:main::@41->cputs]
    // [267] phi cputs::s#124 = main::s2 [phi:main::@41->cputs#0] -- pbuz1=pbuc1 
    lda #<s2
    sta.z cputs.s
    lda #>s2
    sta.z cputs.s+1
    jsr cputs
    // [57] phi from main::@41 to main::@42 [phi:main::@41->main::@42]
    // main::@42
    // printf( "3. bitmap - 320x240 - 2 bpp.\n")
    // [58] call cputs 
    // [267] phi from main::@42 to cputs [phi:main::@42->cputs]
    // [267] phi cputs::s#124 = main::s3 [phi:main::@42->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [59] phi from main::@42 to main::@43 [phi:main::@42->main::@43]
    // main::@43
    // printf( "4. bitmap - 640x480 - 2 bpp.\n")
    // [60] call cputs 
    // [267] phi from main::@43 to cputs [phi:main::@43->cputs]
    // [267] phi cputs::s#124 = main::s4 [phi:main::@43->cputs#0] -- pbuz1=pbuc1 
    lda #<s4
    sta.z cputs.s
    lda #>s4
    sta.z cputs.s+1
    jsr cputs
    // [61] phi from main::@43 to main::@44 [phi:main::@43->main::@44]
    // main::@44
    // printf( "5. bitmap - 320x240 - 4 bpp.\n")
    // [62] call cputs 
    // [267] phi from main::@44 to cputs [phi:main::@44->cputs]
    // [267] phi cputs::s#124 = main::s5 [phi:main::@44->cputs#0] -- pbuz1=pbuc1 
    lda #<s5
    sta.z cputs.s
    lda #>s5
    sta.z cputs.s+1
    jsr cputs
    // [63] phi from main::@44 to main::@45 [phi:main::@44->main::@45]
    // main::@45
    // printf( "6. bitmap - 320x240 - 8 bpp.\n")
    // [64] call cputs 
    // [267] phi from main::@45 to cputs [phi:main::@45->cputs]
    // [267] phi cputs::s#124 = main::s6 [phi:main::@45->cputs#0] -- pbuz1=pbuc1 
    lda #<s6
    sta.z cputs.s
    lda #>s6
    sta.z cputs.s+1
    jsr cputs
    // [65] phi from main::@45 to main::@46 [phi:main::@45->main::@46]
    // main::@46
    // printf( "\na. text - 8x8 - 1 bpp, 16c.\n")
    // [66] call cputs 
    // [267] phi from main::@46 to cputs [phi:main::@46->cputs]
    // [267] phi cputs::s#124 = main::s7 [phi:main::@46->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [67] phi from main::@46 to main::@47 [phi:main::@46->main::@47]
    // main::@47
    // printf( "b. text - 8x8 - 1 bpp, 256c.\n")
    // [68] call cputs 
    // [267] phi from main::@47 to cputs [phi:main::@47->cputs]
    // [267] phi cputs::s#124 = main::s8 [phi:main::@47->cputs#0] -- pbuz1=pbuc1 
    lda #<s8
    sta.z cputs.s
    lda #>s8
    sta.z cputs.s+1
    jsr cputs
    // [69] phi from main::@47 to main::@48 [phi:main::@47->main::@48]
    // main::@48
    // printf( "\nc. tile - 8x8 - 2 bpp.\n")
    // [70] call cputs 
    // [267] phi from main::@48 to cputs [phi:main::@48->cputs]
    // [267] phi cputs::s#124 = main::s9 [phi:main::@48->cputs#0] -- pbuz1=pbuc1 
    lda #<s9
    sta.z cputs.s
    lda #>s9
    sta.z cputs.s+1
    jsr cputs
    // [71] phi from main::@48 to main::@49 [phi:main::@48->main::@49]
    // main::@49
    // printf( "d. tile - 16x16 - 2 bpp.\n")
    // [72] call cputs 
    // [267] phi from main::@49 to cputs [phi:main::@49->cputs]
    // [267] phi cputs::s#124 = main::s10 [phi:main::@49->cputs#0] -- pbuz1=pbuc1 
    lda #<s10
    sta.z cputs.s
    lda #>s10
    sta.z cputs.s+1
    jsr cputs
    // [73] phi from main::@49 to main::@50 [phi:main::@49->main::@50]
    // main::@50
    // printf( "e. tile - 8x8 - 4 bpp.\n")
    // [74] call cputs 
    // [267] phi from main::@50 to cputs [phi:main::@50->cputs]
    // [267] phi cputs::s#124 = main::s11 [phi:main::@50->cputs#0] -- pbuz1=pbuc1 
    lda #<s11
    sta.z cputs.s
    lda #>s11
    sta.z cputs.s+1
    jsr cputs
    // [75] phi from main::@50 to main::@51 [phi:main::@50->main::@51]
    // main::@51
    // printf( "f. tile - 16x16 - 4 bpp.\n")
    // [76] call cputs 
    // [267] phi from main::@51 to cputs [phi:main::@51->cputs]
    // [267] phi cputs::s#124 = main::s12 [phi:main::@51->cputs#0] -- pbuz1=pbuc1 
    lda #<s12
    sta.z cputs.s
    lda #>s12
    sta.z cputs.s+1
    jsr cputs
    // [77] phi from main::@51 to main::@52 [phi:main::@51->main::@52]
    // main::@52
    // printf( "g. tile - 8x8 - 8 bpp.\n")
    // [78] call cputs 
    // [267] phi from main::@52 to cputs [phi:main::@52->cputs]
    // [267] phi cputs::s#124 = main::s13 [phi:main::@52->cputs#0] -- pbuz1=pbuc1 
    lda #<s13
    sta.z cputs.s
    lda #>s13
    sta.z cputs.s+1
    jsr cputs
    // [79] phi from main::@52 to main::@53 [phi:main::@52->main::@53]
    // main::@53
    // printf( "h. tile - 16x16 - 8 bpp.\n")
    // [80] call cputs 
    // [267] phi from main::@53 to cputs [phi:main::@53->cputs]
    // [267] phi cputs::s#124 = main::s14 [phi:main::@53->cputs#0] -- pbuz1=pbuc1 
    lda #<s14
    sta.z cputs.s
    lda #>s14
    sta.z cputs.s+1
    jsr cputs
    // [81] phi from main::@53 to main::@54 [phi:main::@53->main::@54]
    // main::@54
    // printf( "\n0. exit.\n")
    // [82] call cputs 
    // [267] phi from main::@54 to cputs [phi:main::@54->cputs]
    // [267] phi cputs::s#124 = main::s15 [phi:main::@54->cputs#0] -- pbuz1=pbuc1 
    lda #<s15
    sta.z cputs.s
    lda #>s15
    sta.z cputs.s+1
    jsr cputs
    // [83] phi from main::@54 to main::@2 [phi:main::@54->main::@2]
    // [83] phi main::menu#10 = 0 [phi:main::@54->main::@2#0] -- vbuz1=vbuc1 
    lda #0
    sta.z menu
    // main::@2
  __b2:
    // while(menu==0)
    // [84] if(main::menu#10==0) goto main::@3 -- vbuz1_eq_0_then_la1 
    lda.z menu
    cmp #0
    bne !__b3+
    jmp __b3
  !__b3:
    // main::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [85] vera_layer_set_textcolor::layer#2 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [86] call vera_layer_set_textcolor 
    // [211] phi from main::textcolor2 to vera_layer_set_textcolor [phi:main::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:main::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#2 [phi:main::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // main::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [87] vera_layer_set_backcolor::layer#2 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [88] call vera_layer_set_backcolor 
    // [214] phi from main::bgcolor2 to vera_layer_set_backcolor [phi:main::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:main::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#2 [phi:main::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [89] phi from main::bgcolor2 to main::@35 [phi:main::bgcolor2->main::@35]
    // main::@35
    // clrscr()
    // [90] call clrscr 
    jsr clrscr
    // main::@56
    // case 49:
    //                 bitmap_320_x_240_1BPP();
    //                 break;
    // [91] if(main::menu#10==$31) goto main::@17 -- vbuz1_eq_vbuc1_then_la1 
    lda #$31
    cmp.z menu
    bne !__b17+
    jmp __b17
  !__b17:
    // main::@4
    // case 50:
    //                 bitmap_640_x_480_1BPP();
    //                 break;
    // [92] if(main::menu#10==$32) goto main::@18 -- vbuz1_eq_vbuc1_then_la1 
    lda #$32
    cmp.z menu
    bne !__b18+
    jmp __b18
  !__b18:
    // main::@5
    // case 51:
    //                 bitmap_320_x_240_2BPP();
    //                 break;
    // [93] if(main::menu#10==$33) goto main::@19 -- vbuz1_eq_vbuc1_then_la1 
    lda #$33
    cmp.z menu
    bne !__b19+
    jmp __b19
  !__b19:
    // main::@6
    // case 52:
    //                 bitmap_640_x_480_2BPP();
    //                 break;
    // [94] if(main::menu#10==$34) goto main::@20 -- vbuz1_eq_vbuc1_then_la1 
    lda #$34
    cmp.z menu
    bne !__b20+
    jmp __b20
  !__b20:
    // main::@7
    // case 53:
    //                 bitmap_320_x_240_4BPP();
    //                 break;
    // [95] if(main::menu#10==$35) goto main::@21 -- vbuz1_eq_vbuc1_then_la1 
    lda #$35
    cmp.z menu
    bne !__b21+
    jmp __b21
  !__b21:
    // main::@8
    // case 54:
    //                 bitmap_320_x_240_8BPP();
    //                 break;
    // [96] if(main::menu#10==$36) goto main::@22 -- vbuz1_eq_vbuc1_then_la1 
    lda #$36
    cmp.z menu
    bne !__b22+
    jmp __b22
  !__b22:
    // main::@9
    // case 65:
    //                 text_8_x_8_1BPP_16_color();
    //                 break;
    // [97] if(main::menu#10==$41) goto main::@23 -- vbuz1_eq_vbuc1_then_la1 
    lda #$41
    cmp.z menu
    bne !__b23+
    jmp __b23
  !__b23:
    // main::@10
    // case 66:
    //                 text_8_x_8_1BPP_256_color();
    //                 break;
    // [98] if(main::menu#10==$42) goto main::@24 -- vbuz1_eq_vbuc1_then_la1 
    lda #$42
    cmp.z menu
    bne !__b24+
    jmp __b24
  !__b24:
    // main::@11
    // case 67:
    //                 tile_8_x_8_2BPP_4_color();
    //                 break;
    // [99] if(main::menu#10==$43) goto main::@25 -- vbuz1_eq_vbuc1_then_la1 
    lda #$43
    cmp.z menu
    bne !__b25+
    jmp __b25
  !__b25:
    // main::@12
    // case 68:
    //                 tile_16_x_16_2BPP_4_color();
    //                 break;
    // [100] if(main::menu#10==$44) goto main::@26 -- vbuz1_eq_vbuc1_then_la1 
    lda #$44
    cmp.z menu
    beq __b26
    // main::@13
    // case 69:
    //                 tile_8_x_8_4BPP_16_color();
    //                 break;
    // [101] if(main::menu#10==$45) goto main::@27 -- vbuz1_eq_vbuc1_then_la1 
    lda #$45
    cmp.z menu
    beq __b27
    // main::@14
    // case 70:
    //                 tile_16_x_16_4BPP_16_color();
    //                 break;
    // [102] if(main::menu#10==$46) goto main::@28 -- vbuz1_eq_vbuc1_then_la1 
    lda #$46
    cmp.z menu
    beq __b28
    // main::@15
    // case 71:
    //                 tile_8_x_8_8BPP_256_color();
    //                 break;
    // [103] if(main::menu#10==$47) goto main::@29 -- vbuz1_eq_vbuc1_then_la1 
    lda #$47
    cmp.z menu
    beq __b29
    // main::@16
    // case 72:
    //                 tile_16_x_16_8BPP_256_color();
    //                 break;
    // [104] if(main::menu#10==$48) goto main::@30 -- vbuz1_eq_vbuc1_then_la1 
    lda #$48
    cmp.z menu
    beq __b30
    // [107] phi from main::@16 main::@17 main::@18 main::@19 main::@20 main::@21 main::@22 main::@23 main::@24 main::@25 main::@26 main::@27 main::@28 main::@29 main::@30 to main::@31 [phi:main::@16/main::@17/main::@18/main::@19/main::@20/main::@21/main::@22/main::@23/main::@24/main::@25/main::@26/main::@27/main::@28/main::@29/main::@30->main::@31]
    // [107] phi rand_state#10 = rand_state#307 [phi:main::@16/main::@17/main::@18/main::@19/main::@20/main::@21/main::@22/main::@23/main::@24/main::@25/main::@26/main::@27/main::@28/main::@29/main::@30->main::@31#0] -- register_copy 
    jmp __b31
    // [105] phi from main::@16 to main::@30 [phi:main::@16->main::@30]
    // main::@30
  __b30:
    // tile_16_x_16_8BPP_256_color()
    // [106] call tile_16_x_16_8BPP_256_color 
    // [275] phi from main::@30 to tile_16_x_16_8BPP_256_color [phi:main::@30->tile_16_x_16_8BPP_256_color]
    jsr tile_16_x_16_8BPP_256_color
    // main::@31
  __b31:
    // main::vera_layer_hide1
    // ~vera_layer_enable[layer]
    // [108] main::vera_layer_hide1_$0 = ~ *vera_layer_enable -- vbuaa=_bnot__deref_pbuc1 
    lda vera_layer_enable
    eor #$ff
    // *VERA_DC_VIDEO &= ~vera_layer_enable[layer]
    // [109] *VERA_DC_VIDEO = *VERA_DC_VIDEO & main::vera_layer_hide1_$0 -- _deref_pbuc1=_deref_pbuc1_band_vbuaa 
    and VERA_DC_VIDEO
    sta VERA_DC_VIDEO
    // [110] phi from main::vera_layer_hide1 to main::@36 [phi:main::vera_layer_hide1->main::@36]
    // main::@36
    // vera_layer_mode_text(1, 0x00000, 0x0f800, 64, 64, 8, 8, 4)
    // [111] call vera_layer_mode_text 
    // [153] phi from main::@36 to vera_layer_mode_text [phi:main::@36->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = 4 [phi:main::@36->vera_layer_mode_text#0] -- vwuz1=vbuc1 
    lda #<4
    sta.z vera_layer_mode_text.color_mode
    lda #>4
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $40 [phi:main::@36->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_text.mapheight
    lda #>$40
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $40 [phi:main::@36->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_text.mapwidth
    lda #>$40
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // main::vera_layer_show2
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [112] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *(vera_layer_enable+main::vera_layer_show2_layer#0) -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable+vera_layer_show2_layer
    sta VERA_DC_VIDEO
    // [113] phi from main::vera_layer_show2 to main::@37 [phi:main::vera_layer_show2->main::@37]
    // main::@37
    // screenlayer(1)
    // [114] call screenlayer 
    jsr screenlayer
    // main::textcolor3
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [115] vera_layer_set_textcolor::layer#3 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [116] call vera_layer_set_textcolor 
    // [211] phi from main::textcolor3 to vera_layer_set_textcolor [phi:main::textcolor3->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:main::textcolor3->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#3 [phi:main::textcolor3->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // main::bgcolor3
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [117] vera_layer_set_backcolor::layer#3 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [118] call vera_layer_set_backcolor 
    // [214] phi from main::bgcolor3 to vera_layer_set_backcolor [phi:main::bgcolor3->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLUE [phi:main::bgcolor3->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLUE
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#3 [phi:main::bgcolor3->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [119] phi from main::bgcolor3 to main::@38 [phi:main::bgcolor3->main::@38]
    // main::@38
    // clrscr()
    // [120] call clrscr 
    jsr clrscr
    // main::@32
    // while( menu != 48 )
    // [121] if(main::menu#10!=$30) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
    lda #$30
    cmp.z menu
    beq !__b1+
    jmp __b1
  !__b1:
    // main::@return
    // }
    // [122] return 
    rts
    // [123] phi from main::@15 to main::@29 [phi:main::@15->main::@29]
    // main::@29
  __b29:
    // tile_8_x_8_8BPP_256_color()
    // [124] call tile_8_x_8_8BPP_256_color 
    // [377] phi from main::@29 to tile_8_x_8_8BPP_256_color [phi:main::@29->tile_8_x_8_8BPP_256_color]
    jsr tile_8_x_8_8BPP_256_color
    jmp __b31
    // [125] phi from main::@14 to main::@28 [phi:main::@14->main::@28]
    // main::@28
  __b28:
    // tile_16_x_16_4BPP_16_color()
    // [126] call tile_16_x_16_4BPP_16_color 
    // [460] phi from main::@28 to tile_16_x_16_4BPP_16_color [phi:main::@28->tile_16_x_16_4BPP_16_color]
    jsr tile_16_x_16_4BPP_16_color
    jmp __b31
    // [127] phi from main::@13 to main::@27 [phi:main::@13->main::@27]
    // main::@27
  __b27:
    // tile_8_x_8_4BPP_16_color()
    // [128] call tile_8_x_8_4BPP_16_color 
    // [554] phi from main::@27 to tile_8_x_8_4BPP_16_color [phi:main::@27->tile_8_x_8_4BPP_16_color]
    jsr tile_8_x_8_4BPP_16_color
    jmp __b31
    // [129] phi from main::@12 to main::@26 [phi:main::@12->main::@26]
    // main::@26
  __b26:
    // tile_16_x_16_2BPP_4_color()
    // [130] call tile_16_x_16_2BPP_4_color 
    // [648] phi from main::@26 to tile_16_x_16_2BPP_4_color [phi:main::@26->tile_16_x_16_2BPP_4_color]
    jsr tile_16_x_16_2BPP_4_color
    jmp __b31
    // [131] phi from main::@11 to main::@25 [phi:main::@11->main::@25]
    // main::@25
  __b25:
    // tile_8_x_8_2BPP_4_color()
    // [132] call tile_8_x_8_2BPP_4_color 
    // [725] phi from main::@25 to tile_8_x_8_2BPP_4_color [phi:main::@25->tile_8_x_8_2BPP_4_color]
    jsr tile_8_x_8_2BPP_4_color
    jmp __b31
    // [133] phi from main::@10 to main::@24 [phi:main::@10->main::@24]
    // main::@24
  __b24:
    // text_8_x_8_1BPP_256_color()
    // [134] call text_8_x_8_1BPP_256_color 
    // [794] phi from main::@24 to text_8_x_8_1BPP_256_color [phi:main::@24->text_8_x_8_1BPP_256_color]
    jsr text_8_x_8_1BPP_256_color
    jmp __b31
    // [135] phi from main::@9 to main::@23 [phi:main::@9->main::@23]
    // main::@23
  __b23:
    // text_8_x_8_1BPP_16_color()
    // [136] call text_8_x_8_1BPP_16_color 
    // [833] phi from main::@23 to text_8_x_8_1BPP_16_color [phi:main::@23->text_8_x_8_1BPP_16_color]
    jsr text_8_x_8_1BPP_16_color
    jmp __b31
    // [137] phi from main::@8 to main::@22 [phi:main::@8->main::@22]
    // main::@22
  __b22:
    // bitmap_320_x_240_8BPP()
    // [138] call bitmap_320_x_240_8BPP 
    // [878] phi from main::@22 to bitmap_320_x_240_8BPP [phi:main::@22->bitmap_320_x_240_8BPP]
    jsr bitmap_320_x_240_8BPP
    jmp __b31
    // [139] phi from main::@7 to main::@21 [phi:main::@7->main::@21]
    // main::@21
  __b21:
    // bitmap_320_x_240_4BPP()
    // [140] call bitmap_320_x_240_4BPP 
    // [980] phi from main::@21 to bitmap_320_x_240_4BPP [phi:main::@21->bitmap_320_x_240_4BPP]
    jsr bitmap_320_x_240_4BPP
    jmp __b31
    // [141] phi from main::@6 to main::@20 [phi:main::@6->main::@20]
    // main::@20
  __b20:
    // bitmap_640_x_480_2BPP()
    // [142] call bitmap_640_x_480_2BPP 
    // [1085] phi from main::@20 to bitmap_640_x_480_2BPP [phi:main::@20->bitmap_640_x_480_2BPP]
    jsr bitmap_640_x_480_2BPP
    jmp __b31
    // [143] phi from main::@5 to main::@19 [phi:main::@5->main::@19]
    // main::@19
  __b19:
    // bitmap_320_x_240_2BPP()
    // [144] call bitmap_320_x_240_2BPP 
    // [1190] phi from main::@19 to bitmap_320_x_240_2BPP [phi:main::@19->bitmap_320_x_240_2BPP]
    jsr bitmap_320_x_240_2BPP
    jmp __b31
    // [145] phi from main::@4 to main::@18 [phi:main::@4->main::@18]
    // main::@18
  __b18:
    // bitmap_640_x_480_1BPP()
    // [146] call bitmap_640_x_480_1BPP 
    // [1295] phi from main::@18 to bitmap_640_x_480_1BPP [phi:main::@18->bitmap_640_x_480_1BPP]
    jsr bitmap_640_x_480_1BPP
    jmp __b31
    // [147] phi from main::@56 to main::@17 [phi:main::@56->main::@17]
    // main::@17
  __b17:
    // bitmap_320_x_240_1BPP()
    // [148] call bitmap_320_x_240_1BPP 
    // [1403] phi from main::@17 to bitmap_320_x_240_1BPP [phi:main::@17->bitmap_320_x_240_1BPP]
    jsr bitmap_320_x_240_1BPP
    jmp __b31
    // [149] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
    // main::@3
  __b3:
    // fgetc()
    // [150] call fgetc 
    jsr fgetc
    // [151] fgetc::return#2 = fgetc::return#1
    // main::@55
    // menu = fgetc()
    // [152] main::menu#1 = fgetc::return#2 -- vbuz1=vbuaa 
    sta.z menu
    // [83] phi from main::@55 to main::@2 [phi:main::@55->main::@2]
    // [83] phi main::menu#10 = main::menu#1 [phi:main::@55->main::@2#0] -- register_copy 
    jmp __b2
  .segment Data
    s: .text @"\n *** vera demo ***\n\n"
    .byte 0
    s1: .text @"1. bitmap - 320x240 - 1 bpp.\n"
    .byte 0
    s2: .text @"2. bitmap - 640x480 - 1 bpp.\n"
    .byte 0
    s3: .text @"3. bitmap - 320x240 - 2 bpp.\n"
    .byte 0
    s4: .text @"4. bitmap - 640x480 - 2 bpp.\n"
    .byte 0
    s5: .text @"5. bitmap - 320x240 - 4 bpp.\n"
    .byte 0
    s6: .text @"6. bitmap - 320x240 - 8 bpp.\n"
    .byte 0
    s7: .text @"\na. text - 8x8 - 1 bpp, 16c.\n"
    .byte 0
    s8: .text @"b. text - 8x8 - 1 bpp, 256c.\n"
    .byte 0
    s9: .text @"\nc. tile - 8x8 - 2 bpp.\n"
    .byte 0
    s10: .text @"d. tile - 16x16 - 2 bpp.\n"
    .byte 0
    s11: .text @"e. tile - 8x8 - 4 bpp.\n"
    .byte 0
    s12: .text @"f. tile - 16x16 - 4 bpp.\n"
    .byte 0
    s13: .text @"g. tile - 8x8 - 8 bpp.\n"
    .byte 0
    s14: .text @"h. tile - 16x16 - 8 bpp.\n"
    .byte 0
    s15: .text @"\n0. exit.\n"
    .byte 0
}
.segment Code
  // vera_layer_mode_text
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
// vera_layer_mode_text(word zp($75) mapwidth, word zp($71) mapheight, word zp($73) color_mode)
vera_layer_mode_text: {
    .label mapwidth = $75
    .label mapheight = $71
    .label color_mode = $73
    // vera_layer_mode_tile( layer, mapbase_address, tilebase_address, mapwidth, mapheight, tilewidth, tileheight, 1 )
    // [154] vera_layer_mode_tile::mapwidth#0 = vera_layer_mode_text::mapwidth#11
    // [155] vera_layer_mode_tile::mapheight#0 = vera_layer_mode_text::mapheight#11
    // [156] call vera_layer_mode_tile 
    // [1513] phi from vera_layer_mode_text to vera_layer_mode_tile [phi:vera_layer_mode_text->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:vera_layer_mode_text->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:vera_layer_mode_text->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $f800 [phi:vera_layer_mode_text->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$f800
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$f800
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$f800>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$f800>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = 0 [phi:vera_layer_mode_text->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<0
    sta.z vera_layer_mode_tile.mapbase_address
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<0>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>0>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = vera_layer_mode_tile::mapheight#0 [phi:vera_layer_mode_text->vera_layer_mode_tile#4] -- register_copy 
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:vera_layer_mode_text->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = vera_layer_mode_tile::mapwidth#0 [phi:vera_layer_mode_text->vera_layer_mode_tile#6] -- register_copy 
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:vera_layer_mode_text->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    tax
    jsr vera_layer_mode_tile
    // vera_layer_mode_text::@4
    // case 16:
    //             vera_layer_set_text_color_mode( layer, VERA_LAYER_CONFIG_16C );
    //             break;
    // [157] if(vera_layer_mode_text::color_mode#11==$10) goto vera_layer_mode_text::@2 -- vwuz1_eq_vbuc1_then_la1 
    lda #$10
    cmp.z color_mode
    bne !+
    lda.z color_mode+1
    bne !+
    jmp __b2
  !:
    // vera_layer_mode_text::@1
    // case 256:
    //             vera_layer_set_text_color_mode( layer, VERA_LAYER_CONFIG_256C );
    //             break;
    // [158] if(vera_layer_mode_text::color_mode#11==$100) goto vera_layer_mode_text::@3 -- vwuz1_eq_vwuc1_then_la1 
    lda.z color_mode
    cmp #<$100
    bne !+
    lda.z color_mode+1
    cmp #>$100
    beq __b3
  !:
    rts
    // [159] phi from vera_layer_mode_text::@1 to vera_layer_mode_text::@3 [phi:vera_layer_mode_text::@1->vera_layer_mode_text::@3]
    // vera_layer_mode_text::@3
  __b3:
    // vera_layer_set_text_color_mode( layer, VERA_LAYER_CONFIG_256C )
    // [160] call vera_layer_set_text_color_mode 
    // [1585] phi from vera_layer_mode_text::@3 to vera_layer_set_text_color_mode [phi:vera_layer_mode_text::@3->vera_layer_set_text_color_mode]
    // [1585] phi vera_layer_set_text_color_mode::color_mode#2 = VERA_LAYER_CONFIG_256C [phi:vera_layer_mode_text::@3->vera_layer_set_text_color_mode#0] -- vbuxx=vbuc1 
    ldx #VERA_LAYER_CONFIG_256C
    jsr vera_layer_set_text_color_mode
    // vera_layer_mode_text::@return
    // }
    // [161] return 
    rts
    // [162] phi from vera_layer_mode_text::@4 to vera_layer_mode_text::@2 [phi:vera_layer_mode_text::@4->vera_layer_mode_text::@2]
    // vera_layer_mode_text::@2
  __b2:
    // vera_layer_set_text_color_mode( layer, VERA_LAYER_CONFIG_16C )
    // [163] call vera_layer_set_text_color_mode 
    // [1585] phi from vera_layer_mode_text::@2 to vera_layer_set_text_color_mode [phi:vera_layer_mode_text::@2->vera_layer_set_text_color_mode]
    // [1585] phi vera_layer_set_text_color_mode::color_mode#2 = VERA_LAYER_CONFIG_16C [phi:vera_layer_mode_text::@2->vera_layer_set_text_color_mode#0] -- vbuxx=vbuc1 
    ldx #VERA_LAYER_CONFIG_16C
    jsr vera_layer_set_text_color_mode
    rts
}
  // screensize
// Return the current screen size.
screensize: {
    .label x = conio_screen_width
    .label y = conio_screen_height
    // hscale = (*VERA_DC_HSCALE) >> 7
    // [164] screensize::hscale#0 = *VERA_DC_HSCALE >> 7 -- vbuaa=_deref_pbuc1_ror_7 
    lda VERA_DC_HSCALE
    rol
    rol
    and #1
    // 40 << hscale
    // [165] screensize::$1 = $28 << screensize::hscale#0 -- vbuaa=vbuc1_rol_vbuaa 
    tay
    lda #$28
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    // *x = 40 << hscale
    // [166] *screensize::x#0 = screensize::$1 -- _deref_pbuc1=vbuaa 
    sta.z x
    // vscale = (*VERA_DC_VSCALE) >> 7
    // [167] screensize::vscale#0 = *VERA_DC_VSCALE >> 7 -- vbuaa=_deref_pbuc1_ror_7 
    lda VERA_DC_VSCALE
    rol
    rol
    and #1
    // 30 << vscale
    // [168] screensize::$3 = $1e << screensize::vscale#0 -- vbuaa=vbuc1_rol_vbuaa 
    tay
    lda #$1e
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    // *y = 30 << vscale
    // [169] *screensize::y#0 = screensize::$3 -- _deref_pbuc1=vbuaa 
    sta.z y
    // screensize::@return
    // }
    // [170] return 
    rts
}
  // screenlayer
// Set the layer with which the conio will interact.
// - layer: value of 0 or 1.
screenlayer: {
    .label __2 = $73
    .label __4 = $7e
    .label __5 = $7a
    .label vera_layer_get_width1_config = $71
    .label vera_layer_get_width1_return = $73
    .label vera_layer_get_height1_config = $75
    .label vera_layer_get_height1_return = $7a
    // conio_screen_layer = layer
    // [171] conio_screen_layer = 1 -- vbuz1=vbuc1 
    lda #1
    sta.z conio_screen_layer
    // vera_layer_get_mapbase_bank(conio_screen_layer)
    // [172] vera_layer_get_mapbase_bank::layer#0 = conio_screen_layer -- vbuxx=vbuz1 
    tax
    // [173] call vera_layer_get_mapbase_bank 
    jsr vera_layer_get_mapbase_bank
    // [174] vera_layer_get_mapbase_bank::return#2 = vera_layer_get_mapbase_bank::return#0
    // screenlayer::@3
    // [175] CONIO_SCREEN_BANK#112 = vera_layer_get_mapbase_bank::return#2 -- vbuz1=vbuaa 
    sta.z CONIO_SCREEN_BANK
    // vera_layer_get_mapbase_offset(conio_screen_layer)
    // [176] vera_layer_get_mapbase_offset::layer#0 = conio_screen_layer -- vbuaa=vbuz1 
    lda.z conio_screen_layer
    // [177] call vera_layer_get_mapbase_offset 
    jsr vera_layer_get_mapbase_offset
    // [178] vera_layer_get_mapbase_offset::return#2 = vera_layer_get_mapbase_offset::return#0
    // screenlayer::@4
    // [179] CONIO_SCREEN_TEXT#138 = vera_layer_get_mapbase_offset::return#2 -- vwuz1=vwuz2 
    lda.z vera_layer_get_mapbase_offset.return
    sta.z CONIO_SCREEN_TEXT
    lda.z vera_layer_get_mapbase_offset.return+1
    sta.z CONIO_SCREEN_TEXT+1
    // vera_layer_get_width(conio_screen_layer)
    // [180] screenlayer::vera_layer_get_width1_layer#0 = conio_screen_layer -- vbuaa=vbuz1 
    lda.z conio_screen_layer
    // screenlayer::vera_layer_get_width1
    // config = vera_layer_config[layer]
    // [181] screenlayer::vera_layer_get_width1_$2 = screenlayer::vera_layer_get_width1_layer#0 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [182] screenlayer::vera_layer_get_width1_config#0 = vera_layer_config[screenlayer::vera_layer_get_width1_$2] -- pbuz1=qbuc1_derefidx_vbuaa 
    tay
    lda vera_layer_config,y
    sta.z vera_layer_get_width1_config
    lda vera_layer_config+1,y
    sta.z vera_layer_get_width1_config+1
    // *config & VERA_LAYER_WIDTH_MASK
    // [183] screenlayer::vera_layer_get_width1_$0 = *screenlayer::vera_layer_get_width1_config#0 & VERA_LAYER_WIDTH_MASK -- vbuaa=_deref_pbuz1_band_vbuc1 
    lda #VERA_LAYER_WIDTH_MASK
    ldy #0
    and (vera_layer_get_width1_config),y
    // (*config & VERA_LAYER_WIDTH_MASK) >> 4
    // [184] screenlayer::vera_layer_get_width1_$1 = screenlayer::vera_layer_get_width1_$0 >> 4 -- vbuaa=vbuaa_ror_4 
    lsr
    lsr
    lsr
    lsr
    // return VERA_LAYER_WIDTH[ (*config & VERA_LAYER_WIDTH_MASK) >> 4];
    // [185] screenlayer::vera_layer_get_width1_$3 = screenlayer::vera_layer_get_width1_$1 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [186] screenlayer::vera_layer_get_width1_return#0 = VERA_LAYER_WIDTH[screenlayer::vera_layer_get_width1_$3] -- vwuz1=pwuc1_derefidx_vbuaa 
    tay
    lda VERA_LAYER_WIDTH,y
    sta.z vera_layer_get_width1_return
    lda VERA_LAYER_WIDTH+1,y
    sta.z vera_layer_get_width1_return+1
    // screenlayer::vera_layer_get_width1_@return
    // }
    // [187] screenlayer::vera_layer_get_width1_return#1 = screenlayer::vera_layer_get_width1_return#0
    // screenlayer::@1
    // vera_layer_get_width(conio_screen_layer)
    // [188] screenlayer::$2 = screenlayer::vera_layer_get_width1_return#1
    // conio_width = vera_layer_get_width(conio_screen_layer)
    // [189] conio_width = screenlayer::$2 -- vwuz1=vwuz2 
    lda.z __2
    sta.z conio_width
    lda.z __2+1
    sta.z conio_width+1
    // vera_layer_get_rowshift(conio_screen_layer)
    // [190] vera_layer_get_rowshift::layer#0 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [191] call vera_layer_get_rowshift 
    jsr vera_layer_get_rowshift
    // [192] vera_layer_get_rowshift::return#2 = vera_layer_get_rowshift::return#0
    // screenlayer::@5
    // [193] screenlayer::$3 = vera_layer_get_rowshift::return#2
    // conio_rowshift = vera_layer_get_rowshift(conio_screen_layer)
    // [194] conio_rowshift = screenlayer::$3 -- vbuz1=vbuaa 
    sta.z conio_rowshift
    // vera_layer_get_rowskip(conio_screen_layer)
    // [195] vera_layer_get_rowskip::layer#0 = conio_screen_layer -- vbuaa=vbuz1 
    lda.z conio_screen_layer
    // [196] call vera_layer_get_rowskip 
    jsr vera_layer_get_rowskip
    // [197] vera_layer_get_rowskip::return#2 = vera_layer_get_rowskip::return#0
    // screenlayer::@6
    // [198] screenlayer::$4 = vera_layer_get_rowskip::return#2
    // conio_rowskip = vera_layer_get_rowskip(conio_screen_layer)
    // [199] conio_rowskip = screenlayer::$4 -- vwuz1=vwuz2 
    lda.z __4
    sta.z conio_rowskip
    lda.z __4+1
    sta.z conio_rowskip+1
    // vera_layer_get_height(conio_screen_layer)
    // [200] screenlayer::vera_layer_get_height1_layer#0 = conio_screen_layer -- vbuaa=vbuz1 
    lda.z conio_screen_layer
    // screenlayer::vera_layer_get_height1
    // config = vera_layer_config[layer]
    // [201] screenlayer::vera_layer_get_height1_$2 = screenlayer::vera_layer_get_height1_layer#0 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [202] screenlayer::vera_layer_get_height1_config#0 = vera_layer_config[screenlayer::vera_layer_get_height1_$2] -- pbuz1=qbuc1_derefidx_vbuaa 
    tay
    lda vera_layer_config,y
    sta.z vera_layer_get_height1_config
    lda vera_layer_config+1,y
    sta.z vera_layer_get_height1_config+1
    // *config & VERA_LAYER_HEIGHT_MASK
    // [203] screenlayer::vera_layer_get_height1_$0 = *screenlayer::vera_layer_get_height1_config#0 & VERA_LAYER_HEIGHT_MASK -- vbuaa=_deref_pbuz1_band_vbuc1 
    lda #VERA_LAYER_HEIGHT_MASK
    ldy #0
    and (vera_layer_get_height1_config),y
    // (*config & VERA_LAYER_HEIGHT_MASK) >> 6
    // [204] screenlayer::vera_layer_get_height1_$1 = screenlayer::vera_layer_get_height1_$0 >> 6 -- vbuaa=vbuaa_ror_6 
    rol
    rol
    rol
    and #3
    // return VERA_LAYER_HEIGHT[ (*config & VERA_LAYER_HEIGHT_MASK) >> 6];
    // [205] screenlayer::vera_layer_get_height1_$3 = screenlayer::vera_layer_get_height1_$1 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [206] screenlayer::vera_layer_get_height1_return#0 = VERA_LAYER_HEIGHT[screenlayer::vera_layer_get_height1_$3] -- vwuz1=pwuc1_derefidx_vbuaa 
    tay
    lda VERA_LAYER_HEIGHT,y
    sta.z vera_layer_get_height1_return
    lda VERA_LAYER_HEIGHT+1,y
    sta.z vera_layer_get_height1_return+1
    // screenlayer::vera_layer_get_height1_@return
    // }
    // [207] screenlayer::vera_layer_get_height1_return#1 = screenlayer::vera_layer_get_height1_return#0
    // screenlayer::@2
    // vera_layer_get_height(conio_screen_layer)
    // [208] screenlayer::$5 = screenlayer::vera_layer_get_height1_return#1
    // conio_height = vera_layer_get_height(conio_screen_layer)
    // [209] conio_height = screenlayer::$5 -- vwuz1=vwuz2 
    lda.z __5
    sta.z conio_height
    lda.z __5+1
    sta.z conio_height+1
    // screenlayer::@return
    // }
    // [210] return 
    rts
}
  // vera_layer_set_textcolor
// Set the front color for text output. The old front text color setting is returned.
// - layer: Value of 0 or 1.
// - color: a 4 bit value ( decimal between 0 and 15) when the VERA works in 16x16 color text mode.
//   An 8 bit value (decimal between 0 and 255) when the VERA works in 256 text mode.
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_set_textcolor(byte register(X) layer, byte register(A) color)
vera_layer_set_textcolor: {
    // vera_layer_textcolor[layer] = color
    // [212] vera_layer_textcolor[vera_layer_set_textcolor::layer#39] = vera_layer_set_textcolor::color#39 -- pbuc1_derefidx_vbuxx=vbuaa 
    sta vera_layer_textcolor,x
    // vera_layer_set_textcolor::@return
    // }
    // [213] return 
    rts
}
  // vera_layer_set_backcolor
// Set the back color for text output. The old back text color setting is returned.
// - layer: Value of 0 or 1.
// - color: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_set_backcolor(byte register(X) layer, byte register(A) color)
vera_layer_set_backcolor: {
    // vera_layer_backcolor[layer] = color
    // [215] vera_layer_backcolor[vera_layer_set_backcolor::layer#27] = vera_layer_set_backcolor::color#27 -- pbuc1_derefidx_vbuxx=vbuaa 
    sta vera_layer_backcolor,x
    // vera_layer_set_backcolor::@return
    // }
    // [216] return 
    rts
}
  // vera_layer_set_mapbase
// Set the base of the map layer with which the conio will interact.
// - layer: Value of 0 or 1.
// - mapbase: Specifies the base address of the tile map.
//   Note that the register only specifies bits 16:9 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 512 bytes.
// vera_layer_set_mapbase(byte register(A) layer, byte register(X) mapbase)
vera_layer_set_mapbase: {
    .label addr = $7e
    // addr = vera_layer_mapbase[layer]
    // [218] vera_layer_set_mapbase::$0 = vera_layer_set_mapbase::layer#3 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [219] vera_layer_set_mapbase::addr#0 = vera_layer_mapbase[vera_layer_set_mapbase::$0] -- pbuz1=qbuc1_derefidx_vbuaa 
    tay
    lda vera_layer_mapbase,y
    sta.z addr
    lda vera_layer_mapbase+1,y
    sta.z addr+1
    // *addr = mapbase
    // [220] *vera_layer_set_mapbase::addr#0 = vera_layer_set_mapbase::mapbase#3 -- _deref_pbuz1=vbuxx 
    txa
    ldy #0
    sta (addr),y
    // vera_layer_set_mapbase::@return
    // }
    // [221] return 
    rts
}
  // gotoxy
// Set the cursor to the specified position
// gotoxy(byte register(X) y)
gotoxy: {
    .label __6 = $75
    .label line_offset = $75
    // if(y>CONIO_HEIGHT)
    // [223] if(gotoxy::y#35<=conio_screen_height) goto gotoxy::@4 -- vbuxx_le_vbuz1_then_la1 
    lda.z conio_screen_height
    stx.z $ff
    cmp.z $ff
    bcs __b1
    // [225] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
    // [225] phi gotoxy::y#36 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuxx=vbuc1 
    ldx #0
    // [224] phi from gotoxy to gotoxy::@4 [phi:gotoxy->gotoxy::@4]
    // gotoxy::@4
    // [225] phi from gotoxy::@4 to gotoxy::@1 [phi:gotoxy::@4->gotoxy::@1]
    // [225] phi gotoxy::y#36 = gotoxy::y#35 [phi:gotoxy::@4->gotoxy::@1#0] -- register_copy 
    // gotoxy::@1
  __b1:
    // if(x>=CONIO_WIDTH)
    // [226] if(0<conio_screen_width) goto gotoxy::@2 -- 0_lt_vbuz1_then_la1 
    lda.z conio_screen_width
    // [227] phi from gotoxy::@1 to gotoxy::@3 [phi:gotoxy::@1->gotoxy::@3]
    // gotoxy::@3
    // gotoxy::@2
    // conio_cursor_x[conio_screen_layer] = x
    // [228] conio_cursor_x[conio_screen_layer] = 0 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #0
    ldy.z conio_screen_layer
    sta conio_cursor_x,y
    // conio_cursor_y[conio_screen_layer] = y
    // [229] conio_cursor_y[conio_screen_layer] = gotoxy::y#36 -- pbuc1_derefidx_vbuz1=vbuxx 
    txa
    sta conio_cursor_y,y
    // (unsigned int)y << conio_rowshift
    // [230] gotoxy::$6 = (word)gotoxy::y#36 -- vwuz1=_word_vbuxx 
    txa
    sta.z __6
    lda #0
    sta.z __6+1
    // line_offset = (unsigned int)y << conio_rowshift
    // [231] gotoxy::line_offset#0 = gotoxy::$6 << conio_rowshift -- vwuz1=vwuz1_rol_vbuz2 
    ldy.z conio_rowshift
    beq !e+
  !:
    asl.z line_offset
    rol.z line_offset+1
    dey
    bne !-
  !e:
    // conio_line_text[conio_screen_layer] = line_offset
    // [232] gotoxy::$5 = conio_screen_layer << 1 -- vbuaa=vbuz1_rol_1 
    lda.z conio_screen_layer
    asl
    // [233] conio_line_text[gotoxy::$5] = gotoxy::line_offset#0 -- pwuc1_derefidx_vbuaa=vwuz1 
    tay
    lda.z line_offset
    sta conio_line_text,y
    lda.z line_offset+1
    sta conio_line_text+1,y
    // gotoxy::@return
    // }
    // [234] return 
    rts
}
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
clrscr: {
    .label __1 = $77
    .label line_text = $92
    .label color = $77
    // line_text = CONIO_SCREEN_TEXT
    // [235] clrscr::line_text#0 = (byte*)CONIO_SCREEN_TEXT#138 -- pbuz1=pbuz2 
    lda.z CONIO_SCREEN_TEXT
    sta.z line_text
    lda.z CONIO_SCREEN_TEXT+1
    sta.z line_text+1
    // vera_layer_get_backcolor(conio_screen_layer)
    // [236] vera_layer_get_backcolor::layer#0 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [237] call vera_layer_get_backcolor 
    jsr vera_layer_get_backcolor
    // [238] vera_layer_get_backcolor::return#2 = vera_layer_get_backcolor::return#0
    // clrscr::@7
    // [239] clrscr::$0 = vera_layer_get_backcolor::return#2
    // vera_layer_get_backcolor(conio_screen_layer) << 4
    // [240] clrscr::$1 = clrscr::$0 << 4 -- vbuz1=vbuaa_rol_4 
    asl
    asl
    asl
    asl
    sta.z __1
    // vera_layer_get_textcolor(conio_screen_layer)
    // [241] vera_layer_get_textcolor::layer#0 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [242] call vera_layer_get_textcolor 
    jsr vera_layer_get_textcolor
    // [243] vera_layer_get_textcolor::return#2 = vera_layer_get_textcolor::return#0
    // clrscr::@8
    // [244] clrscr::$2 = vera_layer_get_textcolor::return#2
    // color = ( vera_layer_get_backcolor(conio_screen_layer) << 4 ) | vera_layer_get_textcolor(conio_screen_layer)
    // [245] clrscr::color#0 = clrscr::$1 | clrscr::$2 -- vbuz1=vbuz1_bor_vbuaa 
    ora.z color
    sta.z color
    // [246] phi from clrscr::@8 to clrscr::@1 [phi:clrscr::@8->clrscr::@1]
    // [246] phi clrscr::line_text#2 = clrscr::line_text#0 [phi:clrscr::@8->clrscr::@1#0] -- register_copy 
    // [246] phi clrscr::l#2 = 0 [phi:clrscr::@8->clrscr::@1#1] -- vbuxx=vbuc1 
    ldx #0
    // clrscr::@1
  __b1:
    // for( char l=0;l<conio_height; l++ )
    // [247] if(clrscr::l#2<conio_height) goto clrscr::@2 -- vbuxx_lt_vwuz1_then_la1 
    lda.z conio_height+1
    bne __b2
    cpx.z conio_height
    bcc __b2
    // clrscr::@3
    // conio_cursor_x[conio_screen_layer] = 0
    // [248] conio_cursor_x[conio_screen_layer] = 0 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #0
    ldy.z conio_screen_layer
    sta conio_cursor_x,y
    // conio_cursor_y[conio_screen_layer] = 0
    // [249] conio_cursor_y[conio_screen_layer] = 0 -- pbuc1_derefidx_vbuz1=vbuc2 
    sta conio_cursor_y,y
    // conio_line_text[conio_screen_layer] = 0
    // [250] clrscr::$9 = conio_screen_layer << 1 -- vbuaa=vbuz1_rol_1 
    tya
    asl
    // [251] conio_line_text[clrscr::$9] = 0 -- pwuc1_derefidx_vbuaa=vbuc2 
    tay
    lda #0
    sta conio_line_text,y
    sta conio_line_text+1,y
    // clrscr::@return
    // }
    // [252] return 
    rts
    // clrscr::@2
  __b2:
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [253] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // <ch
    // [254] clrscr::$5 = < clrscr::line_text#2 -- vbuaa=_lo_pbuz1 
    lda.z line_text
    // *VERA_ADDRX_L = <ch
    // [255] *VERA_ADDRX_L = clrscr::$5 -- _deref_pbuc1=vbuaa 
    // Set address
    sta VERA_ADDRX_L
    // >ch
    // [256] clrscr::$6 = > clrscr::line_text#2 -- vbuaa=_hi_pbuz1 
    lda.z line_text+1
    // *VERA_ADDRX_M = >ch
    // [257] *VERA_ADDRX_M = clrscr::$6 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // CONIO_SCREEN_BANK | VERA_INC_1
    // [258] clrscr::$7 = CONIO_SCREEN_BANK#112 | VERA_INC_1 -- vbuaa=vbuz1_bor_vbuc1 
    lda #VERA_INC_1
    ora.z CONIO_SCREEN_BANK
    // *VERA_ADDRX_H = CONIO_SCREEN_BANK | VERA_INC_1
    // [259] *VERA_ADDRX_H = clrscr::$7 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // [260] phi from clrscr::@2 to clrscr::@4 [phi:clrscr::@2->clrscr::@4]
    // [260] phi clrscr::c#2 = 0 [phi:clrscr::@2->clrscr::@4#0] -- vbuyy=vbuc1 
    ldy #0
    // clrscr::@4
  __b4:
    // for( char c=0;c<conio_width; c++ )
    // [261] if(clrscr::c#2<conio_width) goto clrscr::@5 -- vbuyy_lt_vwuz1_then_la1 
    lda.z conio_width+1
    bne __b5
    cpy.z conio_width
    bcc __b5
    // clrscr::@6
    // line_text += conio_rowskip
    // [262] clrscr::line_text#1 = clrscr::line_text#2 + conio_rowskip -- pbuz1=pbuz1_plus_vwuz2 
    lda.z line_text
    clc
    adc.z conio_rowskip
    sta.z line_text
    lda.z line_text+1
    adc.z conio_rowskip+1
    sta.z line_text+1
    // for( char l=0;l<conio_height; l++ )
    // [263] clrscr::l#1 = ++ clrscr::l#2 -- vbuxx=_inc_vbuxx 
    inx
    // [246] phi from clrscr::@6 to clrscr::@1 [phi:clrscr::@6->clrscr::@1]
    // [246] phi clrscr::line_text#2 = clrscr::line_text#1 [phi:clrscr::@6->clrscr::@1#0] -- register_copy 
    // [246] phi clrscr::l#2 = clrscr::l#1 [phi:clrscr::@6->clrscr::@1#1] -- register_copy 
    jmp __b1
    // clrscr::@5
  __b5:
    // *VERA_DATA0 = ' '
    // [264] *VERA_DATA0 = ' ' -- _deref_pbuc1=vbuc2 
    lda #' '
    sta VERA_DATA0
    // *VERA_DATA0 = color
    // [265] *VERA_DATA0 = clrscr::color#0 -- _deref_pbuc1=vbuz1 
    lda.z color
    sta VERA_DATA0
    // for( char c=0;c<conio_width; c++ )
    // [266] clrscr::c#1 = ++ clrscr::c#2 -- vbuyy=_inc_vbuyy 
    iny
    // [260] phi from clrscr::@5 to clrscr::@4 [phi:clrscr::@5->clrscr::@4]
    // [260] phi clrscr::c#2 = clrscr::c#1 [phi:clrscr::@5->clrscr::@4#0] -- register_copy 
    jmp __b4
}
  // cputs
// Output a NUL-terminated string at the current cursor position
// cputs(byte* zp($92) s)
cputs: {
    .label s = $92
    // [268] phi from cputs cputs::@2 to cputs::@1 [phi:cputs/cputs::@2->cputs::@1]
    // [268] phi cputs::s#123 = cputs::s#124 [phi:cputs/cputs::@2->cputs::@1#0] -- register_copy 
    // cputs::@1
  __b1:
    // while(c=*s++)
    // [269] cputs::c#1 = *cputs::s#123 -- vbuaa=_deref_pbuz1 
    ldy #0
    lda (s),y
    // [270] cputs::s#0 = ++ cputs::s#123 -- pbuz1=_inc_pbuz1 
    inc.z s
    bne !+
    inc.z s+1
  !:
    // [271] if(0!=cputs::c#1) goto cputs::@2 -- 0_neq_vbuaa_then_la1 
    cmp #0
    bne __b2
    // cputs::@return
    // }
    // [272] return 
    rts
    // cputs::@2
  __b2:
    // cputc(c)
    // [273] cputc::c#0 = cputs::c#1 -- vbuz1=vbuaa 
    sta.z cputc.c
    // [274] call cputc 
    jsr cputc
    jmp __b1
}
  // tile_16_x_16_8BPP_256_color
tile_16_x_16_8BPP_256_color: {
    .label tilebase = $4e
    .label t = 5
    .label tile = $92
    .label c = $2a
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label row = 4
    .label r = $29
    .label column1 = $33
    .label tile_1 = $2b
    .label c1 = $36
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label row_1 = $2d
    .label r1 = $30
    // vera_layer_mode_text( 1, 0x00000, 0x0F800, 128, 128, 8, 8, 256 )
    // [276] call vera_layer_mode_text 
    // [153] phi from tile_16_x_16_8BPP_256_color to vera_layer_mode_text [phi:tile_16_x_16_8BPP_256_color->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $100 [phi:tile_16_x_16_8BPP_256_color->vera_layer_mode_text#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z vera_layer_mode_text.color_mode
    lda #>$100
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:tile_16_x_16_8BPP_256_color->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:tile_16_x_16_8BPP_256_color->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // [277] phi from tile_16_x_16_8BPP_256_color to tile_16_x_16_8BPP_256_color::@19 [phi:tile_16_x_16_8BPP_256_color->tile_16_x_16_8BPP_256_color::@19]
    // tile_16_x_16_8BPP_256_color::@19
    // screenlayer(1)
    // [278] call screenlayer 
    jsr screenlayer
    // tile_16_x_16_8BPP_256_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [279] vera_layer_set_textcolor::layer#4 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [280] call vera_layer_set_textcolor 
    // [211] phi from tile_16_x_16_8BPP_256_color::textcolor1 to vera_layer_set_textcolor [phi:tile_16_x_16_8BPP_256_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:tile_16_x_16_8BPP_256_color::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#4 [phi:tile_16_x_16_8BPP_256_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // tile_16_x_16_8BPP_256_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [281] vera_layer_set_backcolor::layer#4 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [282] call vera_layer_set_backcolor 
    // [214] phi from tile_16_x_16_8BPP_256_color::bgcolor1 to vera_layer_set_backcolor [phi:tile_16_x_16_8BPP_256_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:tile_16_x_16_8BPP_256_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#4 [phi:tile_16_x_16_8BPP_256_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [283] phi from tile_16_x_16_8BPP_256_color::bgcolor1 to tile_16_x_16_8BPP_256_color::@16 [phi:tile_16_x_16_8BPP_256_color::bgcolor1->tile_16_x_16_8BPP_256_color::@16]
    // tile_16_x_16_8BPP_256_color::@16
    // clrscr()
    // [284] call clrscr 
    jsr clrscr
    // [285] phi from tile_16_x_16_8BPP_256_color::@16 to tile_16_x_16_8BPP_256_color::@20 [phi:tile_16_x_16_8BPP_256_color::@16->tile_16_x_16_8BPP_256_color::@20]
    // tile_16_x_16_8BPP_256_color::@20
    // memcpy_in_vram(1, 0xF000, VERA_INC_1, 0, 0xF800, VERA_INC_1, 256*8)
    // [286] call memcpy_in_vram 
  // Before we can load the tiles into memory we need to re-arrange a few things!
  // The amount of tiles is 256, the color depth is 256, so each tile is 256 bytes!
  // That is 65356 bytes of memory, which is 64K. Yup! One memory bank in VRAM.
  // VERA VRAM holds in bank 1 many registers that interfere loading all of this data.
  // So it is better to load all in bank 0, but then there is an other issue.
  // So the default CX16 character set is located in bank 0, at address 0xF800.
  // So we need to move this character set to bank 1, suggested is at address 0xF000.
  // The CX16 by default writes textual output to layer 1 in text mode, so we need to
  // realign the moved character set to 0xf000 as the new tile base for layer 1.
  // We also will need to realign for layer 1 the map base from 0x00000 to 0x10000.
  // This is now all easily done with a few statements in the new kickc vera lib ...
    // [1635] phi from tile_16_x_16_8BPP_256_color::@20 to memcpy_in_vram [phi:tile_16_x_16_8BPP_256_color::@20->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:tile_16_x_16_8BPP_256_color::@20->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 1 [phi:tile_16_x_16_8BPP_256_color::@20->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #1
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 61440 [phi:tile_16_x_16_8BPP_256_color::@20->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.dest
    lda #>$f000
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:tile_16_x_16_8BPP_256_color::@20->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #0
    // [1635] phi memcpy_in_vram::src#16 = (void*) 63488 [phi:tile_16_x_16_8BPP_256_color::@20->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.src
    lda #>$f800
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // [287] phi from tile_16_x_16_8BPP_256_color::@20 to tile_16_x_16_8BPP_256_color::@21 [phi:tile_16_x_16_8BPP_256_color::@20->tile_16_x_16_8BPP_256_color::@21]
    // tile_16_x_16_8BPP_256_color::@21
    // vera_layer_mode_tile(1, 0x10000, 0x1F000, 128, 64, 8, 8, 1)
    // [288] call vera_layer_mode_tile 
  // We copy the 128 character set of 8 bytes each.
    // [1513] phi from tile_16_x_16_8BPP_256_color::@21 to vera_layer_mode_tile [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $1f000 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $10000 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$10000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$10000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$10000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$10000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:tile_16_x_16_8BPP_256_color::@21->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_mode_tile
    // tile_16_x_16_8BPP_256_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [289] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [290] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [291] phi from tile_16_x_16_8BPP_256_color::vera_display_set_scale_none1 to tile_16_x_16_8BPP_256_color::@17 [phi:tile_16_x_16_8BPP_256_color::vera_display_set_scale_none1->tile_16_x_16_8BPP_256_color::@17]
    // tile_16_x_16_8BPP_256_color::@17
    // screenlayer(1)
    // [292] call screenlayer 
    jsr screenlayer
    // tile_16_x_16_8BPP_256_color::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [293] vera_layer_set_textcolor::layer#5 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [294] call vera_layer_set_textcolor 
    // [211] phi from tile_16_x_16_8BPP_256_color::textcolor2 to vera_layer_set_textcolor [phi:tile_16_x_16_8BPP_256_color::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:tile_16_x_16_8BPP_256_color::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#5 [phi:tile_16_x_16_8BPP_256_color::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // tile_16_x_16_8BPP_256_color::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [295] vera_layer_set_backcolor::layer#5 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [296] call vera_layer_set_backcolor 
    // [214] phi from tile_16_x_16_8BPP_256_color::bgcolor2 to vera_layer_set_backcolor [phi:tile_16_x_16_8BPP_256_color::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:tile_16_x_16_8BPP_256_color::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#5 [phi:tile_16_x_16_8BPP_256_color::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [297] phi from tile_16_x_16_8BPP_256_color::bgcolor2 to tile_16_x_16_8BPP_256_color::@18 [phi:tile_16_x_16_8BPP_256_color::bgcolor2->tile_16_x_16_8BPP_256_color::@18]
    // tile_16_x_16_8BPP_256_color::@18
    // clrscr()
    // [298] call clrscr 
    jsr clrscr
    // [299] phi from tile_16_x_16_8BPP_256_color::@18 to tile_16_x_16_8BPP_256_color::@22 [phi:tile_16_x_16_8BPP_256_color::@18->tile_16_x_16_8BPP_256_color::@22]
    // tile_16_x_16_8BPP_256_color::@22
    // vera_layer_mode_tile(0, 0x14000, 0x00000, 64, 64, 16, 16, 8)
    // [300] call vera_layer_mode_tile 
  // Now we can use the full bank 0!
  // We set the mapbase of the tile demo to output to 0x12000,
  // and the tilebase is set to 0x0000!
    // [1513] phi from tile_16_x_16_8BPP_256_color::@22 to vera_layer_mode_tile [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = $10 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #$10
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = $10 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = 0 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#2] -- vduz1=vbuc1 
    lda #0
    sta.z vera_layer_mode_tile.tilebase_address
    sta.z vera_layer_mode_tile.tilebase_address+1
    sta.z vera_layer_mode_tile.tilebase_address+2
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $14000 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 0 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $40 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$40
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 8 [phi:tile_16_x_16_8BPP_256_color::@22->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #8
    jsr vera_layer_mode_tile
    // [301] phi from tile_16_x_16_8BPP_256_color::@22 to tile_16_x_16_8BPP_256_color::@23 [phi:tile_16_x_16_8BPP_256_color::@22->tile_16_x_16_8BPP_256_color::@23]
    // tile_16_x_16_8BPP_256_color::@23
    // memcpy_to_vram(0, tilebase, tiles, 256)
    // [302] call memcpy_to_vram 
    // [1655] phi from tile_16_x_16_8BPP_256_color::@23 to memcpy_to_vram [phi:tile_16_x_16_8BPP_256_color::@23->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $100 [phi:tile_16_x_16_8BPP_256_color::@23->memcpy_to_vram#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z memcpy_to_vram.num
    lda #>$100
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_16_x_16_8BPP_256_color::tiles [phi:tile_16_x_16_8BPP_256_color::@23->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 0 [phi:tile_16_x_16_8BPP_256_color::@23->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #0
    // [1655] phi memcpy_to_vram::vdest#8 = (void*)0 [phi:tile_16_x_16_8BPP_256_color::@23->memcpy_to_vram#3] -- pvoz1=pvoc1 
    txa
    sta.z memcpy_to_vram.vdest
    sta.z memcpy_to_vram.vdest+1
    jsr memcpy_to_vram
    // [303] phi from tile_16_x_16_8BPP_256_color::@23 to tile_16_x_16_8BPP_256_color::@1 [phi:tile_16_x_16_8BPP_256_color::@23->tile_16_x_16_8BPP_256_color::@1]
    // [303] phi tile_16_x_16_8BPP_256_color::t#5 = 1 [phi:tile_16_x_16_8BPP_256_color::@23->tile_16_x_16_8BPP_256_color::@1#0] -- vbuz1=vbuc1 
    lda #1
    sta.z t
    // [303] phi tile_16_x_16_8BPP_256_color::tilebase#7 = $100 [phi:tile_16_x_16_8BPP_256_color::@23->tile_16_x_16_8BPP_256_color::@1#1] -- vwuz1=vwuc1 
    lda #<$100
    sta.z tilebase
    lda #>$100
    sta.z tilebase+1
    // [303] phi from tile_16_x_16_8BPP_256_color::@24 to tile_16_x_16_8BPP_256_color::@1 [phi:tile_16_x_16_8BPP_256_color::@24->tile_16_x_16_8BPP_256_color::@1]
    // [303] phi tile_16_x_16_8BPP_256_color::t#5 = tile_16_x_16_8BPP_256_color::t#1 [phi:tile_16_x_16_8BPP_256_color::@24->tile_16_x_16_8BPP_256_color::@1#0] -- register_copy 
    // [303] phi tile_16_x_16_8BPP_256_color::tilebase#7 = tile_16_x_16_8BPP_256_color::tilebase#2 [phi:tile_16_x_16_8BPP_256_color::@24->tile_16_x_16_8BPP_256_color::@1#1] -- register_copy 
    // tile_16_x_16_8BPP_256_color::@1
  __b1:
    // [304] phi from tile_16_x_16_8BPP_256_color::@1 to tile_16_x_16_8BPP_256_color::@2 [phi:tile_16_x_16_8BPP_256_color::@1->tile_16_x_16_8BPP_256_color::@2]
    // [304] phi tile_16_x_16_8BPP_256_color::p#2 = 0 [phi:tile_16_x_16_8BPP_256_color::@1->tile_16_x_16_8BPP_256_color::@2#0] -- vbuxx=vbuc1 
    ldx #0
    // [304] phi from tile_16_x_16_8BPP_256_color::@2 to tile_16_x_16_8BPP_256_color::@2 [phi:tile_16_x_16_8BPP_256_color::@2->tile_16_x_16_8BPP_256_color::@2]
    // [304] phi tile_16_x_16_8BPP_256_color::p#2 = tile_16_x_16_8BPP_256_color::p#1 [phi:tile_16_x_16_8BPP_256_color::@2->tile_16_x_16_8BPP_256_color::@2#0] -- register_copy 
    // tile_16_x_16_8BPP_256_color::@2
  __b2:
    // tiles[p]+=1
    // [305] tile_16_x_16_8BPP_256_color::tiles[tile_16_x_16_8BPP_256_color::p#2] = tile_16_x_16_8BPP_256_color::tiles[tile_16_x_16_8BPP_256_color::p#2] + 1 -- pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_1 
    lda tiles,x
    inc
    sta tiles,x
    // for(byte p:0..255)
    // [306] tile_16_x_16_8BPP_256_color::p#1 = ++ tile_16_x_16_8BPP_256_color::p#2 -- vbuxx=_inc_vbuxx 
    inx
    // [307] if(tile_16_x_16_8BPP_256_color::p#1!=0) goto tile_16_x_16_8BPP_256_color::@2 -- vbuxx_neq_0_then_la1 
    cpx #0
    bne __b2
    // tile_16_x_16_8BPP_256_color::@3
    // memcpy_to_vram(0, tilebase, tiles, 256)
    // [308] memcpy_to_vram::vdest#1 = (void*)tile_16_x_16_8BPP_256_color::tilebase#7 -- pvoz1=pvoz2 
    lda.z tilebase
    sta.z memcpy_to_vram.vdest
    lda.z tilebase+1
    sta.z memcpy_to_vram.vdest+1
    // [309] call memcpy_to_vram 
    // [1655] phi from tile_16_x_16_8BPP_256_color::@3 to memcpy_to_vram [phi:tile_16_x_16_8BPP_256_color::@3->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $100 [phi:tile_16_x_16_8BPP_256_color::@3->memcpy_to_vram#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z memcpy_to_vram.num
    lda #>$100
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_16_x_16_8BPP_256_color::tiles [phi:tile_16_x_16_8BPP_256_color::@3->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 0 [phi:tile_16_x_16_8BPP_256_color::@3->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #0
    // [1655] phi memcpy_to_vram::vdest#8 = memcpy_to_vram::vdest#1 [phi:tile_16_x_16_8BPP_256_color::@3->memcpy_to_vram#3] -- register_copy 
    jsr memcpy_to_vram
    // tile_16_x_16_8BPP_256_color::@24
    // tilebase+=256
    // [310] tile_16_x_16_8BPP_256_color::tilebase#2 = tile_16_x_16_8BPP_256_color::tilebase#7 + $100 -- vwuz1=vwuz1_plus_vwuc1 
    clc
    lda.z tilebase
    adc #<$100
    sta.z tilebase
    lda.z tilebase+1
    adc #>$100
    sta.z tilebase+1
    // for(byte t:1..255)
    // [311] tile_16_x_16_8BPP_256_color::t#1 = ++ tile_16_x_16_8BPP_256_color::t#5 -- vbuz1=_inc_vbuz1 
    inc.z t
    // [312] if(tile_16_x_16_8BPP_256_color::t#1!=0) goto tile_16_x_16_8BPP_256_color::@1 -- vbuz1_neq_0_then_la1 
    lda.z t
    cmp #0
    bne __b1
    // [313] phi from tile_16_x_16_8BPP_256_color::@24 to tile_16_x_16_8BPP_256_color::@4 [phi:tile_16_x_16_8BPP_256_color::@24->tile_16_x_16_8BPP_256_color::@4]
    // tile_16_x_16_8BPP_256_color::@4
    // vera_tile_area(0, 0, 0, 0, 40, 30, 0, 0, 0)
    // [314] call vera_tile_area 
  //vera_tile_area(byte layer, word tileindex, byte x, byte y, byte w, byte h, byte hflip, byte vflip, byte offset)
    // [1670] phi from tile_16_x_16_8BPP_256_color::@4 to vera_tile_area [phi:tile_16_x_16_8BPP_256_color::@4->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $28 [phi:tile_16_x_16_8BPP_256_color::@4->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$28
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $1e [phi:tile_16_x_16_8BPP_256_color::@4->vera_tile_area#1] -- vbuz1=vbuc1 
    lda #$1e
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 0 [phi:tile_16_x_16_8BPP_256_color::@4->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 0 [phi:tile_16_x_16_8BPP_256_color::@4->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_16_x_16_8BPP_256_color::@4->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_8BPP_256_color::@4->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [315] phi from tile_16_x_16_8BPP_256_color::@4 to tile_16_x_16_8BPP_256_color::@5 [phi:tile_16_x_16_8BPP_256_color::@4->tile_16_x_16_8BPP_256_color::@5]
    // [315] phi tile_16_x_16_8BPP_256_color::r#5 = 0 [phi:tile_16_x_16_8BPP_256_color::@4->tile_16_x_16_8BPP_256_color::@5#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r
    // [315] phi tile_16_x_16_8BPP_256_color::row#9 = 1 [phi:tile_16_x_16_8BPP_256_color::@4->tile_16_x_16_8BPP_256_color::@5#1] -- vbuz1=vbuc1 
    lda #1
    sta.z row
    // [315] phi tile_16_x_16_8BPP_256_color::tile#10 = 0 [phi:tile_16_x_16_8BPP_256_color::@4->tile_16_x_16_8BPP_256_color::@5#2] -- vwuz1=vwuc1 
    lda #<0
    sta.z tile
    sta.z tile+1
    // [315] phi from tile_16_x_16_8BPP_256_color::@7 to tile_16_x_16_8BPP_256_color::@5 [phi:tile_16_x_16_8BPP_256_color::@7->tile_16_x_16_8BPP_256_color::@5]
    // [315] phi tile_16_x_16_8BPP_256_color::r#5 = tile_16_x_16_8BPP_256_color::r#1 [phi:tile_16_x_16_8BPP_256_color::@7->tile_16_x_16_8BPP_256_color::@5#0] -- register_copy 
    // [315] phi tile_16_x_16_8BPP_256_color::row#9 = tile_16_x_16_8BPP_256_color::row#1 [phi:tile_16_x_16_8BPP_256_color::@7->tile_16_x_16_8BPP_256_color::@5#1] -- register_copy 
    // [315] phi tile_16_x_16_8BPP_256_color::tile#10 = tile_16_x_16_8BPP_256_color::tile#12 [phi:tile_16_x_16_8BPP_256_color::@7->tile_16_x_16_8BPP_256_color::@5#2] -- register_copy 
    // tile_16_x_16_8BPP_256_color::@5
  __b5:
    // [316] phi from tile_16_x_16_8BPP_256_color::@5 to tile_16_x_16_8BPP_256_color::@6 [phi:tile_16_x_16_8BPP_256_color::@5->tile_16_x_16_8BPP_256_color::@6]
    // [316] phi tile_16_x_16_8BPP_256_color::c#2 = 0 [phi:tile_16_x_16_8BPP_256_color::@5->tile_16_x_16_8BPP_256_color::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [316] phi tile_16_x_16_8BPP_256_color::column#2 = 0 [phi:tile_16_x_16_8BPP_256_color::@5->tile_16_x_16_8BPP_256_color::@6#1] -- vbuxx=vbuc1 
    tax
    // [316] phi tile_16_x_16_8BPP_256_color::tile#6 = tile_16_x_16_8BPP_256_color::tile#10 [phi:tile_16_x_16_8BPP_256_color::@5->tile_16_x_16_8BPP_256_color::@6#2] -- register_copy 
    // [316] phi from tile_16_x_16_8BPP_256_color::@25 to tile_16_x_16_8BPP_256_color::@6 [phi:tile_16_x_16_8BPP_256_color::@25->tile_16_x_16_8BPP_256_color::@6]
    // [316] phi tile_16_x_16_8BPP_256_color::c#2 = tile_16_x_16_8BPP_256_color::c#1 [phi:tile_16_x_16_8BPP_256_color::@25->tile_16_x_16_8BPP_256_color::@6#0] -- register_copy 
    // [316] phi tile_16_x_16_8BPP_256_color::column#2 = tile_16_x_16_8BPP_256_color::column#1 [phi:tile_16_x_16_8BPP_256_color::@25->tile_16_x_16_8BPP_256_color::@6#1] -- register_copy 
    // [316] phi tile_16_x_16_8BPP_256_color::tile#6 = tile_16_x_16_8BPP_256_color::tile#12 [phi:tile_16_x_16_8BPP_256_color::@25->tile_16_x_16_8BPP_256_color::@6#2] -- register_copy 
    // tile_16_x_16_8BPP_256_color::@6
  __b6:
    // vera_tile_area(0, tile, column, row, 1, 1, 0, 0, 0)
    // [317] vera_tile_area::tileindex#1 = tile_16_x_16_8BPP_256_color::tile#6 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [318] vera_tile_area::x#1 = tile_16_x_16_8BPP_256_color::column#2 -- vbuz1=vbuxx 
    stx.z vera_tile_area.x
    // [319] vera_tile_area::y#1 = tile_16_x_16_8BPP_256_color::row#9 -- vbuz1=vbuz2 
    lda.z row
    sta.z vera_tile_area.y
    // [320] call vera_tile_area 
    // [1670] phi from tile_16_x_16_8BPP_256_color::@6 to vera_tile_area [phi:tile_16_x_16_8BPP_256_color::@6->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_8BPP_256_color::@6->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_8BPP_256_color::@6->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#1 [phi:tile_16_x_16_8BPP_256_color::@6->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#1 [phi:tile_16_x_16_8BPP_256_color::@6->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#1 [phi:tile_16_x_16_8BPP_256_color::@6->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_8BPP_256_color::@6->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_16_x_16_8BPP_256_color::@25
    // column+=2
    // [321] tile_16_x_16_8BPP_256_color::column#1 = tile_16_x_16_8BPP_256_color::column#2 + 2 -- vbuxx=vbuxx_plus_2 
    inx
    inx
    // tile++;
    // [322] tile_16_x_16_8BPP_256_color::tile#1 = ++ tile_16_x_16_8BPP_256_color::tile#6 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // tile &= 0xff
    // [323] tile_16_x_16_8BPP_256_color::tile#12 = tile_16_x_16_8BPP_256_color::tile#1 & $ff -- vwuz1=vwuz1_band_vbuc1 
    lda #$ff
    and.z tile
    sta.z tile
    lda #0
    sta.z tile+1
    // for(byte c:0..19)
    // [324] tile_16_x_16_8BPP_256_color::c#1 = ++ tile_16_x_16_8BPP_256_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [325] if(tile_16_x_16_8BPP_256_color::c#1!=$14) goto tile_16_x_16_8BPP_256_color::@6 -- vbuz1_neq_vbuc1_then_la1 
    lda #$14
    cmp.z c
    bne __b6
    // tile_16_x_16_8BPP_256_color::@7
    // row += 2
    // [326] tile_16_x_16_8BPP_256_color::row#1 = tile_16_x_16_8BPP_256_color::row#9 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z row
    clc
    adc #2
    sta.z row
    // for(byte r:0..11)
    // [327] tile_16_x_16_8BPP_256_color::r#1 = ++ tile_16_x_16_8BPP_256_color::r#5 -- vbuz1=_inc_vbuz1 
    inc.z r
    // [328] if(tile_16_x_16_8BPP_256_color::r#1!=$c) goto tile_16_x_16_8BPP_256_color::@5 -- vbuz1_neq_vbuc1_then_la1 
    lda #$c
    cmp.z r
    bne __b5
    // [329] phi from tile_16_x_16_8BPP_256_color::@7 to tile_16_x_16_8BPP_256_color::@8 [phi:tile_16_x_16_8BPP_256_color::@7->tile_16_x_16_8BPP_256_color::@8]
    // tile_16_x_16_8BPP_256_color::@8
    // gotoxy(0,50)
    // [330] call gotoxy 
    // [222] phi from tile_16_x_16_8BPP_256_color::@8 to gotoxy [phi:tile_16_x_16_8BPP_256_color::@8->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:tile_16_x_16_8BPP_256_color::@8->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // [331] phi from tile_16_x_16_8BPP_256_color::@8 to tile_16_x_16_8BPP_256_color::@26 [phi:tile_16_x_16_8BPP_256_color::@8->tile_16_x_16_8BPP_256_color::@26]
    // tile_16_x_16_8BPP_256_color::@26
    // printf("vera in tile mode 8 x 8, color depth 8 bits per pixel.\n")
    // [332] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@26 to cputs [phi:tile_16_x_16_8BPP_256_color::@26->cputs]
    // [267] phi cputs::s#124 = s [phi:tile_16_x_16_8BPP_256_color::@26->cputs#0] -- pbuz1=pbuc1 
    lda #<s
    sta.z cputs.s
    lda #>s
    sta.z cputs.s+1
    jsr cputs
    // [333] phi from tile_16_x_16_8BPP_256_color::@26 to tile_16_x_16_8BPP_256_color::@27 [phi:tile_16_x_16_8BPP_256_color::@26->tile_16_x_16_8BPP_256_color::@27]
    // tile_16_x_16_8BPP_256_color::@27
    // printf("in this mode, tiles are 8 pixels wide and 8 pixels tall.\n")
    // [334] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@27 to cputs [phi:tile_16_x_16_8BPP_256_color::@27->cputs]
    // [267] phi cputs::s#124 = s1 [phi:tile_16_x_16_8BPP_256_color::@27->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [335] phi from tile_16_x_16_8BPP_256_color::@27 to tile_16_x_16_8BPP_256_color::@28 [phi:tile_16_x_16_8BPP_256_color::@27->tile_16_x_16_8BPP_256_color::@28]
    // tile_16_x_16_8BPP_256_color::@28
    // printf("each tile can have a variation of 256 colors.\n")
    // [336] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@28 to cputs [phi:tile_16_x_16_8BPP_256_color::@28->cputs]
    // [267] phi cputs::s#124 = s2 [phi:tile_16_x_16_8BPP_256_color::@28->cputs#0] -- pbuz1=pbuc1 
    lda #<s2
    sta.z cputs.s
    lda #>s2
    sta.z cputs.s+1
    jsr cputs
    // [337] phi from tile_16_x_16_8BPP_256_color::@28 to tile_16_x_16_8BPP_256_color::@29 [phi:tile_16_x_16_8BPP_256_color::@28->tile_16_x_16_8BPP_256_color::@29]
    // tile_16_x_16_8BPP_256_color::@29
    // printf("the vera palette of 256 colors, can be used by setting the palette\n")
    // [338] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@29 to cputs [phi:tile_16_x_16_8BPP_256_color::@29->cputs]
    // [267] phi cputs::s#124 = s3 [phi:tile_16_x_16_8BPP_256_color::@29->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [339] phi from tile_16_x_16_8BPP_256_color::@29 to tile_16_x_16_8BPP_256_color::@30 [phi:tile_16_x_16_8BPP_256_color::@29->tile_16_x_16_8BPP_256_color::@30]
    // tile_16_x_16_8BPP_256_color::@30
    // printf("offset for each tile.\n")
    // [340] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@30 to cputs [phi:tile_16_x_16_8BPP_256_color::@30->cputs]
    // [267] phi cputs::s#124 = s4 [phi:tile_16_x_16_8BPP_256_color::@30->cputs#0] -- pbuz1=pbuc1 
    lda #<s4
    sta.z cputs.s
    lda #>s4
    sta.z cputs.s+1
    jsr cputs
    // [341] phi from tile_16_x_16_8BPP_256_color::@30 to tile_16_x_16_8BPP_256_color::@31 [phi:tile_16_x_16_8BPP_256_color::@30->tile_16_x_16_8BPP_256_color::@31]
    // tile_16_x_16_8BPP_256_color::@31
    // printf("here each column is displaying the same tile, but with different offsets!\n")
    // [342] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@31 to cputs [phi:tile_16_x_16_8BPP_256_color::@31->cputs]
    // [267] phi cputs::s#124 = s5 [phi:tile_16_x_16_8BPP_256_color::@31->cputs#0] -- pbuz1=pbuc1 
    lda #<s5
    sta.z cputs.s
    lda #>s5
    sta.z cputs.s+1
    jsr cputs
    // [343] phi from tile_16_x_16_8BPP_256_color::@31 to tile_16_x_16_8BPP_256_color::@32 [phi:tile_16_x_16_8BPP_256_color::@31->tile_16_x_16_8BPP_256_color::@32]
    // tile_16_x_16_8BPP_256_color::@32
    // printf("each offset aligns to multiples of 16 colors in the palette!.\n")
    // [344] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@32 to cputs [phi:tile_16_x_16_8BPP_256_color::@32->cputs]
    // [267] phi cputs::s#124 = s6 [phi:tile_16_x_16_8BPP_256_color::@32->cputs#0] -- pbuz1=pbuc1 
    lda #<s6
    sta.z cputs.s
    lda #>s6
    sta.z cputs.s+1
    jsr cputs
    // [345] phi from tile_16_x_16_8BPP_256_color::@32 to tile_16_x_16_8BPP_256_color::@33 [phi:tile_16_x_16_8BPP_256_color::@32->tile_16_x_16_8BPP_256_color::@33]
    // tile_16_x_16_8BPP_256_color::@33
    // printf("however, the first color will always be transparent (black).\n")
    // [346] call cputs 
    // [267] phi from tile_16_x_16_8BPP_256_color::@33 to cputs [phi:tile_16_x_16_8BPP_256_color::@33->cputs]
    // [267] phi cputs::s#124 = s7 [phi:tile_16_x_16_8BPP_256_color::@33->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // tile_16_x_16_8BPP_256_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [347] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [348] phi from tile_16_x_16_8BPP_256_color::@34 tile_16_x_16_8BPP_256_color::vera_layer_show1 to tile_16_x_16_8BPP_256_color::@9 [phi:tile_16_x_16_8BPP_256_color::@34/tile_16_x_16_8BPP_256_color::vera_layer_show1->tile_16_x_16_8BPP_256_color::@9]
    // tile_16_x_16_8BPP_256_color::@9
  __b9:
    // fgetc()
    // [349] call fgetc 
    jsr fgetc
    // [350] fgetc::return#26 = fgetc::return#1
    // tile_16_x_16_8BPP_256_color::@34
    // [351] tile_16_x_16_8BPP_256_color::$33 = fgetc::return#26
    // while(!fgetc())
    // [352] if(0==tile_16_x_16_8BPP_256_color::$33) goto tile_16_x_16_8BPP_256_color::@9 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b9
    // [353] phi from tile_16_x_16_8BPP_256_color::@34 to tile_16_x_16_8BPP_256_color::@10 [phi:tile_16_x_16_8BPP_256_color::@34->tile_16_x_16_8BPP_256_color::@10]
    // tile_16_x_16_8BPP_256_color::@10
    // vera_tile_area(0, 0, 0, 0, 40, 30, 0, 0, 0)
    // [354] call vera_tile_area 
    // [1670] phi from tile_16_x_16_8BPP_256_color::@10 to vera_tile_area [phi:tile_16_x_16_8BPP_256_color::@10->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $28 [phi:tile_16_x_16_8BPP_256_color::@10->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$28
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $1e [phi:tile_16_x_16_8BPP_256_color::@10->vera_tile_area#1] -- vbuz1=vbuc1 
    lda #$1e
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 0 [phi:tile_16_x_16_8BPP_256_color::@10->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 0 [phi:tile_16_x_16_8BPP_256_color::@10->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_16_x_16_8BPP_256_color::@10->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_8BPP_256_color::@10->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [355] phi from tile_16_x_16_8BPP_256_color::@10 to tile_16_x_16_8BPP_256_color::@11 [phi:tile_16_x_16_8BPP_256_color::@10->tile_16_x_16_8BPP_256_color::@11]
    // [355] phi tile_16_x_16_8BPP_256_color::r1#5 = 0 [phi:tile_16_x_16_8BPP_256_color::@10->tile_16_x_16_8BPP_256_color::@11#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r1
    // [355] phi tile_16_x_16_8BPP_256_color::row#10 = 0 [phi:tile_16_x_16_8BPP_256_color::@10->tile_16_x_16_8BPP_256_color::@11#1] -- vbuz1=vbuc1 
    sta.z row_1
    // [355] phi tile_16_x_16_8BPP_256_color::tile#11 = 0 [phi:tile_16_x_16_8BPP_256_color::@10->tile_16_x_16_8BPP_256_color::@11#2] -- vwuz1=vbuc1 
    sta.z tile_1
    sta.z tile_1+1
    // [355] phi from tile_16_x_16_8BPP_256_color::@13 to tile_16_x_16_8BPP_256_color::@11 [phi:tile_16_x_16_8BPP_256_color::@13->tile_16_x_16_8BPP_256_color::@11]
    // [355] phi tile_16_x_16_8BPP_256_color::r1#5 = tile_16_x_16_8BPP_256_color::r1#1 [phi:tile_16_x_16_8BPP_256_color::@13->tile_16_x_16_8BPP_256_color::@11#0] -- register_copy 
    // [355] phi tile_16_x_16_8BPP_256_color::row#10 = tile_16_x_16_8BPP_256_color::row#3 [phi:tile_16_x_16_8BPP_256_color::@13->tile_16_x_16_8BPP_256_color::@11#1] -- register_copy 
    // [355] phi tile_16_x_16_8BPP_256_color::tile#11 = tile_16_x_16_8BPP_256_color::tile#13 [phi:tile_16_x_16_8BPP_256_color::@13->tile_16_x_16_8BPP_256_color::@11#2] -- register_copy 
    // tile_16_x_16_8BPP_256_color::@11
  __b11:
    // [356] phi from tile_16_x_16_8BPP_256_color::@11 to tile_16_x_16_8BPP_256_color::@12 [phi:tile_16_x_16_8BPP_256_color::@11->tile_16_x_16_8BPP_256_color::@12]
    // [356] phi tile_16_x_16_8BPP_256_color::c1#2 = 0 [phi:tile_16_x_16_8BPP_256_color::@11->tile_16_x_16_8BPP_256_color::@12#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c1
    // [356] phi tile_16_x_16_8BPP_256_color::column1#2 = 0 [phi:tile_16_x_16_8BPP_256_color::@11->tile_16_x_16_8BPP_256_color::@12#1] -- vbuz1=vbuc1 
    sta.z column1
    // [356] phi tile_16_x_16_8BPP_256_color::tile#8 = tile_16_x_16_8BPP_256_color::tile#11 [phi:tile_16_x_16_8BPP_256_color::@11->tile_16_x_16_8BPP_256_color::@12#2] -- register_copy 
    // [356] phi from tile_16_x_16_8BPP_256_color::@35 to tile_16_x_16_8BPP_256_color::@12 [phi:tile_16_x_16_8BPP_256_color::@35->tile_16_x_16_8BPP_256_color::@12]
    // [356] phi tile_16_x_16_8BPP_256_color::c1#2 = tile_16_x_16_8BPP_256_color::c1#1 [phi:tile_16_x_16_8BPP_256_color::@35->tile_16_x_16_8BPP_256_color::@12#0] -- register_copy 
    // [356] phi tile_16_x_16_8BPP_256_color::column1#2 = tile_16_x_16_8BPP_256_color::column1#1 [phi:tile_16_x_16_8BPP_256_color::@35->tile_16_x_16_8BPP_256_color::@12#1] -- register_copy 
    // [356] phi tile_16_x_16_8BPP_256_color::tile#8 = tile_16_x_16_8BPP_256_color::tile#13 [phi:tile_16_x_16_8BPP_256_color::@35->tile_16_x_16_8BPP_256_color::@12#2] -- register_copy 
    // tile_16_x_16_8BPP_256_color::@12
  __b12:
    // vera_tile_area(0, tile, column, row, 2, 2, 0, 0, 0)
    // [357] vera_tile_area::tileindex#3 = tile_16_x_16_8BPP_256_color::tile#8 -- vwuz1=vwuz2 
    lda.z tile_1
    sta.z vera_tile_area.tileindex
    lda.z tile_1+1
    sta.z vera_tile_area.tileindex+1
    // [358] vera_tile_area::x#3 = tile_16_x_16_8BPP_256_color::column1#2 -- vbuz1=vbuz2 
    lda.z column1
    sta.z vera_tile_area.x
    // [359] vera_tile_area::y#3 = tile_16_x_16_8BPP_256_color::row#10 -- vbuz1=vbuz2 
    lda.z row_1
    sta.z vera_tile_area.y
    // [360] call vera_tile_area 
    // [1670] phi from tile_16_x_16_8BPP_256_color::@12 to vera_tile_area [phi:tile_16_x_16_8BPP_256_color::@12->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 2 [phi:tile_16_x_16_8BPP_256_color::@12->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #2
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 2 [phi:tile_16_x_16_8BPP_256_color::@12->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#3 [phi:tile_16_x_16_8BPP_256_color::@12->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#3 [phi:tile_16_x_16_8BPP_256_color::@12->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#3 [phi:tile_16_x_16_8BPP_256_color::@12->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_8BPP_256_color::@12->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_16_x_16_8BPP_256_color::@35
    // column+=2
    // [361] tile_16_x_16_8BPP_256_color::column1#1 = tile_16_x_16_8BPP_256_color::column1#2 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z column1
    clc
    adc #2
    sta.z column1
    // tile++;
    // [362] tile_16_x_16_8BPP_256_color::tile#4 = ++ tile_16_x_16_8BPP_256_color::tile#8 -- vwuz1=_inc_vwuz1 
    inc.z tile_1
    bne !+
    inc.z tile_1+1
  !:
    // tile &= 0xff
    // [363] tile_16_x_16_8BPP_256_color::tile#13 = tile_16_x_16_8BPP_256_color::tile#4 & $ff -- vwuz1=vwuz1_band_vbuc1 
    lda #$ff
    and.z tile_1
    sta.z tile_1
    lda #0
    sta.z tile_1+1
    // for(byte c:0..19)
    // [364] tile_16_x_16_8BPP_256_color::c1#1 = ++ tile_16_x_16_8BPP_256_color::c1#2 -- vbuz1=_inc_vbuz1 
    inc.z c1
    // [365] if(tile_16_x_16_8BPP_256_color::c1#1!=$14) goto tile_16_x_16_8BPP_256_color::@12 -- vbuz1_neq_vbuc1_then_la1 
    lda #$14
    cmp.z c1
    bne __b12
    // tile_16_x_16_8BPP_256_color::@13
    // row += 2
    // [366] tile_16_x_16_8BPP_256_color::row#3 = tile_16_x_16_8BPP_256_color::row#10 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z row_1
    clc
    adc #2
    sta.z row_1
    // for(byte r:0..11)
    // [367] tile_16_x_16_8BPP_256_color::r1#1 = ++ tile_16_x_16_8BPP_256_color::r1#5 -- vbuz1=_inc_vbuz1 
    inc.z r1
    // [368] if(tile_16_x_16_8BPP_256_color::r1#1!=$c) goto tile_16_x_16_8BPP_256_color::@11 -- vbuz1_neq_vbuc1_then_la1 
    lda #$c
    cmp.z r1
    bne __b11
    // [369] phi from tile_16_x_16_8BPP_256_color::@13 tile_16_x_16_8BPP_256_color::@36 to tile_16_x_16_8BPP_256_color::@14 [phi:tile_16_x_16_8BPP_256_color::@13/tile_16_x_16_8BPP_256_color::@36->tile_16_x_16_8BPP_256_color::@14]
    // tile_16_x_16_8BPP_256_color::@14
  __b14:
    // fgetc()
    // [370] call fgetc 
    jsr fgetc
    // [371] fgetc::return#27 = fgetc::return#1
    // tile_16_x_16_8BPP_256_color::@36
    // [372] tile_16_x_16_8BPP_256_color::$38 = fgetc::return#27
    // while(!fgetc())
    // [373] if(0==tile_16_x_16_8BPP_256_color::$38) goto tile_16_x_16_8BPP_256_color::@14 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b14
    // [374] phi from tile_16_x_16_8BPP_256_color::@36 to tile_16_x_16_8BPP_256_color::@15 [phi:tile_16_x_16_8BPP_256_color::@36->tile_16_x_16_8BPP_256_color::@15]
    // tile_16_x_16_8BPP_256_color::@15
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [375] call memcpy_in_vram 
    // [1635] phi from tile_16_x_16_8BPP_256_color::@15 to memcpy_in_vram [phi:tile_16_x_16_8BPP_256_color::@15->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:tile_16_x_16_8BPP_256_color::@15->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:tile_16_x_16_8BPP_256_color::@15->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:tile_16_x_16_8BPP_256_color::@15->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:tile_16_x_16_8BPP_256_color::@15->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:tile_16_x_16_8BPP_256_color::@15->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // tile_16_x_16_8BPP_256_color::@return
    // }
    // [376] return 
    rts
  .segment Data
    tiles: .byte 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0
}
.segment Code
  // tile_8_x_8_8BPP_256_color
tile_8_x_8_8BPP_256_color: {
    .label tilebase = $92
    .label t = 4
    .label column = $3c
    .label tile = $4e
    .label c = $4a
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label row = 5
    .label r = $39
    .label column1 = $59
    .label tile_1 = $2e
    .label c1 = $5a
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label row_1 = $4b
    .label r1 = $56
    // vera_layer_mode_tile(0, 0x04000, 0x14000, 128, 128, 8, 8, 8)
    // [378] call vera_layer_mode_tile 
    // [1513] phi from tile_8_x_8_8BPP_256_color to vera_layer_mode_tile [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $14000 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $4000 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$4000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$4000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $80 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapheight
    lda #>$80
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 0 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 8 [phi:tile_8_x_8_8BPP_256_color->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #8
    jsr vera_layer_mode_tile
    // tile_8_x_8_8BPP_256_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [379] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [380] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [381] phi from tile_8_x_8_8BPP_256_color::vera_display_set_scale_none1 to tile_8_x_8_8BPP_256_color::@13 [phi:tile_8_x_8_8BPP_256_color::vera_display_set_scale_none1->tile_8_x_8_8BPP_256_color::@13]
    // tile_8_x_8_8BPP_256_color::@13
    // vera_layer_mode_text( 1, 0x00000, 0x0F800, 128, 128, 8, 8, 256 )
    // [382] call vera_layer_mode_text 
    // [153] phi from tile_8_x_8_8BPP_256_color::@13 to vera_layer_mode_text [phi:tile_8_x_8_8BPP_256_color::@13->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $100 [phi:tile_8_x_8_8BPP_256_color::@13->vera_layer_mode_text#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z vera_layer_mode_text.color_mode
    lda #>$100
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:tile_8_x_8_8BPP_256_color::@13->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:tile_8_x_8_8BPP_256_color::@13->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // [383] phi from tile_8_x_8_8BPP_256_color::@13 to tile_8_x_8_8BPP_256_color::@16 [phi:tile_8_x_8_8BPP_256_color::@13->tile_8_x_8_8BPP_256_color::@16]
    // tile_8_x_8_8BPP_256_color::@16
    // screenlayer(1)
    // [384] call screenlayer 
    jsr screenlayer
    // tile_8_x_8_8BPP_256_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [385] vera_layer_set_textcolor::layer#6 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [386] call vera_layer_set_textcolor 
    // [211] phi from tile_8_x_8_8BPP_256_color::textcolor1 to vera_layer_set_textcolor [phi:tile_8_x_8_8BPP_256_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:tile_8_x_8_8BPP_256_color::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#6 [phi:tile_8_x_8_8BPP_256_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // tile_8_x_8_8BPP_256_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [387] vera_layer_set_backcolor::layer#6 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [388] call vera_layer_set_backcolor 
    // [214] phi from tile_8_x_8_8BPP_256_color::bgcolor1 to vera_layer_set_backcolor [phi:tile_8_x_8_8BPP_256_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:tile_8_x_8_8BPP_256_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#6 [phi:tile_8_x_8_8BPP_256_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [389] phi from tile_8_x_8_8BPP_256_color::bgcolor1 to tile_8_x_8_8BPP_256_color::@14 [phi:tile_8_x_8_8BPP_256_color::bgcolor1->tile_8_x_8_8BPP_256_color::@14]
    // tile_8_x_8_8BPP_256_color::@14
    // clrscr()
    // [390] call clrscr 
    jsr clrscr
    // [391] phi from tile_8_x_8_8BPP_256_color::@14 to tile_8_x_8_8BPP_256_color::@17 [phi:tile_8_x_8_8BPP_256_color::@14->tile_8_x_8_8BPP_256_color::@17]
    // tile_8_x_8_8BPP_256_color::@17
    // memcpy_to_vram(1, tilebase, tiles, 64)
    // [392] call memcpy_to_vram 
    // [1655] phi from tile_8_x_8_8BPP_256_color::@17 to memcpy_to_vram [phi:tile_8_x_8_8BPP_256_color::@17->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $40 [phi:tile_8_x_8_8BPP_256_color::@17->memcpy_to_vram#0] -- vwuz1=vbuc1 
    lda #<$40
    sta.z memcpy_to_vram.num
    lda #>$40
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_8_x_8_8BPP_256_color::tiles [phi:tile_8_x_8_8BPP_256_color::@17->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 1 [phi:tile_8_x_8_8BPP_256_color::@17->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #1
    // [1655] phi memcpy_to_vram::vdest#8 = (void*)$4000 [phi:tile_8_x_8_8BPP_256_color::@17->memcpy_to_vram#3] -- pvoz1=pvoc1 
    lda #<$4000
    sta.z memcpy_to_vram.vdest
    lda #>$4000
    sta.z memcpy_to_vram.vdest+1
    jsr memcpy_to_vram
    // [393] phi from tile_8_x_8_8BPP_256_color::@17 to tile_8_x_8_8BPP_256_color::@1 [phi:tile_8_x_8_8BPP_256_color::@17->tile_8_x_8_8BPP_256_color::@1]
    // [393] phi tile_8_x_8_8BPP_256_color::t#5 = 1 [phi:tile_8_x_8_8BPP_256_color::@17->tile_8_x_8_8BPP_256_color::@1#0] -- vbuz1=vbuc1 
    lda #1
    sta.z t
    // [393] phi tile_8_x_8_8BPP_256_color::tilebase#7 = $4000+$40 [phi:tile_8_x_8_8BPP_256_color::@17->tile_8_x_8_8BPP_256_color::@1#1] -- vwuz1=vwuc1 
    lda #<$4000+$40
    sta.z tilebase
    lda #>$4000+$40
    sta.z tilebase+1
    // [393] phi from tile_8_x_8_8BPP_256_color::@18 to tile_8_x_8_8BPP_256_color::@1 [phi:tile_8_x_8_8BPP_256_color::@18->tile_8_x_8_8BPP_256_color::@1]
    // [393] phi tile_8_x_8_8BPP_256_color::t#5 = tile_8_x_8_8BPP_256_color::t#1 [phi:tile_8_x_8_8BPP_256_color::@18->tile_8_x_8_8BPP_256_color::@1#0] -- register_copy 
    // [393] phi tile_8_x_8_8BPP_256_color::tilebase#7 = tile_8_x_8_8BPP_256_color::tilebase#2 [phi:tile_8_x_8_8BPP_256_color::@18->tile_8_x_8_8BPP_256_color::@1#1] -- register_copy 
    // tile_8_x_8_8BPP_256_color::@1
  __b1:
    // [394] phi from tile_8_x_8_8BPP_256_color::@1 to tile_8_x_8_8BPP_256_color::@2 [phi:tile_8_x_8_8BPP_256_color::@1->tile_8_x_8_8BPP_256_color::@2]
    // [394] phi tile_8_x_8_8BPP_256_color::p#2 = 0 [phi:tile_8_x_8_8BPP_256_color::@1->tile_8_x_8_8BPP_256_color::@2#0] -- vbuxx=vbuc1 
    ldx #0
    // [394] phi from tile_8_x_8_8BPP_256_color::@2 to tile_8_x_8_8BPP_256_color::@2 [phi:tile_8_x_8_8BPP_256_color::@2->tile_8_x_8_8BPP_256_color::@2]
    // [394] phi tile_8_x_8_8BPP_256_color::p#2 = tile_8_x_8_8BPP_256_color::p#1 [phi:tile_8_x_8_8BPP_256_color::@2->tile_8_x_8_8BPP_256_color::@2#0] -- register_copy 
    // tile_8_x_8_8BPP_256_color::@2
  __b2:
    // tiles[p]+=1
    // [395] tile_8_x_8_8BPP_256_color::tiles[tile_8_x_8_8BPP_256_color::p#2] = tile_8_x_8_8BPP_256_color::tiles[tile_8_x_8_8BPP_256_color::p#2] + 1 -- pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_plus_1 
    lda tiles,x
    inc
    sta tiles,x
    // for(byte p:0..63)
    // [396] tile_8_x_8_8BPP_256_color::p#1 = ++ tile_8_x_8_8BPP_256_color::p#2 -- vbuxx=_inc_vbuxx 
    inx
    // [397] if(tile_8_x_8_8BPP_256_color::p#1!=$40) goto tile_8_x_8_8BPP_256_color::@2 -- vbuxx_neq_vbuc1_then_la1 
    cpx #$40
    bne __b2
    // tile_8_x_8_8BPP_256_color::@3
    // memcpy_to_vram(1, tilebase, tiles, 64)
    // [398] memcpy_to_vram::vdest#3 = (void*)tile_8_x_8_8BPP_256_color::tilebase#7 -- pvoz1=pvoz2 
    lda.z tilebase
    sta.z memcpy_to_vram.vdest
    lda.z tilebase+1
    sta.z memcpy_to_vram.vdest+1
    // [399] call memcpy_to_vram 
    // [1655] phi from tile_8_x_8_8BPP_256_color::@3 to memcpy_to_vram [phi:tile_8_x_8_8BPP_256_color::@3->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $40 [phi:tile_8_x_8_8BPP_256_color::@3->memcpy_to_vram#0] -- vwuz1=vbuc1 
    lda #<$40
    sta.z memcpy_to_vram.num
    lda #>$40
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_8_x_8_8BPP_256_color::tiles [phi:tile_8_x_8_8BPP_256_color::@3->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 1 [phi:tile_8_x_8_8BPP_256_color::@3->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #1
    // [1655] phi memcpy_to_vram::vdest#8 = memcpy_to_vram::vdest#3 [phi:tile_8_x_8_8BPP_256_color::@3->memcpy_to_vram#3] -- register_copy 
    jsr memcpy_to_vram
    // tile_8_x_8_8BPP_256_color::@18
    // tilebase+=64
    // [400] tile_8_x_8_8BPP_256_color::tilebase#2 = tile_8_x_8_8BPP_256_color::tilebase#7 + $40 -- vwuz1=vwuz1_plus_vbuc1 
    lda #$40
    clc
    adc.z tilebase
    sta.z tilebase
    bcc !+
    inc.z tilebase+1
  !:
    // for(byte t:1..255)
    // [401] tile_8_x_8_8BPP_256_color::t#1 = ++ tile_8_x_8_8BPP_256_color::t#5 -- vbuz1=_inc_vbuz1 
    inc.z t
    // [402] if(tile_8_x_8_8BPP_256_color::t#1!=0) goto tile_8_x_8_8BPP_256_color::@1 -- vbuz1_neq_0_then_la1 
    lda.z t
    cmp #0
    bne __b1
    // [403] phi from tile_8_x_8_8BPP_256_color::@18 to tile_8_x_8_8BPP_256_color::@4 [phi:tile_8_x_8_8BPP_256_color::@18->tile_8_x_8_8BPP_256_color::@4]
    // tile_8_x_8_8BPP_256_color::@4
    // vera_tile_area(0, 0, 0, 0, 80, 60, 0, 0, 0)
    // [404] call vera_tile_area 
  //vera_tile_area(byte layer, word tileindex, byte x, byte y, byte w, byte h, byte hflip, byte vflip, byte offset)
    // [1670] phi from tile_8_x_8_8BPP_256_color::@4 to vera_tile_area [phi:tile_8_x_8_8BPP_256_color::@4->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $50 [phi:tile_8_x_8_8BPP_256_color::@4->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$50
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $3c [phi:tile_8_x_8_8BPP_256_color::@4->vera_tile_area#1] -- vbuz1=vbuc1 
    lda #$3c
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 0 [phi:tile_8_x_8_8BPP_256_color::@4->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 0 [phi:tile_8_x_8_8BPP_256_color::@4->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_8_x_8_8BPP_256_color::@4->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_8BPP_256_color::@4->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [405] phi from tile_8_x_8_8BPP_256_color::@4 to tile_8_x_8_8BPP_256_color::@5 [phi:tile_8_x_8_8BPP_256_color::@4->tile_8_x_8_8BPP_256_color::@5]
    // [405] phi tile_8_x_8_8BPP_256_color::r#5 = 0 [phi:tile_8_x_8_8BPP_256_color::@4->tile_8_x_8_8BPP_256_color::@5#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r
    // [405] phi tile_8_x_8_8BPP_256_color::row#9 = 1 [phi:tile_8_x_8_8BPP_256_color::@4->tile_8_x_8_8BPP_256_color::@5#1] -- vbuz1=vbuc1 
    lda #1
    sta.z row
    // [405] phi tile_8_x_8_8BPP_256_color::tile#10 = 0 [phi:tile_8_x_8_8BPP_256_color::@4->tile_8_x_8_8BPP_256_color::@5#2] -- vwuz1=vwuc1 
    lda #<0
    sta.z tile
    sta.z tile+1
    // [405] phi from tile_8_x_8_8BPP_256_color::@7 to tile_8_x_8_8BPP_256_color::@5 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@5]
    // [405] phi tile_8_x_8_8BPP_256_color::r#5 = tile_8_x_8_8BPP_256_color::r#1 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@5#0] -- register_copy 
    // [405] phi tile_8_x_8_8BPP_256_color::row#9 = tile_8_x_8_8BPP_256_color::row#1 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@5#1] -- register_copy 
    // [405] phi tile_8_x_8_8BPP_256_color::tile#10 = tile_8_x_8_8BPP_256_color::tile#12 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@5#2] -- register_copy 
    // tile_8_x_8_8BPP_256_color::@5
  __b5:
    // [406] phi from tile_8_x_8_8BPP_256_color::@5 to tile_8_x_8_8BPP_256_color::@6 [phi:tile_8_x_8_8BPP_256_color::@5->tile_8_x_8_8BPP_256_color::@6]
    // [406] phi tile_8_x_8_8BPP_256_color::c#2 = 0 [phi:tile_8_x_8_8BPP_256_color::@5->tile_8_x_8_8BPP_256_color::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [406] phi tile_8_x_8_8BPP_256_color::column#2 = 1 [phi:tile_8_x_8_8BPP_256_color::@5->tile_8_x_8_8BPP_256_color::@6#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column
    // [406] phi tile_8_x_8_8BPP_256_color::tile#6 = tile_8_x_8_8BPP_256_color::tile#10 [phi:tile_8_x_8_8BPP_256_color::@5->tile_8_x_8_8BPP_256_color::@6#2] -- register_copy 
    // [406] phi from tile_8_x_8_8BPP_256_color::@19 to tile_8_x_8_8BPP_256_color::@6 [phi:tile_8_x_8_8BPP_256_color::@19->tile_8_x_8_8BPP_256_color::@6]
    // [406] phi tile_8_x_8_8BPP_256_color::c#2 = tile_8_x_8_8BPP_256_color::c#1 [phi:tile_8_x_8_8BPP_256_color::@19->tile_8_x_8_8BPP_256_color::@6#0] -- register_copy 
    // [406] phi tile_8_x_8_8BPP_256_color::column#2 = tile_8_x_8_8BPP_256_color::column#1 [phi:tile_8_x_8_8BPP_256_color::@19->tile_8_x_8_8BPP_256_color::@6#1] -- register_copy 
    // [406] phi tile_8_x_8_8BPP_256_color::tile#6 = tile_8_x_8_8BPP_256_color::tile#12 [phi:tile_8_x_8_8BPP_256_color::@19->tile_8_x_8_8BPP_256_color::@6#2] -- register_copy 
    // tile_8_x_8_8BPP_256_color::@6
  __b6:
    // vera_tile_area(0, tile, column, row, 1, 1, 0, 0, 0)
    // [407] vera_tile_area::tileindex#5 = tile_8_x_8_8BPP_256_color::tile#6 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [408] vera_tile_area::x#5 = tile_8_x_8_8BPP_256_color::column#2 -- vbuz1=vbuz2 
    lda.z column
    sta.z vera_tile_area.x
    // [409] vera_tile_area::y#5 = tile_8_x_8_8BPP_256_color::row#9 -- vbuz1=vbuz2 
    lda.z row
    sta.z vera_tile_area.y
    // [410] call vera_tile_area 
    // [1670] phi from tile_8_x_8_8BPP_256_color::@6 to vera_tile_area [phi:tile_8_x_8_8BPP_256_color::@6->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_8_x_8_8BPP_256_color::@6->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_8_x_8_8BPP_256_color::@6->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#5 [phi:tile_8_x_8_8BPP_256_color::@6->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#5 [phi:tile_8_x_8_8BPP_256_color::@6->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#5 [phi:tile_8_x_8_8BPP_256_color::@6->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_8BPP_256_color::@6->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_8_x_8_8BPP_256_color::@19
    // column+=2
    // [411] tile_8_x_8_8BPP_256_color::column#1 = tile_8_x_8_8BPP_256_color::column#2 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z column
    clc
    adc #2
    sta.z column
    // tile++;
    // [412] tile_8_x_8_8BPP_256_color::tile#1 = ++ tile_8_x_8_8BPP_256_color::tile#6 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // tile &= 0xff
    // [413] tile_8_x_8_8BPP_256_color::tile#12 = tile_8_x_8_8BPP_256_color::tile#1 & $ff -- vwuz1=vwuz1_band_vbuc1 
    lda #$ff
    and.z tile
    sta.z tile
    lda #0
    sta.z tile+1
    // for(byte c:0..31)
    // [414] tile_8_x_8_8BPP_256_color::c#1 = ++ tile_8_x_8_8BPP_256_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [415] if(tile_8_x_8_8BPP_256_color::c#1!=$20) goto tile_8_x_8_8BPP_256_color::@6 -- vbuz1_neq_vbuc1_then_la1 
    lda #$20
    cmp.z c
    bne __b6
    // tile_8_x_8_8BPP_256_color::@7
    // row += 2
    // [416] tile_8_x_8_8BPP_256_color::row#1 = tile_8_x_8_8BPP_256_color::row#9 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z row
    clc
    adc #2
    sta.z row
    // for(byte r:0..7)
    // [417] tile_8_x_8_8BPP_256_color::r#1 = ++ tile_8_x_8_8BPP_256_color::r#5 -- vbuz1=_inc_vbuz1 
    inc.z r
    // [418] if(tile_8_x_8_8BPP_256_color::r#1!=8) goto tile_8_x_8_8BPP_256_color::@5 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z r
    bne __b5
    // [419] phi from tile_8_x_8_8BPP_256_color::@7 to tile_8_x_8_8BPP_256_color::@8 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@8]
    // [419] phi tile_8_x_8_8BPP_256_color::r1#5 = 0 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@8#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r1
    // [419] phi tile_8_x_8_8BPP_256_color::row#11 = $14 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@8#1] -- vbuz1=vbuc1 
    lda #$14
    sta.z row_1
    // [419] phi tile_8_x_8_8BPP_256_color::tile#11 = 0 [phi:tile_8_x_8_8BPP_256_color::@7->tile_8_x_8_8BPP_256_color::@8#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z tile_1
    sta.z tile_1+1
    // [419] phi from tile_8_x_8_8BPP_256_color::@10 to tile_8_x_8_8BPP_256_color::@8 [phi:tile_8_x_8_8BPP_256_color::@10->tile_8_x_8_8BPP_256_color::@8]
    // [419] phi tile_8_x_8_8BPP_256_color::r1#5 = tile_8_x_8_8BPP_256_color::r1#1 [phi:tile_8_x_8_8BPP_256_color::@10->tile_8_x_8_8BPP_256_color::@8#0] -- register_copy 
    // [419] phi tile_8_x_8_8BPP_256_color::row#11 = tile_8_x_8_8BPP_256_color::row#3 [phi:tile_8_x_8_8BPP_256_color::@10->tile_8_x_8_8BPP_256_color::@8#1] -- register_copy 
    // [419] phi tile_8_x_8_8BPP_256_color::tile#11 = tile_8_x_8_8BPP_256_color::tile#13 [phi:tile_8_x_8_8BPP_256_color::@10->tile_8_x_8_8BPP_256_color::@8#2] -- register_copy 
    // tile_8_x_8_8BPP_256_color::@8
  __b8:
    // [420] phi from tile_8_x_8_8BPP_256_color::@8 to tile_8_x_8_8BPP_256_color::@9 [phi:tile_8_x_8_8BPP_256_color::@8->tile_8_x_8_8BPP_256_color::@9]
    // [420] phi tile_8_x_8_8BPP_256_color::c1#2 = 0 [phi:tile_8_x_8_8BPP_256_color::@8->tile_8_x_8_8BPP_256_color::@9#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c1
    // [420] phi tile_8_x_8_8BPP_256_color::column1#2 = 1 [phi:tile_8_x_8_8BPP_256_color::@8->tile_8_x_8_8BPP_256_color::@9#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column1
    // [420] phi tile_8_x_8_8BPP_256_color::tile#8 = tile_8_x_8_8BPP_256_color::tile#11 [phi:tile_8_x_8_8BPP_256_color::@8->tile_8_x_8_8BPP_256_color::@9#2] -- register_copy 
    // [420] phi from tile_8_x_8_8BPP_256_color::@20 to tile_8_x_8_8BPP_256_color::@9 [phi:tile_8_x_8_8BPP_256_color::@20->tile_8_x_8_8BPP_256_color::@9]
    // [420] phi tile_8_x_8_8BPP_256_color::c1#2 = tile_8_x_8_8BPP_256_color::c1#1 [phi:tile_8_x_8_8BPP_256_color::@20->tile_8_x_8_8BPP_256_color::@9#0] -- register_copy 
    // [420] phi tile_8_x_8_8BPP_256_color::column1#2 = tile_8_x_8_8BPP_256_color::column1#1 [phi:tile_8_x_8_8BPP_256_color::@20->tile_8_x_8_8BPP_256_color::@9#1] -- register_copy 
    // [420] phi tile_8_x_8_8BPP_256_color::tile#8 = tile_8_x_8_8BPP_256_color::tile#13 [phi:tile_8_x_8_8BPP_256_color::@20->tile_8_x_8_8BPP_256_color::@9#2] -- register_copy 
    // tile_8_x_8_8BPP_256_color::@9
  __b9:
    // vera_tile_area(0, tile, column, row, 2, 2, 0, 0, 0)
    // [421] vera_tile_area::tileindex#6 = tile_8_x_8_8BPP_256_color::tile#8 -- vwuz1=vwuz2 
    lda.z tile_1
    sta.z vera_tile_area.tileindex
    lda.z tile_1+1
    sta.z vera_tile_area.tileindex+1
    // [422] vera_tile_area::x#6 = tile_8_x_8_8BPP_256_color::column1#2 -- vbuz1=vbuz2 
    lda.z column1
    sta.z vera_tile_area.x
    // [423] vera_tile_area::y#6 = tile_8_x_8_8BPP_256_color::row#11 -- vbuz1=vbuz2 
    lda.z row_1
    sta.z vera_tile_area.y
    // [424] call vera_tile_area 
    // [1670] phi from tile_8_x_8_8BPP_256_color::@9 to vera_tile_area [phi:tile_8_x_8_8BPP_256_color::@9->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 2 [phi:tile_8_x_8_8BPP_256_color::@9->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #2
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 2 [phi:tile_8_x_8_8BPP_256_color::@9->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#6 [phi:tile_8_x_8_8BPP_256_color::@9->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#6 [phi:tile_8_x_8_8BPP_256_color::@9->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#6 [phi:tile_8_x_8_8BPP_256_color::@9->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_8BPP_256_color::@9->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_8_x_8_8BPP_256_color::@20
    // column+=2
    // [425] tile_8_x_8_8BPP_256_color::column1#1 = tile_8_x_8_8BPP_256_color::column1#2 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z column1
    clc
    adc #2
    sta.z column1
    // tile++;
    // [426] tile_8_x_8_8BPP_256_color::tile#4 = ++ tile_8_x_8_8BPP_256_color::tile#8 -- vwuz1=_inc_vwuz1 
    inc.z tile_1
    bne !+
    inc.z tile_1+1
  !:
    // tile &= 0xff
    // [427] tile_8_x_8_8BPP_256_color::tile#13 = tile_8_x_8_8BPP_256_color::tile#4 & $ff -- vwuz1=vwuz1_band_vbuc1 
    lda #$ff
    and.z tile_1
    sta.z tile_1
    lda #0
    sta.z tile_1+1
    // for(byte c:0..31)
    // [428] tile_8_x_8_8BPP_256_color::c1#1 = ++ tile_8_x_8_8BPP_256_color::c1#2 -- vbuz1=_inc_vbuz1 
    inc.z c1
    // [429] if(tile_8_x_8_8BPP_256_color::c1#1!=$20) goto tile_8_x_8_8BPP_256_color::@9 -- vbuz1_neq_vbuc1_then_la1 
    lda #$20
    cmp.z c1
    bne __b9
    // tile_8_x_8_8BPP_256_color::@10
    // row += 2
    // [430] tile_8_x_8_8BPP_256_color::row#3 = tile_8_x_8_8BPP_256_color::row#11 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z row_1
    clc
    adc #2
    sta.z row_1
    // for(byte r:0..7)
    // [431] tile_8_x_8_8BPP_256_color::r1#1 = ++ tile_8_x_8_8BPP_256_color::r1#5 -- vbuz1=_inc_vbuz1 
    inc.z r1
    // [432] if(tile_8_x_8_8BPP_256_color::r1#1!=8) goto tile_8_x_8_8BPP_256_color::@8 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z r1
    bne __b8
    // tile_8_x_8_8BPP_256_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [433] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [434] phi from tile_8_x_8_8BPP_256_color::vera_layer_show1 to tile_8_x_8_8BPP_256_color::@15 [phi:tile_8_x_8_8BPP_256_color::vera_layer_show1->tile_8_x_8_8BPP_256_color::@15]
    // tile_8_x_8_8BPP_256_color::@15
    // gotoxy(0,50)
    // [435] call gotoxy 
    // [222] phi from tile_8_x_8_8BPP_256_color::@15 to gotoxy [phi:tile_8_x_8_8BPP_256_color::@15->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:tile_8_x_8_8BPP_256_color::@15->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // [436] phi from tile_8_x_8_8BPP_256_color::@15 to tile_8_x_8_8BPP_256_color::@21 [phi:tile_8_x_8_8BPP_256_color::@15->tile_8_x_8_8BPP_256_color::@21]
    // tile_8_x_8_8BPP_256_color::@21
    // printf("vera in tile mode 8 x 8, color depth 8 bits per pixel.\n")
    // [437] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@21 to cputs [phi:tile_8_x_8_8BPP_256_color::@21->cputs]
    // [267] phi cputs::s#124 = s [phi:tile_8_x_8_8BPP_256_color::@21->cputs#0] -- pbuz1=pbuc1 
    lda #<s
    sta.z cputs.s
    lda #>s
    sta.z cputs.s+1
    jsr cputs
    // [438] phi from tile_8_x_8_8BPP_256_color::@21 to tile_8_x_8_8BPP_256_color::@22 [phi:tile_8_x_8_8BPP_256_color::@21->tile_8_x_8_8BPP_256_color::@22]
    // tile_8_x_8_8BPP_256_color::@22
    // printf("in this mode, tiles are 8 pixels wide and 8 pixels tall.\n")
    // [439] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@22 to cputs [phi:tile_8_x_8_8BPP_256_color::@22->cputs]
    // [267] phi cputs::s#124 = s1 [phi:tile_8_x_8_8BPP_256_color::@22->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [440] phi from tile_8_x_8_8BPP_256_color::@22 to tile_8_x_8_8BPP_256_color::@23 [phi:tile_8_x_8_8BPP_256_color::@22->tile_8_x_8_8BPP_256_color::@23]
    // tile_8_x_8_8BPP_256_color::@23
    // printf("each tile can have a variation of 256 colors.\n")
    // [441] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@23 to cputs [phi:tile_8_x_8_8BPP_256_color::@23->cputs]
    // [267] phi cputs::s#124 = s2 [phi:tile_8_x_8_8BPP_256_color::@23->cputs#0] -- pbuz1=pbuc1 
    lda #<s2
    sta.z cputs.s
    lda #>s2
    sta.z cputs.s+1
    jsr cputs
    // [442] phi from tile_8_x_8_8BPP_256_color::@23 to tile_8_x_8_8BPP_256_color::@24 [phi:tile_8_x_8_8BPP_256_color::@23->tile_8_x_8_8BPP_256_color::@24]
    // tile_8_x_8_8BPP_256_color::@24
    // printf("the vera palette of 256 colors, can be used by setting the palette\n")
    // [443] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@24 to cputs [phi:tile_8_x_8_8BPP_256_color::@24->cputs]
    // [267] phi cputs::s#124 = s3 [phi:tile_8_x_8_8BPP_256_color::@24->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [444] phi from tile_8_x_8_8BPP_256_color::@24 to tile_8_x_8_8BPP_256_color::@25 [phi:tile_8_x_8_8BPP_256_color::@24->tile_8_x_8_8BPP_256_color::@25]
    // tile_8_x_8_8BPP_256_color::@25
    // printf("offset for each tile.\n")
    // [445] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@25 to cputs [phi:tile_8_x_8_8BPP_256_color::@25->cputs]
    // [267] phi cputs::s#124 = s4 [phi:tile_8_x_8_8BPP_256_color::@25->cputs#0] -- pbuz1=pbuc1 
    lda #<s4
    sta.z cputs.s
    lda #>s4
    sta.z cputs.s+1
    jsr cputs
    // [446] phi from tile_8_x_8_8BPP_256_color::@25 to tile_8_x_8_8BPP_256_color::@26 [phi:tile_8_x_8_8BPP_256_color::@25->tile_8_x_8_8BPP_256_color::@26]
    // tile_8_x_8_8BPP_256_color::@26
    // printf("here each column is displaying the same tile, but with different offsets!\n")
    // [447] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@26 to cputs [phi:tile_8_x_8_8BPP_256_color::@26->cputs]
    // [267] phi cputs::s#124 = s5 [phi:tile_8_x_8_8BPP_256_color::@26->cputs#0] -- pbuz1=pbuc1 
    lda #<s5
    sta.z cputs.s
    lda #>s5
    sta.z cputs.s+1
    jsr cputs
    // [448] phi from tile_8_x_8_8BPP_256_color::@26 to tile_8_x_8_8BPP_256_color::@27 [phi:tile_8_x_8_8BPP_256_color::@26->tile_8_x_8_8BPP_256_color::@27]
    // tile_8_x_8_8BPP_256_color::@27
    // printf("each offset aligns to multiples of 16 colors in the palette!.\n")
    // [449] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@27 to cputs [phi:tile_8_x_8_8BPP_256_color::@27->cputs]
    // [267] phi cputs::s#124 = s6 [phi:tile_8_x_8_8BPP_256_color::@27->cputs#0] -- pbuz1=pbuc1 
    lda #<s6
    sta.z cputs.s
    lda #>s6
    sta.z cputs.s+1
    jsr cputs
    // [450] phi from tile_8_x_8_8BPP_256_color::@27 to tile_8_x_8_8BPP_256_color::@28 [phi:tile_8_x_8_8BPP_256_color::@27->tile_8_x_8_8BPP_256_color::@28]
    // tile_8_x_8_8BPP_256_color::@28
    // printf("however, the first color will always be transparent (black).\n")
    // [451] call cputs 
    // [267] phi from tile_8_x_8_8BPP_256_color::@28 to cputs [phi:tile_8_x_8_8BPP_256_color::@28->cputs]
    // [267] phi cputs::s#124 = s7 [phi:tile_8_x_8_8BPP_256_color::@28->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [452] phi from tile_8_x_8_8BPP_256_color::@28 tile_8_x_8_8BPP_256_color::@29 to tile_8_x_8_8BPP_256_color::@11 [phi:tile_8_x_8_8BPP_256_color::@28/tile_8_x_8_8BPP_256_color::@29->tile_8_x_8_8BPP_256_color::@11]
    // tile_8_x_8_8BPP_256_color::@11
  __b11:
    // fgetc()
    // [453] call fgetc 
    jsr fgetc
    // [454] fgetc::return#28 = fgetc::return#1
    // tile_8_x_8_8BPP_256_color::@29
    // [455] tile_8_x_8_8BPP_256_color::$29 = fgetc::return#28
    // while(!fgetc())
    // [456] if(0==tile_8_x_8_8BPP_256_color::$29) goto tile_8_x_8_8BPP_256_color::@11 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b11
    // [457] phi from tile_8_x_8_8BPP_256_color::@29 to tile_8_x_8_8BPP_256_color::@12 [phi:tile_8_x_8_8BPP_256_color::@29->tile_8_x_8_8BPP_256_color::@12]
    // tile_8_x_8_8BPP_256_color::@12
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [458] call memcpy_in_vram 
    // [1635] phi from tile_8_x_8_8BPP_256_color::@12 to memcpy_in_vram [phi:tile_8_x_8_8BPP_256_color::@12->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:tile_8_x_8_8BPP_256_color::@12->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:tile_8_x_8_8BPP_256_color::@12->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:tile_8_x_8_8BPP_256_color::@12->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:tile_8_x_8_8BPP_256_color::@12->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:tile_8_x_8_8BPP_256_color::@12->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // tile_8_x_8_8BPP_256_color::@return
    // }
    // [459] return 
    rts
  .segment Data
    tiles: .byte 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0
}
.segment Code
  // tile_16_x_16_4BPP_16_color
tile_16_x_16_4BPP_16_color: {
    .label column = $5b
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label tile = $31
    .label c = 6
    .label column_1 = 7
    .label c1 = 8
    .label column_2 = 9
    .label c2 = $a
    .label column_3 = $b
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label tile_1 = $34
    .label c3 = $c
    .label column1 = $f
    .label c4 = $11
    .label offset = $10
    .label row = $d
    .label r = $e
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label tile_2 = $37
    // vera_layer_mode_tile(0, 0x04000, 0x14000, 128, 128, 16, 16, 4)
    // [461] call vera_layer_mode_tile 
    // [1513] phi from tile_16_x_16_4BPP_16_color to vera_layer_mode_tile [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = $10 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #$10
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = $10 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $14000 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $4000 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$4000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$4000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $80 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapheight
    lda #>$80
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 0 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 4 [phi:tile_16_x_16_4BPP_16_color->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #4
    jsr vera_layer_mode_tile
    // tile_16_x_16_4BPP_16_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [462] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [463] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [464] phi from tile_16_x_16_4BPP_16_color::vera_display_set_scale_none1 to tile_16_x_16_4BPP_16_color::@11 [phi:tile_16_x_16_4BPP_16_color::vera_display_set_scale_none1->tile_16_x_16_4BPP_16_color::@11]
    // tile_16_x_16_4BPP_16_color::@11
    // vera_layer_mode_text( 1, 0x00000, 0x0F800, 128, 128, 8, 8, 256 )
    // [465] call vera_layer_mode_text 
    // [153] phi from tile_16_x_16_4BPP_16_color::@11 to vera_layer_mode_text [phi:tile_16_x_16_4BPP_16_color::@11->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $100 [phi:tile_16_x_16_4BPP_16_color::@11->vera_layer_mode_text#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z vera_layer_mode_text.color_mode
    lda #>$100
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:tile_16_x_16_4BPP_16_color::@11->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:tile_16_x_16_4BPP_16_color::@11->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // [466] phi from tile_16_x_16_4BPP_16_color::@11 to tile_16_x_16_4BPP_16_color::@14 [phi:tile_16_x_16_4BPP_16_color::@11->tile_16_x_16_4BPP_16_color::@14]
    // tile_16_x_16_4BPP_16_color::@14
    // screenlayer(1)
    // [467] call screenlayer 
    jsr screenlayer
    // tile_16_x_16_4BPP_16_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [468] vera_layer_set_textcolor::layer#7 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [469] call vera_layer_set_textcolor 
    // [211] phi from tile_16_x_16_4BPP_16_color::textcolor1 to vera_layer_set_textcolor [phi:tile_16_x_16_4BPP_16_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:tile_16_x_16_4BPP_16_color::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#7 [phi:tile_16_x_16_4BPP_16_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // tile_16_x_16_4BPP_16_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [470] vera_layer_set_backcolor::layer#7 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [471] call vera_layer_set_backcolor 
    // [214] phi from tile_16_x_16_4BPP_16_color::bgcolor1 to vera_layer_set_backcolor [phi:tile_16_x_16_4BPP_16_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:tile_16_x_16_4BPP_16_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#7 [phi:tile_16_x_16_4BPP_16_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [472] phi from tile_16_x_16_4BPP_16_color::bgcolor1 to tile_16_x_16_4BPP_16_color::@12 [phi:tile_16_x_16_4BPP_16_color::bgcolor1->tile_16_x_16_4BPP_16_color::@12]
    // tile_16_x_16_4BPP_16_color::@12
    // clrscr()
    // [473] call clrscr 
    jsr clrscr
    // [474] phi from tile_16_x_16_4BPP_16_color::@12 to tile_16_x_16_4BPP_16_color::@15 [phi:tile_16_x_16_4BPP_16_color::@12->tile_16_x_16_4BPP_16_color::@15]
    // tile_16_x_16_4BPP_16_color::@15
    // memcpy_to_vram(1, 0x4000, tiles, 2048)
    // [475] call memcpy_to_vram 
    // [1655] phi from tile_16_x_16_4BPP_16_color::@15 to memcpy_to_vram [phi:tile_16_x_16_4BPP_16_color::@15->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $800 [phi:tile_16_x_16_4BPP_16_color::@15->memcpy_to_vram#0] -- vwuz1=vwuc1 
    lda #<$800
    sta.z memcpy_to_vram.num
    lda #>$800
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_16_x_16_4BPP_16_color::tiles [phi:tile_16_x_16_4BPP_16_color::@15->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 1 [phi:tile_16_x_16_4BPP_16_color::@15->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #1
    // [1655] phi memcpy_to_vram::vdest#8 = (void*) 16384 [phi:tile_16_x_16_4BPP_16_color::@15->memcpy_to_vram#3] -- pvoz1=pvoc1 
    lda #<$4000
    sta.z memcpy_to_vram.vdest
    lda #>$4000
    sta.z memcpy_to_vram.vdest+1
    jsr memcpy_to_vram
    // [476] phi from tile_16_x_16_4BPP_16_color::@15 to tile_16_x_16_4BPP_16_color::@16 [phi:tile_16_x_16_4BPP_16_color::@15->tile_16_x_16_4BPP_16_color::@16]
    // tile_16_x_16_4BPP_16_color::@16
    // vera_tile_area(0, 0, 0, 0, 40, 30, 0, 0, 0)
    // [477] call vera_tile_area 
  //vera_tile_area(byte layer, word tileindex, byte x, byte y, byte w, byte h, byte hflip, byte vflip, byte offset)
    // [1670] phi from tile_16_x_16_4BPP_16_color::@16 to vera_tile_area [phi:tile_16_x_16_4BPP_16_color::@16->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $28 [phi:tile_16_x_16_4BPP_16_color::@16->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$28
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $1e [phi:tile_16_x_16_4BPP_16_color::@16->vera_tile_area#1] -- vbuz1=vbuc1 
    lda #$1e
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 0 [phi:tile_16_x_16_4BPP_16_color::@16->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 0 [phi:tile_16_x_16_4BPP_16_color::@16->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_16_x_16_4BPP_16_color::@16->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_4BPP_16_color::@16->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [478] phi from tile_16_x_16_4BPP_16_color::@16 to tile_16_x_16_4BPP_16_color::@1 [phi:tile_16_x_16_4BPP_16_color::@16->tile_16_x_16_4BPP_16_color::@1]
    // [478] phi tile_16_x_16_4BPP_16_color::c#2 = 0 [phi:tile_16_x_16_4BPP_16_color::@16->tile_16_x_16_4BPP_16_color::@1#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [478] phi tile_16_x_16_4BPP_16_color::column#8 = 1 [phi:tile_16_x_16_4BPP_16_color::@16->tile_16_x_16_4BPP_16_color::@1#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column
    // [478] phi tile_16_x_16_4BPP_16_color::tile#10 = 0 [phi:tile_16_x_16_4BPP_16_color::@16->tile_16_x_16_4BPP_16_color::@1#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z tile
    sta.z tile+1
    // [478] phi from tile_16_x_16_4BPP_16_color::@17 to tile_16_x_16_4BPP_16_color::@1 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@1]
    // [478] phi tile_16_x_16_4BPP_16_color::c#2 = tile_16_x_16_4BPP_16_color::c#1 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@1#0] -- register_copy 
    // [478] phi tile_16_x_16_4BPP_16_color::column#8 = tile_16_x_16_4BPP_16_color::column#1 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@1#1] -- register_copy 
    // [478] phi tile_16_x_16_4BPP_16_color::tile#10 = tile_16_x_16_4BPP_16_color::tile#2 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@1#2] -- register_copy 
    // tile_16_x_16_4BPP_16_color::@1
  __b1:
    // vera_tile_area(0, tile, column, 1, 1, 1, 0, 0, 0)
    // [479] vera_tile_area::tileindex#8 = tile_16_x_16_4BPP_16_color::tile#10 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [480] vera_tile_area::x#8 = tile_16_x_16_4BPP_16_color::column#8 -- vbuz1=vbuz2 
    lda.z column
    sta.z vera_tile_area.x
    // [481] call vera_tile_area 
    // [1670] phi from tile_16_x_16_4BPP_16_color::@1 to vera_tile_area [phi:tile_16_x_16_4BPP_16_color::@1->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_4BPP_16_color::@1->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_4BPP_16_color::@1->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#8 [phi:tile_16_x_16_4BPP_16_color::@1->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = 1 [phi:tile_16_x_16_4BPP_16_color::@1->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#8 [phi:tile_16_x_16_4BPP_16_color::@1->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_4BPP_16_color::@1->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_16_x_16_4BPP_16_color::@17
    // column+=4
    // [482] tile_16_x_16_4BPP_16_color::column#1 = tile_16_x_16_4BPP_16_color::column#8 + 4 -- vbuz1=vbuz1_plus_vbuc1 
    lda #4
    clc
    adc.z column
    sta.z column
    // tile++;
    // [483] tile_16_x_16_4BPP_16_color::tile#2 = ++ tile_16_x_16_4BPP_16_color::tile#10 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // for(byte c:0..7)
    // [484] tile_16_x_16_4BPP_16_color::c#1 = ++ tile_16_x_16_4BPP_16_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [485] if(tile_16_x_16_4BPP_16_color::c#1!=8) goto tile_16_x_16_4BPP_16_color::@1 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c
    bne __b1
    // [486] phi from tile_16_x_16_4BPP_16_color::@17 to tile_16_x_16_4BPP_16_color::@2 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@2]
    // [486] phi tile_16_x_16_4BPP_16_color::c1#2 = 0 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@2#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c1
    // [486] phi tile_16_x_16_4BPP_16_color::column#10 = 1 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@2#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column_1
    // [486] phi tile_16_x_16_4BPP_16_color::tile#12 = tile_16_x_16_4BPP_16_color::tile#2 [phi:tile_16_x_16_4BPP_16_color::@17->tile_16_x_16_4BPP_16_color::@2#2] -- register_copy 
    // [486] phi from tile_16_x_16_4BPP_16_color::@18 to tile_16_x_16_4BPP_16_color::@2 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@2]
    // [486] phi tile_16_x_16_4BPP_16_color::c1#2 = tile_16_x_16_4BPP_16_color::c1#1 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@2#0] -- register_copy 
    // [486] phi tile_16_x_16_4BPP_16_color::column#10 = tile_16_x_16_4BPP_16_color::column#3 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@2#1] -- register_copy 
    // [486] phi tile_16_x_16_4BPP_16_color::tile#12 = tile_16_x_16_4BPP_16_color::tile#3 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@2#2] -- register_copy 
    // tile_16_x_16_4BPP_16_color::@2
  __b2:
    // vera_tile_area(0, tile, column, 3, 1, 1, 0, 0, 0)
    // [487] vera_tile_area::tileindex#9 = tile_16_x_16_4BPP_16_color::tile#12 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [488] vera_tile_area::x#9 = tile_16_x_16_4BPP_16_color::column#10 -- vbuz1=vbuz2 
    lda.z column_1
    sta.z vera_tile_area.x
    // [489] call vera_tile_area 
    // [1670] phi from tile_16_x_16_4BPP_16_color::@2 to vera_tile_area [phi:tile_16_x_16_4BPP_16_color::@2->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_4BPP_16_color::@2->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_4BPP_16_color::@2->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#9 [phi:tile_16_x_16_4BPP_16_color::@2->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = 3 [phi:tile_16_x_16_4BPP_16_color::@2->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #3
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#9 [phi:tile_16_x_16_4BPP_16_color::@2->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_4BPP_16_color::@2->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_16_x_16_4BPP_16_color::@18
    // column+=4
    // [490] tile_16_x_16_4BPP_16_color::column#3 = tile_16_x_16_4BPP_16_color::column#10 + 4 -- vbuz1=vbuz1_plus_vbuc1 
    lda #4
    clc
    adc.z column_1
    sta.z column_1
    // tile++;
    // [491] tile_16_x_16_4BPP_16_color::tile#3 = ++ tile_16_x_16_4BPP_16_color::tile#12 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // for(byte c:0..7)
    // [492] tile_16_x_16_4BPP_16_color::c1#1 = ++ tile_16_x_16_4BPP_16_color::c1#2 -- vbuz1=_inc_vbuz1 
    inc.z c1
    // [493] if(tile_16_x_16_4BPP_16_color::c1#1!=8) goto tile_16_x_16_4BPP_16_color::@2 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c1
    bne __b2
    // [494] phi from tile_16_x_16_4BPP_16_color::@18 to tile_16_x_16_4BPP_16_color::@3 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@3]
    // [494] phi tile_16_x_16_4BPP_16_color::c2#2 = 0 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c2
    // [494] phi tile_16_x_16_4BPP_16_color::column#12 = 1 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@3#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column_2
    // [494] phi tile_16_x_16_4BPP_16_color::tile#14 = 0 [phi:tile_16_x_16_4BPP_16_color::@18->tile_16_x_16_4BPP_16_color::@3#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z tile_1
    sta.z tile_1+1
    // [494] phi from tile_16_x_16_4BPP_16_color::@19 to tile_16_x_16_4BPP_16_color::@3 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@3]
    // [494] phi tile_16_x_16_4BPP_16_color::c2#2 = tile_16_x_16_4BPP_16_color::c2#1 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@3#0] -- register_copy 
    // [494] phi tile_16_x_16_4BPP_16_color::column#12 = tile_16_x_16_4BPP_16_color::column#5 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@3#1] -- register_copy 
    // [494] phi tile_16_x_16_4BPP_16_color::tile#14 = tile_16_x_16_4BPP_16_color::tile#22 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@3#2] -- register_copy 
    // tile_16_x_16_4BPP_16_color::@3
  __b3:
    // vera_tile_area(0, tile, column, 5, 3, 3, 0, 0, 0)
    // [495] vera_tile_area::tileindex#10 = tile_16_x_16_4BPP_16_color::tile#14 -- vwuz1=vwuz2 
    lda.z tile_1
    sta.z vera_tile_area.tileindex
    lda.z tile_1+1
    sta.z vera_tile_area.tileindex+1
    // [496] vera_tile_area::x#10 = tile_16_x_16_4BPP_16_color::column#12 -- vbuz1=vbuz2 
    lda.z column_2
    sta.z vera_tile_area.x
    // [497] call vera_tile_area 
    // [1670] phi from tile_16_x_16_4BPP_16_color::@3 to vera_tile_area [phi:tile_16_x_16_4BPP_16_color::@3->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 3 [phi:tile_16_x_16_4BPP_16_color::@3->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #3
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 3 [phi:tile_16_x_16_4BPP_16_color::@3->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#10 [phi:tile_16_x_16_4BPP_16_color::@3->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = 5 [phi:tile_16_x_16_4BPP_16_color::@3->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #5
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#10 [phi:tile_16_x_16_4BPP_16_color::@3->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_4BPP_16_color::@3->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_16_x_16_4BPP_16_color::@19
    // column+=4
    // [498] tile_16_x_16_4BPP_16_color::column#5 = tile_16_x_16_4BPP_16_color::column#12 + 4 -- vbuz1=vbuz1_plus_vbuc1 
    lda #4
    clc
    adc.z column_2
    sta.z column_2
    // tile++;
    // [499] tile_16_x_16_4BPP_16_color::tile#22 = ++ tile_16_x_16_4BPP_16_color::tile#14 -- vwuz1=_inc_vwuz1 
    inc.z tile_1
    bne !+
    inc.z tile_1+1
  !:
    // for(byte c:0..7)
    // [500] tile_16_x_16_4BPP_16_color::c2#1 = ++ tile_16_x_16_4BPP_16_color::c2#2 -- vbuz1=_inc_vbuz1 
    inc.z c2
    // [501] if(tile_16_x_16_4BPP_16_color::c2#1!=8) goto tile_16_x_16_4BPP_16_color::@3 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c2
    bne __b3
    // [502] phi from tile_16_x_16_4BPP_16_color::@19 to tile_16_x_16_4BPP_16_color::@4 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@4]
    // [502] phi tile_16_x_16_4BPP_16_color::c3#2 = 0 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@4#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c3
    // [502] phi tile_16_x_16_4BPP_16_color::column#14 = 1 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@4#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column_3
    // [502] phi tile_16_x_16_4BPP_16_color::tile#16 = tile_16_x_16_4BPP_16_color::tile#22 [phi:tile_16_x_16_4BPP_16_color::@19->tile_16_x_16_4BPP_16_color::@4#2] -- register_copy 
    // [502] phi from tile_16_x_16_4BPP_16_color::@20 to tile_16_x_16_4BPP_16_color::@4 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@4]
    // [502] phi tile_16_x_16_4BPP_16_color::c3#2 = tile_16_x_16_4BPP_16_color::c3#1 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@4#0] -- register_copy 
    // [502] phi tile_16_x_16_4BPP_16_color::column#14 = tile_16_x_16_4BPP_16_color::column#7 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@4#1] -- register_copy 
    // [502] phi tile_16_x_16_4BPP_16_color::tile#16 = tile_16_x_16_4BPP_16_color::tile#6 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@4#2] -- register_copy 
    // tile_16_x_16_4BPP_16_color::@4
  __b4:
    // vera_tile_area(0, tile, column, 9, 3, 3, 0, 0, 0)
    // [503] vera_tile_area::tileindex#11 = tile_16_x_16_4BPP_16_color::tile#16 -- vwuz1=vwuz2 
    lda.z tile_1
    sta.z vera_tile_area.tileindex
    lda.z tile_1+1
    sta.z vera_tile_area.tileindex+1
    // [504] vera_tile_area::x#11 = tile_16_x_16_4BPP_16_color::column#14 -- vbuz1=vbuz2 
    lda.z column_3
    sta.z vera_tile_area.x
    // [505] call vera_tile_area 
    // [1670] phi from tile_16_x_16_4BPP_16_color::@4 to vera_tile_area [phi:tile_16_x_16_4BPP_16_color::@4->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 3 [phi:tile_16_x_16_4BPP_16_color::@4->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #3
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 3 [phi:tile_16_x_16_4BPP_16_color::@4->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#11 [phi:tile_16_x_16_4BPP_16_color::@4->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = 9 [phi:tile_16_x_16_4BPP_16_color::@4->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #9
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#11 [phi:tile_16_x_16_4BPP_16_color::@4->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_4BPP_16_color::@4->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_16_x_16_4BPP_16_color::@20
    // column+=4
    // [506] tile_16_x_16_4BPP_16_color::column#7 = tile_16_x_16_4BPP_16_color::column#14 + 4 -- vbuz1=vbuz1_plus_vbuc1 
    lda #4
    clc
    adc.z column_3
    sta.z column_3
    // tile++;
    // [507] tile_16_x_16_4BPP_16_color::tile#6 = ++ tile_16_x_16_4BPP_16_color::tile#16 -- vwuz1=_inc_vwuz1 
    inc.z tile_1
    bne !+
    inc.z tile_1+1
  !:
    // for(byte c:0..7)
    // [508] tile_16_x_16_4BPP_16_color::c3#1 = ++ tile_16_x_16_4BPP_16_color::c3#2 -- vbuz1=_inc_vbuz1 
    inc.z c3
    // [509] if(tile_16_x_16_4BPP_16_color::c3#1!=8) goto tile_16_x_16_4BPP_16_color::@4 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c3
    bne __b4
    // [510] phi from tile_16_x_16_4BPP_16_color::@20 to tile_16_x_16_4BPP_16_color::@5 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@5]
    // [510] phi tile_16_x_16_4BPP_16_color::r#7 = 0 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@5#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r
    // [510] phi tile_16_x_16_4BPP_16_color::offset#5 = 0 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@5#1] -- vbuz1=vbuc1 
    sta.z offset
    // [510] phi tile_16_x_16_4BPP_16_color::row#5 = $d [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@5#2] -- vbuz1=vbuc1 
    lda #$d
    sta.z row
    // [510] phi tile_16_x_16_4BPP_16_color::tile#23 = 0 [phi:tile_16_x_16_4BPP_16_color::@20->tile_16_x_16_4BPP_16_color::@5#3] -- vwuz1=vbuc1 
    lda #<0
    sta.z tile_2
    sta.z tile_2+1
    // [510] phi from tile_16_x_16_4BPP_16_color::@9 to tile_16_x_16_4BPP_16_color::@5 [phi:tile_16_x_16_4BPP_16_color::@9->tile_16_x_16_4BPP_16_color::@5]
    // [510] phi tile_16_x_16_4BPP_16_color::r#7 = tile_16_x_16_4BPP_16_color::r#1 [phi:tile_16_x_16_4BPP_16_color::@9->tile_16_x_16_4BPP_16_color::@5#0] -- register_copy 
    // [510] phi tile_16_x_16_4BPP_16_color::offset#5 = tile_16_x_16_4BPP_16_color::offset#4 [phi:tile_16_x_16_4BPP_16_color::@9->tile_16_x_16_4BPP_16_color::@5#1] -- register_copy 
    // [510] phi tile_16_x_16_4BPP_16_color::row#5 = tile_16_x_16_4BPP_16_color::row#1 [phi:tile_16_x_16_4BPP_16_color::@9->tile_16_x_16_4BPP_16_color::@5#2] -- register_copy 
    // [510] phi tile_16_x_16_4BPP_16_color::tile#23 = tile_16_x_16_4BPP_16_color::tile#25 [phi:tile_16_x_16_4BPP_16_color::@9->tile_16_x_16_4BPP_16_color::@5#3] -- register_copy 
    // tile_16_x_16_4BPP_16_color::@5
  __b5:
    // [511] phi from tile_16_x_16_4BPP_16_color::@5 to tile_16_x_16_4BPP_16_color::@6 [phi:tile_16_x_16_4BPP_16_color::@5->tile_16_x_16_4BPP_16_color::@6]
    // [511] phi tile_16_x_16_4BPP_16_color::c4#2 = 0 [phi:tile_16_x_16_4BPP_16_color::@5->tile_16_x_16_4BPP_16_color::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c4
    // [511] phi tile_16_x_16_4BPP_16_color::offset#2 = tile_16_x_16_4BPP_16_color::offset#5 [phi:tile_16_x_16_4BPP_16_color::@5->tile_16_x_16_4BPP_16_color::@6#1] -- register_copy 
    // [511] phi tile_16_x_16_4BPP_16_color::column1#2 = 1 [phi:tile_16_x_16_4BPP_16_color::@5->tile_16_x_16_4BPP_16_color::@6#2] -- vbuz1=vbuc1 
    lda #1
    sta.z column1
    // [511] phi tile_16_x_16_4BPP_16_color::tile#18 = tile_16_x_16_4BPP_16_color::tile#23 [phi:tile_16_x_16_4BPP_16_color::@5->tile_16_x_16_4BPP_16_color::@6#3] -- register_copy 
    // [511] phi from tile_16_x_16_4BPP_16_color::@7 to tile_16_x_16_4BPP_16_color::@6 [phi:tile_16_x_16_4BPP_16_color::@7->tile_16_x_16_4BPP_16_color::@6]
    // [511] phi tile_16_x_16_4BPP_16_color::c4#2 = tile_16_x_16_4BPP_16_color::c4#1 [phi:tile_16_x_16_4BPP_16_color::@7->tile_16_x_16_4BPP_16_color::@6#0] -- register_copy 
    // [511] phi tile_16_x_16_4BPP_16_color::offset#2 = tile_16_x_16_4BPP_16_color::offset#4 [phi:tile_16_x_16_4BPP_16_color::@7->tile_16_x_16_4BPP_16_color::@6#1] -- register_copy 
    // [511] phi tile_16_x_16_4BPP_16_color::column1#2 = tile_16_x_16_4BPP_16_color::column1#1 [phi:tile_16_x_16_4BPP_16_color::@7->tile_16_x_16_4BPP_16_color::@6#2] -- register_copy 
    // [511] phi tile_16_x_16_4BPP_16_color::tile#18 = tile_16_x_16_4BPP_16_color::tile#25 [phi:tile_16_x_16_4BPP_16_color::@7->tile_16_x_16_4BPP_16_color::@6#3] -- register_copy 
    // tile_16_x_16_4BPP_16_color::@6
  __b6:
    // vera_tile_area(0, tile, column, row, 1, 1, 0, 0, offset)
    // [512] vera_tile_area::tileindex#12 = tile_16_x_16_4BPP_16_color::tile#18 -- vwuz1=vwuz2 
    lda.z tile_2
    sta.z vera_tile_area.tileindex
    lda.z tile_2+1
    sta.z vera_tile_area.tileindex+1
    // [513] vera_tile_area::x#12 = tile_16_x_16_4BPP_16_color::column1#2 -- vbuz1=vbuz2 
    lda.z column1
    sta.z vera_tile_area.x
    // [514] vera_tile_area::y#12 = tile_16_x_16_4BPP_16_color::row#5 -- vbuz1=vbuz2 
    lda.z row
    sta.z vera_tile_area.y
    // [515] vera_tile_area::offset#13 = tile_16_x_16_4BPP_16_color::offset#2 -- vbuz1=vbuz2 
    lda.z offset
    sta.z vera_tile_area.offset
    // [516] call vera_tile_area 
    // [1670] phi from tile_16_x_16_4BPP_16_color::@6 to vera_tile_area [phi:tile_16_x_16_4BPP_16_color::@6->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_4BPP_16_color::@6->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_4BPP_16_color::@6->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#12 [phi:tile_16_x_16_4BPP_16_color::@6->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#12 [phi:tile_16_x_16_4BPP_16_color::@6->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#12 [phi:tile_16_x_16_4BPP_16_color::@6->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = vera_tile_area::offset#13 [phi:tile_16_x_16_4BPP_16_color::@6->vera_tile_area#5] -- register_copy 
    jsr vera_tile_area
    // tile_16_x_16_4BPP_16_color::@21
    // column+=1
    // [517] tile_16_x_16_4BPP_16_color::column1#1 = tile_16_x_16_4BPP_16_color::column1#2 + 1 -- vbuz1=vbuz1_plus_1 
    inc.z column1
    // tile++;
    // [518] tile_16_x_16_4BPP_16_color::tile#20 = ++ tile_16_x_16_4BPP_16_color::tile#18 -- vwuz1=_inc_vwuz1 
    inc.z tile_2
    bne !+
    inc.z tile_2+1
  !:
    // c & 0x0f
    // [519] tile_16_x_16_4BPP_16_color::$28 = tile_16_x_16_4BPP_16_color::c4#2 & $f -- vbuaa=vbuz1_band_vbuc1 
    lda #$f
    and.z c4
    // if((c & 0x0f) == 0x0f)
    // [520] if(tile_16_x_16_4BPP_16_color::$28!=$f) goto tile_16_x_16_4BPP_16_color::@7 -- vbuaa_neq_vbuc1_then_la1 
    cmp #$f
    bne __b7
    // tile_16_x_16_4BPP_16_color::@8
    // offset++;
    // [521] tile_16_x_16_4BPP_16_color::offset#1 = ++ tile_16_x_16_4BPP_16_color::offset#2 -- vbuz1=_inc_vbuz1 
    inc.z offset
    // [522] phi from tile_16_x_16_4BPP_16_color::@21 tile_16_x_16_4BPP_16_color::@8 to tile_16_x_16_4BPP_16_color::@7 [phi:tile_16_x_16_4BPP_16_color::@21/tile_16_x_16_4BPP_16_color::@8->tile_16_x_16_4BPP_16_color::@7]
    // [522] phi tile_16_x_16_4BPP_16_color::offset#4 = tile_16_x_16_4BPP_16_color::offset#2 [phi:tile_16_x_16_4BPP_16_color::@21/tile_16_x_16_4BPP_16_color::@8->tile_16_x_16_4BPP_16_color::@7#0] -- register_copy 
    // tile_16_x_16_4BPP_16_color::@7
  __b7:
    // tile &= 0x0f
    // [523] tile_16_x_16_4BPP_16_color::tile#25 = tile_16_x_16_4BPP_16_color::tile#20 & $f -- vwuz1=vwuz1_band_vbuc1 
    lda #$f
    and.z tile_2
    sta.z tile_2
    lda #0
    sta.z tile_2+1
    // for(byte c:0..31)
    // [524] tile_16_x_16_4BPP_16_color::c4#1 = ++ tile_16_x_16_4BPP_16_color::c4#2 -- vbuz1=_inc_vbuz1 
    inc.z c4
    // [525] if(tile_16_x_16_4BPP_16_color::c4#1!=$20) goto tile_16_x_16_4BPP_16_color::@6 -- vbuz1_neq_vbuc1_then_la1 
    lda #$20
    cmp.z c4
    bne __b6
    // tile_16_x_16_4BPP_16_color::@9
    // row += 1
    // [526] tile_16_x_16_4BPP_16_color::row#1 = tile_16_x_16_4BPP_16_color::row#5 + 1 -- vbuz1=vbuz1_plus_1 
    inc.z row
    // for(byte r:0..7)
    // [527] tile_16_x_16_4BPP_16_color::r#1 = ++ tile_16_x_16_4BPP_16_color::r#7 -- vbuz1=_inc_vbuz1 
    inc.z r
    // [528] if(tile_16_x_16_4BPP_16_color::r#1!=8) goto tile_16_x_16_4BPP_16_color::@5 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z r
    bne __b5
    // tile_16_x_16_4BPP_16_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [529] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [530] phi from tile_16_x_16_4BPP_16_color::vera_layer_show1 to tile_16_x_16_4BPP_16_color::@13 [phi:tile_16_x_16_4BPP_16_color::vera_layer_show1->tile_16_x_16_4BPP_16_color::@13]
    // tile_16_x_16_4BPP_16_color::@13
    // gotoxy(0,50)
    // [531] call gotoxy 
    // [222] phi from tile_16_x_16_4BPP_16_color::@13 to gotoxy [phi:tile_16_x_16_4BPP_16_color::@13->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:tile_16_x_16_4BPP_16_color::@13->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // [532] phi from tile_16_x_16_4BPP_16_color::@13 to tile_16_x_16_4BPP_16_color::@22 [phi:tile_16_x_16_4BPP_16_color::@13->tile_16_x_16_4BPP_16_color::@22]
    // tile_16_x_16_4BPP_16_color::@22
    // printf("vera in tile mode 16 x 16, color depth 4 bits per pixel.\n")
    // [533] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@22 to cputs [phi:tile_16_x_16_4BPP_16_color::@22->cputs]
    // [267] phi cputs::s#124 = tile_16_x_16_4BPP_16_color::s [phi:tile_16_x_16_4BPP_16_color::@22->cputs#0] -- pbuz1=pbuc1 
    lda #<s
    sta.z cputs.s
    lda #>s
    sta.z cputs.s+1
    jsr cputs
    // [534] phi from tile_16_x_16_4BPP_16_color::@22 to tile_16_x_16_4BPP_16_color::@23 [phi:tile_16_x_16_4BPP_16_color::@22->tile_16_x_16_4BPP_16_color::@23]
    // tile_16_x_16_4BPP_16_color::@23
    // printf("in this mode, tiles are 16 pixels wide and 16 pixels tall.\n")
    // [535] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@23 to cputs [phi:tile_16_x_16_4BPP_16_color::@23->cputs]
    // [267] phi cputs::s#124 = tile_16_x_16_4BPP_16_color::s1 [phi:tile_16_x_16_4BPP_16_color::@23->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [536] phi from tile_16_x_16_4BPP_16_color::@23 to tile_16_x_16_4BPP_16_color::@24 [phi:tile_16_x_16_4BPP_16_color::@23->tile_16_x_16_4BPP_16_color::@24]
    // tile_16_x_16_4BPP_16_color::@24
    // printf("each tile can have a variation of 16 colors.\n")
    // [537] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@24 to cputs [phi:tile_16_x_16_4BPP_16_color::@24->cputs]
    // [267] phi cputs::s#124 = string_0 [phi:tile_16_x_16_4BPP_16_color::@24->cputs#0] -- pbuz1=pbuc1 
    lda #<string_0
    sta.z cputs.s
    lda #>string_0
    sta.z cputs.s+1
    jsr cputs
    // [538] phi from tile_16_x_16_4BPP_16_color::@24 to tile_16_x_16_4BPP_16_color::@25 [phi:tile_16_x_16_4BPP_16_color::@24->tile_16_x_16_4BPP_16_color::@25]
    // tile_16_x_16_4BPP_16_color::@25
    // printf("the vera palette of 256 colors, can be used by setting the palette\n")
    // [539] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@25 to cputs [phi:tile_16_x_16_4BPP_16_color::@25->cputs]
    // [267] phi cputs::s#124 = s3 [phi:tile_16_x_16_4BPP_16_color::@25->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [540] phi from tile_16_x_16_4BPP_16_color::@25 to tile_16_x_16_4BPP_16_color::@26 [phi:tile_16_x_16_4BPP_16_color::@25->tile_16_x_16_4BPP_16_color::@26]
    // tile_16_x_16_4BPP_16_color::@26
    // printf("offset for each tile.\n")
    // [541] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@26 to cputs [phi:tile_16_x_16_4BPP_16_color::@26->cputs]
    // [267] phi cputs::s#124 = s4 [phi:tile_16_x_16_4BPP_16_color::@26->cputs#0] -- pbuz1=pbuc1 
    lda #<s4
    sta.z cputs.s
    lda #>s4
    sta.z cputs.s+1
    jsr cputs
    // [542] phi from tile_16_x_16_4BPP_16_color::@26 to tile_16_x_16_4BPP_16_color::@27 [phi:tile_16_x_16_4BPP_16_color::@26->tile_16_x_16_4BPP_16_color::@27]
    // tile_16_x_16_4BPP_16_color::@27
    // printf("here each column is displaying the same tile, but with different offsets!\n")
    // [543] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@27 to cputs [phi:tile_16_x_16_4BPP_16_color::@27->cputs]
    // [267] phi cputs::s#124 = s5 [phi:tile_16_x_16_4BPP_16_color::@27->cputs#0] -- pbuz1=pbuc1 
    lda #<s5
    sta.z cputs.s
    lda #>s5
    sta.z cputs.s+1
    jsr cputs
    // [544] phi from tile_16_x_16_4BPP_16_color::@27 to tile_16_x_16_4BPP_16_color::@28 [phi:tile_16_x_16_4BPP_16_color::@27->tile_16_x_16_4BPP_16_color::@28]
    // tile_16_x_16_4BPP_16_color::@28
    // printf("each offset aligns to multiples of 16 colors in the palette!.\n")
    // [545] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@28 to cputs [phi:tile_16_x_16_4BPP_16_color::@28->cputs]
    // [267] phi cputs::s#124 = s6 [phi:tile_16_x_16_4BPP_16_color::@28->cputs#0] -- pbuz1=pbuc1 
    lda #<s6
    sta.z cputs.s
    lda #>s6
    sta.z cputs.s+1
    jsr cputs
    // [546] phi from tile_16_x_16_4BPP_16_color::@28 to tile_16_x_16_4BPP_16_color::@29 [phi:tile_16_x_16_4BPP_16_color::@28->tile_16_x_16_4BPP_16_color::@29]
    // tile_16_x_16_4BPP_16_color::@29
    // printf("however, the first color will always be transparent (black).\n")
    // [547] call cputs 
    // [267] phi from tile_16_x_16_4BPP_16_color::@29 to cputs [phi:tile_16_x_16_4BPP_16_color::@29->cputs]
    // [267] phi cputs::s#124 = s7 [phi:tile_16_x_16_4BPP_16_color::@29->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [548] phi from tile_16_x_16_4BPP_16_color::@29 tile_16_x_16_4BPP_16_color::@30 to tile_16_x_16_4BPP_16_color::@10 [phi:tile_16_x_16_4BPP_16_color::@29/tile_16_x_16_4BPP_16_color::@30->tile_16_x_16_4BPP_16_color::@10]
    // tile_16_x_16_4BPP_16_color::@10
  __b10:
    // fgetc()
    // [549] call fgetc 
    jsr fgetc
    // [550] fgetc::return#29 = fgetc::return#1
    // tile_16_x_16_4BPP_16_color::@30
    // [551] tile_16_x_16_4BPP_16_color::$33 = fgetc::return#29
    // while(!fgetc())
    // [552] if(0==tile_16_x_16_4BPP_16_color::$33) goto tile_16_x_16_4BPP_16_color::@10 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b10
    // tile_16_x_16_4BPP_16_color::@return
    // }
    // [553] return 
    rts
  .segment Data
    tiles: .byte 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff
    s: .text @"vera in tile mode 16 x 16, color depth 4 bits per pixel.\n"
    .byte 0
    s1: .text @"in this mode, tiles are 16 pixels wide and 16 pixels tall.\n"
    .byte 0
}
.segment Code
  // tile_8_x_8_4BPP_16_color
tile_8_x_8_4BPP_16_color: {
    .label column = $12
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label tile = $3a
    .label c = $13
    .label column_1 = $14
    .label c1 = $15
    .label column_2 = $16
    .label c2 = $17
    .label column_3 = $18
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label tile_1 = $94
    .label c3 = $19
    .label column1 = $1c
    .label c4 = $1e
    .label offset = $1d
    .label row = $1a
    .label r = $1b
    // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    .label tile_2 = $96
    // vera_layer_mode_tile(0, 0x04000, 0x14000, 128, 128, 8, 8, 4)
    // [555] call vera_layer_mode_tile 
    // [1513] phi from tile_8_x_8_4BPP_16_color to vera_layer_mode_tile [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $14000 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $4000 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$4000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$4000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $80 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapheight
    lda #>$80
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 0 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 4 [phi:tile_8_x_8_4BPP_16_color->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #4
    jsr vera_layer_mode_tile
    // tile_8_x_8_4BPP_16_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [556] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [557] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [558] phi from tile_8_x_8_4BPP_16_color::vera_display_set_scale_none1 to tile_8_x_8_4BPP_16_color::@11 [phi:tile_8_x_8_4BPP_16_color::vera_display_set_scale_none1->tile_8_x_8_4BPP_16_color::@11]
    // tile_8_x_8_4BPP_16_color::@11
    // vera_layer_mode_text( 1, 0x00000, 0x0F800, 128, 128, 8, 8, 256 )
    // [559] call vera_layer_mode_text 
    // [153] phi from tile_8_x_8_4BPP_16_color::@11 to vera_layer_mode_text [phi:tile_8_x_8_4BPP_16_color::@11->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $100 [phi:tile_8_x_8_4BPP_16_color::@11->vera_layer_mode_text#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z vera_layer_mode_text.color_mode
    lda #>$100
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:tile_8_x_8_4BPP_16_color::@11->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:tile_8_x_8_4BPP_16_color::@11->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // [560] phi from tile_8_x_8_4BPP_16_color::@11 to tile_8_x_8_4BPP_16_color::@14 [phi:tile_8_x_8_4BPP_16_color::@11->tile_8_x_8_4BPP_16_color::@14]
    // tile_8_x_8_4BPP_16_color::@14
    // screenlayer(1)
    // [561] call screenlayer 
    jsr screenlayer
    // tile_8_x_8_4BPP_16_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [562] vera_layer_set_textcolor::layer#8 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [563] call vera_layer_set_textcolor 
    // [211] phi from tile_8_x_8_4BPP_16_color::textcolor1 to vera_layer_set_textcolor [phi:tile_8_x_8_4BPP_16_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:tile_8_x_8_4BPP_16_color::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#8 [phi:tile_8_x_8_4BPP_16_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // tile_8_x_8_4BPP_16_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [564] vera_layer_set_backcolor::layer#8 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [565] call vera_layer_set_backcolor 
    // [214] phi from tile_8_x_8_4BPP_16_color::bgcolor1 to vera_layer_set_backcolor [phi:tile_8_x_8_4BPP_16_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:tile_8_x_8_4BPP_16_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#8 [phi:tile_8_x_8_4BPP_16_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [566] phi from tile_8_x_8_4BPP_16_color::bgcolor1 to tile_8_x_8_4BPP_16_color::@12 [phi:tile_8_x_8_4BPP_16_color::bgcolor1->tile_8_x_8_4BPP_16_color::@12]
    // tile_8_x_8_4BPP_16_color::@12
    // clrscr()
    // [567] call clrscr 
    jsr clrscr
    // [568] phi from tile_8_x_8_4BPP_16_color::@12 to tile_8_x_8_4BPP_16_color::@15 [phi:tile_8_x_8_4BPP_16_color::@12->tile_8_x_8_4BPP_16_color::@15]
    // tile_8_x_8_4BPP_16_color::@15
    // memcpy_to_vram(1, 0x4000, tiles, 512)
    // [569] call memcpy_to_vram 
    // [1655] phi from tile_8_x_8_4BPP_16_color::@15 to memcpy_to_vram [phi:tile_8_x_8_4BPP_16_color::@15->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $200 [phi:tile_8_x_8_4BPP_16_color::@15->memcpy_to_vram#0] -- vwuz1=vwuc1 
    lda #<$200
    sta.z memcpy_to_vram.num
    lda #>$200
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_8_x_8_4BPP_16_color::tiles [phi:tile_8_x_8_4BPP_16_color::@15->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 1 [phi:tile_8_x_8_4BPP_16_color::@15->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #1
    // [1655] phi memcpy_to_vram::vdest#8 = (void*) 16384 [phi:tile_8_x_8_4BPP_16_color::@15->memcpy_to_vram#3] -- pvoz1=pvoc1 
    lda #<$4000
    sta.z memcpy_to_vram.vdest
    lda #>$4000
    sta.z memcpy_to_vram.vdest+1
    jsr memcpy_to_vram
    // [570] phi from tile_8_x_8_4BPP_16_color::@15 to tile_8_x_8_4BPP_16_color::@16 [phi:tile_8_x_8_4BPP_16_color::@15->tile_8_x_8_4BPP_16_color::@16]
    // tile_8_x_8_4BPP_16_color::@16
    // vera_tile_area(0, 0, 0, 0, 80, 60, 0, 0, 0)
    // [571] call vera_tile_area 
    // [1670] phi from tile_8_x_8_4BPP_16_color::@16 to vera_tile_area [phi:tile_8_x_8_4BPP_16_color::@16->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $50 [phi:tile_8_x_8_4BPP_16_color::@16->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$50
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $3c [phi:tile_8_x_8_4BPP_16_color::@16->vera_tile_area#1] -- vbuz1=vbuc1 
    lda #$3c
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 0 [phi:tile_8_x_8_4BPP_16_color::@16->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 0 [phi:tile_8_x_8_4BPP_16_color::@16->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_8_x_8_4BPP_16_color::@16->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_4BPP_16_color::@16->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [572] phi from tile_8_x_8_4BPP_16_color::@16 to tile_8_x_8_4BPP_16_color::@1 [phi:tile_8_x_8_4BPP_16_color::@16->tile_8_x_8_4BPP_16_color::@1]
    // [572] phi tile_8_x_8_4BPP_16_color::c#2 = 0 [phi:tile_8_x_8_4BPP_16_color::@16->tile_8_x_8_4BPP_16_color::@1#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [572] phi tile_8_x_8_4BPP_16_color::column#8 = 1 [phi:tile_8_x_8_4BPP_16_color::@16->tile_8_x_8_4BPP_16_color::@1#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column
    // [572] phi tile_8_x_8_4BPP_16_color::tile#10 = 0 [phi:tile_8_x_8_4BPP_16_color::@16->tile_8_x_8_4BPP_16_color::@1#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z tile
    sta.z tile+1
    // [572] phi from tile_8_x_8_4BPP_16_color::@17 to tile_8_x_8_4BPP_16_color::@1 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@1]
    // [572] phi tile_8_x_8_4BPP_16_color::c#2 = tile_8_x_8_4BPP_16_color::c#1 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@1#0] -- register_copy 
    // [572] phi tile_8_x_8_4BPP_16_color::column#8 = tile_8_x_8_4BPP_16_color::column#1 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@1#1] -- register_copy 
    // [572] phi tile_8_x_8_4BPP_16_color::tile#10 = tile_8_x_8_4BPP_16_color::tile#2 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@1#2] -- register_copy 
    // tile_8_x_8_4BPP_16_color::@1
  __b1:
    // vera_tile_area(0, tile, column, 1, 1, 1, 0, 0, 0)
    // [573] vera_tile_area::tileindex#14 = tile_8_x_8_4BPP_16_color::tile#10 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [574] vera_tile_area::x#14 = tile_8_x_8_4BPP_16_color::column#8 -- vbuz1=vbuz2 
    lda.z column
    sta.z vera_tile_area.x
    // [575] call vera_tile_area 
    // [1670] phi from tile_8_x_8_4BPP_16_color::@1 to vera_tile_area [phi:tile_8_x_8_4BPP_16_color::@1->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_8_x_8_4BPP_16_color::@1->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_8_x_8_4BPP_16_color::@1->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#14 [phi:tile_8_x_8_4BPP_16_color::@1->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = 1 [phi:tile_8_x_8_4BPP_16_color::@1->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#14 [phi:tile_8_x_8_4BPP_16_color::@1->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_4BPP_16_color::@1->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_8_x_8_4BPP_16_color::@17
    // column+=8
    // [576] tile_8_x_8_4BPP_16_color::column#1 = tile_8_x_8_4BPP_16_color::column#8 + 8 -- vbuz1=vbuz1_plus_vbuc1 
    lda #8
    clc
    adc.z column
    sta.z column
    // tile++;
    // [577] tile_8_x_8_4BPP_16_color::tile#2 = ++ tile_8_x_8_4BPP_16_color::tile#10 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // for(byte c:0..7)
    // [578] tile_8_x_8_4BPP_16_color::c#1 = ++ tile_8_x_8_4BPP_16_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [579] if(tile_8_x_8_4BPP_16_color::c#1!=8) goto tile_8_x_8_4BPP_16_color::@1 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c
    bne __b1
    // [580] phi from tile_8_x_8_4BPP_16_color::@17 to tile_8_x_8_4BPP_16_color::@2 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@2]
    // [580] phi tile_8_x_8_4BPP_16_color::c1#2 = 0 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@2#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c1
    // [580] phi tile_8_x_8_4BPP_16_color::column#10 = 1 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@2#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column_1
    // [580] phi tile_8_x_8_4BPP_16_color::tile#12 = tile_8_x_8_4BPP_16_color::tile#2 [phi:tile_8_x_8_4BPP_16_color::@17->tile_8_x_8_4BPP_16_color::@2#2] -- register_copy 
    // [580] phi from tile_8_x_8_4BPP_16_color::@18 to tile_8_x_8_4BPP_16_color::@2 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@2]
    // [580] phi tile_8_x_8_4BPP_16_color::c1#2 = tile_8_x_8_4BPP_16_color::c1#1 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@2#0] -- register_copy 
    // [580] phi tile_8_x_8_4BPP_16_color::column#10 = tile_8_x_8_4BPP_16_color::column#3 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@2#1] -- register_copy 
    // [580] phi tile_8_x_8_4BPP_16_color::tile#12 = tile_8_x_8_4BPP_16_color::tile#3 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@2#2] -- register_copy 
    // tile_8_x_8_4BPP_16_color::@2
  __b2:
    // vera_tile_area(0, tile, column, 3, 1, 1, 0, 0, 0)
    // [581] vera_tile_area::tileindex#15 = tile_8_x_8_4BPP_16_color::tile#12 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [582] vera_tile_area::x#15 = tile_8_x_8_4BPP_16_color::column#10 -- vbuz1=vbuz2 
    lda.z column_1
    sta.z vera_tile_area.x
    // [583] call vera_tile_area 
    // [1670] phi from tile_8_x_8_4BPP_16_color::@2 to vera_tile_area [phi:tile_8_x_8_4BPP_16_color::@2->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_8_x_8_4BPP_16_color::@2->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_8_x_8_4BPP_16_color::@2->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#15 [phi:tile_8_x_8_4BPP_16_color::@2->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = 3 [phi:tile_8_x_8_4BPP_16_color::@2->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #3
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#15 [phi:tile_8_x_8_4BPP_16_color::@2->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_4BPP_16_color::@2->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_8_x_8_4BPP_16_color::@18
    // column+=8
    // [584] tile_8_x_8_4BPP_16_color::column#3 = tile_8_x_8_4BPP_16_color::column#10 + 8 -- vbuz1=vbuz1_plus_vbuc1 
    lda #8
    clc
    adc.z column_1
    sta.z column_1
    // tile++;
    // [585] tile_8_x_8_4BPP_16_color::tile#3 = ++ tile_8_x_8_4BPP_16_color::tile#12 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // for(byte c:0..7)
    // [586] tile_8_x_8_4BPP_16_color::c1#1 = ++ tile_8_x_8_4BPP_16_color::c1#2 -- vbuz1=_inc_vbuz1 
    inc.z c1
    // [587] if(tile_8_x_8_4BPP_16_color::c1#1!=8) goto tile_8_x_8_4BPP_16_color::@2 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c1
    bne __b2
    // [588] phi from tile_8_x_8_4BPP_16_color::@18 to tile_8_x_8_4BPP_16_color::@3 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@3]
    // [588] phi tile_8_x_8_4BPP_16_color::c2#2 = 0 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c2
    // [588] phi tile_8_x_8_4BPP_16_color::column#12 = 1 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@3#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column_2
    // [588] phi tile_8_x_8_4BPP_16_color::tile#14 = 0 [phi:tile_8_x_8_4BPP_16_color::@18->tile_8_x_8_4BPP_16_color::@3#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z tile_1
    sta.z tile_1+1
    // [588] phi from tile_8_x_8_4BPP_16_color::@19 to tile_8_x_8_4BPP_16_color::@3 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@3]
    // [588] phi tile_8_x_8_4BPP_16_color::c2#2 = tile_8_x_8_4BPP_16_color::c2#1 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@3#0] -- register_copy 
    // [588] phi tile_8_x_8_4BPP_16_color::column#12 = tile_8_x_8_4BPP_16_color::column#5 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@3#1] -- register_copy 
    // [588] phi tile_8_x_8_4BPP_16_color::tile#14 = tile_8_x_8_4BPP_16_color::tile#22 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@3#2] -- register_copy 
    // tile_8_x_8_4BPP_16_color::@3
  __b3:
    // vera_tile_area(0, tile, column, 5, 6, 6, 0, 0, 0)
    // [589] vera_tile_area::tileindex#16 = tile_8_x_8_4BPP_16_color::tile#14 -- vwuz1=vwuz2 
    lda.z tile_1
    sta.z vera_tile_area.tileindex
    lda.z tile_1+1
    sta.z vera_tile_area.tileindex+1
    // [590] vera_tile_area::x#16 = tile_8_x_8_4BPP_16_color::column#12 -- vbuz1=vbuz2 
    lda.z column_2
    sta.z vera_tile_area.x
    // [591] call vera_tile_area 
    // [1670] phi from tile_8_x_8_4BPP_16_color::@3 to vera_tile_area [phi:tile_8_x_8_4BPP_16_color::@3->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 6 [phi:tile_8_x_8_4BPP_16_color::@3->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #6
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 6 [phi:tile_8_x_8_4BPP_16_color::@3->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#16 [phi:tile_8_x_8_4BPP_16_color::@3->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = 5 [phi:tile_8_x_8_4BPP_16_color::@3->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #5
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#16 [phi:tile_8_x_8_4BPP_16_color::@3->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_4BPP_16_color::@3->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_8_x_8_4BPP_16_color::@19
    // column+=8
    // [592] tile_8_x_8_4BPP_16_color::column#5 = tile_8_x_8_4BPP_16_color::column#12 + 8 -- vbuz1=vbuz1_plus_vbuc1 
    lda #8
    clc
    adc.z column_2
    sta.z column_2
    // tile++;
    // [593] tile_8_x_8_4BPP_16_color::tile#22 = ++ tile_8_x_8_4BPP_16_color::tile#14 -- vwuz1=_inc_vwuz1 
    inc.z tile_1
    bne !+
    inc.z tile_1+1
  !:
    // for(byte c:0..7)
    // [594] tile_8_x_8_4BPP_16_color::c2#1 = ++ tile_8_x_8_4BPP_16_color::c2#2 -- vbuz1=_inc_vbuz1 
    inc.z c2
    // [595] if(tile_8_x_8_4BPP_16_color::c2#1!=8) goto tile_8_x_8_4BPP_16_color::@3 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c2
    bne __b3
    // [596] phi from tile_8_x_8_4BPP_16_color::@19 to tile_8_x_8_4BPP_16_color::@4 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@4]
    // [596] phi tile_8_x_8_4BPP_16_color::c3#2 = 0 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@4#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c3
    // [596] phi tile_8_x_8_4BPP_16_color::column#14 = 1 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@4#1] -- vbuz1=vbuc1 
    lda #1
    sta.z column_3
    // [596] phi tile_8_x_8_4BPP_16_color::tile#16 = tile_8_x_8_4BPP_16_color::tile#22 [phi:tile_8_x_8_4BPP_16_color::@19->tile_8_x_8_4BPP_16_color::@4#2] -- register_copy 
    // [596] phi from tile_8_x_8_4BPP_16_color::@20 to tile_8_x_8_4BPP_16_color::@4 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@4]
    // [596] phi tile_8_x_8_4BPP_16_color::c3#2 = tile_8_x_8_4BPP_16_color::c3#1 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@4#0] -- register_copy 
    // [596] phi tile_8_x_8_4BPP_16_color::column#14 = tile_8_x_8_4BPP_16_color::column#7 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@4#1] -- register_copy 
    // [596] phi tile_8_x_8_4BPP_16_color::tile#16 = tile_8_x_8_4BPP_16_color::tile#6 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@4#2] -- register_copy 
    // tile_8_x_8_4BPP_16_color::@4
  __b4:
    // vera_tile_area(0, tile, column, 12, 6, 6, 0, 0, 0)
    // [597] vera_tile_area::tileindex#17 = tile_8_x_8_4BPP_16_color::tile#16 -- vwuz1=vwuz2 
    lda.z tile_1
    sta.z vera_tile_area.tileindex
    lda.z tile_1+1
    sta.z vera_tile_area.tileindex+1
    // [598] vera_tile_area::x#17 = tile_8_x_8_4BPP_16_color::column#14 -- vbuz1=vbuz2 
    lda.z column_3
    sta.z vera_tile_area.x
    // [599] call vera_tile_area 
    // [1670] phi from tile_8_x_8_4BPP_16_color::@4 to vera_tile_area [phi:tile_8_x_8_4BPP_16_color::@4->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 6 [phi:tile_8_x_8_4BPP_16_color::@4->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #6
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 6 [phi:tile_8_x_8_4BPP_16_color::@4->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#17 [phi:tile_8_x_8_4BPP_16_color::@4->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = $c [phi:tile_8_x_8_4BPP_16_color::@4->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #$c
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#17 [phi:tile_8_x_8_4BPP_16_color::@4->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_4BPP_16_color::@4->vera_tile_area#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // tile_8_x_8_4BPP_16_color::@20
    // column+=8
    // [600] tile_8_x_8_4BPP_16_color::column#7 = tile_8_x_8_4BPP_16_color::column#14 + 8 -- vbuz1=vbuz1_plus_vbuc1 
    lda #8
    clc
    adc.z column_3
    sta.z column_3
    // tile++;
    // [601] tile_8_x_8_4BPP_16_color::tile#6 = ++ tile_8_x_8_4BPP_16_color::tile#16 -- vwuz1=_inc_vwuz1 
    inc.z tile_1
    bne !+
    inc.z tile_1+1
  !:
    // for(byte c:0..7)
    // [602] tile_8_x_8_4BPP_16_color::c3#1 = ++ tile_8_x_8_4BPP_16_color::c3#2 -- vbuz1=_inc_vbuz1 
    inc.z c3
    // [603] if(tile_8_x_8_4BPP_16_color::c3#1!=8) goto tile_8_x_8_4BPP_16_color::@4 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z c3
    bne __b4
    // [604] phi from tile_8_x_8_4BPP_16_color::@20 to tile_8_x_8_4BPP_16_color::@5 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@5]
    // [604] phi tile_8_x_8_4BPP_16_color::r#7 = 0 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@5#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r
    // [604] phi tile_8_x_8_4BPP_16_color::offset#5 = 0 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@5#1] -- vbuz1=vbuc1 
    sta.z offset
    // [604] phi tile_8_x_8_4BPP_16_color::row#5 = $14 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@5#2] -- vbuz1=vbuc1 
    lda #$14
    sta.z row
    // [604] phi tile_8_x_8_4BPP_16_color::tile#23 = 0 [phi:tile_8_x_8_4BPP_16_color::@20->tile_8_x_8_4BPP_16_color::@5#3] -- vwuz1=vbuc1 
    lda #<0
    sta.z tile_2
    sta.z tile_2+1
    // [604] phi from tile_8_x_8_4BPP_16_color::@9 to tile_8_x_8_4BPP_16_color::@5 [phi:tile_8_x_8_4BPP_16_color::@9->tile_8_x_8_4BPP_16_color::@5]
    // [604] phi tile_8_x_8_4BPP_16_color::r#7 = tile_8_x_8_4BPP_16_color::r#1 [phi:tile_8_x_8_4BPP_16_color::@9->tile_8_x_8_4BPP_16_color::@5#0] -- register_copy 
    // [604] phi tile_8_x_8_4BPP_16_color::offset#5 = tile_8_x_8_4BPP_16_color::offset#4 [phi:tile_8_x_8_4BPP_16_color::@9->tile_8_x_8_4BPP_16_color::@5#1] -- register_copy 
    // [604] phi tile_8_x_8_4BPP_16_color::row#5 = tile_8_x_8_4BPP_16_color::row#1 [phi:tile_8_x_8_4BPP_16_color::@9->tile_8_x_8_4BPP_16_color::@5#2] -- register_copy 
    // [604] phi tile_8_x_8_4BPP_16_color::tile#23 = tile_8_x_8_4BPP_16_color::tile#25 [phi:tile_8_x_8_4BPP_16_color::@9->tile_8_x_8_4BPP_16_color::@5#3] -- register_copy 
    // tile_8_x_8_4BPP_16_color::@5
  __b5:
    // [605] phi from tile_8_x_8_4BPP_16_color::@5 to tile_8_x_8_4BPP_16_color::@6 [phi:tile_8_x_8_4BPP_16_color::@5->tile_8_x_8_4BPP_16_color::@6]
    // [605] phi tile_8_x_8_4BPP_16_color::c4#2 = 0 [phi:tile_8_x_8_4BPP_16_color::@5->tile_8_x_8_4BPP_16_color::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c4
    // [605] phi tile_8_x_8_4BPP_16_color::offset#2 = tile_8_x_8_4BPP_16_color::offset#5 [phi:tile_8_x_8_4BPP_16_color::@5->tile_8_x_8_4BPP_16_color::@6#1] -- register_copy 
    // [605] phi tile_8_x_8_4BPP_16_color::column1#2 = 1 [phi:tile_8_x_8_4BPP_16_color::@5->tile_8_x_8_4BPP_16_color::@6#2] -- vbuz1=vbuc1 
    lda #1
    sta.z column1
    // [605] phi tile_8_x_8_4BPP_16_color::tile#18 = tile_8_x_8_4BPP_16_color::tile#23 [phi:tile_8_x_8_4BPP_16_color::@5->tile_8_x_8_4BPP_16_color::@6#3] -- register_copy 
    // [605] phi from tile_8_x_8_4BPP_16_color::@7 to tile_8_x_8_4BPP_16_color::@6 [phi:tile_8_x_8_4BPP_16_color::@7->tile_8_x_8_4BPP_16_color::@6]
    // [605] phi tile_8_x_8_4BPP_16_color::c4#2 = tile_8_x_8_4BPP_16_color::c4#1 [phi:tile_8_x_8_4BPP_16_color::@7->tile_8_x_8_4BPP_16_color::@6#0] -- register_copy 
    // [605] phi tile_8_x_8_4BPP_16_color::offset#2 = tile_8_x_8_4BPP_16_color::offset#4 [phi:tile_8_x_8_4BPP_16_color::@7->tile_8_x_8_4BPP_16_color::@6#1] -- register_copy 
    // [605] phi tile_8_x_8_4BPP_16_color::column1#2 = tile_8_x_8_4BPP_16_color::column1#1 [phi:tile_8_x_8_4BPP_16_color::@7->tile_8_x_8_4BPP_16_color::@6#2] -- register_copy 
    // [605] phi tile_8_x_8_4BPP_16_color::tile#18 = tile_8_x_8_4BPP_16_color::tile#25 [phi:tile_8_x_8_4BPP_16_color::@7->tile_8_x_8_4BPP_16_color::@6#3] -- register_copy 
    // tile_8_x_8_4BPP_16_color::@6
  __b6:
    // vera_tile_area(0, tile, column, row, 2, 2, 0, 0, offset)
    // [606] vera_tile_area::tileindex#18 = tile_8_x_8_4BPP_16_color::tile#18 -- vwuz1=vwuz2 
    lda.z tile_2
    sta.z vera_tile_area.tileindex
    lda.z tile_2+1
    sta.z vera_tile_area.tileindex+1
    // [607] vera_tile_area::x#18 = tile_8_x_8_4BPP_16_color::column1#2 -- vbuz1=vbuz2 
    lda.z column1
    sta.z vera_tile_area.x
    // [608] vera_tile_area::y#18 = tile_8_x_8_4BPP_16_color::row#5 -- vbuz1=vbuz2 
    lda.z row
    sta.z vera_tile_area.y
    // [609] vera_tile_area::offset#19 = tile_8_x_8_4BPP_16_color::offset#2 -- vbuz1=vbuz2 
    lda.z offset
    sta.z vera_tile_area.offset
    // [610] call vera_tile_area 
    // [1670] phi from tile_8_x_8_4BPP_16_color::@6 to vera_tile_area [phi:tile_8_x_8_4BPP_16_color::@6->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 2 [phi:tile_8_x_8_4BPP_16_color::@6->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #2
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 2 [phi:tile_8_x_8_4BPP_16_color::@6->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#18 [phi:tile_8_x_8_4BPP_16_color::@6->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#18 [phi:tile_8_x_8_4BPP_16_color::@6->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#18 [phi:tile_8_x_8_4BPP_16_color::@6->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = vera_tile_area::offset#19 [phi:tile_8_x_8_4BPP_16_color::@6->vera_tile_area#5] -- register_copy 
    jsr vera_tile_area
    // tile_8_x_8_4BPP_16_color::@21
    // column+=2
    // [611] tile_8_x_8_4BPP_16_color::column1#1 = tile_8_x_8_4BPP_16_color::column1#2 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z column1
    clc
    adc #2
    sta.z column1
    // tile++;
    // [612] tile_8_x_8_4BPP_16_color::tile#20 = ++ tile_8_x_8_4BPP_16_color::tile#18 -- vwuz1=_inc_vwuz1 
    inc.z tile_2
    bne !+
    inc.z tile_2+1
  !:
    // c & 0x0f
    // [613] tile_8_x_8_4BPP_16_color::$28 = tile_8_x_8_4BPP_16_color::c4#2 & $f -- vbuaa=vbuz1_band_vbuc1 
    lda #$f
    and.z c4
    // if((c & 0x0f) == 0x0f)
    // [614] if(tile_8_x_8_4BPP_16_color::$28!=$f) goto tile_8_x_8_4BPP_16_color::@7 -- vbuaa_neq_vbuc1_then_la1 
    cmp #$f
    bne __b7
    // tile_8_x_8_4BPP_16_color::@8
    // offset++;
    // [615] tile_8_x_8_4BPP_16_color::offset#1 = ++ tile_8_x_8_4BPP_16_color::offset#2 -- vbuz1=_inc_vbuz1 
    inc.z offset
    // [616] phi from tile_8_x_8_4BPP_16_color::@21 tile_8_x_8_4BPP_16_color::@8 to tile_8_x_8_4BPP_16_color::@7 [phi:tile_8_x_8_4BPP_16_color::@21/tile_8_x_8_4BPP_16_color::@8->tile_8_x_8_4BPP_16_color::@7]
    // [616] phi tile_8_x_8_4BPP_16_color::offset#4 = tile_8_x_8_4BPP_16_color::offset#2 [phi:tile_8_x_8_4BPP_16_color::@21/tile_8_x_8_4BPP_16_color::@8->tile_8_x_8_4BPP_16_color::@7#0] -- register_copy 
    // tile_8_x_8_4BPP_16_color::@7
  __b7:
    // tile &= 0x0f
    // [617] tile_8_x_8_4BPP_16_color::tile#25 = tile_8_x_8_4BPP_16_color::tile#20 & $f -- vwuz1=vwuz1_band_vbuc1 
    lda #$f
    and.z tile_2
    sta.z tile_2
    lda #0
    sta.z tile_2+1
    // for(byte c:0..31)
    // [618] tile_8_x_8_4BPP_16_color::c4#1 = ++ tile_8_x_8_4BPP_16_color::c4#2 -- vbuz1=_inc_vbuz1 
    inc.z c4
    // [619] if(tile_8_x_8_4BPP_16_color::c4#1!=$20) goto tile_8_x_8_4BPP_16_color::@6 -- vbuz1_neq_vbuc1_then_la1 
    lda #$20
    cmp.z c4
    bne __b6
    // tile_8_x_8_4BPP_16_color::@9
    // row += 2
    // [620] tile_8_x_8_4BPP_16_color::row#1 = tile_8_x_8_4BPP_16_color::row#5 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z row
    clc
    adc #2
    sta.z row
    // for(byte r:0..7)
    // [621] tile_8_x_8_4BPP_16_color::r#1 = ++ tile_8_x_8_4BPP_16_color::r#7 -- vbuz1=_inc_vbuz1 
    inc.z r
    // [622] if(tile_8_x_8_4BPP_16_color::r#1!=8) goto tile_8_x_8_4BPP_16_color::@5 -- vbuz1_neq_vbuc1_then_la1 
    lda #8
    cmp.z r
    bne __b5
    // tile_8_x_8_4BPP_16_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [623] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [624] phi from tile_8_x_8_4BPP_16_color::vera_layer_show1 to tile_8_x_8_4BPP_16_color::@13 [phi:tile_8_x_8_4BPP_16_color::vera_layer_show1->tile_8_x_8_4BPP_16_color::@13]
    // tile_8_x_8_4BPP_16_color::@13
    // gotoxy(0,50)
    // [625] call gotoxy 
    // [222] phi from tile_8_x_8_4BPP_16_color::@13 to gotoxy [phi:tile_8_x_8_4BPP_16_color::@13->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:tile_8_x_8_4BPP_16_color::@13->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // [626] phi from tile_8_x_8_4BPP_16_color::@13 to tile_8_x_8_4BPP_16_color::@22 [phi:tile_8_x_8_4BPP_16_color::@13->tile_8_x_8_4BPP_16_color::@22]
    // tile_8_x_8_4BPP_16_color::@22
    // printf("vera in tile mode 8 x 8, color depth 4 bits per pixel.\n")
    // [627] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@22 to cputs [phi:tile_8_x_8_4BPP_16_color::@22->cputs]
    // [267] phi cputs::s#124 = tile_8_x_8_4BPP_16_color::s [phi:tile_8_x_8_4BPP_16_color::@22->cputs#0] -- pbuz1=pbuc1 
    lda #<s
    sta.z cputs.s
    lda #>s
    sta.z cputs.s+1
    jsr cputs
    // [628] phi from tile_8_x_8_4BPP_16_color::@22 to tile_8_x_8_4BPP_16_color::@23 [phi:tile_8_x_8_4BPP_16_color::@22->tile_8_x_8_4BPP_16_color::@23]
    // tile_8_x_8_4BPP_16_color::@23
    // printf("in this mode, tiles are 8 pixels wide and 8 pixels tall.\n")
    // [629] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@23 to cputs [phi:tile_8_x_8_4BPP_16_color::@23->cputs]
    // [267] phi cputs::s#124 = s1 [phi:tile_8_x_8_4BPP_16_color::@23->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [630] phi from tile_8_x_8_4BPP_16_color::@23 to tile_8_x_8_4BPP_16_color::@24 [phi:tile_8_x_8_4BPP_16_color::@23->tile_8_x_8_4BPP_16_color::@24]
    // tile_8_x_8_4BPP_16_color::@24
    // printf("each tile can have a variation of 16 colors.\n")
    // [631] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@24 to cputs [phi:tile_8_x_8_4BPP_16_color::@24->cputs]
    // [267] phi cputs::s#124 = string_0 [phi:tile_8_x_8_4BPP_16_color::@24->cputs#0] -- pbuz1=pbuc1 
    lda #<string_0
    sta.z cputs.s
    lda #>string_0
    sta.z cputs.s+1
    jsr cputs
    // [632] phi from tile_8_x_8_4BPP_16_color::@24 to tile_8_x_8_4BPP_16_color::@25 [phi:tile_8_x_8_4BPP_16_color::@24->tile_8_x_8_4BPP_16_color::@25]
    // tile_8_x_8_4BPP_16_color::@25
    // printf("the vera palette of 256 colors, can be used by setting the palette\n")
    // [633] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@25 to cputs [phi:tile_8_x_8_4BPP_16_color::@25->cputs]
    // [267] phi cputs::s#124 = s3 [phi:tile_8_x_8_4BPP_16_color::@25->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [634] phi from tile_8_x_8_4BPP_16_color::@25 to tile_8_x_8_4BPP_16_color::@26 [phi:tile_8_x_8_4BPP_16_color::@25->tile_8_x_8_4BPP_16_color::@26]
    // tile_8_x_8_4BPP_16_color::@26
    // printf("offset for each tile.\n")
    // [635] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@26 to cputs [phi:tile_8_x_8_4BPP_16_color::@26->cputs]
    // [267] phi cputs::s#124 = s4 [phi:tile_8_x_8_4BPP_16_color::@26->cputs#0] -- pbuz1=pbuc1 
    lda #<s4
    sta.z cputs.s
    lda #>s4
    sta.z cputs.s+1
    jsr cputs
    // [636] phi from tile_8_x_8_4BPP_16_color::@26 to tile_8_x_8_4BPP_16_color::@27 [phi:tile_8_x_8_4BPP_16_color::@26->tile_8_x_8_4BPP_16_color::@27]
    // tile_8_x_8_4BPP_16_color::@27
    // printf("here each column is displaying the same tile, but with different offsets!\n")
    // [637] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@27 to cputs [phi:tile_8_x_8_4BPP_16_color::@27->cputs]
    // [267] phi cputs::s#124 = s5 [phi:tile_8_x_8_4BPP_16_color::@27->cputs#0] -- pbuz1=pbuc1 
    lda #<s5
    sta.z cputs.s
    lda #>s5
    sta.z cputs.s+1
    jsr cputs
    // [638] phi from tile_8_x_8_4BPP_16_color::@27 to tile_8_x_8_4BPP_16_color::@28 [phi:tile_8_x_8_4BPP_16_color::@27->tile_8_x_8_4BPP_16_color::@28]
    // tile_8_x_8_4BPP_16_color::@28
    // printf("each offset aligns to multiples of 16 colors in the palette!.\n")
    // [639] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@28 to cputs [phi:tile_8_x_8_4BPP_16_color::@28->cputs]
    // [267] phi cputs::s#124 = s6 [phi:tile_8_x_8_4BPP_16_color::@28->cputs#0] -- pbuz1=pbuc1 
    lda #<s6
    sta.z cputs.s
    lda #>s6
    sta.z cputs.s+1
    jsr cputs
    // [640] phi from tile_8_x_8_4BPP_16_color::@28 to tile_8_x_8_4BPP_16_color::@29 [phi:tile_8_x_8_4BPP_16_color::@28->tile_8_x_8_4BPP_16_color::@29]
    // tile_8_x_8_4BPP_16_color::@29
    // printf("however, the first color will always be transparent (black).\n")
    // [641] call cputs 
    // [267] phi from tile_8_x_8_4BPP_16_color::@29 to cputs [phi:tile_8_x_8_4BPP_16_color::@29->cputs]
    // [267] phi cputs::s#124 = s7 [phi:tile_8_x_8_4BPP_16_color::@29->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [642] phi from tile_8_x_8_4BPP_16_color::@29 tile_8_x_8_4BPP_16_color::@30 to tile_8_x_8_4BPP_16_color::@10 [phi:tile_8_x_8_4BPP_16_color::@29/tile_8_x_8_4BPP_16_color::@30->tile_8_x_8_4BPP_16_color::@10]
    // tile_8_x_8_4BPP_16_color::@10
  __b10:
    // fgetc()
    // [643] call fgetc 
    jsr fgetc
    // [644] fgetc::return#30 = fgetc::return#1
    // tile_8_x_8_4BPP_16_color::@30
    // [645] tile_8_x_8_4BPP_16_color::$33 = fgetc::return#30
    // while(!fgetc())
    // [646] if(0==tile_8_x_8_4BPP_16_color::$33) goto tile_8_x_8_4BPP_16_color::@10 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b10
    // tile_8_x_8_4BPP_16_color::@return
    // }
    // [647] return 
    rts
  .segment Data
    tiles: .byte 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $11, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $22, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $33, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $44, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $66, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $77, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $88, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $99, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $bb, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $cc, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $dd, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ee, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff
    s: .text @"vera in tile mode 8 x 8, color depth 4 bits per pixel.\n"
    .byte 0
}
.segment Code
  // tile_16_x_16_2BPP_4_color
tile_16_x_16_2BPP_4_color: {
    .label column = $21
    .label offset = $22
    .label c = $23
    .label tile = $be
    .label row = $1f
    .label r = $20
    // vera_layer_mode_tile(0, 0x04000, 0x14000, 128, 128, 16, 16, 2)
    // [649] call vera_layer_mode_tile 
    // [1513] phi from tile_16_x_16_2BPP_4_color to vera_layer_mode_tile [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = $10 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #$10
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = $10 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $14000 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $4000 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$4000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$4000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $80 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapheight
    lda #>$80
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 0 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 2 [phi:tile_16_x_16_2BPP_4_color->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #2
    jsr vera_layer_mode_tile
    // tile_16_x_16_2BPP_4_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [650] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [651] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [652] phi from tile_16_x_16_2BPP_4_color::vera_display_set_scale_none1 to tile_16_x_16_2BPP_4_color::@5 [phi:tile_16_x_16_2BPP_4_color::vera_display_set_scale_none1->tile_16_x_16_2BPP_4_color::@5]
    // tile_16_x_16_2BPP_4_color::@5
    // vera_layer_mode_text( 1, 0x00000, 0x0F800, 128, 128, 8, 8, 256 )
    // [653] call vera_layer_mode_text 
    // [153] phi from tile_16_x_16_2BPP_4_color::@5 to vera_layer_mode_text [phi:tile_16_x_16_2BPP_4_color::@5->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $100 [phi:tile_16_x_16_2BPP_4_color::@5->vera_layer_mode_text#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z vera_layer_mode_text.color_mode
    lda #>$100
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:tile_16_x_16_2BPP_4_color::@5->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:tile_16_x_16_2BPP_4_color::@5->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // [654] phi from tile_16_x_16_2BPP_4_color::@5 to tile_16_x_16_2BPP_4_color::@8 [phi:tile_16_x_16_2BPP_4_color::@5->tile_16_x_16_2BPP_4_color::@8]
    // tile_16_x_16_2BPP_4_color::@8
    // screenlayer(1)
    // [655] call screenlayer 
    jsr screenlayer
    // tile_16_x_16_2BPP_4_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [656] vera_layer_set_textcolor::layer#9 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [657] call vera_layer_set_textcolor 
    // [211] phi from tile_16_x_16_2BPP_4_color::textcolor1 to vera_layer_set_textcolor [phi:tile_16_x_16_2BPP_4_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:tile_16_x_16_2BPP_4_color::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#9 [phi:tile_16_x_16_2BPP_4_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // tile_16_x_16_2BPP_4_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [658] vera_layer_set_backcolor::layer#9 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [659] call vera_layer_set_backcolor 
    // [214] phi from tile_16_x_16_2BPP_4_color::bgcolor1 to vera_layer_set_backcolor [phi:tile_16_x_16_2BPP_4_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:tile_16_x_16_2BPP_4_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#9 [phi:tile_16_x_16_2BPP_4_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [660] phi from tile_16_x_16_2BPP_4_color::bgcolor1 to tile_16_x_16_2BPP_4_color::@6 [phi:tile_16_x_16_2BPP_4_color::bgcolor1->tile_16_x_16_2BPP_4_color::@6]
    // tile_16_x_16_2BPP_4_color::@6
    // clrscr()
    // [661] call clrscr 
    jsr clrscr
    // [662] phi from tile_16_x_16_2BPP_4_color::@6 to tile_16_x_16_2BPP_4_color::@9 [phi:tile_16_x_16_2BPP_4_color::@6->tile_16_x_16_2BPP_4_color::@9]
    // tile_16_x_16_2BPP_4_color::@9
    // memcpy_to_vram(1, 0x4000, tiles, 256)
    // [663] call memcpy_to_vram 
    // [1655] phi from tile_16_x_16_2BPP_4_color::@9 to memcpy_to_vram [phi:tile_16_x_16_2BPP_4_color::@9->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $100 [phi:tile_16_x_16_2BPP_4_color::@9->memcpy_to_vram#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z memcpy_to_vram.num
    lda #>$100
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_16_x_16_2BPP_4_color::tiles [phi:tile_16_x_16_2BPP_4_color::@9->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 1 [phi:tile_16_x_16_2BPP_4_color::@9->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #1
    // [1655] phi memcpy_to_vram::vdest#8 = (void*) 16384 [phi:tile_16_x_16_2BPP_4_color::@9->memcpy_to_vram#3] -- pvoz1=pvoc1 
    lda #<$4000
    sta.z memcpy_to_vram.vdest
    lda #>$4000
    sta.z memcpy_to_vram.vdest+1
    jsr memcpy_to_vram
    // [664] phi from tile_16_x_16_2BPP_4_color::@9 to tile_16_x_16_2BPP_4_color::@10 [phi:tile_16_x_16_2BPP_4_color::@9->tile_16_x_16_2BPP_4_color::@10]
    // tile_16_x_16_2BPP_4_color::@10
    // vera_tile_area(0, 0, 0, 0, 40, 30, 0, 0, 0)
    // [665] call vera_tile_area 
  //vera_tile_area(byte layer, word tileindex, byte x, byte y, byte w, byte h, byte hflip, byte vflip, byte offset)
    // [1670] phi from tile_16_x_16_2BPP_4_color::@10 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@10->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $28 [phi:tile_16_x_16_2BPP_4_color::@10->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$28
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $1e [phi:tile_16_x_16_2BPP_4_color::@10->vera_tile_area#1] -- vbuz1=vbuc1 
    lda #$1e
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 0 [phi:tile_16_x_16_2BPP_4_color::@10->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 0 [phi:tile_16_x_16_2BPP_4_color::@10->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_16_x_16_2BPP_4_color::@10->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@10->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [666] phi from tile_16_x_16_2BPP_4_color::@10 to tile_16_x_16_2BPP_4_color::@11 [phi:tile_16_x_16_2BPP_4_color::@10->tile_16_x_16_2BPP_4_color::@11]
    // tile_16_x_16_2BPP_4_color::@11
    // vera_tile_area(0, 0, 4, 2, 1, 1, 0, 0, 0)
    // [667] call vera_tile_area 
  // Draw 4 squares with each tile, starting from row 4, width 1, height 1, separated by 2 characters.
    // [1670] phi from tile_16_x_16_2BPP_4_color::@11 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@11->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_2BPP_4_color::@11->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_2BPP_4_color::@11->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 4 [phi:tile_16_x_16_2BPP_4_color::@11->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 2 [phi:tile_16_x_16_2BPP_4_color::@11->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #2
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_16_x_16_2BPP_4_color::@11->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<0
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@11->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [668] phi from tile_16_x_16_2BPP_4_color::@11 to tile_16_x_16_2BPP_4_color::@12 [phi:tile_16_x_16_2BPP_4_color::@11->tile_16_x_16_2BPP_4_color::@12]
    // tile_16_x_16_2BPP_4_color::@12
    // vera_tile_area(0, 1, 10, 2, 1, 1, 0, 0, 0)
    // [669] call vera_tile_area 
    // [1670] phi from tile_16_x_16_2BPP_4_color::@12 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@12->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_2BPP_4_color::@12->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_2BPP_4_color::@12->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $a [phi:tile_16_x_16_2BPP_4_color::@12->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$a
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 2 [phi:tile_16_x_16_2BPP_4_color::@12->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #2
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 1 [phi:tile_16_x_16_2BPP_4_color::@12->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<1
    sta.z vera_tile_area.tileindex
    lda #>1
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@12->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [670] phi from tile_16_x_16_2BPP_4_color::@12 to tile_16_x_16_2BPP_4_color::@13 [phi:tile_16_x_16_2BPP_4_color::@12->tile_16_x_16_2BPP_4_color::@13]
    // tile_16_x_16_2BPP_4_color::@13
    // vera_tile_area(0, 2, 16, 2, 1, 1, 0, 0, 0)
    // [671] call vera_tile_area 
    // [1670] phi from tile_16_x_16_2BPP_4_color::@13 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@13->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_2BPP_4_color::@13->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_2BPP_4_color::@13->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $10 [phi:tile_16_x_16_2BPP_4_color::@13->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$10
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 2 [phi:tile_16_x_16_2BPP_4_color::@13->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #2
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 2 [phi:tile_16_x_16_2BPP_4_color::@13->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    lda #>2
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@13->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [672] phi from tile_16_x_16_2BPP_4_color::@13 to tile_16_x_16_2BPP_4_color::@14 [phi:tile_16_x_16_2BPP_4_color::@13->tile_16_x_16_2BPP_4_color::@14]
    // tile_16_x_16_2BPP_4_color::@14
    // vera_tile_area(0, 3, 22, 2, 1, 1, 0, 0, 0)
    // [673] call vera_tile_area 
    // [1670] phi from tile_16_x_16_2BPP_4_color::@14 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@14->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_2BPP_4_color::@14->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_2BPP_4_color::@14->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $16 [phi:tile_16_x_16_2BPP_4_color::@14->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$16
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 2 [phi:tile_16_x_16_2BPP_4_color::@14->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #2
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 3 [phi:tile_16_x_16_2BPP_4_color::@14->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<3
    sta.z vera_tile_area.tileindex
    lda #>3
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@14->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [674] phi from tile_16_x_16_2BPP_4_color::@14 to tile_16_x_16_2BPP_4_color::@15 [phi:tile_16_x_16_2BPP_4_color::@14->tile_16_x_16_2BPP_4_color::@15]
    // tile_16_x_16_2BPP_4_color::@15
    // vera_tile_area(0, 0, 4, 4, 4, 4, 0, 0, 0)
    // [675] call vera_tile_area 
  // Draw 4 squares with each tile, starting from row 6, width 4, height 4, separated by 2 characters.
    // [1670] phi from tile_16_x_16_2BPP_4_color::@15 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@15->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 4 [phi:tile_16_x_16_2BPP_4_color::@15->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 4 [phi:tile_16_x_16_2BPP_4_color::@15->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 4 [phi:tile_16_x_16_2BPP_4_color::@15->vera_tile_area#2] -- vbuz1=vbuc1 
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_16_x_16_2BPP_4_color::@15->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_16_x_16_2BPP_4_color::@15->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<0
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@15->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [676] phi from tile_16_x_16_2BPP_4_color::@15 to tile_16_x_16_2BPP_4_color::@16 [phi:tile_16_x_16_2BPP_4_color::@15->tile_16_x_16_2BPP_4_color::@16]
    // tile_16_x_16_2BPP_4_color::@16
    // vera_tile_area(0, 1, 10, 4, 4, 4, 0, 0, 0)
    // [677] call vera_tile_area 
    // [1670] phi from tile_16_x_16_2BPP_4_color::@16 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@16->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 4 [phi:tile_16_x_16_2BPP_4_color::@16->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 4 [phi:tile_16_x_16_2BPP_4_color::@16->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $a [phi:tile_16_x_16_2BPP_4_color::@16->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$a
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_16_x_16_2BPP_4_color::@16->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 1 [phi:tile_16_x_16_2BPP_4_color::@16->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<1
    sta.z vera_tile_area.tileindex
    lda #>1
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@16->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [678] phi from tile_16_x_16_2BPP_4_color::@16 to tile_16_x_16_2BPP_4_color::@17 [phi:tile_16_x_16_2BPP_4_color::@16->tile_16_x_16_2BPP_4_color::@17]
    // tile_16_x_16_2BPP_4_color::@17
    // vera_tile_area(0, 2, 16, 4, 4, 4, 0, 0, 0)
    // [679] call vera_tile_area 
    // [1670] phi from tile_16_x_16_2BPP_4_color::@17 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@17->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 4 [phi:tile_16_x_16_2BPP_4_color::@17->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 4 [phi:tile_16_x_16_2BPP_4_color::@17->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $10 [phi:tile_16_x_16_2BPP_4_color::@17->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$10
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_16_x_16_2BPP_4_color::@17->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 2 [phi:tile_16_x_16_2BPP_4_color::@17->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<2
    sta.z vera_tile_area.tileindex
    lda #>2
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@17->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [680] phi from tile_16_x_16_2BPP_4_color::@17 to tile_16_x_16_2BPP_4_color::@18 [phi:tile_16_x_16_2BPP_4_color::@17->tile_16_x_16_2BPP_4_color::@18]
    // tile_16_x_16_2BPP_4_color::@18
    // vera_tile_area(0, 3, 22, 4, 4, 4, 0, 0, 0)
    // [681] call vera_tile_area 
    // [1670] phi from tile_16_x_16_2BPP_4_color::@18 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@18->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 4 [phi:tile_16_x_16_2BPP_4_color::@18->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 4 [phi:tile_16_x_16_2BPP_4_color::@18->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $16 [phi:tile_16_x_16_2BPP_4_color::@18->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$16
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_16_x_16_2BPP_4_color::@18->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 3 [phi:tile_16_x_16_2BPP_4_color::@18->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<3
    sta.z vera_tile_area.tileindex
    lda #>3
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_16_x_16_2BPP_4_color::@18->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [682] phi from tile_16_x_16_2BPP_4_color::@18 to tile_16_x_16_2BPP_4_color::@1 [phi:tile_16_x_16_2BPP_4_color::@18->tile_16_x_16_2BPP_4_color::@1]
    // [682] phi tile_16_x_16_2BPP_4_color::r#5 = 0 [phi:tile_16_x_16_2BPP_4_color::@18->tile_16_x_16_2BPP_4_color::@1#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r
    // [682] phi tile_16_x_16_2BPP_4_color::offset#4 = 0 [phi:tile_16_x_16_2BPP_4_color::@18->tile_16_x_16_2BPP_4_color::@1#1] -- vbuz1=vbuc1 
    sta.z offset
    // [682] phi tile_16_x_16_2BPP_4_color::row#4 = $a [phi:tile_16_x_16_2BPP_4_color::@18->tile_16_x_16_2BPP_4_color::@1#2] -- vbuz1=vbuc1 
    lda #$a
    sta.z row
    // [682] phi tile_16_x_16_2BPP_4_color::tile#5 = 0 [phi:tile_16_x_16_2BPP_4_color::@18->tile_16_x_16_2BPP_4_color::@1#3] -- vwuz1=vwuc1 
    lda #<0
    sta.z tile
    sta.z tile+1
    // [682] phi from tile_16_x_16_2BPP_4_color::@3 to tile_16_x_16_2BPP_4_color::@1 [phi:tile_16_x_16_2BPP_4_color::@3->tile_16_x_16_2BPP_4_color::@1]
    // [682] phi tile_16_x_16_2BPP_4_color::r#5 = tile_16_x_16_2BPP_4_color::r#1 [phi:tile_16_x_16_2BPP_4_color::@3->tile_16_x_16_2BPP_4_color::@1#0] -- register_copy 
    // [682] phi tile_16_x_16_2BPP_4_color::offset#4 = tile_16_x_16_2BPP_4_color::offset#1 [phi:tile_16_x_16_2BPP_4_color::@3->tile_16_x_16_2BPP_4_color::@1#1] -- register_copy 
    // [682] phi tile_16_x_16_2BPP_4_color::row#4 = tile_16_x_16_2BPP_4_color::row#1 [phi:tile_16_x_16_2BPP_4_color::@3->tile_16_x_16_2BPP_4_color::@1#2] -- register_copy 
    // [682] phi tile_16_x_16_2BPP_4_color::tile#5 = tile_16_x_16_2BPP_4_color::tile#2 [phi:tile_16_x_16_2BPP_4_color::@3->tile_16_x_16_2BPP_4_color::@1#3] -- register_copy 
    // tile_16_x_16_2BPP_4_color::@1
  __b1:
    // [683] phi from tile_16_x_16_2BPP_4_color::@1 to tile_16_x_16_2BPP_4_color::@2 [phi:tile_16_x_16_2BPP_4_color::@1->tile_16_x_16_2BPP_4_color::@2]
    // [683] phi tile_16_x_16_2BPP_4_color::c#2 = 0 [phi:tile_16_x_16_2BPP_4_color::@1->tile_16_x_16_2BPP_4_color::@2#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [683] phi tile_16_x_16_2BPP_4_color::offset#2 = tile_16_x_16_2BPP_4_color::offset#4 [phi:tile_16_x_16_2BPP_4_color::@1->tile_16_x_16_2BPP_4_color::@2#1] -- register_copy 
    // [683] phi tile_16_x_16_2BPP_4_color::column#2 = 4 [phi:tile_16_x_16_2BPP_4_color::@1->tile_16_x_16_2BPP_4_color::@2#2] -- vbuz1=vbuc1 
    lda #4
    sta.z column
    // [683] phi from tile_16_x_16_2BPP_4_color::@19 to tile_16_x_16_2BPP_4_color::@2 [phi:tile_16_x_16_2BPP_4_color::@19->tile_16_x_16_2BPP_4_color::@2]
    // [683] phi tile_16_x_16_2BPP_4_color::c#2 = tile_16_x_16_2BPP_4_color::c#1 [phi:tile_16_x_16_2BPP_4_color::@19->tile_16_x_16_2BPP_4_color::@2#0] -- register_copy 
    // [683] phi tile_16_x_16_2BPP_4_color::offset#2 = tile_16_x_16_2BPP_4_color::offset#1 [phi:tile_16_x_16_2BPP_4_color::@19->tile_16_x_16_2BPP_4_color::@2#1] -- register_copy 
    // [683] phi tile_16_x_16_2BPP_4_color::column#2 = tile_16_x_16_2BPP_4_color::column#1 [phi:tile_16_x_16_2BPP_4_color::@19->tile_16_x_16_2BPP_4_color::@2#2] -- register_copy 
    // tile_16_x_16_2BPP_4_color::@2
  __b2:
    // vera_tile_area(0, tile, column, row, 1, 1, 0, 0, offset)
    // [684] vera_tile_area::tileindex#28 = tile_16_x_16_2BPP_4_color::tile#5 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [685] vera_tile_area::x#28 = tile_16_x_16_2BPP_4_color::column#2 -- vbuz1=vbuz2 
    lda.z column
    sta.z vera_tile_area.x
    // [686] vera_tile_area::y#28 = tile_16_x_16_2BPP_4_color::row#4 -- vbuz1=vbuz2 
    lda.z row
    sta.z vera_tile_area.y
    // [687] vera_tile_area::offset#29 = tile_16_x_16_2BPP_4_color::offset#2 -- vbuz1=vbuz2 
    lda.z offset
    sta.z vera_tile_area.offset
    // [688] call vera_tile_area 
    // [1670] phi from tile_16_x_16_2BPP_4_color::@2 to vera_tile_area [phi:tile_16_x_16_2BPP_4_color::@2->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 1 [phi:tile_16_x_16_2BPP_4_color::@2->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 1 [phi:tile_16_x_16_2BPP_4_color::@2->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#28 [phi:tile_16_x_16_2BPP_4_color::@2->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#28 [phi:tile_16_x_16_2BPP_4_color::@2->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#28 [phi:tile_16_x_16_2BPP_4_color::@2->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = vera_tile_area::offset#29 [phi:tile_16_x_16_2BPP_4_color::@2->vera_tile_area#5] -- register_copy 
    jsr vera_tile_area
    // tile_16_x_16_2BPP_4_color::@19
    // column+=2
    // [689] tile_16_x_16_2BPP_4_color::column#1 = tile_16_x_16_2BPP_4_color::column#2 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z column
    clc
    adc #2
    sta.z column
    // offset++;
    // [690] tile_16_x_16_2BPP_4_color::offset#1 = ++ tile_16_x_16_2BPP_4_color::offset#2 -- vbuz1=_inc_vbuz1 
    inc.z offset
    // for(byte c:0..16)
    // [691] tile_16_x_16_2BPP_4_color::c#1 = ++ tile_16_x_16_2BPP_4_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [692] if(tile_16_x_16_2BPP_4_color::c#1!=$11) goto tile_16_x_16_2BPP_4_color::@2 -- vbuz1_neq_vbuc1_then_la1 
    lda #$11
    cmp.z c
    bne __b2
    // tile_16_x_16_2BPP_4_color::@3
    // tile++;
    // [693] tile_16_x_16_2BPP_4_color::tile#1 = ++ tile_16_x_16_2BPP_4_color::tile#5 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // tile &= 0x3
    // [694] tile_16_x_16_2BPP_4_color::tile#2 = tile_16_x_16_2BPP_4_color::tile#1 & 3 -- vwuz1=vwuz1_band_vbuc1 
    lda #3
    and.z tile
    sta.z tile
    lda #0
    sta.z tile+1
    // row += 2
    // [695] tile_16_x_16_2BPP_4_color::row#1 = tile_16_x_16_2BPP_4_color::row#4 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z row
    clc
    adc #2
    sta.z row
    // for(byte r:0..3)
    // [696] tile_16_x_16_2BPP_4_color::r#1 = ++ tile_16_x_16_2BPP_4_color::r#5 -- vbuz1=_inc_vbuz1 
    inc.z r
    // [697] if(tile_16_x_16_2BPP_4_color::r#1!=4) goto tile_16_x_16_2BPP_4_color::@1 -- vbuz1_neq_vbuc1_then_la1 
    lda #4
    cmp.z r
    bne __b1
    // tile_16_x_16_2BPP_4_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [698] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [699] phi from tile_16_x_16_2BPP_4_color::vera_layer_show1 to tile_16_x_16_2BPP_4_color::@7 [phi:tile_16_x_16_2BPP_4_color::vera_layer_show1->tile_16_x_16_2BPP_4_color::@7]
    // tile_16_x_16_2BPP_4_color::@7
    // gotoxy(0,50)
    // [700] call gotoxy 
    // [222] phi from tile_16_x_16_2BPP_4_color::@7 to gotoxy [phi:tile_16_x_16_2BPP_4_color::@7->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:tile_16_x_16_2BPP_4_color::@7->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // [701] phi from tile_16_x_16_2BPP_4_color::@7 to tile_16_x_16_2BPP_4_color::@20 [phi:tile_16_x_16_2BPP_4_color::@7->tile_16_x_16_2BPP_4_color::@20]
    // tile_16_x_16_2BPP_4_color::@20
    // printf("vera in tile mode 8 x 8, color depth 2 bits per pixel.\n")
    // [702] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@20 to cputs [phi:tile_16_x_16_2BPP_4_color::@20->cputs]
    // [267] phi cputs::s#124 = string_1 [phi:tile_16_x_16_2BPP_4_color::@20->cputs#0] -- pbuz1=pbuc1 
    lda #<string_1
    sta.z cputs.s
    lda #>string_1
    sta.z cputs.s+1
    jsr cputs
    // [703] phi from tile_16_x_16_2BPP_4_color::@20 to tile_16_x_16_2BPP_4_color::@21 [phi:tile_16_x_16_2BPP_4_color::@20->tile_16_x_16_2BPP_4_color::@21]
    // tile_16_x_16_2BPP_4_color::@21
    // printf("in this mode, tiles are 8 pixels wide and 8 pixels tall.\n")
    // [704] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@21 to cputs [phi:tile_16_x_16_2BPP_4_color::@21->cputs]
    // [267] phi cputs::s#124 = s1 [phi:tile_16_x_16_2BPP_4_color::@21->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [705] phi from tile_16_x_16_2BPP_4_color::@21 to tile_16_x_16_2BPP_4_color::@22 [phi:tile_16_x_16_2BPP_4_color::@21->tile_16_x_16_2BPP_4_color::@22]
    // tile_16_x_16_2BPP_4_color::@22
    // printf("each tile can have a variation of 4 colors.\n")
    // [706] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@22 to cputs [phi:tile_16_x_16_2BPP_4_color::@22->cputs]
    // [267] phi cputs::s#124 = string_2 [phi:tile_16_x_16_2BPP_4_color::@22->cputs#0] -- pbuz1=pbuc1 
    lda #<string_2
    sta.z cputs.s
    lda #>string_2
    sta.z cputs.s+1
    jsr cputs
    // [707] phi from tile_16_x_16_2BPP_4_color::@22 to tile_16_x_16_2BPP_4_color::@23 [phi:tile_16_x_16_2BPP_4_color::@22->tile_16_x_16_2BPP_4_color::@23]
    // tile_16_x_16_2BPP_4_color::@23
    // printf("the vera palette of 256 colors, can be used by setting the palette\n")
    // [708] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@23 to cputs [phi:tile_16_x_16_2BPP_4_color::@23->cputs]
    // [267] phi cputs::s#124 = s3 [phi:tile_16_x_16_2BPP_4_color::@23->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [709] phi from tile_16_x_16_2BPP_4_color::@23 to tile_16_x_16_2BPP_4_color::@24 [phi:tile_16_x_16_2BPP_4_color::@23->tile_16_x_16_2BPP_4_color::@24]
    // tile_16_x_16_2BPP_4_color::@24
    // printf("offset for each tile.\n")
    // [710] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@24 to cputs [phi:tile_16_x_16_2BPP_4_color::@24->cputs]
    // [267] phi cputs::s#124 = s4 [phi:tile_16_x_16_2BPP_4_color::@24->cputs#0] -- pbuz1=pbuc1 
    lda #<s4
    sta.z cputs.s
    lda #>s4
    sta.z cputs.s+1
    jsr cputs
    // [711] phi from tile_16_x_16_2BPP_4_color::@24 to tile_16_x_16_2BPP_4_color::@25 [phi:tile_16_x_16_2BPP_4_color::@24->tile_16_x_16_2BPP_4_color::@25]
    // tile_16_x_16_2BPP_4_color::@25
    // printf("here each column is displaying the same tile, but with different offsets!\n")
    // [712] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@25 to cputs [phi:tile_16_x_16_2BPP_4_color::@25->cputs]
    // [267] phi cputs::s#124 = s5 [phi:tile_16_x_16_2BPP_4_color::@25->cputs#0] -- pbuz1=pbuc1 
    lda #<s5
    sta.z cputs.s
    lda #>s5
    sta.z cputs.s+1
    jsr cputs
    // [713] phi from tile_16_x_16_2BPP_4_color::@25 to tile_16_x_16_2BPP_4_color::@26 [phi:tile_16_x_16_2BPP_4_color::@25->tile_16_x_16_2BPP_4_color::@26]
    // tile_16_x_16_2BPP_4_color::@26
    // printf("each offset aligns to multiples of 16 colors, and only the first 4 colors\n")
    // [714] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@26 to cputs [phi:tile_16_x_16_2BPP_4_color::@26->cputs]
    // [267] phi cputs::s#124 = string_3 [phi:tile_16_x_16_2BPP_4_color::@26->cputs#0] -- pbuz1=pbuc1 
    lda #<string_3
    sta.z cputs.s
    lda #>string_3
    sta.z cputs.s+1
    jsr cputs
    // [715] phi from tile_16_x_16_2BPP_4_color::@26 to tile_16_x_16_2BPP_4_color::@27 [phi:tile_16_x_16_2BPP_4_color::@26->tile_16_x_16_2BPP_4_color::@27]
    // tile_16_x_16_2BPP_4_color::@27
    // printf("can be used per offset!\n")
    // [716] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@27 to cputs [phi:tile_16_x_16_2BPP_4_color::@27->cputs]
    // [267] phi cputs::s#124 = string_4 [phi:tile_16_x_16_2BPP_4_color::@27->cputs#0] -- pbuz1=pbuc1 
    lda #<string_4
    sta.z cputs.s
    lda #>string_4
    sta.z cputs.s+1
    jsr cputs
    // [717] phi from tile_16_x_16_2BPP_4_color::@27 to tile_16_x_16_2BPP_4_color::@28 [phi:tile_16_x_16_2BPP_4_color::@27->tile_16_x_16_2BPP_4_color::@28]
    // tile_16_x_16_2BPP_4_color::@28
    // printf("however, the first color will always be transparent (black).\n")
    // [718] call cputs 
    // [267] phi from tile_16_x_16_2BPP_4_color::@28 to cputs [phi:tile_16_x_16_2BPP_4_color::@28->cputs]
    // [267] phi cputs::s#124 = s7 [phi:tile_16_x_16_2BPP_4_color::@28->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [719] phi from tile_16_x_16_2BPP_4_color::@28 tile_16_x_16_2BPP_4_color::@29 to tile_16_x_16_2BPP_4_color::@4 [phi:tile_16_x_16_2BPP_4_color::@28/tile_16_x_16_2BPP_4_color::@29->tile_16_x_16_2BPP_4_color::@4]
    // tile_16_x_16_2BPP_4_color::@4
  __b4:
    // fgetc()
    // [720] call fgetc 
    jsr fgetc
    // [721] fgetc::return#31 = fgetc::return#1
    // tile_16_x_16_2BPP_4_color::@29
    // [722] tile_16_x_16_2BPP_4_color::$31 = fgetc::return#31
    // while(!fgetc())
    // [723] if(0==tile_16_x_16_2BPP_4_color::$31) goto tile_16_x_16_2BPP_4_color::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // tile_16_x_16_2BPP_4_color::@return
    // }
    // [724] return 
    rts
  .segment Data
    tiles: .byte 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff
}
.segment Code
  // tile_8_x_8_2BPP_4_color
tile_8_x_8_2BPP_4_color: {
    .label column = $26
    .label offset = $27
    .label c = $28
    .label tile = $57
    .label row = $24
    .label r = $25
    // vera_layer_mode_tile(0, 0x04000, 0x14000, 128, 128, 8, 8, 2)
    // [726] call vera_layer_mode_tile 
    // [1513] phi from tile_8_x_8_2BPP_4_color to vera_layer_mode_tile [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $14000 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $4000 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$4000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$4000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$4000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $80 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapheight
    lda #>$80
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 0 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 2 [phi:tile_8_x_8_2BPP_4_color->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #2
    jsr vera_layer_mode_tile
    // tile_8_x_8_2BPP_4_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [727] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [728] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [729] phi from tile_8_x_8_2BPP_4_color::vera_display_set_scale_none1 to tile_8_x_8_2BPP_4_color::@5 [phi:tile_8_x_8_2BPP_4_color::vera_display_set_scale_none1->tile_8_x_8_2BPP_4_color::@5]
    // tile_8_x_8_2BPP_4_color::@5
    // vera_layer_mode_text( 1, 0x00000, 0x0F800, 128, 128, 8, 8, 256 )
    // [730] call vera_layer_mode_text 
    // [153] phi from tile_8_x_8_2BPP_4_color::@5 to vera_layer_mode_text [phi:tile_8_x_8_2BPP_4_color::@5->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $100 [phi:tile_8_x_8_2BPP_4_color::@5->vera_layer_mode_text#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z vera_layer_mode_text.color_mode
    lda #>$100
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:tile_8_x_8_2BPP_4_color::@5->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:tile_8_x_8_2BPP_4_color::@5->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // [731] phi from tile_8_x_8_2BPP_4_color::@5 to tile_8_x_8_2BPP_4_color::@8 [phi:tile_8_x_8_2BPP_4_color::@5->tile_8_x_8_2BPP_4_color::@8]
    // tile_8_x_8_2BPP_4_color::@8
    // screenlayer(1)
    // [732] call screenlayer 
    jsr screenlayer
    // tile_8_x_8_2BPP_4_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [733] vera_layer_set_textcolor::layer#10 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [734] call vera_layer_set_textcolor 
    // [211] phi from tile_8_x_8_2BPP_4_color::textcolor1 to vera_layer_set_textcolor [phi:tile_8_x_8_2BPP_4_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:tile_8_x_8_2BPP_4_color::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#10 [phi:tile_8_x_8_2BPP_4_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // tile_8_x_8_2BPP_4_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [735] vera_layer_set_backcolor::layer#10 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [736] call vera_layer_set_backcolor 
    // [214] phi from tile_8_x_8_2BPP_4_color::bgcolor1 to vera_layer_set_backcolor [phi:tile_8_x_8_2BPP_4_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:tile_8_x_8_2BPP_4_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#10 [phi:tile_8_x_8_2BPP_4_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [737] phi from tile_8_x_8_2BPP_4_color::bgcolor1 to tile_8_x_8_2BPP_4_color::@6 [phi:tile_8_x_8_2BPP_4_color::bgcolor1->tile_8_x_8_2BPP_4_color::@6]
    // tile_8_x_8_2BPP_4_color::@6
    // clrscr()
    // [738] call clrscr 
    jsr clrscr
    // [739] phi from tile_8_x_8_2BPP_4_color::@6 to tile_8_x_8_2BPP_4_color::@9 [phi:tile_8_x_8_2BPP_4_color::@6->tile_8_x_8_2BPP_4_color::@9]
    // tile_8_x_8_2BPP_4_color::@9
    // memcpy_to_vram(1, 0x4000, tiles, 64)
    // [740] call memcpy_to_vram 
    // [1655] phi from tile_8_x_8_2BPP_4_color::@9 to memcpy_to_vram [phi:tile_8_x_8_2BPP_4_color::@9->memcpy_to_vram]
    // [1655] phi memcpy_to_vram::num#8 = $40 [phi:tile_8_x_8_2BPP_4_color::@9->memcpy_to_vram#0] -- vwuz1=vbuc1 
    lda #<$40
    sta.z memcpy_to_vram.num
    lda #>$40
    sta.z memcpy_to_vram.num+1
    // [1655] phi memcpy_to_vram::src#8 = (void*)tile_8_x_8_2BPP_4_color::tiles [phi:tile_8_x_8_2BPP_4_color::@9->memcpy_to_vram#1] -- pvoz1=pvoc1 
    lda #<tiles
    sta.z memcpy_to_vram.src
    lda #>tiles
    sta.z memcpy_to_vram.src+1
    // [1655] phi memcpy_to_vram::vbank#8 = 1 [phi:tile_8_x_8_2BPP_4_color::@9->memcpy_to_vram#2] -- vbuxx=vbuc1 
    ldx #1
    // [1655] phi memcpy_to_vram::vdest#8 = (void*) 16384 [phi:tile_8_x_8_2BPP_4_color::@9->memcpy_to_vram#3] -- pvoz1=pvoc1 
    lda #<$4000
    sta.z memcpy_to_vram.vdest
    lda #>$4000
    sta.z memcpy_to_vram.vdest+1
    jsr memcpy_to_vram
    // [741] phi from tile_8_x_8_2BPP_4_color::@9 to tile_8_x_8_2BPP_4_color::@10 [phi:tile_8_x_8_2BPP_4_color::@9->tile_8_x_8_2BPP_4_color::@10]
    // tile_8_x_8_2BPP_4_color::@10
    // vera_tile_area(0, 0, 0, 0, 80, 60, 0, 0, 0)
    // [742] call vera_tile_area 
  //vera_tile_area(byte layer, word tileindex, byte x, byte y, byte w, byte h, byte hflip, byte vflip, byte offset)
    // [1670] phi from tile_8_x_8_2BPP_4_color::@10 to vera_tile_area [phi:tile_8_x_8_2BPP_4_color::@10->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $50 [phi:tile_8_x_8_2BPP_4_color::@10->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$50
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $3c [phi:tile_8_x_8_2BPP_4_color::@10->vera_tile_area#1] -- vbuz1=vbuc1 
    lda #$3c
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 0 [phi:tile_8_x_8_2BPP_4_color::@10->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #0
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 0 [phi:tile_8_x_8_2BPP_4_color::@10->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_8_x_8_2BPP_4_color::@10->vera_tile_area#4] -- vwuz1=vbuc1 
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_2BPP_4_color::@10->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [743] phi from tile_8_x_8_2BPP_4_color::@10 to tile_8_x_8_2BPP_4_color::@11 [phi:tile_8_x_8_2BPP_4_color::@10->tile_8_x_8_2BPP_4_color::@11]
    // tile_8_x_8_2BPP_4_color::@11
    // vera_tile_area(0, 0, 4, 4, 10, 10, 0, 0, 0)
    // [744] call vera_tile_area 
  // Draw 4 squares with each tile, staring from row 2, width 10, height 10, separated by 2 characters.
    // [1670] phi from tile_8_x_8_2BPP_4_color::@11 to vera_tile_area [phi:tile_8_x_8_2BPP_4_color::@11->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $a [phi:tile_8_x_8_2BPP_4_color::@11->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$a
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $a [phi:tile_8_x_8_2BPP_4_color::@11->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = 4 [phi:tile_8_x_8_2BPP_4_color::@11->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_8_x_8_2BPP_4_color::@11->vera_tile_area#3] -- vbuz1=vbuc1 
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 0 [phi:tile_8_x_8_2BPP_4_color::@11->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<0
    sta.z vera_tile_area.tileindex
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_2BPP_4_color::@11->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [745] phi from tile_8_x_8_2BPP_4_color::@11 to tile_8_x_8_2BPP_4_color::@12 [phi:tile_8_x_8_2BPP_4_color::@11->tile_8_x_8_2BPP_4_color::@12]
    // tile_8_x_8_2BPP_4_color::@12
    // vera_tile_area(0, 1, 16, 4, 10, 10, 0, 0, 0)
    // [746] call vera_tile_area 
    // [1670] phi from tile_8_x_8_2BPP_4_color::@12 to vera_tile_area [phi:tile_8_x_8_2BPP_4_color::@12->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $a [phi:tile_8_x_8_2BPP_4_color::@12->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$a
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $a [phi:tile_8_x_8_2BPP_4_color::@12->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $10 [phi:tile_8_x_8_2BPP_4_color::@12->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$10
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_8_x_8_2BPP_4_color::@12->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 1 [phi:tile_8_x_8_2BPP_4_color::@12->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<1
    sta.z vera_tile_area.tileindex
    lda #>1
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_2BPP_4_color::@12->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [747] phi from tile_8_x_8_2BPP_4_color::@12 to tile_8_x_8_2BPP_4_color::@13 [phi:tile_8_x_8_2BPP_4_color::@12->tile_8_x_8_2BPP_4_color::@13]
    // tile_8_x_8_2BPP_4_color::@13
    // vera_tile_area(0, 2, 28, 4, 10, 10, 0, 0, 0)
    // [748] call vera_tile_area 
    // [1670] phi from tile_8_x_8_2BPP_4_color::@13 to vera_tile_area [phi:tile_8_x_8_2BPP_4_color::@13->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $a [phi:tile_8_x_8_2BPP_4_color::@13->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$a
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $a [phi:tile_8_x_8_2BPP_4_color::@13->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $1c [phi:tile_8_x_8_2BPP_4_color::@13->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$1c
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_8_x_8_2BPP_4_color::@13->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 2 [phi:tile_8_x_8_2BPP_4_color::@13->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<2
    sta.z vera_tile_area.tileindex
    lda #>2
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_2BPP_4_color::@13->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [749] phi from tile_8_x_8_2BPP_4_color::@13 to tile_8_x_8_2BPP_4_color::@14 [phi:tile_8_x_8_2BPP_4_color::@13->tile_8_x_8_2BPP_4_color::@14]
    // tile_8_x_8_2BPP_4_color::@14
    // vera_tile_area(0, 3, 40, 4, 10, 10, 0, 0, 0)
    // [750] call vera_tile_area 
    // [1670] phi from tile_8_x_8_2BPP_4_color::@14 to vera_tile_area [phi:tile_8_x_8_2BPP_4_color::@14->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = $a [phi:tile_8_x_8_2BPP_4_color::@14->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #$a
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = $a [phi:tile_8_x_8_2BPP_4_color::@14->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = $28 [phi:tile_8_x_8_2BPP_4_color::@14->vera_tile_area#2] -- vbuz1=vbuc1 
    lda #$28
    sta.z vera_tile_area.x
    // [1670] phi vera_tile_area::y#35 = 4 [phi:tile_8_x_8_2BPP_4_color::@14->vera_tile_area#3] -- vbuz1=vbuc1 
    lda #4
    sta.z vera_tile_area.y
    // [1670] phi vera_tile_area::tileindex#35 = 3 [phi:tile_8_x_8_2BPP_4_color::@14->vera_tile_area#4] -- vwuz1=vbuc1 
    lda #<3
    sta.z vera_tile_area.tileindex
    lda #>3
    sta.z vera_tile_area.tileindex+1
    // [1670] phi vera_tile_area::offset#36 = 0 [phi:tile_8_x_8_2BPP_4_color::@14->vera_tile_area#5] -- vbuz1=vbuc1 
    sta.z vera_tile_area.offset
    jsr vera_tile_area
    // [751] phi from tile_8_x_8_2BPP_4_color::@14 to tile_8_x_8_2BPP_4_color::@1 [phi:tile_8_x_8_2BPP_4_color::@14->tile_8_x_8_2BPP_4_color::@1]
    // [751] phi tile_8_x_8_2BPP_4_color::r#5 = 0 [phi:tile_8_x_8_2BPP_4_color::@14->tile_8_x_8_2BPP_4_color::@1#0] -- vbuz1=vbuc1 
    lda #0
    sta.z r
    // [751] phi tile_8_x_8_2BPP_4_color::offset#4 = 0 [phi:tile_8_x_8_2BPP_4_color::@14->tile_8_x_8_2BPP_4_color::@1#1] -- vbuz1=vbuc1 
    sta.z offset
    // [751] phi tile_8_x_8_2BPP_4_color::row#4 = $16 [phi:tile_8_x_8_2BPP_4_color::@14->tile_8_x_8_2BPP_4_color::@1#2] -- vbuz1=vbuc1 
    lda #$16
    sta.z row
    // [751] phi tile_8_x_8_2BPP_4_color::tile#5 = 0 [phi:tile_8_x_8_2BPP_4_color::@14->tile_8_x_8_2BPP_4_color::@1#3] -- vwuz1=vwuc1 
    lda #<0
    sta.z tile
    sta.z tile+1
    // [751] phi from tile_8_x_8_2BPP_4_color::@3 to tile_8_x_8_2BPP_4_color::@1 [phi:tile_8_x_8_2BPP_4_color::@3->tile_8_x_8_2BPP_4_color::@1]
    // [751] phi tile_8_x_8_2BPP_4_color::r#5 = tile_8_x_8_2BPP_4_color::r#1 [phi:tile_8_x_8_2BPP_4_color::@3->tile_8_x_8_2BPP_4_color::@1#0] -- register_copy 
    // [751] phi tile_8_x_8_2BPP_4_color::offset#4 = tile_8_x_8_2BPP_4_color::offset#1 [phi:tile_8_x_8_2BPP_4_color::@3->tile_8_x_8_2BPP_4_color::@1#1] -- register_copy 
    // [751] phi tile_8_x_8_2BPP_4_color::row#4 = tile_8_x_8_2BPP_4_color::row#1 [phi:tile_8_x_8_2BPP_4_color::@3->tile_8_x_8_2BPP_4_color::@1#2] -- register_copy 
    // [751] phi tile_8_x_8_2BPP_4_color::tile#5 = tile_8_x_8_2BPP_4_color::tile#2 [phi:tile_8_x_8_2BPP_4_color::@3->tile_8_x_8_2BPP_4_color::@1#3] -- register_copy 
    // tile_8_x_8_2BPP_4_color::@1
  __b1:
    // [752] phi from tile_8_x_8_2BPP_4_color::@1 to tile_8_x_8_2BPP_4_color::@2 [phi:tile_8_x_8_2BPP_4_color::@1->tile_8_x_8_2BPP_4_color::@2]
    // [752] phi tile_8_x_8_2BPP_4_color::c#2 = 0 [phi:tile_8_x_8_2BPP_4_color::@1->tile_8_x_8_2BPP_4_color::@2#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [752] phi tile_8_x_8_2BPP_4_color::offset#2 = tile_8_x_8_2BPP_4_color::offset#4 [phi:tile_8_x_8_2BPP_4_color::@1->tile_8_x_8_2BPP_4_color::@2#1] -- register_copy 
    // [752] phi tile_8_x_8_2BPP_4_color::column#2 = 4 [phi:tile_8_x_8_2BPP_4_color::@1->tile_8_x_8_2BPP_4_color::@2#2] -- vbuz1=vbuc1 
    lda #4
    sta.z column
    // [752] phi from tile_8_x_8_2BPP_4_color::@15 to tile_8_x_8_2BPP_4_color::@2 [phi:tile_8_x_8_2BPP_4_color::@15->tile_8_x_8_2BPP_4_color::@2]
    // [752] phi tile_8_x_8_2BPP_4_color::c#2 = tile_8_x_8_2BPP_4_color::c#1 [phi:tile_8_x_8_2BPP_4_color::@15->tile_8_x_8_2BPP_4_color::@2#0] -- register_copy 
    // [752] phi tile_8_x_8_2BPP_4_color::offset#2 = tile_8_x_8_2BPP_4_color::offset#1 [phi:tile_8_x_8_2BPP_4_color::@15->tile_8_x_8_2BPP_4_color::@2#1] -- register_copy 
    // [752] phi tile_8_x_8_2BPP_4_color::column#2 = tile_8_x_8_2BPP_4_color::column#1 [phi:tile_8_x_8_2BPP_4_color::@15->tile_8_x_8_2BPP_4_color::@2#2] -- register_copy 
    // tile_8_x_8_2BPP_4_color::@2
  __b2:
    // vera_tile_area(0, tile, column, row, 3, 3, 0, 0, offset)
    // [753] vera_tile_area::tileindex#34 = tile_8_x_8_2BPP_4_color::tile#5 -- vwuz1=vwuz2 
    lda.z tile
    sta.z vera_tile_area.tileindex
    lda.z tile+1
    sta.z vera_tile_area.tileindex+1
    // [754] vera_tile_area::x#34 = tile_8_x_8_2BPP_4_color::column#2 -- vbuz1=vbuz2 
    lda.z column
    sta.z vera_tile_area.x
    // [755] vera_tile_area::y#34 = tile_8_x_8_2BPP_4_color::row#4 -- vbuz1=vbuz2 
    lda.z row
    sta.z vera_tile_area.y
    // [756] vera_tile_area::offset#35 = tile_8_x_8_2BPP_4_color::offset#2 -- vbuz1=vbuz2 
    lda.z offset
    sta.z vera_tile_area.offset
    // [757] call vera_tile_area 
    // [1670] phi from tile_8_x_8_2BPP_4_color::@2 to vera_tile_area [phi:tile_8_x_8_2BPP_4_color::@2->vera_tile_area]
    // [1670] phi vera_tile_area::w#41 = 3 [phi:tile_8_x_8_2BPP_4_color::@2->vera_tile_area#0] -- vbuz1=vbuc1 
    lda #3
    sta.z vera_tile_area.w
    // [1670] phi vera_tile_area::h#36 = 3 [phi:tile_8_x_8_2BPP_4_color::@2->vera_tile_area#1] -- vbuz1=vbuc1 
    sta.z vera_tile_area.h
    // [1670] phi vera_tile_area::x#35 = vera_tile_area::x#34 [phi:tile_8_x_8_2BPP_4_color::@2->vera_tile_area#2] -- register_copy 
    // [1670] phi vera_tile_area::y#35 = vera_tile_area::y#34 [phi:tile_8_x_8_2BPP_4_color::@2->vera_tile_area#3] -- register_copy 
    // [1670] phi vera_tile_area::tileindex#35 = vera_tile_area::tileindex#34 [phi:tile_8_x_8_2BPP_4_color::@2->vera_tile_area#4] -- register_copy 
    // [1670] phi vera_tile_area::offset#36 = vera_tile_area::offset#35 [phi:tile_8_x_8_2BPP_4_color::@2->vera_tile_area#5] -- register_copy 
    jsr vera_tile_area
    // tile_8_x_8_2BPP_4_color::@15
    // column+=4
    // [758] tile_8_x_8_2BPP_4_color::column#1 = tile_8_x_8_2BPP_4_color::column#2 + 4 -- vbuz1=vbuz1_plus_vbuc1 
    lda #4
    clc
    adc.z column
    sta.z column
    // offset++;
    // [759] tile_8_x_8_2BPP_4_color::offset#1 = ++ tile_8_x_8_2BPP_4_color::offset#2 -- vbuz1=_inc_vbuz1 
    inc.z offset
    // for(byte c:0..15)
    // [760] tile_8_x_8_2BPP_4_color::c#1 = ++ tile_8_x_8_2BPP_4_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [761] if(tile_8_x_8_2BPP_4_color::c#1!=$10) goto tile_8_x_8_2BPP_4_color::@2 -- vbuz1_neq_vbuc1_then_la1 
    lda #$10
    cmp.z c
    bne __b2
    // tile_8_x_8_2BPP_4_color::@3
    // tile++;
    // [762] tile_8_x_8_2BPP_4_color::tile#1 = ++ tile_8_x_8_2BPP_4_color::tile#5 -- vwuz1=_inc_vwuz1 
    inc.z tile
    bne !+
    inc.z tile+1
  !:
    // tile &= 0x3
    // [763] tile_8_x_8_2BPP_4_color::tile#2 = tile_8_x_8_2BPP_4_color::tile#1 & 3 -- vwuz1=vwuz1_band_vbuc1 
    lda #3
    and.z tile
    sta.z tile
    lda #0
    sta.z tile+1
    // row += 4
    // [764] tile_8_x_8_2BPP_4_color::row#1 = tile_8_x_8_2BPP_4_color::row#4 + 4 -- vbuz1=vbuz1_plus_vbuc1 
    lda #4
    clc
    adc.z row
    sta.z row
    // for(byte r:0..3)
    // [765] tile_8_x_8_2BPP_4_color::r#1 = ++ tile_8_x_8_2BPP_4_color::r#5 -- vbuz1=_inc_vbuz1 
    inc.z r
    // [766] if(tile_8_x_8_2BPP_4_color::r#1!=4) goto tile_8_x_8_2BPP_4_color::@1 -- vbuz1_neq_vbuc1_then_la1 
    lda #4
    cmp.z r
    bne __b1
    // tile_8_x_8_2BPP_4_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [767] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [768] phi from tile_8_x_8_2BPP_4_color::vera_layer_show1 to tile_8_x_8_2BPP_4_color::@7 [phi:tile_8_x_8_2BPP_4_color::vera_layer_show1->tile_8_x_8_2BPP_4_color::@7]
    // tile_8_x_8_2BPP_4_color::@7
    // gotoxy(0,50)
    // [769] call gotoxy 
    // [222] phi from tile_8_x_8_2BPP_4_color::@7 to gotoxy [phi:tile_8_x_8_2BPP_4_color::@7->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:tile_8_x_8_2BPP_4_color::@7->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // [770] phi from tile_8_x_8_2BPP_4_color::@7 to tile_8_x_8_2BPP_4_color::@16 [phi:tile_8_x_8_2BPP_4_color::@7->tile_8_x_8_2BPP_4_color::@16]
    // tile_8_x_8_2BPP_4_color::@16
    // printf("vera in tile mode 8 x 8, color depth 2 bits per pixel.\n")
    // [771] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@16 to cputs [phi:tile_8_x_8_2BPP_4_color::@16->cputs]
    // [267] phi cputs::s#124 = string_1 [phi:tile_8_x_8_2BPP_4_color::@16->cputs#0] -- pbuz1=pbuc1 
    lda #<string_1
    sta.z cputs.s
    lda #>string_1
    sta.z cputs.s+1
    jsr cputs
    // [772] phi from tile_8_x_8_2BPP_4_color::@16 to tile_8_x_8_2BPP_4_color::@17 [phi:tile_8_x_8_2BPP_4_color::@16->tile_8_x_8_2BPP_4_color::@17]
    // tile_8_x_8_2BPP_4_color::@17
    // printf("in this mode, tiles are 8 pixels wide and 8 pixels tall.\n")
    // [773] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@17 to cputs [phi:tile_8_x_8_2BPP_4_color::@17->cputs]
    // [267] phi cputs::s#124 = s1 [phi:tile_8_x_8_2BPP_4_color::@17->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [774] phi from tile_8_x_8_2BPP_4_color::@17 to tile_8_x_8_2BPP_4_color::@18 [phi:tile_8_x_8_2BPP_4_color::@17->tile_8_x_8_2BPP_4_color::@18]
    // tile_8_x_8_2BPP_4_color::@18
    // printf("each tile can have a variation of 4 colors.\n")
    // [775] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@18 to cputs [phi:tile_8_x_8_2BPP_4_color::@18->cputs]
    // [267] phi cputs::s#124 = string_2 [phi:tile_8_x_8_2BPP_4_color::@18->cputs#0] -- pbuz1=pbuc1 
    lda #<string_2
    sta.z cputs.s
    lda #>string_2
    sta.z cputs.s+1
    jsr cputs
    // [776] phi from tile_8_x_8_2BPP_4_color::@18 to tile_8_x_8_2BPP_4_color::@19 [phi:tile_8_x_8_2BPP_4_color::@18->tile_8_x_8_2BPP_4_color::@19]
    // tile_8_x_8_2BPP_4_color::@19
    // printf("the vera palette of 256 colors, can be used by setting the palette\n")
    // [777] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@19 to cputs [phi:tile_8_x_8_2BPP_4_color::@19->cputs]
    // [267] phi cputs::s#124 = s3 [phi:tile_8_x_8_2BPP_4_color::@19->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [778] phi from tile_8_x_8_2BPP_4_color::@19 to tile_8_x_8_2BPP_4_color::@20 [phi:tile_8_x_8_2BPP_4_color::@19->tile_8_x_8_2BPP_4_color::@20]
    // tile_8_x_8_2BPP_4_color::@20
    // printf("offset for each tile.\n")
    // [779] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@20 to cputs [phi:tile_8_x_8_2BPP_4_color::@20->cputs]
    // [267] phi cputs::s#124 = s4 [phi:tile_8_x_8_2BPP_4_color::@20->cputs#0] -- pbuz1=pbuc1 
    lda #<s4
    sta.z cputs.s
    lda #>s4
    sta.z cputs.s+1
    jsr cputs
    // [780] phi from tile_8_x_8_2BPP_4_color::@20 to tile_8_x_8_2BPP_4_color::@21 [phi:tile_8_x_8_2BPP_4_color::@20->tile_8_x_8_2BPP_4_color::@21]
    // tile_8_x_8_2BPP_4_color::@21
    // printf("here each column is displaying the same tile, but with different offsets!\n")
    // [781] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@21 to cputs [phi:tile_8_x_8_2BPP_4_color::@21->cputs]
    // [267] phi cputs::s#124 = s5 [phi:tile_8_x_8_2BPP_4_color::@21->cputs#0] -- pbuz1=pbuc1 
    lda #<s5
    sta.z cputs.s
    lda #>s5
    sta.z cputs.s+1
    jsr cputs
    // [782] phi from tile_8_x_8_2BPP_4_color::@21 to tile_8_x_8_2BPP_4_color::@22 [phi:tile_8_x_8_2BPP_4_color::@21->tile_8_x_8_2BPP_4_color::@22]
    // tile_8_x_8_2BPP_4_color::@22
    // printf("each offset aligns to multiples of 16 colors, and only the first 4 colors\n")
    // [783] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@22 to cputs [phi:tile_8_x_8_2BPP_4_color::@22->cputs]
    // [267] phi cputs::s#124 = string_3 [phi:tile_8_x_8_2BPP_4_color::@22->cputs#0] -- pbuz1=pbuc1 
    lda #<string_3
    sta.z cputs.s
    lda #>string_3
    sta.z cputs.s+1
    jsr cputs
    // [784] phi from tile_8_x_8_2BPP_4_color::@22 to tile_8_x_8_2BPP_4_color::@23 [phi:tile_8_x_8_2BPP_4_color::@22->tile_8_x_8_2BPP_4_color::@23]
    // tile_8_x_8_2BPP_4_color::@23
    // printf("can be used per offset!\n")
    // [785] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@23 to cputs [phi:tile_8_x_8_2BPP_4_color::@23->cputs]
    // [267] phi cputs::s#124 = string_4 [phi:tile_8_x_8_2BPP_4_color::@23->cputs#0] -- pbuz1=pbuc1 
    lda #<string_4
    sta.z cputs.s
    lda #>string_4
    sta.z cputs.s+1
    jsr cputs
    // [786] phi from tile_8_x_8_2BPP_4_color::@23 to tile_8_x_8_2BPP_4_color::@24 [phi:tile_8_x_8_2BPP_4_color::@23->tile_8_x_8_2BPP_4_color::@24]
    // tile_8_x_8_2BPP_4_color::@24
    // printf("however, the first color will always be transparent (black).\n")
    // [787] call cputs 
    // [267] phi from tile_8_x_8_2BPP_4_color::@24 to cputs [phi:tile_8_x_8_2BPP_4_color::@24->cputs]
    // [267] phi cputs::s#124 = s7 [phi:tile_8_x_8_2BPP_4_color::@24->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [788] phi from tile_8_x_8_2BPP_4_color::@24 tile_8_x_8_2BPP_4_color::@25 to tile_8_x_8_2BPP_4_color::@4 [phi:tile_8_x_8_2BPP_4_color::@24/tile_8_x_8_2BPP_4_color::@25->tile_8_x_8_2BPP_4_color::@4]
    // tile_8_x_8_2BPP_4_color::@4
  __b4:
    // fgetc()
    // [789] call fgetc 
    jsr fgetc
    // [790] fgetc::return#32 = fgetc::return#1
    // tile_8_x_8_2BPP_4_color::@25
    // [791] tile_8_x_8_2BPP_4_color::$27 = fgetc::return#32
    // while(!fgetc())
    // [792] if(0==tile_8_x_8_2BPP_4_color::$27) goto tile_8_x_8_2BPP_4_color::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // tile_8_x_8_2BPP_4_color::@return
    // }
    // [793] return 
    rts
  .segment Data
    tiles: .byte 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $55, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $aa, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff, $ff
}
.segment Code
  // text_8_x_8_1BPP_256_color
text_8_x_8_1BPP_256_color: {
    .const vera_layer_show1_layer = 1
    .label c = $29
    // vera_layer_mode_text( 1, 0x00000, 0x0F800, 128, 128, 8, 8, 256 )
    // [795] call vera_layer_mode_text 
  // Configure the VERA card to work in text, 256 mode.
  // The color mode is here 256 colors, (256 foreground on a black transparent background).
    // [153] phi from text_8_x_8_1BPP_256_color to vera_layer_mode_text [phi:text_8_x_8_1BPP_256_color->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $100 [phi:text_8_x_8_1BPP_256_color->vera_layer_mode_text#0] -- vwuz1=vwuc1 
    lda #<$100
    sta.z vera_layer_mode_text.color_mode
    lda #>$100
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:text_8_x_8_1BPP_256_color->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:text_8_x_8_1BPP_256_color->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // text_8_x_8_1BPP_256_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [796] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [797] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [798] phi from text_8_x_8_1BPP_256_color::vera_display_set_scale_none1 to text_8_x_8_1BPP_256_color::@3 [phi:text_8_x_8_1BPP_256_color::vera_display_set_scale_none1->text_8_x_8_1BPP_256_color::@3]
    // text_8_x_8_1BPP_256_color::@3
    // screenlayer(1)
    // [799] call screenlayer 
    jsr screenlayer
    // [800] phi from text_8_x_8_1BPP_256_color::@3 to text_8_x_8_1BPP_256_color::@1 [phi:text_8_x_8_1BPP_256_color::@3->text_8_x_8_1BPP_256_color::@1]
    // [800] phi text_8_x_8_1BPP_256_color::c#2 = 0 [phi:text_8_x_8_1BPP_256_color::@3->text_8_x_8_1BPP_256_color::@1#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [800] phi from text_8_x_8_1BPP_256_color::@7 to text_8_x_8_1BPP_256_color::@1 [phi:text_8_x_8_1BPP_256_color::@7->text_8_x_8_1BPP_256_color::@1]
    // [800] phi text_8_x_8_1BPP_256_color::c#2 = text_8_x_8_1BPP_256_color::c#1 [phi:text_8_x_8_1BPP_256_color::@7->text_8_x_8_1BPP_256_color::@1#0] -- register_copy 
    // text_8_x_8_1BPP_256_color::@1
  __b1:
    // text_8_x_8_1BPP_256_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [801] vera_layer_set_textcolor::layer#11 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [802] vera_layer_set_textcolor::color#11 = text_8_x_8_1BPP_256_color::c#2 -- vbuaa=vbuz1 
    lda.z c
    // [803] call vera_layer_set_textcolor 
    // [211] phi from text_8_x_8_1BPP_256_color::textcolor1 to vera_layer_set_textcolor [phi:text_8_x_8_1BPP_256_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = vera_layer_set_textcolor::color#11 [phi:text_8_x_8_1BPP_256_color::textcolor1->vera_layer_set_textcolor#0] -- register_copy 
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#11 [phi:text_8_x_8_1BPP_256_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [804] phi from text_8_x_8_1BPP_256_color::textcolor1 to text_8_x_8_1BPP_256_color::@4 [phi:text_8_x_8_1BPP_256_color::textcolor1->text_8_x_8_1BPP_256_color::@4]
    // text_8_x_8_1BPP_256_color::@4
    // printf(" ****** ")
    // [805] call cputs 
    // [267] phi from text_8_x_8_1BPP_256_color::@4 to cputs [phi:text_8_x_8_1BPP_256_color::@4->cputs]
    // [267] phi cputs::s#124 = text_8_x_8_1BPP_256_color::s [phi:text_8_x_8_1BPP_256_color::@4->cputs#0] -- pbuz1=pbuc1 
    lda #<s
    sta.z cputs.s
    lda #>s
    sta.z cputs.s+1
    jsr cputs
    // text_8_x_8_1BPP_256_color::@7
    // for(byte c:0..255)
    // [806] text_8_x_8_1BPP_256_color::c#1 = ++ text_8_x_8_1BPP_256_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [807] if(text_8_x_8_1BPP_256_color::c#1!=0) goto text_8_x_8_1BPP_256_color::@1 -- vbuz1_neq_0_then_la1 
    lda.z c
    cmp #0
    bne __b1
    // text_8_x_8_1BPP_256_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [808] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *(vera_layer_enable+text_8_x_8_1BPP_256_color::vera_layer_show1_layer#0) -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable+vera_layer_show1_layer
    sta VERA_DC_VIDEO
    // [809] phi from text_8_x_8_1BPP_256_color::vera_layer_show1 to text_8_x_8_1BPP_256_color::@5 [phi:text_8_x_8_1BPP_256_color::vera_layer_show1->text_8_x_8_1BPP_256_color::@5]
    // text_8_x_8_1BPP_256_color::@5
    // gotoxy(0,50)
    // [810] call gotoxy 
    // [222] phi from text_8_x_8_1BPP_256_color::@5 to gotoxy [phi:text_8_x_8_1BPP_256_color::@5->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:text_8_x_8_1BPP_256_color::@5->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // text_8_x_8_1BPP_256_color::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [811] vera_layer_set_textcolor::layer#12 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [812] call vera_layer_set_textcolor 
    // [211] phi from text_8_x_8_1BPP_256_color::textcolor2 to vera_layer_set_textcolor [phi:text_8_x_8_1BPP_256_color::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:text_8_x_8_1BPP_256_color::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#12 [phi:text_8_x_8_1BPP_256_color::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // text_8_x_8_1BPP_256_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [813] vera_layer_set_backcolor::layer#11 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [814] call vera_layer_set_backcolor 
    // [214] phi from text_8_x_8_1BPP_256_color::bgcolor1 to vera_layer_set_backcolor [phi:text_8_x_8_1BPP_256_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:text_8_x_8_1BPP_256_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#11 [phi:text_8_x_8_1BPP_256_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [815] phi from text_8_x_8_1BPP_256_color::bgcolor1 to text_8_x_8_1BPP_256_color::@6 [phi:text_8_x_8_1BPP_256_color::bgcolor1->text_8_x_8_1BPP_256_color::@6]
    // text_8_x_8_1BPP_256_color::@6
    // printf("vera in text mode 8 x 8, color depth 1 bits per pixel.\n")
    // [816] call cputs 
    // [267] phi from text_8_x_8_1BPP_256_color::@6 to cputs [phi:text_8_x_8_1BPP_256_color::@6->cputs]
    // [267] phi cputs::s#124 = string_5 [phi:text_8_x_8_1BPP_256_color::@6->cputs#0] -- pbuz1=pbuc1 
    lda #<string_5
    sta.z cputs.s
    lda #>string_5
    sta.z cputs.s+1
    jsr cputs
    // [817] phi from text_8_x_8_1BPP_256_color::@6 to text_8_x_8_1BPP_256_color::@8 [phi:text_8_x_8_1BPP_256_color::@6->text_8_x_8_1BPP_256_color::@8]
    // text_8_x_8_1BPP_256_color::@8
    // printf("in this mode, tiles are 8 pixels wide and 8 pixels tall.\n")
    // [818] call cputs 
    // [267] phi from text_8_x_8_1BPP_256_color::@8 to cputs [phi:text_8_x_8_1BPP_256_color::@8->cputs]
    // [267] phi cputs::s#124 = s1 [phi:text_8_x_8_1BPP_256_color::@8->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [819] phi from text_8_x_8_1BPP_256_color::@8 to text_8_x_8_1BPP_256_color::@9 [phi:text_8_x_8_1BPP_256_color::@8->text_8_x_8_1BPP_256_color::@9]
    // text_8_x_8_1BPP_256_color::@9
    // printf("each character can have a variation of 256 foreground colors.\n")
    // [820] call cputs 
    // [267] phi from text_8_x_8_1BPP_256_color::@9 to cputs [phi:text_8_x_8_1BPP_256_color::@9->cputs]
    // [267] phi cputs::s#124 = text_8_x_8_1BPP_256_color::s3 [phi:text_8_x_8_1BPP_256_color::@9->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [821] phi from text_8_x_8_1BPP_256_color::@9 to text_8_x_8_1BPP_256_color::@10 [phi:text_8_x_8_1BPP_256_color::@9->text_8_x_8_1BPP_256_color::@10]
    // text_8_x_8_1BPP_256_color::@10
    // printf("here we display 6 stars (******) each with a different color.\n")
    // [822] call cputs 
    // [267] phi from text_8_x_8_1BPP_256_color::@10 to cputs [phi:text_8_x_8_1BPP_256_color::@10->cputs]
    // [267] phi cputs::s#124 = string_6 [phi:text_8_x_8_1BPP_256_color::@10->cputs#0] -- pbuz1=pbuc1 
    lda #<string_6
    sta.z cputs.s
    lda #>string_6
    sta.z cputs.s+1
    jsr cputs
    // [823] phi from text_8_x_8_1BPP_256_color::@10 to text_8_x_8_1BPP_256_color::@11 [phi:text_8_x_8_1BPP_256_color::@10->text_8_x_8_1BPP_256_color::@11]
    // text_8_x_8_1BPP_256_color::@11
    // printf("however, the first color will always be transparent (black).\n")
    // [824] call cputs 
    // [267] phi from text_8_x_8_1BPP_256_color::@11 to cputs [phi:text_8_x_8_1BPP_256_color::@11->cputs]
    // [267] phi cputs::s#124 = s7 [phi:text_8_x_8_1BPP_256_color::@11->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [825] phi from text_8_x_8_1BPP_256_color::@11 to text_8_x_8_1BPP_256_color::@12 [phi:text_8_x_8_1BPP_256_color::@11->text_8_x_8_1BPP_256_color::@12]
    // text_8_x_8_1BPP_256_color::@12
    // printf("in this mode, the background color cannot be set and is always transparent.\n")
    // [826] call cputs 
    // [267] phi from text_8_x_8_1BPP_256_color::@12 to cputs [phi:text_8_x_8_1BPP_256_color::@12->cputs]
    // [267] phi cputs::s#124 = string_7 [phi:text_8_x_8_1BPP_256_color::@12->cputs#0] -- pbuz1=pbuc1 
    lda #<string_7
    sta.z cputs.s
    lda #>string_7
    sta.z cputs.s+1
    jsr cputs
    // [827] phi from text_8_x_8_1BPP_256_color::@12 text_8_x_8_1BPP_256_color::@13 to text_8_x_8_1BPP_256_color::@2 [phi:text_8_x_8_1BPP_256_color::@12/text_8_x_8_1BPP_256_color::@13->text_8_x_8_1BPP_256_color::@2]
    // text_8_x_8_1BPP_256_color::@2
  __b2:
    // fgetc()
    // [828] call fgetc 
    jsr fgetc
    // [829] fgetc::return#10 = fgetc::return#1
    // text_8_x_8_1BPP_256_color::@13
    // [830] text_8_x_8_1BPP_256_color::$16 = fgetc::return#10
    // while(!fgetc())
    // [831] if(0==text_8_x_8_1BPP_256_color::$16) goto text_8_x_8_1BPP_256_color::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b2
    // text_8_x_8_1BPP_256_color::@return
    // }
    // [832] return 
    rts
  .segment Data
    s: .text " ****** "
    .byte 0
    s3: .text @"each character can have a variation of 256 foreground colors.\n"
    .byte 0
}
.segment Code
  // text_8_x_8_1BPP_16_color
text_8_x_8_1BPP_16_color: {
    .const vera_layer_show1_layer = 1
    .label c = $2a
    // vera_layer_mode_text(1, 0x00000, 0x0F800, 128, 128, 8, 8, 16)
    // [834] call vera_layer_mode_text 
  // Configure the VERA card to work in text.
  // The color mode is here 16 colors, (16 foreground and 16 background colors).
    // [153] phi from text_8_x_8_1BPP_16_color to vera_layer_mode_text [phi:text_8_x_8_1BPP_16_color->vera_layer_mode_text]
    // [153] phi vera_layer_mode_text::color_mode#11 = $10 [phi:text_8_x_8_1BPP_16_color->vera_layer_mode_text#0] -- vwuz1=vbuc1 
    lda #<$10
    sta.z vera_layer_mode_text.color_mode
    lda #>$10
    sta.z vera_layer_mode_text.color_mode+1
    // [153] phi vera_layer_mode_text::mapheight#11 = $80 [phi:text_8_x_8_1BPP_16_color->vera_layer_mode_text#1] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapheight
    lda #>$80
    sta.z vera_layer_mode_text.mapheight+1
    // [153] phi vera_layer_mode_text::mapwidth#11 = $80 [phi:text_8_x_8_1BPP_16_color->vera_layer_mode_text#2] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_text.mapwidth
    lda #>$80
    sta.z vera_layer_mode_text.mapwidth+1
    jsr vera_layer_mode_text
    // text_8_x_8_1BPP_16_color::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [835] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [836] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [837] phi from text_8_x_8_1BPP_16_color::vera_display_set_scale_none1 to text_8_x_8_1BPP_16_color::@3 [phi:text_8_x_8_1BPP_16_color::vera_display_set_scale_none1->text_8_x_8_1BPP_16_color::@3]
    // text_8_x_8_1BPP_16_color::@3
    // screenlayer(1)
    // [838] call screenlayer 
    jsr screenlayer
    // text_8_x_8_1BPP_16_color::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [839] vera_layer_set_textcolor::layer#13 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [840] call vera_layer_set_textcolor 
    // [211] phi from text_8_x_8_1BPP_16_color::textcolor1 to vera_layer_set_textcolor [phi:text_8_x_8_1BPP_16_color::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:text_8_x_8_1BPP_16_color::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#13 [phi:text_8_x_8_1BPP_16_color::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // text_8_x_8_1BPP_16_color::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [841] vera_layer_set_backcolor::layer#12 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [842] call vera_layer_set_backcolor 
    // [214] phi from text_8_x_8_1BPP_16_color::bgcolor1 to vera_layer_set_backcolor [phi:text_8_x_8_1BPP_16_color::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:text_8_x_8_1BPP_16_color::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#12 [phi:text_8_x_8_1BPP_16_color::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [843] phi from text_8_x_8_1BPP_16_color::bgcolor1 to text_8_x_8_1BPP_16_color::@4 [phi:text_8_x_8_1BPP_16_color::bgcolor1->text_8_x_8_1BPP_16_color::@4]
    // text_8_x_8_1BPP_16_color::@4
    // clrscr()
    // [844] call clrscr 
    jsr clrscr
    // [845] phi from text_8_x_8_1BPP_16_color::@4 to text_8_x_8_1BPP_16_color::@1 [phi:text_8_x_8_1BPP_16_color::@4->text_8_x_8_1BPP_16_color::@1]
    // [845] phi text_8_x_8_1BPP_16_color::c#2 = 0 [phi:text_8_x_8_1BPP_16_color::@4->text_8_x_8_1BPP_16_color::@1#0] -- vbuz1=vbuc1 
    lda #0
    sta.z c
    // [845] phi from text_8_x_8_1BPP_16_color::@8 to text_8_x_8_1BPP_16_color::@1 [phi:text_8_x_8_1BPP_16_color::@8->text_8_x_8_1BPP_16_color::@1]
    // [845] phi text_8_x_8_1BPP_16_color::c#2 = text_8_x_8_1BPP_16_color::c#1 [phi:text_8_x_8_1BPP_16_color::@8->text_8_x_8_1BPP_16_color::@1#0] -- register_copy 
    // text_8_x_8_1BPP_16_color::@1
  __b1:
    // text_8_x_8_1BPP_16_color::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [846] vera_layer_set_backcolor::layer#13 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [847] vera_layer_set_backcolor::color#13 = text_8_x_8_1BPP_16_color::c#2 -- vbuaa=vbuz1 
    lda.z c
    // [848] call vera_layer_set_backcolor 
    // [214] phi from text_8_x_8_1BPP_16_color::bgcolor2 to vera_layer_set_backcolor [phi:text_8_x_8_1BPP_16_color::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = vera_layer_set_backcolor::color#13 [phi:text_8_x_8_1BPP_16_color::bgcolor2->vera_layer_set_backcolor#0] -- register_copy 
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#13 [phi:text_8_x_8_1BPP_16_color::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [849] phi from text_8_x_8_1BPP_16_color::bgcolor2 to text_8_x_8_1BPP_16_color::@5 [phi:text_8_x_8_1BPP_16_color::bgcolor2->text_8_x_8_1BPP_16_color::@5]
    // text_8_x_8_1BPP_16_color::@5
    // printf(" ++++++ ")
    // [850] call cputs 
    // [267] phi from text_8_x_8_1BPP_16_color::@5 to cputs [phi:text_8_x_8_1BPP_16_color::@5->cputs]
    // [267] phi cputs::s#124 = text_8_x_8_1BPP_16_color::s [phi:text_8_x_8_1BPP_16_color::@5->cputs#0] -- pbuz1=pbuc1 
    lda #<s
    sta.z cputs.s
    lda #>s
    sta.z cputs.s+1
    jsr cputs
    // text_8_x_8_1BPP_16_color::@8
    // for(byte c:0..255)
    // [851] text_8_x_8_1BPP_16_color::c#1 = ++ text_8_x_8_1BPP_16_color::c#2 -- vbuz1=_inc_vbuz1 
    inc.z c
    // [852] if(text_8_x_8_1BPP_16_color::c#1!=0) goto text_8_x_8_1BPP_16_color::@1 -- vbuz1_neq_0_then_la1 
    lda.z c
    cmp #0
    bne __b1
    // text_8_x_8_1BPP_16_color::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [853] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *(vera_layer_enable+text_8_x_8_1BPP_16_color::vera_layer_show1_layer#0) -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable+vera_layer_show1_layer
    sta VERA_DC_VIDEO
    // [854] phi from text_8_x_8_1BPP_16_color::vera_layer_show1 to text_8_x_8_1BPP_16_color::@6 [phi:text_8_x_8_1BPP_16_color::vera_layer_show1->text_8_x_8_1BPP_16_color::@6]
    // text_8_x_8_1BPP_16_color::@6
    // gotoxy(0,50)
    // [855] call gotoxy 
    // [222] phi from text_8_x_8_1BPP_16_color::@6 to gotoxy [phi:text_8_x_8_1BPP_16_color::@6->gotoxy]
    // [222] phi gotoxy::y#35 = $32 [phi:text_8_x_8_1BPP_16_color::@6->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$32
    jsr gotoxy
    // text_8_x_8_1BPP_16_color::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [856] vera_layer_set_textcolor::layer#14 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [857] call vera_layer_set_textcolor 
    // [211] phi from text_8_x_8_1BPP_16_color::textcolor2 to vera_layer_set_textcolor [phi:text_8_x_8_1BPP_16_color::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:text_8_x_8_1BPP_16_color::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#14 [phi:text_8_x_8_1BPP_16_color::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // text_8_x_8_1BPP_16_color::bgcolor3
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [858] vera_layer_set_backcolor::layer#14 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [859] call vera_layer_set_backcolor 
    // [214] phi from text_8_x_8_1BPP_16_color::bgcolor3 to vera_layer_set_backcolor [phi:text_8_x_8_1BPP_16_color::bgcolor3->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:text_8_x_8_1BPP_16_color::bgcolor3->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#14 [phi:text_8_x_8_1BPP_16_color::bgcolor3->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [860] phi from text_8_x_8_1BPP_16_color::bgcolor3 to text_8_x_8_1BPP_16_color::@7 [phi:text_8_x_8_1BPP_16_color::bgcolor3->text_8_x_8_1BPP_16_color::@7]
    // text_8_x_8_1BPP_16_color::@7
    // printf("vera in text mode 8 x 8, color depth 1 bits per pixel.\n")
    // [861] call cputs 
    // [267] phi from text_8_x_8_1BPP_16_color::@7 to cputs [phi:text_8_x_8_1BPP_16_color::@7->cputs]
    // [267] phi cputs::s#124 = string_5 [phi:text_8_x_8_1BPP_16_color::@7->cputs#0] -- pbuz1=pbuc1 
    lda #<string_5
    sta.z cputs.s
    lda #>string_5
    sta.z cputs.s+1
    jsr cputs
    // [862] phi from text_8_x_8_1BPP_16_color::@7 to text_8_x_8_1BPP_16_color::@9 [phi:text_8_x_8_1BPP_16_color::@7->text_8_x_8_1BPP_16_color::@9]
    // text_8_x_8_1BPP_16_color::@9
    // printf("in this mode, tiles are 8 pixels wide and 8 pixels tall.\n")
    // [863] call cputs 
    // [267] phi from text_8_x_8_1BPP_16_color::@9 to cputs [phi:text_8_x_8_1BPP_16_color::@9->cputs]
    // [267] phi cputs::s#124 = s1 [phi:text_8_x_8_1BPP_16_color::@9->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [864] phi from text_8_x_8_1BPP_16_color::@9 to text_8_x_8_1BPP_16_color::@10 [phi:text_8_x_8_1BPP_16_color::@9->text_8_x_8_1BPP_16_color::@10]
    // text_8_x_8_1BPP_16_color::@10
    // printf("each character can have a variation of 16 foreground colors and 16 background colors.\n")
    // [865] call cputs 
    // [267] phi from text_8_x_8_1BPP_16_color::@10 to cputs [phi:text_8_x_8_1BPP_16_color::@10->cputs]
    // [267] phi cputs::s#124 = text_8_x_8_1BPP_16_color::s3 [phi:text_8_x_8_1BPP_16_color::@10->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // [866] phi from text_8_x_8_1BPP_16_color::@10 to text_8_x_8_1BPP_16_color::@11 [phi:text_8_x_8_1BPP_16_color::@10->text_8_x_8_1BPP_16_color::@11]
    // text_8_x_8_1BPP_16_color::@11
    // printf("here we display 6 stars (******) each with a different color.\n")
    // [867] call cputs 
    // [267] phi from text_8_x_8_1BPP_16_color::@11 to cputs [phi:text_8_x_8_1BPP_16_color::@11->cputs]
    // [267] phi cputs::s#124 = string_6 [phi:text_8_x_8_1BPP_16_color::@11->cputs#0] -- pbuz1=pbuc1 
    lda #<string_6
    sta.z cputs.s
    lda #>string_6
    sta.z cputs.s+1
    jsr cputs
    // [868] phi from text_8_x_8_1BPP_16_color::@11 to text_8_x_8_1BPP_16_color::@12 [phi:text_8_x_8_1BPP_16_color::@11->text_8_x_8_1BPP_16_color::@12]
    // text_8_x_8_1BPP_16_color::@12
    // printf("however, the first color will always be transparent (black).\n")
    // [869] call cputs 
    // [267] phi from text_8_x_8_1BPP_16_color::@12 to cputs [phi:text_8_x_8_1BPP_16_color::@12->cputs]
    // [267] phi cputs::s#124 = s7 [phi:text_8_x_8_1BPP_16_color::@12->cputs#0] -- pbuz1=pbuc1 
    lda #<s7
    sta.z cputs.s
    lda #>s7
    sta.z cputs.s+1
    jsr cputs
    // [870] phi from text_8_x_8_1BPP_16_color::@12 to text_8_x_8_1BPP_16_color::@13 [phi:text_8_x_8_1BPP_16_color::@12->text_8_x_8_1BPP_16_color::@13]
    // text_8_x_8_1BPP_16_color::@13
    // printf("in this mode, the background color cannot be set and is always transparent.\n")
    // [871] call cputs 
    // [267] phi from text_8_x_8_1BPP_16_color::@13 to cputs [phi:text_8_x_8_1BPP_16_color::@13->cputs]
    // [267] phi cputs::s#124 = string_7 [phi:text_8_x_8_1BPP_16_color::@13->cputs#0] -- pbuz1=pbuc1 
    lda #<string_7
    sta.z cputs.s
    lda #>string_7
    sta.z cputs.s+1
    jsr cputs
    // [872] phi from text_8_x_8_1BPP_16_color::@13 text_8_x_8_1BPP_16_color::@14 to text_8_x_8_1BPP_16_color::@2 [phi:text_8_x_8_1BPP_16_color::@13/text_8_x_8_1BPP_16_color::@14->text_8_x_8_1BPP_16_color::@2]
    // text_8_x_8_1BPP_16_color::@2
  __b2:
    // fgetc()
    // [873] call fgetc 
    jsr fgetc
    // [874] fgetc::return#11 = fgetc::return#1
    // text_8_x_8_1BPP_16_color::@14
    // [875] text_8_x_8_1BPP_16_color::$19 = fgetc::return#11
    // while(!fgetc())
    // [876] if(0==text_8_x_8_1BPP_16_color::$19) goto text_8_x_8_1BPP_16_color::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b2
    // text_8_x_8_1BPP_16_color::@return
    // }
    // [877] return 
    rts
  .segment Data
    s: .text " ++++++ "
    .byte 0
    s3: .text @"each character can have a variation of 16 foreground colors and 16 background colors.\n"
    .byte 0
}
.segment Code
  // bitmap_320_x_240_8BPP
bitmap_320_x_240_8BPP: {
    .label __37 = $8d
    .label color = $2d
    .label x = $2b
    // memcpy_in_vram(1, 0xF000, VERA_INC_1, 0, 0xF800, VERA_INC_1, 256*8)
    // [879] call memcpy_in_vram 
  // Before we configure the bitmap pane into vera  memory we need to re-arrange a few things!
  // It is better to load all in bank 0, but then there is an issue.
  // So the default CX16 character set is located in bank 0, at address 0xF800.
  // So we need to move this character set to bank 1, suggested is at address 0xF000.
  // The CX16 by default writes textual output to layer 1 in text mode, so we need to
  // realign the moved character set to 0xf000 as the new tile base for layer 1.
  // We also will need to realign for layer 1 the map base from 0x00000 to 0x14000.
  // This is now all easily done with a few statements in the new kickc vera lib ...
    // [1635] phi from bitmap_320_x_240_8BPP to memcpy_in_vram [phi:bitmap_320_x_240_8BPP->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_8BPP->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 1 [phi:bitmap_320_x_240_8BPP->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #1
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 61440 [phi:bitmap_320_x_240_8BPP->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.dest
    lda #>$f000
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:bitmap_320_x_240_8BPP->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #0
    // [1635] phi memcpy_in_vram::src#16 = (void*) 63488 [phi:bitmap_320_x_240_8BPP->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.src
    lda #>$f800
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // [880] phi from bitmap_320_x_240_8BPP to bitmap_320_x_240_8BPP::@11 [phi:bitmap_320_x_240_8BPP->bitmap_320_x_240_8BPP::@11]
    // bitmap_320_x_240_8BPP::@11
    // vera_layer_mode_tile(1, 0x14000, 0x1F000, 128, 64, 8, 8, 1)
    // [881] call vera_layer_mode_tile 
  // We copy the 128 character set of 8 bytes each.
    // [1513] phi from bitmap_320_x_240_8BPP::@11 to vera_layer_mode_tile [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $1f000 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $14000 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:bitmap_320_x_240_8BPP::@11->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_mode_tile
    // [882] phi from bitmap_320_x_240_8BPP::@11 to bitmap_320_x_240_8BPP::@12 [phi:bitmap_320_x_240_8BPP::@11->bitmap_320_x_240_8BPP::@12]
    // bitmap_320_x_240_8BPP::@12
    // vera_layer_mode_bitmap(0, (dword)0x00000, 320, 8)
    // [883] call vera_layer_mode_bitmap 
    // [1708] phi from bitmap_320_x_240_8BPP::@12 to vera_layer_mode_bitmap [phi:bitmap_320_x_240_8BPP::@12->vera_layer_mode_bitmap]
    // [1708] phi vera_layer_mode_bitmap::mapwidth#10 = $140 [phi:bitmap_320_x_240_8BPP::@12->vera_layer_mode_bitmap#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z vera_layer_mode_bitmap.mapwidth
    lda #>$140
    sta.z vera_layer_mode_bitmap.mapwidth+1
    // [1708] phi vera_layer_mode_bitmap::color_depth#6 = 8 [phi:bitmap_320_x_240_8BPP::@12->vera_layer_mode_bitmap#1] -- vwuz1=vbuc1 
    lda #<8
    sta.z vera_layer_mode_bitmap.color_depth
    lda #>8
    sta.z vera_layer_mode_bitmap.color_depth+1
    jsr vera_layer_mode_bitmap
    // [884] phi from bitmap_320_x_240_8BPP::@12 to bitmap_320_x_240_8BPP::@13 [phi:bitmap_320_x_240_8BPP::@12->bitmap_320_x_240_8BPP::@13]
    // bitmap_320_x_240_8BPP::@13
    // screenlayer(1)
    // [885] call screenlayer 
    jsr screenlayer
    // bitmap_320_x_240_8BPP::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [886] vera_layer_set_textcolor::layer#35 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [887] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_8BPP::textcolor1 to vera_layer_set_textcolor [phi:bitmap_320_x_240_8BPP::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_8BPP::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#35 [phi:bitmap_320_x_240_8BPP::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_8BPP::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [888] vera_layer_set_backcolor::layer#25 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [889] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_8BPP::bgcolor1 to vera_layer_set_backcolor [phi:bitmap_320_x_240_8BPP::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_8BPP::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#25 [phi:bitmap_320_x_240_8BPP::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [890] phi from bitmap_320_x_240_8BPP::bgcolor1 to bitmap_320_x_240_8BPP::@6 [phi:bitmap_320_x_240_8BPP::bgcolor1->bitmap_320_x_240_8BPP::@6]
    // bitmap_320_x_240_8BPP::@6
    // clrscr()
    // [891] call clrscr 
    jsr clrscr
    // [892] phi from bitmap_320_x_240_8BPP::@6 to bitmap_320_x_240_8BPP::@14 [phi:bitmap_320_x_240_8BPP::@6->bitmap_320_x_240_8BPP::@14]
    // bitmap_320_x_240_8BPP::@14
    // gotoxy(0,25)
    // [893] call gotoxy 
    // [222] phi from bitmap_320_x_240_8BPP::@14 to gotoxy [phi:bitmap_320_x_240_8BPP::@14->gotoxy]
    // [222] phi gotoxy::y#35 = $19 [phi:bitmap_320_x_240_8BPP::@14->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$19
    jsr gotoxy
    // [894] phi from bitmap_320_x_240_8BPP::@14 to bitmap_320_x_240_8BPP::@15 [phi:bitmap_320_x_240_8BPP::@14->bitmap_320_x_240_8BPP::@15]
    // bitmap_320_x_240_8BPP::@15
    // printf("vera in bitmap mode,\n")
    // [895] call cputs 
    // [267] phi from bitmap_320_x_240_8BPP::@15 to cputs [phi:bitmap_320_x_240_8BPP::@15->cputs]
    // [267] phi cputs::s#124 = string_8 [phi:bitmap_320_x_240_8BPP::@15->cputs#0] -- pbuz1=pbuc1 
    lda #<string_8
    sta.z cputs.s
    lda #>string_8
    sta.z cputs.s+1
    jsr cputs
    // [896] phi from bitmap_320_x_240_8BPP::@15 to bitmap_320_x_240_8BPP::@16 [phi:bitmap_320_x_240_8BPP::@15->bitmap_320_x_240_8BPP::@16]
    // bitmap_320_x_240_8BPP::@16
    // printf("color depth 8 bits per pixel.\n")
    // [897] call cputs 
    // [267] phi from bitmap_320_x_240_8BPP::@16 to cputs [phi:bitmap_320_x_240_8BPP::@16->cputs]
    // [267] phi cputs::s#124 = bitmap_320_x_240_8BPP::s1 [phi:bitmap_320_x_240_8BPP::@16->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [898] phi from bitmap_320_x_240_8BPP::@16 to bitmap_320_x_240_8BPP::@17 [phi:bitmap_320_x_240_8BPP::@16->bitmap_320_x_240_8BPP::@17]
    // bitmap_320_x_240_8BPP::@17
    // printf("in this mode, it is possible to display\n")
    // [899] call cputs 
    // [267] phi from bitmap_320_x_240_8BPP::@17 to cputs [phi:bitmap_320_x_240_8BPP::@17->cputs]
    // [267] phi cputs::s#124 = string_10 [phi:bitmap_320_x_240_8BPP::@17->cputs#0] -- pbuz1=pbuc1 
    lda #<string_10
    sta.z cputs.s
    lda #>string_10
    sta.z cputs.s+1
    jsr cputs
    // [900] phi from bitmap_320_x_240_8BPP::@17 to bitmap_320_x_240_8BPP::@18 [phi:bitmap_320_x_240_8BPP::@17->bitmap_320_x_240_8BPP::@18]
    // bitmap_320_x_240_8BPP::@18
    // printf("graphics in 256 colors.\n")
    // [901] call cputs 
    // [267] phi from bitmap_320_x_240_8BPP::@18 to cputs [phi:bitmap_320_x_240_8BPP::@18->cputs]
    // [267] phi cputs::s#124 = bitmap_320_x_240_8BPP::s3 [phi:bitmap_320_x_240_8BPP::@18->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // bitmap_320_x_240_8BPP::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [902] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [903] phi from bitmap_320_x_240_8BPP::vera_layer_show1 to bitmap_320_x_240_8BPP::@7 [phi:bitmap_320_x_240_8BPP::vera_layer_show1->bitmap_320_x_240_8BPP::@7]
    // bitmap_320_x_240_8BPP::@7
    // bitmap_init(0, 0x00000)
    // [904] call bitmap_init 
    jsr bitmap_init
    // [905] phi from bitmap_320_x_240_8BPP::@7 to bitmap_320_x_240_8BPP::@19 [phi:bitmap_320_x_240_8BPP::@7->bitmap_320_x_240_8BPP::@19]
    // bitmap_320_x_240_8BPP::@19
    // bitmap_clear()
    // [906] call bitmap_clear 
    jsr bitmap_clear
    // [907] phi from bitmap_320_x_240_8BPP::@19 to bitmap_320_x_240_8BPP::@20 [phi:bitmap_320_x_240_8BPP::@19->bitmap_320_x_240_8BPP::@20]
    // bitmap_320_x_240_8BPP::@20
    // gotoxy(0,29)
    // [908] call gotoxy 
    // [222] phi from bitmap_320_x_240_8BPP::@20 to gotoxy [phi:bitmap_320_x_240_8BPP::@20->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_8BPP::@20->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_8BPP::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [909] vera_layer_set_textcolor::layer#36 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [910] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_8BPP::textcolor2 to vera_layer_set_textcolor [phi:bitmap_320_x_240_8BPP::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_8BPP::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#36 [phi:bitmap_320_x_240_8BPP::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [911] phi from bitmap_320_x_240_8BPP::textcolor2 to bitmap_320_x_240_8BPP::@8 [phi:bitmap_320_x_240_8BPP::textcolor2->bitmap_320_x_240_8BPP::@8]
    // bitmap_320_x_240_8BPP::@8
    // printf("press a key ...")
    // [912] call cputs 
    // [267] phi from bitmap_320_x_240_8BPP::@8 to cputs [phi:bitmap_320_x_240_8BPP::@8->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_8BPP::@8->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [913] phi from bitmap_320_x_240_8BPP::@30 bitmap_320_x_240_8BPP::@8 to bitmap_320_x_240_8BPP::@1 [phi:bitmap_320_x_240_8BPP::@30/bitmap_320_x_240_8BPP::@8->bitmap_320_x_240_8BPP::@1]
    // [913] phi rand_state#112 = rand_state#2 [phi:bitmap_320_x_240_8BPP::@30/bitmap_320_x_240_8BPP::@8->bitmap_320_x_240_8BPP::@1#0] -- register_copy 
    // bitmap_320_x_240_8BPP::@1
  __b1:
    // fgetc()
    // [914] call fgetc 
    jsr fgetc
    // [915] fgetc::return#22 = fgetc::return#1
    // bitmap_320_x_240_8BPP::@21
    // [916] bitmap_320_x_240_8BPP::$27 = fgetc::return#22
    // while(!fgetc())
    // [917] if(0==bitmap_320_x_240_8BPP::$27) goto bitmap_320_x_240_8BPP::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    bne !__b2+
    jmp __b2
  !__b2:
    // bitmap_320_x_240_8BPP::textcolor3
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [918] vera_layer_set_textcolor::layer#37 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [919] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_8BPP::textcolor3 to vera_layer_set_textcolor [phi:bitmap_320_x_240_8BPP::textcolor3->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_8BPP::textcolor3->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#37 [phi:bitmap_320_x_240_8BPP::textcolor3->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_8BPP::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [920] vera_layer_set_backcolor::layer#26 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [921] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_8BPP::bgcolor2 to vera_layer_set_backcolor [phi:bitmap_320_x_240_8BPP::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_8BPP::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#26 [phi:bitmap_320_x_240_8BPP::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [922] phi from bitmap_320_x_240_8BPP::bgcolor2 to bitmap_320_x_240_8BPP::@9 [phi:bitmap_320_x_240_8BPP::bgcolor2->bitmap_320_x_240_8BPP::@9]
    // bitmap_320_x_240_8BPP::@9
    // clrscr()
    // [923] call clrscr 
    jsr clrscr
    // [924] phi from bitmap_320_x_240_8BPP::@9 to bitmap_320_x_240_8BPP::@31 [phi:bitmap_320_x_240_8BPP::@9->bitmap_320_x_240_8BPP::@31]
    // bitmap_320_x_240_8BPP::@31
    // gotoxy(0,26)
    // [925] call gotoxy 
    // [222] phi from bitmap_320_x_240_8BPP::@31 to gotoxy [phi:bitmap_320_x_240_8BPP::@31->gotoxy]
    // [222] phi gotoxy::y#35 = $1a [phi:bitmap_320_x_240_8BPP::@31->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1a
    jsr gotoxy
    // [926] phi from bitmap_320_x_240_8BPP::@31 to bitmap_320_x_240_8BPP::@32 [phi:bitmap_320_x_240_8BPP::@31->bitmap_320_x_240_8BPP::@32]
    // bitmap_320_x_240_8BPP::@32
    // printf("here you see all the colors possible.\n")
    // [927] call cputs 
    // [267] phi from bitmap_320_x_240_8BPP::@32 to cputs [phi:bitmap_320_x_240_8BPP::@32->cputs]
    // [267] phi cputs::s#124 = string_13 [phi:bitmap_320_x_240_8BPP::@32->cputs#0] -- pbuz1=pbuc1 
    lda #<string_13
    sta.z cputs.s
    lda #>string_13
    sta.z cputs.s+1
    jsr cputs
    // [928] phi from bitmap_320_x_240_8BPP::@32 to bitmap_320_x_240_8BPP::@33 [phi:bitmap_320_x_240_8BPP::@32->bitmap_320_x_240_8BPP::@33]
    // bitmap_320_x_240_8BPP::@33
    // gotoxy(0,29)
    // [929] call gotoxy 
    // [222] phi from bitmap_320_x_240_8BPP::@33 to gotoxy [phi:bitmap_320_x_240_8BPP::@33->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_8BPP::@33->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_8BPP::textcolor4
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [930] vera_layer_set_textcolor::layer#38 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [931] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_8BPP::textcolor4 to vera_layer_set_textcolor [phi:bitmap_320_x_240_8BPP::textcolor4->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_8BPP::textcolor4->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#38 [phi:bitmap_320_x_240_8BPP::textcolor4->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [932] phi from bitmap_320_x_240_8BPP::textcolor4 to bitmap_320_x_240_8BPP::@10 [phi:bitmap_320_x_240_8BPP::textcolor4->bitmap_320_x_240_8BPP::@10]
    // bitmap_320_x_240_8BPP::@10
    // printf("press a key ...")
    // [933] call cputs 
    // [267] phi from bitmap_320_x_240_8BPP::@10 to cputs [phi:bitmap_320_x_240_8BPP::@10->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_8BPP::@10->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [934] phi from bitmap_320_x_240_8BPP::@10 to bitmap_320_x_240_8BPP::@3 [phi:bitmap_320_x_240_8BPP::@10->bitmap_320_x_240_8BPP::@3]
    // [934] phi bitmap_320_x_240_8BPP::color#2 = 0 [phi:bitmap_320_x_240_8BPP::@10->bitmap_320_x_240_8BPP::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [934] phi bitmap_320_x_240_8BPP::x#3 = 0 [phi:bitmap_320_x_240_8BPP::@10->bitmap_320_x_240_8BPP::@3#1] -- vwuz1=vwuc1 
    sta.z x
    sta.z x+1
    // bitmap_320_x_240_8BPP::@3
  __b3:
    // fgetc()
    // [935] call fgetc 
    jsr fgetc
    // [936] fgetc::return#23 = fgetc::return#1
    // bitmap_320_x_240_8BPP::@34
    // [937] bitmap_320_x_240_8BPP::$40 = fgetc::return#23
    // while(!fgetc())
    // [938] if(0==bitmap_320_x_240_8BPP::$40) goto bitmap_320_x_240_8BPP::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // [939] phi from bitmap_320_x_240_8BPP::@34 to bitmap_320_x_240_8BPP::@5 [phi:bitmap_320_x_240_8BPP::@34->bitmap_320_x_240_8BPP::@5]
    // bitmap_320_x_240_8BPP::@5
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [940] call memcpy_in_vram 
    // [1635] phi from bitmap_320_x_240_8BPP::@5 to memcpy_in_vram [phi:bitmap_320_x_240_8BPP::@5->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_8BPP::@5->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:bitmap_320_x_240_8BPP::@5->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:bitmap_320_x_240_8BPP::@5->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:bitmap_320_x_240_8BPP::@5->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:bitmap_320_x_240_8BPP::@5->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // bitmap_320_x_240_8BPP::@return
    // }
    // [941] return 
    rts
    // bitmap_320_x_240_8BPP::@4
  __b4:
    // bitmap_line(x, x, 0, 199, color)
    // [942] bitmap_line::x0#11 = bitmap_320_x_240_8BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x0
    lda.z x+1
    sta.z bitmap_line.x0+1
    // [943] bitmap_line::x1#11 = bitmap_320_x_240_8BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x1
    lda.z x+1
    sta.z bitmap_line.x1+1
    // [944] bitmap_line::c#11 = bitmap_320_x_240_8BPP::color#2 -- vbuxx=vbuz1 
    ldx.z color
    // [945] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_8BPP::@4 to bitmap_line [phi:bitmap_320_x_240_8BPP::@4->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#11 [phi:bitmap_320_x_240_8BPP::@4->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = $c7 [phi:bitmap_320_x_240_8BPP::@4->bitmap_line#1] -- vwuz1=vbuc1 
    lda #<$c7
    sta.z bitmap_line.y1
    lda #>$c7
    sta.z bitmap_line.y1+1
    // [1832] phi bitmap_line::y0#12 = 0 [phi:bitmap_320_x_240_8BPP::@4->bitmap_line#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z bitmap_line.y0
    sta.z bitmap_line.y0+1
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#11 [phi:bitmap_320_x_240_8BPP::@4->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#11 [phi:bitmap_320_x_240_8BPP::@4->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    // bitmap_320_x_240_8BPP::@35
    // color++;
    // [946] bitmap_320_x_240_8BPP::color#1 = ++ bitmap_320_x_240_8BPP::color#2 -- vbuz1=_inc_vbuz1 
    inc.z color
    // x++;
    // [947] bitmap_320_x_240_8BPP::x#1 = ++ bitmap_320_x_240_8BPP::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // if(x>319)
    // [948] if(bitmap_320_x_240_8BPP::x#1<=$13f) goto bitmap_320_x_240_8BPP::@36 -- vwuz1_le_vwuc1_then_la1 
    lda.z x+1
    cmp #>$13f
    bne !+
    lda.z x
    cmp #<$13f
  !:
    bcc __b3
    beq __b3
    // [934] phi from bitmap_320_x_240_8BPP::@35 to bitmap_320_x_240_8BPP::@3 [phi:bitmap_320_x_240_8BPP::@35->bitmap_320_x_240_8BPP::@3]
    // [934] phi bitmap_320_x_240_8BPP::color#2 = bitmap_320_x_240_8BPP::color#1 [phi:bitmap_320_x_240_8BPP::@35->bitmap_320_x_240_8BPP::@3#0] -- register_copy 
    // [934] phi bitmap_320_x_240_8BPP::x#3 = 0 [phi:bitmap_320_x_240_8BPP::@35->bitmap_320_x_240_8BPP::@3#1] -- vwuz1=vbuc1 
    lda #<0
    sta.z x
    sta.z x+1
    jmp __b3
    // [949] phi from bitmap_320_x_240_8BPP::@35 to bitmap_320_x_240_8BPP::@36 [phi:bitmap_320_x_240_8BPP::@35->bitmap_320_x_240_8BPP::@36]
    // bitmap_320_x_240_8BPP::@36
    // [934] phi from bitmap_320_x_240_8BPP::@36 to bitmap_320_x_240_8BPP::@3 [phi:bitmap_320_x_240_8BPP::@36->bitmap_320_x_240_8BPP::@3]
    // [934] phi bitmap_320_x_240_8BPP::color#2 = bitmap_320_x_240_8BPP::color#1 [phi:bitmap_320_x_240_8BPP::@36->bitmap_320_x_240_8BPP::@3#0] -- register_copy 
    // [934] phi bitmap_320_x_240_8BPP::x#3 = bitmap_320_x_240_8BPP::x#1 [phi:bitmap_320_x_240_8BPP::@36->bitmap_320_x_240_8BPP::@3#1] -- register_copy 
    // [950] phi from bitmap_320_x_240_8BPP::@21 to bitmap_320_x_240_8BPP::@2 [phi:bitmap_320_x_240_8BPP::@21->bitmap_320_x_240_8BPP::@2]
    // bitmap_320_x_240_8BPP::@2
  __b2:
    // rand()
    // [951] call rand 
    // [1903] phi from bitmap_320_x_240_8BPP::@2 to rand [phi:bitmap_320_x_240_8BPP::@2->rand]
    // [1903] phi rand_state#50 = rand_state#112 [phi:bitmap_320_x_240_8BPP::@2->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [952] rand::return#27 = rand::return#0
    // bitmap_320_x_240_8BPP::@22
    // modr16u(rand(),320,0)
    // [953] modr16u::dividend#21 = rand::return#27
    // [954] call modr16u 
    // [1912] phi from bitmap_320_x_240_8BPP::@22 to modr16u [phi:bitmap_320_x_240_8BPP::@22->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_8BPP::@22->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#21 [phi:bitmap_320_x_240_8BPP::@22->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [955] modr16u::return#22 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_1
    lda.z modr16u.return+1
    sta.z modr16u.return_1+1
    // bitmap_320_x_240_8BPP::@23
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&255)
    // [956] bitmap_line::x0#10 = modr16u::return#22
    // rand()
    // [957] call rand 
    // [1903] phi from bitmap_320_x_240_8BPP::@23 to rand [phi:bitmap_320_x_240_8BPP::@23->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_8BPP::@23->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [958] rand::return#28 = rand::return#0
    // bitmap_320_x_240_8BPP::@24
    // modr16u(rand(),320,0)
    // [959] modr16u::dividend#22 = rand::return#28
    // [960] call modr16u 
    // [1912] phi from bitmap_320_x_240_8BPP::@24 to modr16u [phi:bitmap_320_x_240_8BPP::@24->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_8BPP::@24->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#22 [phi:bitmap_320_x_240_8BPP::@24->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [961] modr16u::return#23 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_2
    lda.z modr16u.return+1
    sta.z modr16u.return_2+1
    // bitmap_320_x_240_8BPP::@25
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&255)
    // [962] bitmap_line::x1#10 = modr16u::return#23
    // rand()
    // [963] call rand 
    // [1903] phi from bitmap_320_x_240_8BPP::@25 to rand [phi:bitmap_320_x_240_8BPP::@25->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_8BPP::@25->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [964] rand::return#29 = rand::return#0
    // bitmap_320_x_240_8BPP::@26
    // modr16u(rand(),200,0)
    // [965] modr16u::dividend#23 = rand::return#29
    // [966] call modr16u 
    // [1912] phi from bitmap_320_x_240_8BPP::@26 to modr16u [phi:bitmap_320_x_240_8BPP::@26->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_8BPP::@26->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#23 [phi:bitmap_320_x_240_8BPP::@26->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [967] modr16u::return#24 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_3
    lda.z modr16u.return+1
    sta.z modr16u.return_3+1
    // bitmap_320_x_240_8BPP::@27
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&255)
    // [968] bitmap_line::y0#10 = modr16u::return#24
    // rand()
    // [969] call rand 
    // [1903] phi from bitmap_320_x_240_8BPP::@27 to rand [phi:bitmap_320_x_240_8BPP::@27->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_8BPP::@27->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [970] rand::return#30 = rand::return#0
    // bitmap_320_x_240_8BPP::@28
    // modr16u(rand(),200,0)
    // [971] modr16u::dividend#24 = rand::return#30
    // [972] call modr16u 
    // [1912] phi from bitmap_320_x_240_8BPP::@28 to modr16u [phi:bitmap_320_x_240_8BPP::@28->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_8BPP::@28->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#24 [phi:bitmap_320_x_240_8BPP::@28->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [973] modr16u::return#25 = modr16u::return#0
    // bitmap_320_x_240_8BPP::@29
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&255)
    // [974] bitmap_line::y1#10 = modr16u::return#25
    // rand()
    // [975] call rand 
    // [1903] phi from bitmap_320_x_240_8BPP::@29 to rand [phi:bitmap_320_x_240_8BPP::@29->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_8BPP::@29->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [976] rand::return#31 = rand::return#0
    // bitmap_320_x_240_8BPP::@30
    // [977] bitmap_320_x_240_8BPP::$37 = rand::return#31
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&255)
    // [978] bitmap_line::c#10 = bitmap_320_x_240_8BPP::$37 & $ff -- vbuxx=vwuz1_band_vbuc1 
    lda #$ff
    and.z __37
    tax
    // [979] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_8BPP::@30 to bitmap_line [phi:bitmap_320_x_240_8BPP::@30->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#10 [phi:bitmap_320_x_240_8BPP::@30->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = bitmap_line::y1#10 [phi:bitmap_320_x_240_8BPP::@30->bitmap_line#1] -- register_copy 
    // [1832] phi bitmap_line::y0#12 = bitmap_line::y0#10 [phi:bitmap_320_x_240_8BPP::@30->bitmap_line#2] -- register_copy 
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#10 [phi:bitmap_320_x_240_8BPP::@30->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#10 [phi:bitmap_320_x_240_8BPP::@30->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    jmp __b1
  .segment Data
    s1: .text @"color depth 8 bits per pixel.\n"
    .byte 0
    s3: .text @"graphics in 256 colors.\n"
    .byte 0
}
.segment Code
  // bitmap_320_x_240_4BPP
bitmap_320_x_240_4BPP: {
    .label __37 = $8d
    .label color = $30
    .label x = $2e
    // memcpy_in_vram(1, 0xF000, VERA_INC_1, 0, 0xF800, VERA_INC_1, 256*8)
    // [981] call memcpy_in_vram 
  // Before we configure the bitmap pane into vera  memory we need to re-arrange a few things!
  // It is better to load all in bank 0, but then there is an issue.
  // So the default CX16 character set is located in bank 0, at address 0xF800.
  // So we need to move this character set to bank 1, suggested is at address 0xF000.
  // The CX16 by default writes textual output to layer 1 in text mode, so we need to
  // realign the moved character set to 0xf000 as the new tile base for layer 1.
  // We also will need to realign for layer 1 the map base from 0x00000 to 0x14000.
  // This is now all easily done with a few statements in the new kickc vera lib ...
    // [1635] phi from bitmap_320_x_240_4BPP to memcpy_in_vram [phi:bitmap_320_x_240_4BPP->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_4BPP->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 1 [phi:bitmap_320_x_240_4BPP->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #1
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 61440 [phi:bitmap_320_x_240_4BPP->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.dest
    lda #>$f000
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:bitmap_320_x_240_4BPP->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #0
    // [1635] phi memcpy_in_vram::src#16 = (void*) 63488 [phi:bitmap_320_x_240_4BPP->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.src
    lda #>$f800
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // [982] phi from bitmap_320_x_240_4BPP to bitmap_320_x_240_4BPP::@12 [phi:bitmap_320_x_240_4BPP->bitmap_320_x_240_4BPP::@12]
    // bitmap_320_x_240_4BPP::@12
    // vera_layer_mode_tile(1, 0x14000, 0x1F000, 128, 64, 8, 8, 1)
    // [983] call vera_layer_mode_tile 
  // We copy the 128 character set of 8 bytes each.
    // [1513] phi from bitmap_320_x_240_4BPP::@12 to vera_layer_mode_tile [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $1f000 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $14000 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:bitmap_320_x_240_4BPP::@12->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_mode_tile
    // [984] phi from bitmap_320_x_240_4BPP::@12 to bitmap_320_x_240_4BPP::@13 [phi:bitmap_320_x_240_4BPP::@12->bitmap_320_x_240_4BPP::@13]
    // bitmap_320_x_240_4BPP::@13
    // vera_layer_mode_bitmap(0, (dword)0x00000, 320, 4)
    // [985] call vera_layer_mode_bitmap 
    // [1708] phi from bitmap_320_x_240_4BPP::@13 to vera_layer_mode_bitmap [phi:bitmap_320_x_240_4BPP::@13->vera_layer_mode_bitmap]
    // [1708] phi vera_layer_mode_bitmap::mapwidth#10 = $140 [phi:bitmap_320_x_240_4BPP::@13->vera_layer_mode_bitmap#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z vera_layer_mode_bitmap.mapwidth
    lda #>$140
    sta.z vera_layer_mode_bitmap.mapwidth+1
    // [1708] phi vera_layer_mode_bitmap::color_depth#6 = 4 [phi:bitmap_320_x_240_4BPP::@13->vera_layer_mode_bitmap#1] -- vwuz1=vbuc1 
    lda #<4
    sta.z vera_layer_mode_bitmap.color_depth
    lda #>4
    sta.z vera_layer_mode_bitmap.color_depth+1
    jsr vera_layer_mode_bitmap
    // [986] phi from bitmap_320_x_240_4BPP::@13 to bitmap_320_x_240_4BPP::@14 [phi:bitmap_320_x_240_4BPP::@13->bitmap_320_x_240_4BPP::@14]
    // bitmap_320_x_240_4BPP::@14
    // screenlayer(1)
    // [987] call screenlayer 
    jsr screenlayer
    // bitmap_320_x_240_4BPP::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [988] vera_layer_set_textcolor::layer#31 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [989] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_4BPP::textcolor1 to vera_layer_set_textcolor [phi:bitmap_320_x_240_4BPP::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_4BPP::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#31 [phi:bitmap_320_x_240_4BPP::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_4BPP::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [990] vera_layer_set_backcolor::layer#23 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [991] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_4BPP::bgcolor1 to vera_layer_set_backcolor [phi:bitmap_320_x_240_4BPP::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_4BPP::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#23 [phi:bitmap_320_x_240_4BPP::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [992] phi from bitmap_320_x_240_4BPP::bgcolor1 to bitmap_320_x_240_4BPP::@7 [phi:bitmap_320_x_240_4BPP::bgcolor1->bitmap_320_x_240_4BPP::@7]
    // bitmap_320_x_240_4BPP::@7
    // clrscr()
    // [993] call clrscr 
    jsr clrscr
    // [994] phi from bitmap_320_x_240_4BPP::@7 to bitmap_320_x_240_4BPP::@15 [phi:bitmap_320_x_240_4BPP::@7->bitmap_320_x_240_4BPP::@15]
    // bitmap_320_x_240_4BPP::@15
    // gotoxy(0,25)
    // [995] call gotoxy 
    // [222] phi from bitmap_320_x_240_4BPP::@15 to gotoxy [phi:bitmap_320_x_240_4BPP::@15->gotoxy]
    // [222] phi gotoxy::y#35 = $19 [phi:bitmap_320_x_240_4BPP::@15->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$19
    jsr gotoxy
    // [996] phi from bitmap_320_x_240_4BPP::@15 to bitmap_320_x_240_4BPP::@16 [phi:bitmap_320_x_240_4BPP::@15->bitmap_320_x_240_4BPP::@16]
    // bitmap_320_x_240_4BPP::@16
    // printf("vera in bitmap mode,\n")
    // [997] call cputs 
    // [267] phi from bitmap_320_x_240_4BPP::@16 to cputs [phi:bitmap_320_x_240_4BPP::@16->cputs]
    // [267] phi cputs::s#124 = string_8 [phi:bitmap_320_x_240_4BPP::@16->cputs#0] -- pbuz1=pbuc1 
    lda #<string_8
    sta.z cputs.s
    lda #>string_8
    sta.z cputs.s+1
    jsr cputs
    // [998] phi from bitmap_320_x_240_4BPP::@16 to bitmap_320_x_240_4BPP::@17 [phi:bitmap_320_x_240_4BPP::@16->bitmap_320_x_240_4BPP::@17]
    // bitmap_320_x_240_4BPP::@17
    // printf("color depth 4 bits per pixel.\n")
    // [999] call cputs 
    // [267] phi from bitmap_320_x_240_4BPP::@17 to cputs [phi:bitmap_320_x_240_4BPP::@17->cputs]
    // [267] phi cputs::s#124 = bitmap_320_x_240_4BPP::s1 [phi:bitmap_320_x_240_4BPP::@17->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [1000] phi from bitmap_320_x_240_4BPP::@17 to bitmap_320_x_240_4BPP::@18 [phi:bitmap_320_x_240_4BPP::@17->bitmap_320_x_240_4BPP::@18]
    // bitmap_320_x_240_4BPP::@18
    // printf("in this mode, it is possible to display\n")
    // [1001] call cputs 
    // [267] phi from bitmap_320_x_240_4BPP::@18 to cputs [phi:bitmap_320_x_240_4BPP::@18->cputs]
    // [267] phi cputs::s#124 = string_10 [phi:bitmap_320_x_240_4BPP::@18->cputs#0] -- pbuz1=pbuc1 
    lda #<string_10
    sta.z cputs.s
    lda #>string_10
    sta.z cputs.s+1
    jsr cputs
    // [1002] phi from bitmap_320_x_240_4BPP::@18 to bitmap_320_x_240_4BPP::@19 [phi:bitmap_320_x_240_4BPP::@18->bitmap_320_x_240_4BPP::@19]
    // bitmap_320_x_240_4BPP::@19
    // printf("graphics in 16 colors.\n")
    // [1003] call cputs 
    // [267] phi from bitmap_320_x_240_4BPP::@19 to cputs [phi:bitmap_320_x_240_4BPP::@19->cputs]
    // [267] phi cputs::s#124 = bitmap_320_x_240_4BPP::s3 [phi:bitmap_320_x_240_4BPP::@19->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // bitmap_320_x_240_4BPP::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [1004] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [1005] phi from bitmap_320_x_240_4BPP::vera_layer_show1 to bitmap_320_x_240_4BPP::@8 [phi:bitmap_320_x_240_4BPP::vera_layer_show1->bitmap_320_x_240_4BPP::@8]
    // bitmap_320_x_240_4BPP::@8
    // bitmap_init(0, 0x00000)
    // [1006] call bitmap_init 
    jsr bitmap_init
    // [1007] phi from bitmap_320_x_240_4BPP::@8 to bitmap_320_x_240_4BPP::@20 [phi:bitmap_320_x_240_4BPP::@8->bitmap_320_x_240_4BPP::@20]
    // bitmap_320_x_240_4BPP::@20
    // bitmap_clear()
    // [1008] call bitmap_clear 
    jsr bitmap_clear
    // [1009] phi from bitmap_320_x_240_4BPP::@20 to bitmap_320_x_240_4BPP::@21 [phi:bitmap_320_x_240_4BPP::@20->bitmap_320_x_240_4BPP::@21]
    // bitmap_320_x_240_4BPP::@21
    // gotoxy(0,29)
    // [1010] call gotoxy 
    // [222] phi from bitmap_320_x_240_4BPP::@21 to gotoxy [phi:bitmap_320_x_240_4BPP::@21->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_4BPP::@21->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_4BPP::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1011] vera_layer_set_textcolor::layer#32 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1012] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_4BPP::textcolor2 to vera_layer_set_textcolor [phi:bitmap_320_x_240_4BPP::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_4BPP::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#32 [phi:bitmap_320_x_240_4BPP::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1013] phi from bitmap_320_x_240_4BPP::textcolor2 to bitmap_320_x_240_4BPP::@9 [phi:bitmap_320_x_240_4BPP::textcolor2->bitmap_320_x_240_4BPP::@9]
    // bitmap_320_x_240_4BPP::@9
    // printf("press a key ...")
    // [1014] call cputs 
    // [267] phi from bitmap_320_x_240_4BPP::@9 to cputs [phi:bitmap_320_x_240_4BPP::@9->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_4BPP::@9->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1015] phi from bitmap_320_x_240_4BPP::@31 bitmap_320_x_240_4BPP::@9 to bitmap_320_x_240_4BPP::@1 [phi:bitmap_320_x_240_4BPP::@31/bitmap_320_x_240_4BPP::@9->bitmap_320_x_240_4BPP::@1]
    // [1015] phi rand_state#107 = rand_state#2 [phi:bitmap_320_x_240_4BPP::@31/bitmap_320_x_240_4BPP::@9->bitmap_320_x_240_4BPP::@1#0] -- register_copy 
    // bitmap_320_x_240_4BPP::@1
  __b1:
    // fgetc()
    // [1016] call fgetc 
    jsr fgetc
    // [1017] fgetc::return#20 = fgetc::return#1
    // bitmap_320_x_240_4BPP::@22
    // [1018] bitmap_320_x_240_4BPP::$27 = fgetc::return#20
    // while(!fgetc())
    // [1019] if(0==bitmap_320_x_240_4BPP::$27) goto bitmap_320_x_240_4BPP::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    bne !__b2+
    jmp __b2
  !__b2:
    // bitmap_320_x_240_4BPP::textcolor3
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1020] vera_layer_set_textcolor::layer#33 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1021] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_4BPP::textcolor3 to vera_layer_set_textcolor [phi:bitmap_320_x_240_4BPP::textcolor3->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_4BPP::textcolor3->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#33 [phi:bitmap_320_x_240_4BPP::textcolor3->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_4BPP::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1022] vera_layer_set_backcolor::layer#24 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1023] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_4BPP::bgcolor2 to vera_layer_set_backcolor [phi:bitmap_320_x_240_4BPP::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_4BPP::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#24 [phi:bitmap_320_x_240_4BPP::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1024] phi from bitmap_320_x_240_4BPP::bgcolor2 to bitmap_320_x_240_4BPP::@10 [phi:bitmap_320_x_240_4BPP::bgcolor2->bitmap_320_x_240_4BPP::@10]
    // bitmap_320_x_240_4BPP::@10
    // clrscr()
    // [1025] call clrscr 
    jsr clrscr
    // [1026] phi from bitmap_320_x_240_4BPP::@10 to bitmap_320_x_240_4BPP::@32 [phi:bitmap_320_x_240_4BPP::@10->bitmap_320_x_240_4BPP::@32]
    // bitmap_320_x_240_4BPP::@32
    // gotoxy(0,26)
    // [1027] call gotoxy 
    // [222] phi from bitmap_320_x_240_4BPP::@32 to gotoxy [phi:bitmap_320_x_240_4BPP::@32->gotoxy]
    // [222] phi gotoxy::y#35 = $1a [phi:bitmap_320_x_240_4BPP::@32->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1a
    jsr gotoxy
    // [1028] phi from bitmap_320_x_240_4BPP::@32 to bitmap_320_x_240_4BPP::@33 [phi:bitmap_320_x_240_4BPP::@32->bitmap_320_x_240_4BPP::@33]
    // bitmap_320_x_240_4BPP::@33
    // printf("here you see all the colors possible.\n")
    // [1029] call cputs 
    // [267] phi from bitmap_320_x_240_4BPP::@33 to cputs [phi:bitmap_320_x_240_4BPP::@33->cputs]
    // [267] phi cputs::s#124 = string_13 [phi:bitmap_320_x_240_4BPP::@33->cputs#0] -- pbuz1=pbuc1 
    lda #<string_13
    sta.z cputs.s
    lda #>string_13
    sta.z cputs.s+1
    jsr cputs
    // [1030] phi from bitmap_320_x_240_4BPP::@33 to bitmap_320_x_240_4BPP::@34 [phi:bitmap_320_x_240_4BPP::@33->bitmap_320_x_240_4BPP::@34]
    // bitmap_320_x_240_4BPP::@34
    // gotoxy(0,29)
    // [1031] call gotoxy 
    // [222] phi from bitmap_320_x_240_4BPP::@34 to gotoxy [phi:bitmap_320_x_240_4BPP::@34->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_4BPP::@34->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_4BPP::textcolor4
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1032] vera_layer_set_textcolor::layer#34 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1033] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_4BPP::textcolor4 to vera_layer_set_textcolor [phi:bitmap_320_x_240_4BPP::textcolor4->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_4BPP::textcolor4->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#34 [phi:bitmap_320_x_240_4BPP::textcolor4->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1034] phi from bitmap_320_x_240_4BPP::textcolor4 to bitmap_320_x_240_4BPP::@11 [phi:bitmap_320_x_240_4BPP::textcolor4->bitmap_320_x_240_4BPP::@11]
    // bitmap_320_x_240_4BPP::@11
    // printf("press a key ...")
    // [1035] call cputs 
    // [267] phi from bitmap_320_x_240_4BPP::@11 to cputs [phi:bitmap_320_x_240_4BPP::@11->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_4BPP::@11->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1036] phi from bitmap_320_x_240_4BPP::@11 to bitmap_320_x_240_4BPP::@3 [phi:bitmap_320_x_240_4BPP::@11->bitmap_320_x_240_4BPP::@3]
    // [1036] phi bitmap_320_x_240_4BPP::color#3 = 0 [phi:bitmap_320_x_240_4BPP::@11->bitmap_320_x_240_4BPP::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1036] phi bitmap_320_x_240_4BPP::x#3 = 0 [phi:bitmap_320_x_240_4BPP::@11->bitmap_320_x_240_4BPP::@3#1] -- vwuz1=vwuc1 
    sta.z x
    sta.z x+1
    // bitmap_320_x_240_4BPP::@3
  __b3:
    // fgetc()
    // [1037] call fgetc 
    jsr fgetc
    // [1038] fgetc::return#21 = fgetc::return#1
    // bitmap_320_x_240_4BPP::@35
    // [1039] bitmap_320_x_240_4BPP::$40 = fgetc::return#21
    // while(!fgetc())
    // [1040] if(0==bitmap_320_x_240_4BPP::$40) goto bitmap_320_x_240_4BPP::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // [1041] phi from bitmap_320_x_240_4BPP::@35 to bitmap_320_x_240_4BPP::@5 [phi:bitmap_320_x_240_4BPP::@35->bitmap_320_x_240_4BPP::@5]
    // bitmap_320_x_240_4BPP::@5
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [1042] call memcpy_in_vram 
    // [1635] phi from bitmap_320_x_240_4BPP::@5 to memcpy_in_vram [phi:bitmap_320_x_240_4BPP::@5->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_4BPP::@5->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:bitmap_320_x_240_4BPP::@5->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:bitmap_320_x_240_4BPP::@5->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:bitmap_320_x_240_4BPP::@5->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:bitmap_320_x_240_4BPP::@5->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // bitmap_320_x_240_4BPP::@return
    // }
    // [1043] return 
    rts
    // bitmap_320_x_240_4BPP::@4
  __b4:
    // bitmap_line(x, x, 0, 199, color)
    // [1044] bitmap_line::x0#9 = bitmap_320_x_240_4BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x0
    lda.z x+1
    sta.z bitmap_line.x0+1
    // [1045] bitmap_line::x1#9 = bitmap_320_x_240_4BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x1
    lda.z x+1
    sta.z bitmap_line.x1+1
    // [1046] bitmap_line::c#9 = bitmap_320_x_240_4BPP::color#3 -- vbuxx=vbuz1 
    ldx.z color
    // [1047] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_4BPP::@4 to bitmap_line [phi:bitmap_320_x_240_4BPP::@4->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#9 [phi:bitmap_320_x_240_4BPP::@4->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = $c7 [phi:bitmap_320_x_240_4BPP::@4->bitmap_line#1] -- vwuz1=vbuc1 
    lda #<$c7
    sta.z bitmap_line.y1
    lda #>$c7
    sta.z bitmap_line.y1+1
    // [1832] phi bitmap_line::y0#12 = 0 [phi:bitmap_320_x_240_4BPP::@4->bitmap_line#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z bitmap_line.y0
    sta.z bitmap_line.y0+1
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#9 [phi:bitmap_320_x_240_4BPP::@4->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#9 [phi:bitmap_320_x_240_4BPP::@4->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    // bitmap_320_x_240_4BPP::@36
    // color++;
    // [1048] bitmap_320_x_240_4BPP::color#1 = ++ bitmap_320_x_240_4BPP::color#3 -- vbuz1=_inc_vbuz1 
    inc.z color
    // if(color>15)
    // [1049] if(bitmap_320_x_240_4BPP::color#1<$f+1) goto bitmap_320_x_240_4BPP::@38 -- vbuz1_lt_vbuc1_then_la1 
    lda.z color
    cmp #$f+1
    bcc __b6
    // [1051] phi from bitmap_320_x_240_4BPP::@36 to bitmap_320_x_240_4BPP::@6 [phi:bitmap_320_x_240_4BPP::@36->bitmap_320_x_240_4BPP::@6]
    // [1051] phi bitmap_320_x_240_4BPP::color#7 = 0 [phi:bitmap_320_x_240_4BPP::@36->bitmap_320_x_240_4BPP::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1050] phi from bitmap_320_x_240_4BPP::@36 to bitmap_320_x_240_4BPP::@38 [phi:bitmap_320_x_240_4BPP::@36->bitmap_320_x_240_4BPP::@38]
    // bitmap_320_x_240_4BPP::@38
    // [1051] phi from bitmap_320_x_240_4BPP::@38 to bitmap_320_x_240_4BPP::@6 [phi:bitmap_320_x_240_4BPP::@38->bitmap_320_x_240_4BPP::@6]
    // [1051] phi bitmap_320_x_240_4BPP::color#7 = bitmap_320_x_240_4BPP::color#1 [phi:bitmap_320_x_240_4BPP::@38->bitmap_320_x_240_4BPP::@6#0] -- register_copy 
    // bitmap_320_x_240_4BPP::@6
  __b6:
    // x++;
    // [1052] bitmap_320_x_240_4BPP::x#1 = ++ bitmap_320_x_240_4BPP::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // if(x>319)
    // [1053] if(bitmap_320_x_240_4BPP::x#1<=$13f) goto bitmap_320_x_240_4BPP::@37 -- vwuz1_le_vwuc1_then_la1 
    lda.z x+1
    cmp #>$13f
    bne !+
    lda.z x
    cmp #<$13f
  !:
    bcc __b3
    beq __b3
    // [1036] phi from bitmap_320_x_240_4BPP::@6 to bitmap_320_x_240_4BPP::@3 [phi:bitmap_320_x_240_4BPP::@6->bitmap_320_x_240_4BPP::@3]
    // [1036] phi bitmap_320_x_240_4BPP::color#3 = bitmap_320_x_240_4BPP::color#7 [phi:bitmap_320_x_240_4BPP::@6->bitmap_320_x_240_4BPP::@3#0] -- register_copy 
    // [1036] phi bitmap_320_x_240_4BPP::x#3 = 0 [phi:bitmap_320_x_240_4BPP::@6->bitmap_320_x_240_4BPP::@3#1] -- vwuz1=vbuc1 
    lda #<0
    sta.z x
    sta.z x+1
    jmp __b3
    // [1054] phi from bitmap_320_x_240_4BPP::@6 to bitmap_320_x_240_4BPP::@37 [phi:bitmap_320_x_240_4BPP::@6->bitmap_320_x_240_4BPP::@37]
    // bitmap_320_x_240_4BPP::@37
    // [1036] phi from bitmap_320_x_240_4BPP::@37 to bitmap_320_x_240_4BPP::@3 [phi:bitmap_320_x_240_4BPP::@37->bitmap_320_x_240_4BPP::@3]
    // [1036] phi bitmap_320_x_240_4BPP::color#3 = bitmap_320_x_240_4BPP::color#7 [phi:bitmap_320_x_240_4BPP::@37->bitmap_320_x_240_4BPP::@3#0] -- register_copy 
    // [1036] phi bitmap_320_x_240_4BPP::x#3 = bitmap_320_x_240_4BPP::x#1 [phi:bitmap_320_x_240_4BPP::@37->bitmap_320_x_240_4BPP::@3#1] -- register_copy 
    // [1055] phi from bitmap_320_x_240_4BPP::@22 to bitmap_320_x_240_4BPP::@2 [phi:bitmap_320_x_240_4BPP::@22->bitmap_320_x_240_4BPP::@2]
    // bitmap_320_x_240_4BPP::@2
  __b2:
    // rand()
    // [1056] call rand 
    // [1903] phi from bitmap_320_x_240_4BPP::@2 to rand [phi:bitmap_320_x_240_4BPP::@2->rand]
    // [1903] phi rand_state#50 = rand_state#107 [phi:bitmap_320_x_240_4BPP::@2->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1057] rand::return#22 = rand::return#0
    // bitmap_320_x_240_4BPP::@23
    // modr16u(rand(),320,0)
    // [1058] modr16u::dividend#17 = rand::return#22
    // [1059] call modr16u 
    // [1912] phi from bitmap_320_x_240_4BPP::@23 to modr16u [phi:bitmap_320_x_240_4BPP::@23->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_4BPP::@23->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#17 [phi:bitmap_320_x_240_4BPP::@23->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [1060] modr16u::return#18 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_1
    lda.z modr16u.return+1
    sta.z modr16u.return_1+1
    // bitmap_320_x_240_4BPP::@24
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&15)
    // [1061] bitmap_line::x0#8 = modr16u::return#18
    // rand()
    // [1062] call rand 
    // [1903] phi from bitmap_320_x_240_4BPP::@24 to rand [phi:bitmap_320_x_240_4BPP::@24->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_4BPP::@24->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1063] rand::return#23 = rand::return#0
    // bitmap_320_x_240_4BPP::@25
    // modr16u(rand(),320,0)
    // [1064] modr16u::dividend#18 = rand::return#23
    // [1065] call modr16u 
    // [1912] phi from bitmap_320_x_240_4BPP::@25 to modr16u [phi:bitmap_320_x_240_4BPP::@25->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_4BPP::@25->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#18 [phi:bitmap_320_x_240_4BPP::@25->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [1066] modr16u::return#19 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_2
    lda.z modr16u.return+1
    sta.z modr16u.return_2+1
    // bitmap_320_x_240_4BPP::@26
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&15)
    // [1067] bitmap_line::x1#8 = modr16u::return#19
    // rand()
    // [1068] call rand 
    // [1903] phi from bitmap_320_x_240_4BPP::@26 to rand [phi:bitmap_320_x_240_4BPP::@26->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_4BPP::@26->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1069] rand::return#24 = rand::return#0
    // bitmap_320_x_240_4BPP::@27
    // modr16u(rand(),200,0)
    // [1070] modr16u::dividend#19 = rand::return#24
    // [1071] call modr16u 
    // [1912] phi from bitmap_320_x_240_4BPP::@27 to modr16u [phi:bitmap_320_x_240_4BPP::@27->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_4BPP::@27->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#19 [phi:bitmap_320_x_240_4BPP::@27->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [1072] modr16u::return#20 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_3
    lda.z modr16u.return+1
    sta.z modr16u.return_3+1
    // bitmap_320_x_240_4BPP::@28
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&15)
    // [1073] bitmap_line::y0#8 = modr16u::return#20
    // rand()
    // [1074] call rand 
    // [1903] phi from bitmap_320_x_240_4BPP::@28 to rand [phi:bitmap_320_x_240_4BPP::@28->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_4BPP::@28->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1075] rand::return#25 = rand::return#0
    // bitmap_320_x_240_4BPP::@29
    // modr16u(rand(),200,0)
    // [1076] modr16u::dividend#20 = rand::return#25
    // [1077] call modr16u 
    // [1912] phi from bitmap_320_x_240_4BPP::@29 to modr16u [phi:bitmap_320_x_240_4BPP::@29->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_4BPP::@29->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#20 [phi:bitmap_320_x_240_4BPP::@29->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [1078] modr16u::return#21 = modr16u::return#0
    // bitmap_320_x_240_4BPP::@30
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&15)
    // [1079] bitmap_line::y1#8 = modr16u::return#21
    // rand()
    // [1080] call rand 
    // [1903] phi from bitmap_320_x_240_4BPP::@30 to rand [phi:bitmap_320_x_240_4BPP::@30->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_4BPP::@30->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1081] rand::return#26 = rand::return#0
    // bitmap_320_x_240_4BPP::@31
    // [1082] bitmap_320_x_240_4BPP::$37 = rand::return#26
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&15)
    // [1083] bitmap_line::c#8 = bitmap_320_x_240_4BPP::$37 & $f -- vbuxx=vwuz1_band_vbuc1 
    lda #$f
    and.z __37
    tax
    // [1084] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_4BPP::@31 to bitmap_line [phi:bitmap_320_x_240_4BPP::@31->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#8 [phi:bitmap_320_x_240_4BPP::@31->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = bitmap_line::y1#8 [phi:bitmap_320_x_240_4BPP::@31->bitmap_line#1] -- register_copy 
    // [1832] phi bitmap_line::y0#12 = bitmap_line::y0#8 [phi:bitmap_320_x_240_4BPP::@31->bitmap_line#2] -- register_copy 
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#8 [phi:bitmap_320_x_240_4BPP::@31->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#8 [phi:bitmap_320_x_240_4BPP::@31->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    jmp __b1
  .segment Data
    s1: .text @"color depth 4 bits per pixel.\n"
    .byte 0
    s3: .text @"graphics in 16 colors.\n"
    .byte 0
}
.segment Code
  // bitmap_640_x_480_2BPP
bitmap_640_x_480_2BPP: {
    .label __37 = $8d
    .label color = $33
    .label x = $31
    // memcpy_in_vram(1, 0xF000, VERA_INC_1, 0, 0xF800, VERA_INC_1, 256*8)
    // [1086] call memcpy_in_vram 
  // Before we configure the bitmap pane into vera  memory we need to re-arrange a few things!
  // It is better to load all in bank 0, but then there is an issue.
  // So the default CX16 character set is located in bank 0, at address 0xF800.
  // So we need to move this character set to bank 1, suggested is at address 0xF000.
  // The CX16 by default writes textual output to layer 1 in text mode, so we need to
  // realign the moved character set to 0xf000 as the new tile base for layer 1.
  // We also will need to realign for layer 1 the map base from 0x00000 to 0x14000.
  // This is now all easily done with a few statements in the new kickc vera lib ...
    // [1635] phi from bitmap_640_x_480_2BPP to memcpy_in_vram [phi:bitmap_640_x_480_2BPP->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_640_x_480_2BPP->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 1 [phi:bitmap_640_x_480_2BPP->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #1
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 61440 [phi:bitmap_640_x_480_2BPP->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.dest
    lda #>$f000
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:bitmap_640_x_480_2BPP->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #0
    // [1635] phi memcpy_in_vram::src#16 = (void*) 63488 [phi:bitmap_640_x_480_2BPP->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.src
    lda #>$f800
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // [1087] phi from bitmap_640_x_480_2BPP to bitmap_640_x_480_2BPP::@12 [phi:bitmap_640_x_480_2BPP->bitmap_640_x_480_2BPP::@12]
    // bitmap_640_x_480_2BPP::@12
    // vera_layer_mode_tile(1, 0x14000, 0x1F000, 128, 64, 8, 8, 1)
    // [1088] call vera_layer_mode_tile 
  // We copy the 128 character set of 8 bytes each.
    // [1513] phi from bitmap_640_x_480_2BPP::@12 to vera_layer_mode_tile [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $1f000 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $14000 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:bitmap_640_x_480_2BPP::@12->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_mode_tile
    // [1089] phi from bitmap_640_x_480_2BPP::@12 to bitmap_640_x_480_2BPP::@13 [phi:bitmap_640_x_480_2BPP::@12->bitmap_640_x_480_2BPP::@13]
    // bitmap_640_x_480_2BPP::@13
    // vera_layer_mode_bitmap(0, (dword)0x00000, 640, 2)
    // [1090] call vera_layer_mode_bitmap 
    // [1708] phi from bitmap_640_x_480_2BPP::@13 to vera_layer_mode_bitmap [phi:bitmap_640_x_480_2BPP::@13->vera_layer_mode_bitmap]
    // [1708] phi vera_layer_mode_bitmap::mapwidth#10 = $280 [phi:bitmap_640_x_480_2BPP::@13->vera_layer_mode_bitmap#0] -- vwuz1=vwuc1 
    lda #<$280
    sta.z vera_layer_mode_bitmap.mapwidth
    lda #>$280
    sta.z vera_layer_mode_bitmap.mapwidth+1
    // [1708] phi vera_layer_mode_bitmap::color_depth#6 = 2 [phi:bitmap_640_x_480_2BPP::@13->vera_layer_mode_bitmap#1] -- vwuz1=vbuc1 
    lda #<2
    sta.z vera_layer_mode_bitmap.color_depth
    lda #>2
    sta.z vera_layer_mode_bitmap.color_depth+1
    jsr vera_layer_mode_bitmap
    // [1091] phi from bitmap_640_x_480_2BPP::@13 to bitmap_640_x_480_2BPP::@14 [phi:bitmap_640_x_480_2BPP::@13->bitmap_640_x_480_2BPP::@14]
    // bitmap_640_x_480_2BPP::@14
    // screenlayer(1)
    // [1092] call screenlayer 
    jsr screenlayer
    // bitmap_640_x_480_2BPP::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1093] vera_layer_set_textcolor::layer#27 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1094] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_2BPP::textcolor1 to vera_layer_set_textcolor [phi:bitmap_640_x_480_2BPP::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_640_x_480_2BPP::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#27 [phi:bitmap_640_x_480_2BPP::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_640_x_480_2BPP::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1095] vera_layer_set_backcolor::layer#21 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1096] call vera_layer_set_backcolor 
    // [214] phi from bitmap_640_x_480_2BPP::bgcolor1 to vera_layer_set_backcolor [phi:bitmap_640_x_480_2BPP::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_640_x_480_2BPP::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#21 [phi:bitmap_640_x_480_2BPP::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1097] phi from bitmap_640_x_480_2BPP::bgcolor1 to bitmap_640_x_480_2BPP::@7 [phi:bitmap_640_x_480_2BPP::bgcolor1->bitmap_640_x_480_2BPP::@7]
    // bitmap_640_x_480_2BPP::@7
    // clrscr()
    // [1098] call clrscr 
    jsr clrscr
    // [1099] phi from bitmap_640_x_480_2BPP::@7 to bitmap_640_x_480_2BPP::@15 [phi:bitmap_640_x_480_2BPP::@7->bitmap_640_x_480_2BPP::@15]
    // bitmap_640_x_480_2BPP::@15
    // gotoxy(0,54)
    // [1100] call gotoxy 
    // [222] phi from bitmap_640_x_480_2BPP::@15 to gotoxy [phi:bitmap_640_x_480_2BPP::@15->gotoxy]
    // [222] phi gotoxy::y#35 = $36 [phi:bitmap_640_x_480_2BPP::@15->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$36
    jsr gotoxy
    // [1101] phi from bitmap_640_x_480_2BPP::@15 to bitmap_640_x_480_2BPP::@16 [phi:bitmap_640_x_480_2BPP::@15->bitmap_640_x_480_2BPP::@16]
    // bitmap_640_x_480_2BPP::@16
    // printf("vera in bitmap mode,\n")
    // [1102] call cputs 
    // [267] phi from bitmap_640_x_480_2BPP::@16 to cputs [phi:bitmap_640_x_480_2BPP::@16->cputs]
    // [267] phi cputs::s#124 = string_8 [phi:bitmap_640_x_480_2BPP::@16->cputs#0] -- pbuz1=pbuc1 
    lda #<string_8
    sta.z cputs.s
    lda #>string_8
    sta.z cputs.s+1
    jsr cputs
    // [1103] phi from bitmap_640_x_480_2BPP::@16 to bitmap_640_x_480_2BPP::@17 [phi:bitmap_640_x_480_2BPP::@16->bitmap_640_x_480_2BPP::@17]
    // bitmap_640_x_480_2BPP::@17
    // printf("color depth 1 bits per pixel.\n")
    // [1104] call cputs 
    // [267] phi from bitmap_640_x_480_2BPP::@17 to cputs [phi:bitmap_640_x_480_2BPP::@17->cputs]
    // [267] phi cputs::s#124 = string_9 [phi:bitmap_640_x_480_2BPP::@17->cputs#0] -- pbuz1=pbuc1 
    lda #<string_9
    sta.z cputs.s
    lda #>string_9
    sta.z cputs.s+1
    jsr cputs
    // [1105] phi from bitmap_640_x_480_2BPP::@17 to bitmap_640_x_480_2BPP::@18 [phi:bitmap_640_x_480_2BPP::@17->bitmap_640_x_480_2BPP::@18]
    // bitmap_640_x_480_2BPP::@18
    // printf("in this mode, it is possible to display\n")
    // [1106] call cputs 
    // [267] phi from bitmap_640_x_480_2BPP::@18 to cputs [phi:bitmap_640_x_480_2BPP::@18->cputs]
    // [267] phi cputs::s#124 = string_10 [phi:bitmap_640_x_480_2BPP::@18->cputs#0] -- pbuz1=pbuc1 
    lda #<string_10
    sta.z cputs.s
    lda #>string_10
    sta.z cputs.s+1
    jsr cputs
    // [1107] phi from bitmap_640_x_480_2BPP::@18 to bitmap_640_x_480_2BPP::@19 [phi:bitmap_640_x_480_2BPP::@18->bitmap_640_x_480_2BPP::@19]
    // bitmap_640_x_480_2BPP::@19
    // printf("graphics in 2 colors (black or color).\n")
    // [1108] call cputs 
    // [267] phi from bitmap_640_x_480_2BPP::@19 to cputs [phi:bitmap_640_x_480_2BPP::@19->cputs]
    // [267] phi cputs::s#124 = string_11 [phi:bitmap_640_x_480_2BPP::@19->cputs#0] -- pbuz1=pbuc1 
    lda #<string_11
    sta.z cputs.s
    lda #>string_11
    sta.z cputs.s+1
    jsr cputs
    // bitmap_640_x_480_2BPP::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [1109] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [1110] phi from bitmap_640_x_480_2BPP::vera_layer_show1 to bitmap_640_x_480_2BPP::@8 [phi:bitmap_640_x_480_2BPP::vera_layer_show1->bitmap_640_x_480_2BPP::@8]
    // bitmap_640_x_480_2BPP::@8
    // bitmap_init(0, 0x00000)
    // [1111] call bitmap_init 
    jsr bitmap_init
    // [1112] phi from bitmap_640_x_480_2BPP::@8 to bitmap_640_x_480_2BPP::@20 [phi:bitmap_640_x_480_2BPP::@8->bitmap_640_x_480_2BPP::@20]
    // bitmap_640_x_480_2BPP::@20
    // bitmap_clear()
    // [1113] call bitmap_clear 
    jsr bitmap_clear
    // [1114] phi from bitmap_640_x_480_2BPP::@20 to bitmap_640_x_480_2BPP::@21 [phi:bitmap_640_x_480_2BPP::@20->bitmap_640_x_480_2BPP::@21]
    // bitmap_640_x_480_2BPP::@21
    // gotoxy(0,59)
    // [1115] call gotoxy 
    // [222] phi from bitmap_640_x_480_2BPP::@21 to gotoxy [phi:bitmap_640_x_480_2BPP::@21->gotoxy]
    // [222] phi gotoxy::y#35 = $3b [phi:bitmap_640_x_480_2BPP::@21->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$3b
    jsr gotoxy
    // bitmap_640_x_480_2BPP::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1116] vera_layer_set_textcolor::layer#28 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1117] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_2BPP::textcolor2 to vera_layer_set_textcolor [phi:bitmap_640_x_480_2BPP::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_640_x_480_2BPP::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#28 [phi:bitmap_640_x_480_2BPP::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1118] phi from bitmap_640_x_480_2BPP::textcolor2 to bitmap_640_x_480_2BPP::@9 [phi:bitmap_640_x_480_2BPP::textcolor2->bitmap_640_x_480_2BPP::@9]
    // bitmap_640_x_480_2BPP::@9
    // printf("press a key ...")
    // [1119] call cputs 
    // [267] phi from bitmap_640_x_480_2BPP::@9 to cputs [phi:bitmap_640_x_480_2BPP::@9->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_640_x_480_2BPP::@9->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1120] phi from bitmap_640_x_480_2BPP::@31 bitmap_640_x_480_2BPP::@9 to bitmap_640_x_480_2BPP::@1 [phi:bitmap_640_x_480_2BPP::@31/bitmap_640_x_480_2BPP::@9->bitmap_640_x_480_2BPP::@1]
    // [1120] phi rand_state#122 = rand_state#2 [phi:bitmap_640_x_480_2BPP::@31/bitmap_640_x_480_2BPP::@9->bitmap_640_x_480_2BPP::@1#0] -- register_copy 
    // bitmap_640_x_480_2BPP::@1
  __b1:
    // fgetc()
    // [1121] call fgetc 
    jsr fgetc
    // [1122] fgetc::return#18 = fgetc::return#1
    // bitmap_640_x_480_2BPP::@22
    // [1123] bitmap_640_x_480_2BPP::$27 = fgetc::return#18
    // while(!fgetc())
    // [1124] if(0==bitmap_640_x_480_2BPP::$27) goto bitmap_640_x_480_2BPP::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    bne !__b2+
    jmp __b2
  !__b2:
    // bitmap_640_x_480_2BPP::textcolor3
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1125] vera_layer_set_textcolor::layer#29 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1126] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_2BPP::textcolor3 to vera_layer_set_textcolor [phi:bitmap_640_x_480_2BPP::textcolor3->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_640_x_480_2BPP::textcolor3->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#29 [phi:bitmap_640_x_480_2BPP::textcolor3->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_640_x_480_2BPP::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1127] vera_layer_set_backcolor::layer#22 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1128] call vera_layer_set_backcolor 
    // [214] phi from bitmap_640_x_480_2BPP::bgcolor2 to vera_layer_set_backcolor [phi:bitmap_640_x_480_2BPP::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_640_x_480_2BPP::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#22 [phi:bitmap_640_x_480_2BPP::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1129] phi from bitmap_640_x_480_2BPP::bgcolor2 to bitmap_640_x_480_2BPP::@10 [phi:bitmap_640_x_480_2BPP::bgcolor2->bitmap_640_x_480_2BPP::@10]
    // bitmap_640_x_480_2BPP::@10
    // clrscr()
    // [1130] call clrscr 
    jsr clrscr
    // [1131] phi from bitmap_640_x_480_2BPP::@10 to bitmap_640_x_480_2BPP::@32 [phi:bitmap_640_x_480_2BPP::@10->bitmap_640_x_480_2BPP::@32]
    // bitmap_640_x_480_2BPP::@32
    // gotoxy(0,54)
    // [1132] call gotoxy 
    // [222] phi from bitmap_640_x_480_2BPP::@32 to gotoxy [phi:bitmap_640_x_480_2BPP::@32->gotoxy]
    // [222] phi gotoxy::y#35 = $36 [phi:bitmap_640_x_480_2BPP::@32->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$36
    jsr gotoxy
    // [1133] phi from bitmap_640_x_480_2BPP::@32 to bitmap_640_x_480_2BPP::@33 [phi:bitmap_640_x_480_2BPP::@32->bitmap_640_x_480_2BPP::@33]
    // bitmap_640_x_480_2BPP::@33
    // printf("here you see all the colors possible.\n")
    // [1134] call cputs 
    // [267] phi from bitmap_640_x_480_2BPP::@33 to cputs [phi:bitmap_640_x_480_2BPP::@33->cputs]
    // [267] phi cputs::s#124 = string_13 [phi:bitmap_640_x_480_2BPP::@33->cputs#0] -- pbuz1=pbuc1 
    lda #<string_13
    sta.z cputs.s
    lda #>string_13
    sta.z cputs.s+1
    jsr cputs
    // [1135] phi from bitmap_640_x_480_2BPP::@33 to bitmap_640_x_480_2BPP::@34 [phi:bitmap_640_x_480_2BPP::@33->bitmap_640_x_480_2BPP::@34]
    // bitmap_640_x_480_2BPP::@34
    // gotoxy(0,59)
    // [1136] call gotoxy 
    // [222] phi from bitmap_640_x_480_2BPP::@34 to gotoxy [phi:bitmap_640_x_480_2BPP::@34->gotoxy]
    // [222] phi gotoxy::y#35 = $3b [phi:bitmap_640_x_480_2BPP::@34->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$3b
    jsr gotoxy
    // bitmap_640_x_480_2BPP::textcolor4
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1137] vera_layer_set_textcolor::layer#30 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1138] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_2BPP::textcolor4 to vera_layer_set_textcolor [phi:bitmap_640_x_480_2BPP::textcolor4->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_640_x_480_2BPP::textcolor4->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#30 [phi:bitmap_640_x_480_2BPP::textcolor4->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1139] phi from bitmap_640_x_480_2BPP::textcolor4 to bitmap_640_x_480_2BPP::@11 [phi:bitmap_640_x_480_2BPP::textcolor4->bitmap_640_x_480_2BPP::@11]
    // bitmap_640_x_480_2BPP::@11
    // printf("press a key ...")
    // [1140] call cputs 
    // [267] phi from bitmap_640_x_480_2BPP::@11 to cputs [phi:bitmap_640_x_480_2BPP::@11->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_640_x_480_2BPP::@11->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1141] phi from bitmap_640_x_480_2BPP::@11 to bitmap_640_x_480_2BPP::@3 [phi:bitmap_640_x_480_2BPP::@11->bitmap_640_x_480_2BPP::@3]
    // [1141] phi bitmap_640_x_480_2BPP::color#3 = 0 [phi:bitmap_640_x_480_2BPP::@11->bitmap_640_x_480_2BPP::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1141] phi bitmap_640_x_480_2BPP::x#3 = 0 [phi:bitmap_640_x_480_2BPP::@11->bitmap_640_x_480_2BPP::@3#1] -- vwuz1=vwuc1 
    sta.z x
    sta.z x+1
    // bitmap_640_x_480_2BPP::@3
  __b3:
    // fgetc()
    // [1142] call fgetc 
    jsr fgetc
    // [1143] fgetc::return#19 = fgetc::return#1
    // bitmap_640_x_480_2BPP::@35
    // [1144] bitmap_640_x_480_2BPP::$40 = fgetc::return#19
    // while(!fgetc())
    // [1145] if(0==bitmap_640_x_480_2BPP::$40) goto bitmap_640_x_480_2BPP::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // [1146] phi from bitmap_640_x_480_2BPP::@35 to bitmap_640_x_480_2BPP::@5 [phi:bitmap_640_x_480_2BPP::@35->bitmap_640_x_480_2BPP::@5]
    // bitmap_640_x_480_2BPP::@5
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [1147] call memcpy_in_vram 
    // [1635] phi from bitmap_640_x_480_2BPP::@5 to memcpy_in_vram [phi:bitmap_640_x_480_2BPP::@5->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_640_x_480_2BPP::@5->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:bitmap_640_x_480_2BPP::@5->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:bitmap_640_x_480_2BPP::@5->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:bitmap_640_x_480_2BPP::@5->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:bitmap_640_x_480_2BPP::@5->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // bitmap_640_x_480_2BPP::@return
    // }
    // [1148] return 
    rts
    // bitmap_640_x_480_2BPP::@4
  __b4:
    // bitmap_line(x, x, 0, 399, color)
    // [1149] bitmap_line::x0#7 = bitmap_640_x_480_2BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x0
    lda.z x+1
    sta.z bitmap_line.x0+1
    // [1150] bitmap_line::x1#7 = bitmap_640_x_480_2BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x1
    lda.z x+1
    sta.z bitmap_line.x1+1
    // [1151] bitmap_line::c#7 = bitmap_640_x_480_2BPP::color#3 -- vbuxx=vbuz1 
    ldx.z color
    // [1152] call bitmap_line 
    // [1832] phi from bitmap_640_x_480_2BPP::@4 to bitmap_line [phi:bitmap_640_x_480_2BPP::@4->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#7 [phi:bitmap_640_x_480_2BPP::@4->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = $18f [phi:bitmap_640_x_480_2BPP::@4->bitmap_line#1] -- vwuz1=vwuc1 
    lda #<$18f
    sta.z bitmap_line.y1
    lda #>$18f
    sta.z bitmap_line.y1+1
    // [1832] phi bitmap_line::y0#12 = 0 [phi:bitmap_640_x_480_2BPP::@4->bitmap_line#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z bitmap_line.y0
    sta.z bitmap_line.y0+1
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#7 [phi:bitmap_640_x_480_2BPP::@4->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#7 [phi:bitmap_640_x_480_2BPP::@4->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    // bitmap_640_x_480_2BPP::@36
    // color++;
    // [1153] bitmap_640_x_480_2BPP::color#1 = ++ bitmap_640_x_480_2BPP::color#3 -- vbuz1=_inc_vbuz1 
    inc.z color
    // if(color>3)
    // [1154] if(bitmap_640_x_480_2BPP::color#1<3+1) goto bitmap_640_x_480_2BPP::@38 -- vbuz1_lt_vbuc1_then_la1 
    lda.z color
    cmp #3+1
    bcc __b6
    // [1156] phi from bitmap_640_x_480_2BPP::@36 to bitmap_640_x_480_2BPP::@6 [phi:bitmap_640_x_480_2BPP::@36->bitmap_640_x_480_2BPP::@6]
    // [1156] phi bitmap_640_x_480_2BPP::color#7 = 0 [phi:bitmap_640_x_480_2BPP::@36->bitmap_640_x_480_2BPP::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1155] phi from bitmap_640_x_480_2BPP::@36 to bitmap_640_x_480_2BPP::@38 [phi:bitmap_640_x_480_2BPP::@36->bitmap_640_x_480_2BPP::@38]
    // bitmap_640_x_480_2BPP::@38
    // [1156] phi from bitmap_640_x_480_2BPP::@38 to bitmap_640_x_480_2BPP::@6 [phi:bitmap_640_x_480_2BPP::@38->bitmap_640_x_480_2BPP::@6]
    // [1156] phi bitmap_640_x_480_2BPP::color#7 = bitmap_640_x_480_2BPP::color#1 [phi:bitmap_640_x_480_2BPP::@38->bitmap_640_x_480_2BPP::@6#0] -- register_copy 
    // bitmap_640_x_480_2BPP::@6
  __b6:
    // x++;
    // [1157] bitmap_640_x_480_2BPP::x#1 = ++ bitmap_640_x_480_2BPP::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // if(x>639)
    // [1158] if(bitmap_640_x_480_2BPP::x#1<=$27f) goto bitmap_640_x_480_2BPP::@37 -- vwuz1_le_vwuc1_then_la1 
    lda.z x+1
    cmp #>$27f
    bne !+
    lda.z x
    cmp #<$27f
  !:
    bcc __b3
    beq __b3
    // [1141] phi from bitmap_640_x_480_2BPP::@6 to bitmap_640_x_480_2BPP::@3 [phi:bitmap_640_x_480_2BPP::@6->bitmap_640_x_480_2BPP::@3]
    // [1141] phi bitmap_640_x_480_2BPP::color#3 = bitmap_640_x_480_2BPP::color#7 [phi:bitmap_640_x_480_2BPP::@6->bitmap_640_x_480_2BPP::@3#0] -- register_copy 
    // [1141] phi bitmap_640_x_480_2BPP::x#3 = 0 [phi:bitmap_640_x_480_2BPP::@6->bitmap_640_x_480_2BPP::@3#1] -- vwuz1=vbuc1 
    lda #<0
    sta.z x
    sta.z x+1
    jmp __b3
    // [1159] phi from bitmap_640_x_480_2BPP::@6 to bitmap_640_x_480_2BPP::@37 [phi:bitmap_640_x_480_2BPP::@6->bitmap_640_x_480_2BPP::@37]
    // bitmap_640_x_480_2BPP::@37
    // [1141] phi from bitmap_640_x_480_2BPP::@37 to bitmap_640_x_480_2BPP::@3 [phi:bitmap_640_x_480_2BPP::@37->bitmap_640_x_480_2BPP::@3]
    // [1141] phi bitmap_640_x_480_2BPP::color#3 = bitmap_640_x_480_2BPP::color#7 [phi:bitmap_640_x_480_2BPP::@37->bitmap_640_x_480_2BPP::@3#0] -- register_copy 
    // [1141] phi bitmap_640_x_480_2BPP::x#3 = bitmap_640_x_480_2BPP::x#1 [phi:bitmap_640_x_480_2BPP::@37->bitmap_640_x_480_2BPP::@3#1] -- register_copy 
    // [1160] phi from bitmap_640_x_480_2BPP::@22 to bitmap_640_x_480_2BPP::@2 [phi:bitmap_640_x_480_2BPP::@22->bitmap_640_x_480_2BPP::@2]
    // bitmap_640_x_480_2BPP::@2
  __b2:
    // rand()
    // [1161] call rand 
    // [1903] phi from bitmap_640_x_480_2BPP::@2 to rand [phi:bitmap_640_x_480_2BPP::@2->rand]
    // [1903] phi rand_state#50 = rand_state#122 [phi:bitmap_640_x_480_2BPP::@2->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1162] rand::return#17 = rand::return#0
    // bitmap_640_x_480_2BPP::@23
    // modr16u(rand(),639,0)
    // [1163] modr16u::dividend#13 = rand::return#17
    // [1164] call modr16u 
    // [1912] phi from bitmap_640_x_480_2BPP::@23 to modr16u [phi:bitmap_640_x_480_2BPP::@23->modr16u]
    // [1912] phi modr16u::divisor#28 = $27f [phi:bitmap_640_x_480_2BPP::@23->modr16u#0] -- vwuz1=vwuc1 
    lda #<$27f
    sta.z modr16u.divisor
    lda #>$27f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#13 [phi:bitmap_640_x_480_2BPP::@23->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),639,0)
    // [1165] modr16u::return#14 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_1
    lda.z modr16u.return+1
    sta.z modr16u.return_1+1
    // bitmap_640_x_480_2BPP::@24
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&3)
    // [1166] bitmap_line::x0#6 = modr16u::return#14
    // rand()
    // [1167] call rand 
    // [1903] phi from bitmap_640_x_480_2BPP::@24 to rand [phi:bitmap_640_x_480_2BPP::@24->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_2BPP::@24->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1168] rand::return#18 = rand::return#0
    // bitmap_640_x_480_2BPP::@25
    // modr16u(rand(),639,0)
    // [1169] modr16u::dividend#14 = rand::return#18
    // [1170] call modr16u 
    // [1912] phi from bitmap_640_x_480_2BPP::@25 to modr16u [phi:bitmap_640_x_480_2BPP::@25->modr16u]
    // [1912] phi modr16u::divisor#28 = $27f [phi:bitmap_640_x_480_2BPP::@25->modr16u#0] -- vwuz1=vwuc1 
    lda #<$27f
    sta.z modr16u.divisor
    lda #>$27f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#14 [phi:bitmap_640_x_480_2BPP::@25->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),639,0)
    // [1171] modr16u::return#15 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_2
    lda.z modr16u.return+1
    sta.z modr16u.return_2+1
    // bitmap_640_x_480_2BPP::@26
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&3)
    // [1172] bitmap_line::x1#6 = modr16u::return#15
    // rand()
    // [1173] call rand 
    // [1903] phi from bitmap_640_x_480_2BPP::@26 to rand [phi:bitmap_640_x_480_2BPP::@26->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_2BPP::@26->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1174] rand::return#19 = rand::return#0
    // bitmap_640_x_480_2BPP::@27
    // modr16u(rand(),399,0)
    // [1175] modr16u::dividend#15 = rand::return#19
    // [1176] call modr16u 
    // [1912] phi from bitmap_640_x_480_2BPP::@27 to modr16u [phi:bitmap_640_x_480_2BPP::@27->modr16u]
    // [1912] phi modr16u::divisor#28 = $18f [phi:bitmap_640_x_480_2BPP::@27->modr16u#0] -- vwuz1=vwuc1 
    lda #<$18f
    sta.z modr16u.divisor
    lda #>$18f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#15 [phi:bitmap_640_x_480_2BPP::@27->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),399,0)
    // [1177] modr16u::return#16 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_3
    lda.z modr16u.return+1
    sta.z modr16u.return_3+1
    // bitmap_640_x_480_2BPP::@28
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&3)
    // [1178] bitmap_line::y0#6 = modr16u::return#16
    // rand()
    // [1179] call rand 
    // [1903] phi from bitmap_640_x_480_2BPP::@28 to rand [phi:bitmap_640_x_480_2BPP::@28->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_2BPP::@28->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1180] rand::return#20 = rand::return#0
    // bitmap_640_x_480_2BPP::@29
    // modr16u(rand(),399,0)
    // [1181] modr16u::dividend#16 = rand::return#20
    // [1182] call modr16u 
    // [1912] phi from bitmap_640_x_480_2BPP::@29 to modr16u [phi:bitmap_640_x_480_2BPP::@29->modr16u]
    // [1912] phi modr16u::divisor#28 = $18f [phi:bitmap_640_x_480_2BPP::@29->modr16u#0] -- vwuz1=vwuc1 
    lda #<$18f
    sta.z modr16u.divisor
    lda #>$18f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#16 [phi:bitmap_640_x_480_2BPP::@29->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),399,0)
    // [1183] modr16u::return#17 = modr16u::return#0
    // bitmap_640_x_480_2BPP::@30
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&3)
    // [1184] bitmap_line::y1#6 = modr16u::return#17
    // rand()
    // [1185] call rand 
    // [1903] phi from bitmap_640_x_480_2BPP::@30 to rand [phi:bitmap_640_x_480_2BPP::@30->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_2BPP::@30->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1186] rand::return#21 = rand::return#0
    // bitmap_640_x_480_2BPP::@31
    // [1187] bitmap_640_x_480_2BPP::$37 = rand::return#21
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&3)
    // [1188] bitmap_line::c#6 = bitmap_640_x_480_2BPP::$37 & 3 -- vbuxx=vwuz1_band_vbuc1 
    lda #3
    and.z __37
    tax
    // [1189] call bitmap_line 
    // [1832] phi from bitmap_640_x_480_2BPP::@31 to bitmap_line [phi:bitmap_640_x_480_2BPP::@31->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#6 [phi:bitmap_640_x_480_2BPP::@31->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = bitmap_line::y1#6 [phi:bitmap_640_x_480_2BPP::@31->bitmap_line#1] -- register_copy 
    // [1832] phi bitmap_line::y0#12 = bitmap_line::y0#6 [phi:bitmap_640_x_480_2BPP::@31->bitmap_line#2] -- register_copy 
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#6 [phi:bitmap_640_x_480_2BPP::@31->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#6 [phi:bitmap_640_x_480_2BPP::@31->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    jmp __b1
}
  // bitmap_320_x_240_2BPP
bitmap_320_x_240_2BPP: {
    .label __37 = $8d
    .label color = $36
    .label x = $34
    // memcpy_in_vram(1, 0xF000, VERA_INC_1, 0, 0xF800, VERA_INC_1, 256*8)
    // [1191] call memcpy_in_vram 
  // Before we configure the bitmap pane into vera  memory we need to re-arrange a few things!
  // It is better to load all in bank 0, but then there is an issue.
  // So the default CX16 character set is located in bank 0, at address 0xF800.
  // So we need to move this character set to bank 1, suggested is at address 0xF000.
  // The CX16 by default writes textual output to layer 1 in text mode, so we need to
  // realign the moved character set to 0xf000 as the new tile base for layer 1.
  // We also will need to realign for layer 1 the map base from 0x00000 to 0x14000.
  // This is now all easily done with a few statements in the new kickc vera lib ...
    // [1635] phi from bitmap_320_x_240_2BPP to memcpy_in_vram [phi:bitmap_320_x_240_2BPP->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_2BPP->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 1 [phi:bitmap_320_x_240_2BPP->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #1
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 61440 [phi:bitmap_320_x_240_2BPP->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.dest
    lda #>$f000
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:bitmap_320_x_240_2BPP->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #0
    // [1635] phi memcpy_in_vram::src#16 = (void*) 63488 [phi:bitmap_320_x_240_2BPP->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.src
    lda #>$f800
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // [1192] phi from bitmap_320_x_240_2BPP to bitmap_320_x_240_2BPP::@12 [phi:bitmap_320_x_240_2BPP->bitmap_320_x_240_2BPP::@12]
    // bitmap_320_x_240_2BPP::@12
    // vera_layer_mode_tile(1, 0x14000, 0x1F000, 128, 64, 8, 8, 1)
    // [1193] call vera_layer_mode_tile 
  // We copy the 128 character set of 8 bytes each.
    // [1513] phi from bitmap_320_x_240_2BPP::@12 to vera_layer_mode_tile [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $1f000 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $14000 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:bitmap_320_x_240_2BPP::@12->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_mode_tile
    // [1194] phi from bitmap_320_x_240_2BPP::@12 to bitmap_320_x_240_2BPP::@13 [phi:bitmap_320_x_240_2BPP::@12->bitmap_320_x_240_2BPP::@13]
    // bitmap_320_x_240_2BPP::@13
    // vera_layer_mode_bitmap(0, (dword)0x00000, 320, 2)
    // [1195] call vera_layer_mode_bitmap 
    // [1708] phi from bitmap_320_x_240_2BPP::@13 to vera_layer_mode_bitmap [phi:bitmap_320_x_240_2BPP::@13->vera_layer_mode_bitmap]
    // [1708] phi vera_layer_mode_bitmap::mapwidth#10 = $140 [phi:bitmap_320_x_240_2BPP::@13->vera_layer_mode_bitmap#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z vera_layer_mode_bitmap.mapwidth
    lda #>$140
    sta.z vera_layer_mode_bitmap.mapwidth+1
    // [1708] phi vera_layer_mode_bitmap::color_depth#6 = 2 [phi:bitmap_320_x_240_2BPP::@13->vera_layer_mode_bitmap#1] -- vwuz1=vbuc1 
    lda #<2
    sta.z vera_layer_mode_bitmap.color_depth
    lda #>2
    sta.z vera_layer_mode_bitmap.color_depth+1
    jsr vera_layer_mode_bitmap
    // [1196] phi from bitmap_320_x_240_2BPP::@13 to bitmap_320_x_240_2BPP::@14 [phi:bitmap_320_x_240_2BPP::@13->bitmap_320_x_240_2BPP::@14]
    // bitmap_320_x_240_2BPP::@14
    // screenlayer(1)
    // [1197] call screenlayer 
    jsr screenlayer
    // bitmap_320_x_240_2BPP::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1198] vera_layer_set_textcolor::layer#23 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1199] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_2BPP::textcolor1 to vera_layer_set_textcolor [phi:bitmap_320_x_240_2BPP::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_2BPP::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#23 [phi:bitmap_320_x_240_2BPP::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_2BPP::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1200] vera_layer_set_backcolor::layer#19 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1201] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_2BPP::bgcolor1 to vera_layer_set_backcolor [phi:bitmap_320_x_240_2BPP::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_2BPP::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#19 [phi:bitmap_320_x_240_2BPP::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1202] phi from bitmap_320_x_240_2BPP::bgcolor1 to bitmap_320_x_240_2BPP::@7 [phi:bitmap_320_x_240_2BPP::bgcolor1->bitmap_320_x_240_2BPP::@7]
    // bitmap_320_x_240_2BPP::@7
    // clrscr()
    // [1203] call clrscr 
    jsr clrscr
    // [1204] phi from bitmap_320_x_240_2BPP::@7 to bitmap_320_x_240_2BPP::@15 [phi:bitmap_320_x_240_2BPP::@7->bitmap_320_x_240_2BPP::@15]
    // bitmap_320_x_240_2BPP::@15
    // gotoxy(0,25)
    // [1205] call gotoxy 
    // [222] phi from bitmap_320_x_240_2BPP::@15 to gotoxy [phi:bitmap_320_x_240_2BPP::@15->gotoxy]
    // [222] phi gotoxy::y#35 = $19 [phi:bitmap_320_x_240_2BPP::@15->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$19
    jsr gotoxy
    // [1206] phi from bitmap_320_x_240_2BPP::@15 to bitmap_320_x_240_2BPP::@16 [phi:bitmap_320_x_240_2BPP::@15->bitmap_320_x_240_2BPP::@16]
    // bitmap_320_x_240_2BPP::@16
    // printf("vera in bitmap mode,\n")
    // [1207] call cputs 
    // [267] phi from bitmap_320_x_240_2BPP::@16 to cputs [phi:bitmap_320_x_240_2BPP::@16->cputs]
    // [267] phi cputs::s#124 = string_8 [phi:bitmap_320_x_240_2BPP::@16->cputs#0] -- pbuz1=pbuc1 
    lda #<string_8
    sta.z cputs.s
    lda #>string_8
    sta.z cputs.s+1
    jsr cputs
    // [1208] phi from bitmap_320_x_240_2BPP::@16 to bitmap_320_x_240_2BPP::@17 [phi:bitmap_320_x_240_2BPP::@16->bitmap_320_x_240_2BPP::@17]
    // bitmap_320_x_240_2BPP::@17
    // printf("color depth 2 bits per pixel.\n")
    // [1209] call cputs 
    // [267] phi from bitmap_320_x_240_2BPP::@17 to cputs [phi:bitmap_320_x_240_2BPP::@17->cputs]
    // [267] phi cputs::s#124 = bitmap_320_x_240_2BPP::s1 [phi:bitmap_320_x_240_2BPP::@17->cputs#0] -- pbuz1=pbuc1 
    lda #<s1
    sta.z cputs.s
    lda #>s1
    sta.z cputs.s+1
    jsr cputs
    // [1210] phi from bitmap_320_x_240_2BPP::@17 to bitmap_320_x_240_2BPP::@18 [phi:bitmap_320_x_240_2BPP::@17->bitmap_320_x_240_2BPP::@18]
    // bitmap_320_x_240_2BPP::@18
    // printf("in this mode, it is possible to display\n")
    // [1211] call cputs 
    // [267] phi from bitmap_320_x_240_2BPP::@18 to cputs [phi:bitmap_320_x_240_2BPP::@18->cputs]
    // [267] phi cputs::s#124 = string_10 [phi:bitmap_320_x_240_2BPP::@18->cputs#0] -- pbuz1=pbuc1 
    lda #<string_10
    sta.z cputs.s
    lda #>string_10
    sta.z cputs.s+1
    jsr cputs
    // [1212] phi from bitmap_320_x_240_2BPP::@18 to bitmap_320_x_240_2BPP::@19 [phi:bitmap_320_x_240_2BPP::@18->bitmap_320_x_240_2BPP::@19]
    // bitmap_320_x_240_2BPP::@19
    // printf("graphics in 4 colors.\n")
    // [1213] call cputs 
    // [267] phi from bitmap_320_x_240_2BPP::@19 to cputs [phi:bitmap_320_x_240_2BPP::@19->cputs]
    // [267] phi cputs::s#124 = bitmap_320_x_240_2BPP::s3 [phi:bitmap_320_x_240_2BPP::@19->cputs#0] -- pbuz1=pbuc1 
    lda #<s3
    sta.z cputs.s
    lda #>s3
    sta.z cputs.s+1
    jsr cputs
    // bitmap_320_x_240_2BPP::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [1214] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [1215] phi from bitmap_320_x_240_2BPP::vera_layer_show1 to bitmap_320_x_240_2BPP::@8 [phi:bitmap_320_x_240_2BPP::vera_layer_show1->bitmap_320_x_240_2BPP::@8]
    // bitmap_320_x_240_2BPP::@8
    // bitmap_init(0, 0x00000)
    // [1216] call bitmap_init 
    jsr bitmap_init
    // [1217] phi from bitmap_320_x_240_2BPP::@8 to bitmap_320_x_240_2BPP::@20 [phi:bitmap_320_x_240_2BPP::@8->bitmap_320_x_240_2BPP::@20]
    // bitmap_320_x_240_2BPP::@20
    // bitmap_clear()
    // [1218] call bitmap_clear 
    jsr bitmap_clear
    // [1219] phi from bitmap_320_x_240_2BPP::@20 to bitmap_320_x_240_2BPP::@21 [phi:bitmap_320_x_240_2BPP::@20->bitmap_320_x_240_2BPP::@21]
    // bitmap_320_x_240_2BPP::@21
    // gotoxy(0,29)
    // [1220] call gotoxy 
    // [222] phi from bitmap_320_x_240_2BPP::@21 to gotoxy [phi:bitmap_320_x_240_2BPP::@21->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_2BPP::@21->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_2BPP::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1221] vera_layer_set_textcolor::layer#24 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1222] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_2BPP::textcolor2 to vera_layer_set_textcolor [phi:bitmap_320_x_240_2BPP::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_2BPP::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#24 [phi:bitmap_320_x_240_2BPP::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1223] phi from bitmap_320_x_240_2BPP::textcolor2 to bitmap_320_x_240_2BPP::@9 [phi:bitmap_320_x_240_2BPP::textcolor2->bitmap_320_x_240_2BPP::@9]
    // bitmap_320_x_240_2BPP::@9
    // printf("press a key ...")
    // [1224] call cputs 
    // [267] phi from bitmap_320_x_240_2BPP::@9 to cputs [phi:bitmap_320_x_240_2BPP::@9->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_2BPP::@9->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1225] phi from bitmap_320_x_240_2BPP::@31 bitmap_320_x_240_2BPP::@9 to bitmap_320_x_240_2BPP::@1 [phi:bitmap_320_x_240_2BPP::@31/bitmap_320_x_240_2BPP::@9->bitmap_320_x_240_2BPP::@1]
    // [1225] phi rand_state#102 = rand_state#2 [phi:bitmap_320_x_240_2BPP::@31/bitmap_320_x_240_2BPP::@9->bitmap_320_x_240_2BPP::@1#0] -- register_copy 
    // bitmap_320_x_240_2BPP::@1
  __b1:
    // fgetc()
    // [1226] call fgetc 
    jsr fgetc
    // [1227] fgetc::return#16 = fgetc::return#1
    // bitmap_320_x_240_2BPP::@22
    // [1228] bitmap_320_x_240_2BPP::$27 = fgetc::return#16
    // while(!fgetc())
    // [1229] if(0==bitmap_320_x_240_2BPP::$27) goto bitmap_320_x_240_2BPP::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    bne !__b2+
    jmp __b2
  !__b2:
    // bitmap_320_x_240_2BPP::textcolor3
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1230] vera_layer_set_textcolor::layer#25 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1231] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_2BPP::textcolor3 to vera_layer_set_textcolor [phi:bitmap_320_x_240_2BPP::textcolor3->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_2BPP::textcolor3->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#25 [phi:bitmap_320_x_240_2BPP::textcolor3->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_2BPP::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1232] vera_layer_set_backcolor::layer#20 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1233] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_2BPP::bgcolor2 to vera_layer_set_backcolor [phi:bitmap_320_x_240_2BPP::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_2BPP::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#20 [phi:bitmap_320_x_240_2BPP::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1234] phi from bitmap_320_x_240_2BPP::bgcolor2 to bitmap_320_x_240_2BPP::@10 [phi:bitmap_320_x_240_2BPP::bgcolor2->bitmap_320_x_240_2BPP::@10]
    // bitmap_320_x_240_2BPP::@10
    // clrscr()
    // [1235] call clrscr 
    jsr clrscr
    // [1236] phi from bitmap_320_x_240_2BPP::@10 to bitmap_320_x_240_2BPP::@32 [phi:bitmap_320_x_240_2BPP::@10->bitmap_320_x_240_2BPP::@32]
    // bitmap_320_x_240_2BPP::@32
    // gotoxy(0,26)
    // [1237] call gotoxy 
    // [222] phi from bitmap_320_x_240_2BPP::@32 to gotoxy [phi:bitmap_320_x_240_2BPP::@32->gotoxy]
    // [222] phi gotoxy::y#35 = $1a [phi:bitmap_320_x_240_2BPP::@32->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1a
    jsr gotoxy
    // [1238] phi from bitmap_320_x_240_2BPP::@32 to bitmap_320_x_240_2BPP::@33 [phi:bitmap_320_x_240_2BPP::@32->bitmap_320_x_240_2BPP::@33]
    // bitmap_320_x_240_2BPP::@33
    // printf("here you see all the colors possible.\n")
    // [1239] call cputs 
    // [267] phi from bitmap_320_x_240_2BPP::@33 to cputs [phi:bitmap_320_x_240_2BPP::@33->cputs]
    // [267] phi cputs::s#124 = string_13 [phi:bitmap_320_x_240_2BPP::@33->cputs#0] -- pbuz1=pbuc1 
    lda #<string_13
    sta.z cputs.s
    lda #>string_13
    sta.z cputs.s+1
    jsr cputs
    // [1240] phi from bitmap_320_x_240_2BPP::@33 to bitmap_320_x_240_2BPP::@34 [phi:bitmap_320_x_240_2BPP::@33->bitmap_320_x_240_2BPP::@34]
    // bitmap_320_x_240_2BPP::@34
    // gotoxy(0,29)
    // [1241] call gotoxy 
    // [222] phi from bitmap_320_x_240_2BPP::@34 to gotoxy [phi:bitmap_320_x_240_2BPP::@34->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_2BPP::@34->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_2BPP::textcolor4
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1242] vera_layer_set_textcolor::layer#26 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1243] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_2BPP::textcolor4 to vera_layer_set_textcolor [phi:bitmap_320_x_240_2BPP::textcolor4->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_2BPP::textcolor4->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#26 [phi:bitmap_320_x_240_2BPP::textcolor4->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1244] phi from bitmap_320_x_240_2BPP::textcolor4 to bitmap_320_x_240_2BPP::@11 [phi:bitmap_320_x_240_2BPP::textcolor4->bitmap_320_x_240_2BPP::@11]
    // bitmap_320_x_240_2BPP::@11
    // printf("press a key ...")
    // [1245] call cputs 
    // [267] phi from bitmap_320_x_240_2BPP::@11 to cputs [phi:bitmap_320_x_240_2BPP::@11->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_2BPP::@11->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1246] phi from bitmap_320_x_240_2BPP::@11 to bitmap_320_x_240_2BPP::@3 [phi:bitmap_320_x_240_2BPP::@11->bitmap_320_x_240_2BPP::@3]
    // [1246] phi bitmap_320_x_240_2BPP::color#3 = 0 [phi:bitmap_320_x_240_2BPP::@11->bitmap_320_x_240_2BPP::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1246] phi bitmap_320_x_240_2BPP::x#3 = 0 [phi:bitmap_320_x_240_2BPP::@11->bitmap_320_x_240_2BPP::@3#1] -- vwuz1=vwuc1 
    sta.z x
    sta.z x+1
    // bitmap_320_x_240_2BPP::@3
  __b3:
    // fgetc()
    // [1247] call fgetc 
    jsr fgetc
    // [1248] fgetc::return#17 = fgetc::return#1
    // bitmap_320_x_240_2BPP::@35
    // [1249] bitmap_320_x_240_2BPP::$40 = fgetc::return#17
    // while(!fgetc())
    // [1250] if(0==bitmap_320_x_240_2BPP::$40) goto bitmap_320_x_240_2BPP::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // [1251] phi from bitmap_320_x_240_2BPP::@35 to bitmap_320_x_240_2BPP::@5 [phi:bitmap_320_x_240_2BPP::@35->bitmap_320_x_240_2BPP::@5]
    // bitmap_320_x_240_2BPP::@5
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [1252] call memcpy_in_vram 
    // [1635] phi from bitmap_320_x_240_2BPP::@5 to memcpy_in_vram [phi:bitmap_320_x_240_2BPP::@5->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_2BPP::@5->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:bitmap_320_x_240_2BPP::@5->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:bitmap_320_x_240_2BPP::@5->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:bitmap_320_x_240_2BPP::@5->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:bitmap_320_x_240_2BPP::@5->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // bitmap_320_x_240_2BPP::@return
    // }
    // [1253] return 
    rts
    // bitmap_320_x_240_2BPP::@4
  __b4:
    // bitmap_line(x, x, 0, 199, color)
    // [1254] bitmap_line::x0#5 = bitmap_320_x_240_2BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x0
    lda.z x+1
    sta.z bitmap_line.x0+1
    // [1255] bitmap_line::x1#5 = bitmap_320_x_240_2BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x1
    lda.z x+1
    sta.z bitmap_line.x1+1
    // [1256] bitmap_line::c#5 = bitmap_320_x_240_2BPP::color#3 -- vbuxx=vbuz1 
    ldx.z color
    // [1257] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_2BPP::@4 to bitmap_line [phi:bitmap_320_x_240_2BPP::@4->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#5 [phi:bitmap_320_x_240_2BPP::@4->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = $c7 [phi:bitmap_320_x_240_2BPP::@4->bitmap_line#1] -- vwuz1=vbuc1 
    lda #<$c7
    sta.z bitmap_line.y1
    lda #>$c7
    sta.z bitmap_line.y1+1
    // [1832] phi bitmap_line::y0#12 = 0 [phi:bitmap_320_x_240_2BPP::@4->bitmap_line#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z bitmap_line.y0
    sta.z bitmap_line.y0+1
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#5 [phi:bitmap_320_x_240_2BPP::@4->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#5 [phi:bitmap_320_x_240_2BPP::@4->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    // bitmap_320_x_240_2BPP::@36
    // color++;
    // [1258] bitmap_320_x_240_2BPP::color#1 = ++ bitmap_320_x_240_2BPP::color#3 -- vbuz1=_inc_vbuz1 
    inc.z color
    // if(color>3)
    // [1259] if(bitmap_320_x_240_2BPP::color#1<3+1) goto bitmap_320_x_240_2BPP::@38 -- vbuz1_lt_vbuc1_then_la1 
    lda.z color
    cmp #3+1
    bcc __b6
    // [1261] phi from bitmap_320_x_240_2BPP::@36 to bitmap_320_x_240_2BPP::@6 [phi:bitmap_320_x_240_2BPP::@36->bitmap_320_x_240_2BPP::@6]
    // [1261] phi bitmap_320_x_240_2BPP::color#7 = 0 [phi:bitmap_320_x_240_2BPP::@36->bitmap_320_x_240_2BPP::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1260] phi from bitmap_320_x_240_2BPP::@36 to bitmap_320_x_240_2BPP::@38 [phi:bitmap_320_x_240_2BPP::@36->bitmap_320_x_240_2BPP::@38]
    // bitmap_320_x_240_2BPP::@38
    // [1261] phi from bitmap_320_x_240_2BPP::@38 to bitmap_320_x_240_2BPP::@6 [phi:bitmap_320_x_240_2BPP::@38->bitmap_320_x_240_2BPP::@6]
    // [1261] phi bitmap_320_x_240_2BPP::color#7 = bitmap_320_x_240_2BPP::color#1 [phi:bitmap_320_x_240_2BPP::@38->bitmap_320_x_240_2BPP::@6#0] -- register_copy 
    // bitmap_320_x_240_2BPP::@6
  __b6:
    // x++;
    // [1262] bitmap_320_x_240_2BPP::x#1 = ++ bitmap_320_x_240_2BPP::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // if(x>319)
    // [1263] if(bitmap_320_x_240_2BPP::x#1<=$13f) goto bitmap_320_x_240_2BPP::@37 -- vwuz1_le_vwuc1_then_la1 
    lda.z x+1
    cmp #>$13f
    bne !+
    lda.z x
    cmp #<$13f
  !:
    bcc __b3
    beq __b3
    // [1246] phi from bitmap_320_x_240_2BPP::@6 to bitmap_320_x_240_2BPP::@3 [phi:bitmap_320_x_240_2BPP::@6->bitmap_320_x_240_2BPP::@3]
    // [1246] phi bitmap_320_x_240_2BPP::color#3 = bitmap_320_x_240_2BPP::color#7 [phi:bitmap_320_x_240_2BPP::@6->bitmap_320_x_240_2BPP::@3#0] -- register_copy 
    // [1246] phi bitmap_320_x_240_2BPP::x#3 = 0 [phi:bitmap_320_x_240_2BPP::@6->bitmap_320_x_240_2BPP::@3#1] -- vwuz1=vbuc1 
    lda #<0
    sta.z x
    sta.z x+1
    jmp __b3
    // [1264] phi from bitmap_320_x_240_2BPP::@6 to bitmap_320_x_240_2BPP::@37 [phi:bitmap_320_x_240_2BPP::@6->bitmap_320_x_240_2BPP::@37]
    // bitmap_320_x_240_2BPP::@37
    // [1246] phi from bitmap_320_x_240_2BPP::@37 to bitmap_320_x_240_2BPP::@3 [phi:bitmap_320_x_240_2BPP::@37->bitmap_320_x_240_2BPP::@3]
    // [1246] phi bitmap_320_x_240_2BPP::color#3 = bitmap_320_x_240_2BPP::color#7 [phi:bitmap_320_x_240_2BPP::@37->bitmap_320_x_240_2BPP::@3#0] -- register_copy 
    // [1246] phi bitmap_320_x_240_2BPP::x#3 = bitmap_320_x_240_2BPP::x#1 [phi:bitmap_320_x_240_2BPP::@37->bitmap_320_x_240_2BPP::@3#1] -- register_copy 
    // [1265] phi from bitmap_320_x_240_2BPP::@22 to bitmap_320_x_240_2BPP::@2 [phi:bitmap_320_x_240_2BPP::@22->bitmap_320_x_240_2BPP::@2]
    // bitmap_320_x_240_2BPP::@2
  __b2:
    // rand()
    // [1266] call rand 
    // [1903] phi from bitmap_320_x_240_2BPP::@2 to rand [phi:bitmap_320_x_240_2BPP::@2->rand]
    // [1903] phi rand_state#50 = rand_state#102 [phi:bitmap_320_x_240_2BPP::@2->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1267] rand::return#12 = rand::return#0
    // bitmap_320_x_240_2BPP::@23
    // modr16u(rand(),320,0)
    // [1268] modr16u::dividend#9 = rand::return#12
    // [1269] call modr16u 
    // [1912] phi from bitmap_320_x_240_2BPP::@23 to modr16u [phi:bitmap_320_x_240_2BPP::@23->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_2BPP::@23->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#9 [phi:bitmap_320_x_240_2BPP::@23->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [1270] modr16u::return#10 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_1
    lda.z modr16u.return+1
    sta.z modr16u.return_1+1
    // bitmap_320_x_240_2BPP::@24
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&3)
    // [1271] bitmap_line::x0#4 = modr16u::return#10
    // rand()
    // [1272] call rand 
    // [1903] phi from bitmap_320_x_240_2BPP::@24 to rand [phi:bitmap_320_x_240_2BPP::@24->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_2BPP::@24->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1273] rand::return#13 = rand::return#0
    // bitmap_320_x_240_2BPP::@25
    // modr16u(rand(),320,0)
    // [1274] modr16u::dividend#10 = rand::return#13
    // [1275] call modr16u 
    // [1912] phi from bitmap_320_x_240_2BPP::@25 to modr16u [phi:bitmap_320_x_240_2BPP::@25->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_2BPP::@25->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#10 [phi:bitmap_320_x_240_2BPP::@25->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [1276] modr16u::return#11 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_2
    lda.z modr16u.return+1
    sta.z modr16u.return_2+1
    // bitmap_320_x_240_2BPP::@26
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&3)
    // [1277] bitmap_line::x1#4 = modr16u::return#11
    // rand()
    // [1278] call rand 
    // [1903] phi from bitmap_320_x_240_2BPP::@26 to rand [phi:bitmap_320_x_240_2BPP::@26->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_2BPP::@26->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1279] rand::return#14 = rand::return#0
    // bitmap_320_x_240_2BPP::@27
    // modr16u(rand(),200,0)
    // [1280] modr16u::dividend#11 = rand::return#14
    // [1281] call modr16u 
    // [1912] phi from bitmap_320_x_240_2BPP::@27 to modr16u [phi:bitmap_320_x_240_2BPP::@27->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_2BPP::@27->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#11 [phi:bitmap_320_x_240_2BPP::@27->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [1282] modr16u::return#12 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_3
    lda.z modr16u.return+1
    sta.z modr16u.return_3+1
    // bitmap_320_x_240_2BPP::@28
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&3)
    // [1283] bitmap_line::y0#4 = modr16u::return#12
    // rand()
    // [1284] call rand 
    // [1903] phi from bitmap_320_x_240_2BPP::@28 to rand [phi:bitmap_320_x_240_2BPP::@28->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_2BPP::@28->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1285] rand::return#15 = rand::return#0
    // bitmap_320_x_240_2BPP::@29
    // modr16u(rand(),200,0)
    // [1286] modr16u::dividend#12 = rand::return#15
    // [1287] call modr16u 
    // [1912] phi from bitmap_320_x_240_2BPP::@29 to modr16u [phi:bitmap_320_x_240_2BPP::@29->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_2BPP::@29->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#12 [phi:bitmap_320_x_240_2BPP::@29->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [1288] modr16u::return#13 = modr16u::return#0
    // bitmap_320_x_240_2BPP::@30
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&3)
    // [1289] bitmap_line::y1#4 = modr16u::return#13
    // rand()
    // [1290] call rand 
    // [1903] phi from bitmap_320_x_240_2BPP::@30 to rand [phi:bitmap_320_x_240_2BPP::@30->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_2BPP::@30->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1291] rand::return#16 = rand::return#0
    // bitmap_320_x_240_2BPP::@31
    // [1292] bitmap_320_x_240_2BPP::$37 = rand::return#16
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&3)
    // [1293] bitmap_line::c#4 = bitmap_320_x_240_2BPP::$37 & 3 -- vbuxx=vwuz1_band_vbuc1 
    lda #3
    and.z __37
    tax
    // [1294] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_2BPP::@31 to bitmap_line [phi:bitmap_320_x_240_2BPP::@31->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#4 [phi:bitmap_320_x_240_2BPP::@31->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = bitmap_line::y1#4 [phi:bitmap_320_x_240_2BPP::@31->bitmap_line#1] -- register_copy 
    // [1832] phi bitmap_line::y0#12 = bitmap_line::y0#4 [phi:bitmap_320_x_240_2BPP::@31->bitmap_line#2] -- register_copy 
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#4 [phi:bitmap_320_x_240_2BPP::@31->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#4 [phi:bitmap_320_x_240_2BPP::@31->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    jmp __b1
  .segment Data
    s1: .text @"color depth 2 bits per pixel.\n"
    .byte 0
    s3: .text @"graphics in 4 colors.\n"
    .byte 0
}
.segment Code
  // bitmap_640_x_480_1BPP
bitmap_640_x_480_1BPP: {
    .label __38 = $8d
    .label color = $39
    .label x = $37
    // bitmap_640_x_480_1BPP::vera_display_set_scale_none1
    // *VERA_DC_HSCALE = 128
    // [1296] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [1297] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [1298] phi from bitmap_640_x_480_1BPP::vera_display_set_scale_none1 to bitmap_640_x_480_1BPP::@7 [phi:bitmap_640_x_480_1BPP::vera_display_set_scale_none1->bitmap_640_x_480_1BPP::@7]
    // bitmap_640_x_480_1BPP::@7
    // memcpy_in_vram(1, 0xF000, VERA_INC_1, 0, 0xF800, VERA_INC_1, 256*8)
    // [1299] call memcpy_in_vram 
  // Before we configure the bitmap pane into vera  memory we need to re-arrange a few things!
  // It is better to load all in bank 0, but then there is an issue.
  // So the default CX16 character set is located in bank 0, at address 0xF800.
  // So we need to move this character set to bank 1, suggested is at address 0xF000.
  // The CX16 by default writes textual output to layer 1 in text mode, so we need to
  // realign the moved character set to 0xf000 as the new tile base for layer 1.
  // We also will need to realign for layer 1 the map base from 0x00000 to 0x14000.
  // This is now all easily done with a few statements in the new kickc vera lib ...
    // [1635] phi from bitmap_640_x_480_1BPP::@7 to memcpy_in_vram [phi:bitmap_640_x_480_1BPP::@7->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_640_x_480_1BPP::@7->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 1 [phi:bitmap_640_x_480_1BPP::@7->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #1
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 61440 [phi:bitmap_640_x_480_1BPP::@7->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.dest
    lda #>$f000
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:bitmap_640_x_480_1BPP::@7->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #0
    // [1635] phi memcpy_in_vram::src#16 = (void*) 63488 [phi:bitmap_640_x_480_1BPP::@7->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.src
    lda #>$f800
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // [1300] phi from bitmap_640_x_480_1BPP::@7 to bitmap_640_x_480_1BPP::@13 [phi:bitmap_640_x_480_1BPP::@7->bitmap_640_x_480_1BPP::@13]
    // bitmap_640_x_480_1BPP::@13
    // vera_layer_mode_tile(1, 0x14000, 0x1F000, 128, 64, 8, 8, 1)
    // [1301] call vera_layer_mode_tile 
  // We copy the 128 character set of 8 bytes each.
    // [1513] phi from bitmap_640_x_480_1BPP::@13 to vera_layer_mode_tile [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $1f000 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $14000 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:bitmap_640_x_480_1BPP::@13->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_mode_tile
    // [1302] phi from bitmap_640_x_480_1BPP::@13 to bitmap_640_x_480_1BPP::@14 [phi:bitmap_640_x_480_1BPP::@13->bitmap_640_x_480_1BPP::@14]
    // bitmap_640_x_480_1BPP::@14
    // vera_layer_mode_bitmap(0, (dword)0x00000, 640, 1)
    // [1303] call vera_layer_mode_bitmap 
    // [1708] phi from bitmap_640_x_480_1BPP::@14 to vera_layer_mode_bitmap [phi:bitmap_640_x_480_1BPP::@14->vera_layer_mode_bitmap]
    // [1708] phi vera_layer_mode_bitmap::mapwidth#10 = $280 [phi:bitmap_640_x_480_1BPP::@14->vera_layer_mode_bitmap#0] -- vwuz1=vwuc1 
    lda #<$280
    sta.z vera_layer_mode_bitmap.mapwidth
    lda #>$280
    sta.z vera_layer_mode_bitmap.mapwidth+1
    // [1708] phi vera_layer_mode_bitmap::color_depth#6 = 1 [phi:bitmap_640_x_480_1BPP::@14->vera_layer_mode_bitmap#1] -- vwuz1=vbuc1 
    lda #<1
    sta.z vera_layer_mode_bitmap.color_depth
    lda #>1
    sta.z vera_layer_mode_bitmap.color_depth+1
    jsr vera_layer_mode_bitmap
    // [1304] phi from bitmap_640_x_480_1BPP::@14 to bitmap_640_x_480_1BPP::@15 [phi:bitmap_640_x_480_1BPP::@14->bitmap_640_x_480_1BPP::@15]
    // bitmap_640_x_480_1BPP::@15
    // screenlayer(1)
    // [1305] call screenlayer 
    jsr screenlayer
    // bitmap_640_x_480_1BPP::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1306] vera_layer_set_textcolor::layer#19 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1307] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_1BPP::textcolor1 to vera_layer_set_textcolor [phi:bitmap_640_x_480_1BPP::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_640_x_480_1BPP::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#19 [phi:bitmap_640_x_480_1BPP::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_640_x_480_1BPP::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1308] vera_layer_set_backcolor::layer#17 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1309] call vera_layer_set_backcolor 
    // [214] phi from bitmap_640_x_480_1BPP::bgcolor1 to vera_layer_set_backcolor [phi:bitmap_640_x_480_1BPP::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_640_x_480_1BPP::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#17 [phi:bitmap_640_x_480_1BPP::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1310] phi from bitmap_640_x_480_1BPP::bgcolor1 to bitmap_640_x_480_1BPP::@8 [phi:bitmap_640_x_480_1BPP::bgcolor1->bitmap_640_x_480_1BPP::@8]
    // bitmap_640_x_480_1BPP::@8
    // clrscr()
    // [1311] call clrscr 
    jsr clrscr
    // [1312] phi from bitmap_640_x_480_1BPP::@8 to bitmap_640_x_480_1BPP::@16 [phi:bitmap_640_x_480_1BPP::@8->bitmap_640_x_480_1BPP::@16]
    // bitmap_640_x_480_1BPP::@16
    // gotoxy(0,54)
    // [1313] call gotoxy 
    // [222] phi from bitmap_640_x_480_1BPP::@16 to gotoxy [phi:bitmap_640_x_480_1BPP::@16->gotoxy]
    // [222] phi gotoxy::y#35 = $36 [phi:bitmap_640_x_480_1BPP::@16->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$36
    jsr gotoxy
    // [1314] phi from bitmap_640_x_480_1BPP::@16 to bitmap_640_x_480_1BPP::@17 [phi:bitmap_640_x_480_1BPP::@16->bitmap_640_x_480_1BPP::@17]
    // bitmap_640_x_480_1BPP::@17
    // printf("vera in bitmap mode,\n")
    // [1315] call cputs 
    // [267] phi from bitmap_640_x_480_1BPP::@17 to cputs [phi:bitmap_640_x_480_1BPP::@17->cputs]
    // [267] phi cputs::s#124 = string_8 [phi:bitmap_640_x_480_1BPP::@17->cputs#0] -- pbuz1=pbuc1 
    lda #<string_8
    sta.z cputs.s
    lda #>string_8
    sta.z cputs.s+1
    jsr cputs
    // [1316] phi from bitmap_640_x_480_1BPP::@17 to bitmap_640_x_480_1BPP::@18 [phi:bitmap_640_x_480_1BPP::@17->bitmap_640_x_480_1BPP::@18]
    // bitmap_640_x_480_1BPP::@18
    // printf("color depth 1 bits per pixel.\n")
    // [1317] call cputs 
    // [267] phi from bitmap_640_x_480_1BPP::@18 to cputs [phi:bitmap_640_x_480_1BPP::@18->cputs]
    // [267] phi cputs::s#124 = string_9 [phi:bitmap_640_x_480_1BPP::@18->cputs#0] -- pbuz1=pbuc1 
    lda #<string_9
    sta.z cputs.s
    lda #>string_9
    sta.z cputs.s+1
    jsr cputs
    // [1318] phi from bitmap_640_x_480_1BPP::@18 to bitmap_640_x_480_1BPP::@19 [phi:bitmap_640_x_480_1BPP::@18->bitmap_640_x_480_1BPP::@19]
    // bitmap_640_x_480_1BPP::@19
    // printf("in this mode, it is possible to display\n")
    // [1319] call cputs 
    // [267] phi from bitmap_640_x_480_1BPP::@19 to cputs [phi:bitmap_640_x_480_1BPP::@19->cputs]
    // [267] phi cputs::s#124 = string_10 [phi:bitmap_640_x_480_1BPP::@19->cputs#0] -- pbuz1=pbuc1 
    lda #<string_10
    sta.z cputs.s
    lda #>string_10
    sta.z cputs.s+1
    jsr cputs
    // [1320] phi from bitmap_640_x_480_1BPP::@19 to bitmap_640_x_480_1BPP::@20 [phi:bitmap_640_x_480_1BPP::@19->bitmap_640_x_480_1BPP::@20]
    // bitmap_640_x_480_1BPP::@20
    // printf("graphics in 2 colors (black or color).\n")
    // [1321] call cputs 
    // [267] phi from bitmap_640_x_480_1BPP::@20 to cputs [phi:bitmap_640_x_480_1BPP::@20->cputs]
    // [267] phi cputs::s#124 = string_11 [phi:bitmap_640_x_480_1BPP::@20->cputs#0] -- pbuz1=pbuc1 
    lda #<string_11
    sta.z cputs.s
    lda #>string_11
    sta.z cputs.s+1
    jsr cputs
    // bitmap_640_x_480_1BPP::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [1322] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [1323] phi from bitmap_640_x_480_1BPP::vera_layer_show1 to bitmap_640_x_480_1BPP::@9 [phi:bitmap_640_x_480_1BPP::vera_layer_show1->bitmap_640_x_480_1BPP::@9]
    // bitmap_640_x_480_1BPP::@9
    // bitmap_init(0, 0x00000)
    // [1324] call bitmap_init 
    jsr bitmap_init
    // [1325] phi from bitmap_640_x_480_1BPP::@9 to bitmap_640_x_480_1BPP::@21 [phi:bitmap_640_x_480_1BPP::@9->bitmap_640_x_480_1BPP::@21]
    // bitmap_640_x_480_1BPP::@21
    // bitmap_clear()
    // [1326] call bitmap_clear 
    jsr bitmap_clear
    // [1327] phi from bitmap_640_x_480_1BPP::@21 to bitmap_640_x_480_1BPP::@22 [phi:bitmap_640_x_480_1BPP::@21->bitmap_640_x_480_1BPP::@22]
    // bitmap_640_x_480_1BPP::@22
    // gotoxy(0,59)
    // [1328] call gotoxy 
    // [222] phi from bitmap_640_x_480_1BPP::@22 to gotoxy [phi:bitmap_640_x_480_1BPP::@22->gotoxy]
    // [222] phi gotoxy::y#35 = $3b [phi:bitmap_640_x_480_1BPP::@22->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$3b
    jsr gotoxy
    // bitmap_640_x_480_1BPP::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1329] vera_layer_set_textcolor::layer#20 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1330] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_1BPP::textcolor2 to vera_layer_set_textcolor [phi:bitmap_640_x_480_1BPP::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_640_x_480_1BPP::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#20 [phi:bitmap_640_x_480_1BPP::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1331] phi from bitmap_640_x_480_1BPP::textcolor2 to bitmap_640_x_480_1BPP::@10 [phi:bitmap_640_x_480_1BPP::textcolor2->bitmap_640_x_480_1BPP::@10]
    // bitmap_640_x_480_1BPP::@10
    // printf("press a key ...")
    // [1332] call cputs 
    // [267] phi from bitmap_640_x_480_1BPP::@10 to cputs [phi:bitmap_640_x_480_1BPP::@10->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_640_x_480_1BPP::@10->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1333] phi from bitmap_640_x_480_1BPP::@10 bitmap_640_x_480_1BPP::@32 to bitmap_640_x_480_1BPP::@1 [phi:bitmap_640_x_480_1BPP::@10/bitmap_640_x_480_1BPP::@32->bitmap_640_x_480_1BPP::@1]
    // [1333] phi rand_state#117 = rand_state#307 [phi:bitmap_640_x_480_1BPP::@10/bitmap_640_x_480_1BPP::@32->bitmap_640_x_480_1BPP::@1#0] -- register_copy 
    // bitmap_640_x_480_1BPP::@1
  __b1:
    // fgetc()
    // [1334] call fgetc 
    jsr fgetc
    // [1335] fgetc::return#14 = fgetc::return#1
    // bitmap_640_x_480_1BPP::@23
    // [1336] bitmap_640_x_480_1BPP::$28 = fgetc::return#14
    // while(!fgetc())
    // [1337] if(0==bitmap_640_x_480_1BPP::$28) goto bitmap_640_x_480_1BPP::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    bne !__b2+
    jmp __b2
  !__b2:
    // bitmap_640_x_480_1BPP::textcolor3
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1338] vera_layer_set_textcolor::layer#21 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1339] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_1BPP::textcolor3 to vera_layer_set_textcolor [phi:bitmap_640_x_480_1BPP::textcolor3->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_640_x_480_1BPP::textcolor3->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#21 [phi:bitmap_640_x_480_1BPP::textcolor3->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_640_x_480_1BPP::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1340] vera_layer_set_backcolor::layer#18 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1341] call vera_layer_set_backcolor 
    // [214] phi from bitmap_640_x_480_1BPP::bgcolor2 to vera_layer_set_backcolor [phi:bitmap_640_x_480_1BPP::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_640_x_480_1BPP::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#18 [phi:bitmap_640_x_480_1BPP::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1342] phi from bitmap_640_x_480_1BPP::bgcolor2 to bitmap_640_x_480_1BPP::@11 [phi:bitmap_640_x_480_1BPP::bgcolor2->bitmap_640_x_480_1BPP::@11]
    // bitmap_640_x_480_1BPP::@11
    // clrscr()
    // [1343] call clrscr 
    jsr clrscr
    // [1344] phi from bitmap_640_x_480_1BPP::@11 to bitmap_640_x_480_1BPP::@33 [phi:bitmap_640_x_480_1BPP::@11->bitmap_640_x_480_1BPP::@33]
    // bitmap_640_x_480_1BPP::@33
    // gotoxy(0,54)
    // [1345] call gotoxy 
    // [222] phi from bitmap_640_x_480_1BPP::@33 to gotoxy [phi:bitmap_640_x_480_1BPP::@33->gotoxy]
    // [222] phi gotoxy::y#35 = $36 [phi:bitmap_640_x_480_1BPP::@33->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$36
    jsr gotoxy
    // [1346] phi from bitmap_640_x_480_1BPP::@33 to bitmap_640_x_480_1BPP::@34 [phi:bitmap_640_x_480_1BPP::@33->bitmap_640_x_480_1BPP::@34]
    // bitmap_640_x_480_1BPP::@34
    // printf("here you see all the colors possible.\n")
    // [1347] call cputs 
    // [267] phi from bitmap_640_x_480_1BPP::@34 to cputs [phi:bitmap_640_x_480_1BPP::@34->cputs]
    // [267] phi cputs::s#124 = string_13 [phi:bitmap_640_x_480_1BPP::@34->cputs#0] -- pbuz1=pbuc1 
    lda #<string_13
    sta.z cputs.s
    lda #>string_13
    sta.z cputs.s+1
    jsr cputs
    // [1348] phi from bitmap_640_x_480_1BPP::@34 to bitmap_640_x_480_1BPP::@35 [phi:bitmap_640_x_480_1BPP::@34->bitmap_640_x_480_1BPP::@35]
    // bitmap_640_x_480_1BPP::@35
    // gotoxy(0,59)
    // [1349] call gotoxy 
    // [222] phi from bitmap_640_x_480_1BPP::@35 to gotoxy [phi:bitmap_640_x_480_1BPP::@35->gotoxy]
    // [222] phi gotoxy::y#35 = $3b [phi:bitmap_640_x_480_1BPP::@35->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$3b
    jsr gotoxy
    // bitmap_640_x_480_1BPP::textcolor4
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1350] vera_layer_set_textcolor::layer#22 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1351] call vera_layer_set_textcolor 
    // [211] phi from bitmap_640_x_480_1BPP::textcolor4 to vera_layer_set_textcolor [phi:bitmap_640_x_480_1BPP::textcolor4->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_640_x_480_1BPP::textcolor4->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#22 [phi:bitmap_640_x_480_1BPP::textcolor4->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1352] phi from bitmap_640_x_480_1BPP::textcolor4 to bitmap_640_x_480_1BPP::@12 [phi:bitmap_640_x_480_1BPP::textcolor4->bitmap_640_x_480_1BPP::@12]
    // bitmap_640_x_480_1BPP::@12
    // printf("press a key ...")
    // [1353] call cputs 
    // [267] phi from bitmap_640_x_480_1BPP::@12 to cputs [phi:bitmap_640_x_480_1BPP::@12->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_640_x_480_1BPP::@12->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1354] phi from bitmap_640_x_480_1BPP::@12 to bitmap_640_x_480_1BPP::@3 [phi:bitmap_640_x_480_1BPP::@12->bitmap_640_x_480_1BPP::@3]
    // [1354] phi bitmap_640_x_480_1BPP::color#3 = 0 [phi:bitmap_640_x_480_1BPP::@12->bitmap_640_x_480_1BPP::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1354] phi bitmap_640_x_480_1BPP::x#3 = 0 [phi:bitmap_640_x_480_1BPP::@12->bitmap_640_x_480_1BPP::@3#1] -- vwuz1=vwuc1 
    sta.z x
    sta.z x+1
    // bitmap_640_x_480_1BPP::@3
  __b3:
    // fgetc()
    // [1355] call fgetc 
    jsr fgetc
    // [1356] fgetc::return#15 = fgetc::return#1
    // bitmap_640_x_480_1BPP::@36
    // [1357] bitmap_640_x_480_1BPP::$41 = fgetc::return#15
    // while(!fgetc())
    // [1358] if(0==bitmap_640_x_480_1BPP::$41) goto bitmap_640_x_480_1BPP::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // [1359] phi from bitmap_640_x_480_1BPP::@36 to bitmap_640_x_480_1BPP::@5 [phi:bitmap_640_x_480_1BPP::@36->bitmap_640_x_480_1BPP::@5]
    // bitmap_640_x_480_1BPP::@5
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [1360] call memcpy_in_vram 
    // [1635] phi from bitmap_640_x_480_1BPP::@5 to memcpy_in_vram [phi:bitmap_640_x_480_1BPP::@5->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_640_x_480_1BPP::@5->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:bitmap_640_x_480_1BPP::@5->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:bitmap_640_x_480_1BPP::@5->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:bitmap_640_x_480_1BPP::@5->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:bitmap_640_x_480_1BPP::@5->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // bitmap_640_x_480_1BPP::@return
    // }
    // [1361] return 
    rts
    // bitmap_640_x_480_1BPP::@4
  __b4:
    // bitmap_line(x, x, 0, 399, color)
    // [1362] bitmap_line::x0#3 = bitmap_640_x_480_1BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x0
    lda.z x+1
    sta.z bitmap_line.x0+1
    // [1363] bitmap_line::x1#3 = bitmap_640_x_480_1BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x1
    lda.z x+1
    sta.z bitmap_line.x1+1
    // [1364] bitmap_line::c#3 = bitmap_640_x_480_1BPP::color#3 -- vbuxx=vbuz1 
    ldx.z color
    // [1365] call bitmap_line 
    // [1832] phi from bitmap_640_x_480_1BPP::@4 to bitmap_line [phi:bitmap_640_x_480_1BPP::@4->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#3 [phi:bitmap_640_x_480_1BPP::@4->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = $18f [phi:bitmap_640_x_480_1BPP::@4->bitmap_line#1] -- vwuz1=vwuc1 
    lda #<$18f
    sta.z bitmap_line.y1
    lda #>$18f
    sta.z bitmap_line.y1+1
    // [1832] phi bitmap_line::y0#12 = 0 [phi:bitmap_640_x_480_1BPP::@4->bitmap_line#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z bitmap_line.y0
    sta.z bitmap_line.y0+1
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#3 [phi:bitmap_640_x_480_1BPP::@4->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#3 [phi:bitmap_640_x_480_1BPP::@4->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    // bitmap_640_x_480_1BPP::@37
    // color++;
    // [1366] bitmap_640_x_480_1BPP::color#1 = ++ bitmap_640_x_480_1BPP::color#3 -- vbuz1=_inc_vbuz1 
    inc.z color
    // if(color>1)
    // [1367] if(bitmap_640_x_480_1BPP::color#1<1+1) goto bitmap_640_x_480_1BPP::@39 -- vbuz1_lt_vbuc1_then_la1 
    lda.z color
    cmp #1+1
    bcc __b6
    // [1369] phi from bitmap_640_x_480_1BPP::@37 to bitmap_640_x_480_1BPP::@6 [phi:bitmap_640_x_480_1BPP::@37->bitmap_640_x_480_1BPP::@6]
    // [1369] phi bitmap_640_x_480_1BPP::color#7 = 0 [phi:bitmap_640_x_480_1BPP::@37->bitmap_640_x_480_1BPP::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1368] phi from bitmap_640_x_480_1BPP::@37 to bitmap_640_x_480_1BPP::@39 [phi:bitmap_640_x_480_1BPP::@37->bitmap_640_x_480_1BPP::@39]
    // bitmap_640_x_480_1BPP::@39
    // [1369] phi from bitmap_640_x_480_1BPP::@39 to bitmap_640_x_480_1BPP::@6 [phi:bitmap_640_x_480_1BPP::@39->bitmap_640_x_480_1BPP::@6]
    // [1369] phi bitmap_640_x_480_1BPP::color#7 = bitmap_640_x_480_1BPP::color#1 [phi:bitmap_640_x_480_1BPP::@39->bitmap_640_x_480_1BPP::@6#0] -- register_copy 
    // bitmap_640_x_480_1BPP::@6
  __b6:
    // x++;
    // [1370] bitmap_640_x_480_1BPP::x#1 = ++ bitmap_640_x_480_1BPP::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // if(x>639)
    // [1371] if(bitmap_640_x_480_1BPP::x#1<=$27f) goto bitmap_640_x_480_1BPP::@38 -- vwuz1_le_vwuc1_then_la1 
    lda.z x+1
    cmp #>$27f
    bne !+
    lda.z x
    cmp #<$27f
  !:
    bcc __b3
    beq __b3
    // [1354] phi from bitmap_640_x_480_1BPP::@6 to bitmap_640_x_480_1BPP::@3 [phi:bitmap_640_x_480_1BPP::@6->bitmap_640_x_480_1BPP::@3]
    // [1354] phi bitmap_640_x_480_1BPP::color#3 = bitmap_640_x_480_1BPP::color#7 [phi:bitmap_640_x_480_1BPP::@6->bitmap_640_x_480_1BPP::@3#0] -- register_copy 
    // [1354] phi bitmap_640_x_480_1BPP::x#3 = 0 [phi:bitmap_640_x_480_1BPP::@6->bitmap_640_x_480_1BPP::@3#1] -- vwuz1=vbuc1 
    lda #<0
    sta.z x
    sta.z x+1
    jmp __b3
    // [1372] phi from bitmap_640_x_480_1BPP::@6 to bitmap_640_x_480_1BPP::@38 [phi:bitmap_640_x_480_1BPP::@6->bitmap_640_x_480_1BPP::@38]
    // bitmap_640_x_480_1BPP::@38
    // [1354] phi from bitmap_640_x_480_1BPP::@38 to bitmap_640_x_480_1BPP::@3 [phi:bitmap_640_x_480_1BPP::@38->bitmap_640_x_480_1BPP::@3]
    // [1354] phi bitmap_640_x_480_1BPP::color#3 = bitmap_640_x_480_1BPP::color#7 [phi:bitmap_640_x_480_1BPP::@38->bitmap_640_x_480_1BPP::@3#0] -- register_copy 
    // [1354] phi bitmap_640_x_480_1BPP::x#3 = bitmap_640_x_480_1BPP::x#1 [phi:bitmap_640_x_480_1BPP::@38->bitmap_640_x_480_1BPP::@3#1] -- register_copy 
    // [1373] phi from bitmap_640_x_480_1BPP::@23 to bitmap_640_x_480_1BPP::@2 [phi:bitmap_640_x_480_1BPP::@23->bitmap_640_x_480_1BPP::@2]
    // bitmap_640_x_480_1BPP::@2
  __b2:
    // rand()
    // [1374] call rand 
    // [1903] phi from bitmap_640_x_480_1BPP::@2 to rand [phi:bitmap_640_x_480_1BPP::@2->rand]
    // [1903] phi rand_state#50 = rand_state#117 [phi:bitmap_640_x_480_1BPP::@2->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1375] rand::return#38 = rand::return#0
    // bitmap_640_x_480_1BPP::@24
    // modr16u(rand(),639,0)
    // [1376] modr16u::dividend#5 = rand::return#38
    // [1377] call modr16u 
    // [1912] phi from bitmap_640_x_480_1BPP::@24 to modr16u [phi:bitmap_640_x_480_1BPP::@24->modr16u]
    // [1912] phi modr16u::divisor#28 = $27f [phi:bitmap_640_x_480_1BPP::@24->modr16u#0] -- vwuz1=vwuc1 
    lda #<$27f
    sta.z modr16u.divisor
    lda #>$27f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#5 [phi:bitmap_640_x_480_1BPP::@24->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),639,0)
    // [1378] modr16u::return#31 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_1
    lda.z modr16u.return+1
    sta.z modr16u.return_1+1
    // bitmap_640_x_480_1BPP::@25
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&1)
    // [1379] bitmap_line::x0#2 = modr16u::return#31
    // rand()
    // [1380] call rand 
    // [1903] phi from bitmap_640_x_480_1BPP::@25 to rand [phi:bitmap_640_x_480_1BPP::@25->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_1BPP::@25->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1381] rand::return#39 = rand::return#0
    // bitmap_640_x_480_1BPP::@26
    // modr16u(rand(),639,0)
    // [1382] modr16u::dividend#6 = rand::return#39
    // [1383] call modr16u 
    // [1912] phi from bitmap_640_x_480_1BPP::@26 to modr16u [phi:bitmap_640_x_480_1BPP::@26->modr16u]
    // [1912] phi modr16u::divisor#28 = $27f [phi:bitmap_640_x_480_1BPP::@26->modr16u#0] -- vwuz1=vwuc1 
    lda #<$27f
    sta.z modr16u.divisor
    lda #>$27f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#6 [phi:bitmap_640_x_480_1BPP::@26->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),639,0)
    // [1384] modr16u::return#32 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_2
    lda.z modr16u.return+1
    sta.z modr16u.return_2+1
    // bitmap_640_x_480_1BPP::@27
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&1)
    // [1385] bitmap_line::x1#2 = modr16u::return#32
    // rand()
    // [1386] call rand 
    // [1903] phi from bitmap_640_x_480_1BPP::@27 to rand [phi:bitmap_640_x_480_1BPP::@27->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_1BPP::@27->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1387] rand::return#40 = rand::return#0
    // bitmap_640_x_480_1BPP::@28
    // modr16u(rand(),399,0)
    // [1388] modr16u::dividend#7 = rand::return#40
    // [1389] call modr16u 
    // [1912] phi from bitmap_640_x_480_1BPP::@28 to modr16u [phi:bitmap_640_x_480_1BPP::@28->modr16u]
    // [1912] phi modr16u::divisor#28 = $18f [phi:bitmap_640_x_480_1BPP::@28->modr16u#0] -- vwuz1=vwuc1 
    lda #<$18f
    sta.z modr16u.divisor
    lda #>$18f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#7 [phi:bitmap_640_x_480_1BPP::@28->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),399,0)
    // [1390] modr16u::return#33 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_3
    lda.z modr16u.return+1
    sta.z modr16u.return_3+1
    // bitmap_640_x_480_1BPP::@29
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&1)
    // [1391] bitmap_line::y0#2 = modr16u::return#33
    // rand()
    // [1392] call rand 
    // [1903] phi from bitmap_640_x_480_1BPP::@29 to rand [phi:bitmap_640_x_480_1BPP::@29->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_1BPP::@29->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1393] rand::return#10 = rand::return#0
    // bitmap_640_x_480_1BPP::@30
    // modr16u(rand(),399,0)
    // [1394] modr16u::dividend#8 = rand::return#10
    // [1395] call modr16u 
    // [1912] phi from bitmap_640_x_480_1BPP::@30 to modr16u [phi:bitmap_640_x_480_1BPP::@30->modr16u]
    // [1912] phi modr16u::divisor#28 = $18f [phi:bitmap_640_x_480_1BPP::@30->modr16u#0] -- vwuz1=vwuc1 
    lda #<$18f
    sta.z modr16u.divisor
    lda #>$18f
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#8 [phi:bitmap_640_x_480_1BPP::@30->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),399,0)
    // [1396] modr16u::return#34 = modr16u::return#0
    // bitmap_640_x_480_1BPP::@31
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&1)
    // [1397] bitmap_line::y1#2 = modr16u::return#34
    // rand()
    // [1398] call rand 
    // [1903] phi from bitmap_640_x_480_1BPP::@31 to rand [phi:bitmap_640_x_480_1BPP::@31->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_640_x_480_1BPP::@31->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1399] rand::return#11 = rand::return#0
    // bitmap_640_x_480_1BPP::@32
    // [1400] bitmap_640_x_480_1BPP::$38 = rand::return#11
    // bitmap_line(modr16u(rand(),639,0), modr16u(rand(),639,0), modr16u(rand(),399,0), modr16u(rand(),399,0), rand()&1)
    // [1401] bitmap_line::c#2 = bitmap_640_x_480_1BPP::$38 & 1 -- vbuxx=vwuz1_band_vbuc1 
    lda #1
    and.z __38
    tax
    // [1402] call bitmap_line 
    // [1832] phi from bitmap_640_x_480_1BPP::@32 to bitmap_line [phi:bitmap_640_x_480_1BPP::@32->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#2 [phi:bitmap_640_x_480_1BPP::@32->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = bitmap_line::y1#2 [phi:bitmap_640_x_480_1BPP::@32->bitmap_line#1] -- register_copy 
    // [1832] phi bitmap_line::y0#12 = bitmap_line::y0#2 [phi:bitmap_640_x_480_1BPP::@32->bitmap_line#2] -- register_copy 
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#2 [phi:bitmap_640_x_480_1BPP::@32->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#2 [phi:bitmap_640_x_480_1BPP::@32->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    jmp __b1
}
  // bitmap_320_x_240_1BPP
bitmap_320_x_240_1BPP: {
    .label __37 = $8d
    .label color = $3c
    .label x = $3a
    // memcpy_in_vram(1, 0xF000, VERA_INC_1, 0, 0xF800, VERA_INC_1, 256*8)
    // [1404] call memcpy_in_vram 
  // Before we configure the bitmap pane into vera  memory we need to re-arrange a few things!
  // It is better to load all in bank 0, but then there is an issue.
  // So the default CX16 character set is located in bank 0, at address 0xF800.
  // So we need to move this character set to bank 1, suggested is at address 0xF000.
  // The CX16 by default writes textual output to layer 1 in text mode, so we need to
  // realign the moved character set to 0xf000 as the new tile base for layer 1.
  // We also will need to realign for layer 1 the map base from 0x00000 to 0x14000.
  // This is now all easily done with a few statements in the new kickc vera lib ...
    // [1635] phi from bitmap_320_x_240_1BPP to memcpy_in_vram [phi:bitmap_320_x_240_1BPP->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_1BPP->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 1 [phi:bitmap_320_x_240_1BPP->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #1
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 61440 [phi:bitmap_320_x_240_1BPP->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.dest
    lda #>$f000
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:bitmap_320_x_240_1BPP->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #0
    // [1635] phi memcpy_in_vram::src#16 = (void*) 63488 [phi:bitmap_320_x_240_1BPP->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.src
    lda #>$f800
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // [1405] phi from bitmap_320_x_240_1BPP to bitmap_320_x_240_1BPP::@12 [phi:bitmap_320_x_240_1BPP->bitmap_320_x_240_1BPP::@12]
    // bitmap_320_x_240_1BPP::@12
    // vera_layer_mode_bitmap(0, (dword)0x00000, 320, 1)
    // [1406] call vera_layer_mode_bitmap 
  // We copy the 128 character set of 8 bytes each.
    // [1708] phi from bitmap_320_x_240_1BPP::@12 to vera_layer_mode_bitmap [phi:bitmap_320_x_240_1BPP::@12->vera_layer_mode_bitmap]
    // [1708] phi vera_layer_mode_bitmap::mapwidth#10 = $140 [phi:bitmap_320_x_240_1BPP::@12->vera_layer_mode_bitmap#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z vera_layer_mode_bitmap.mapwidth
    lda #>$140
    sta.z vera_layer_mode_bitmap.mapwidth+1
    // [1708] phi vera_layer_mode_bitmap::color_depth#6 = 1 [phi:bitmap_320_x_240_1BPP::@12->vera_layer_mode_bitmap#1] -- vwuz1=vbuc1 
    lda #<1
    sta.z vera_layer_mode_bitmap.color_depth
    lda #>1
    sta.z vera_layer_mode_bitmap.color_depth+1
    jsr vera_layer_mode_bitmap
    // [1407] phi from bitmap_320_x_240_1BPP::@12 to bitmap_320_x_240_1BPP::@13 [phi:bitmap_320_x_240_1BPP::@12->bitmap_320_x_240_1BPP::@13]
    // bitmap_320_x_240_1BPP::@13
    // vera_layer_mode_tile(1, 0x14000, 0x1F000, 128, 64, 8, 8, 1)
    // [1408] call vera_layer_mode_tile 
    // [1513] phi from bitmap_320_x_240_1BPP::@13 to vera_layer_mode_tile [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile]
    // [1513] phi vera_layer_mode_tile::tileheight#14 = 8 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#0] -- vbuz1=vbuc1 
    lda #8
    sta.z vera_layer_mode_tile.tileheight
    // [1513] phi vera_layer_mode_tile::tilewidth#14 = 8 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#1] -- vbuz1=vbuc1 
    sta.z vera_layer_mode_tile.tilewidth
    // [1513] phi vera_layer_mode_tile::tilebase_address#15 = $1f000 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#2] -- vduz1=vduc1 
    lda #<$1f000
    sta.z vera_layer_mode_tile.tilebase_address
    lda #>$1f000
    sta.z vera_layer_mode_tile.tilebase_address+1
    lda #<$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+2
    lda #>$1f000>>$10
    sta.z vera_layer_mode_tile.tilebase_address+3
    // [1513] phi vera_layer_mode_tile::mapbase_address#15 = $14000 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#3] -- vduz1=vduc1 
    lda #<$14000
    sta.z vera_layer_mode_tile.mapbase_address
    lda #>$14000
    sta.z vera_layer_mode_tile.mapbase_address+1
    lda #<$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+2
    lda #>$14000>>$10
    sta.z vera_layer_mode_tile.mapbase_address+3
    // [1513] phi vera_layer_mode_tile::mapheight#14 = $40 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#4] -- vwuz1=vbuc1 
    lda #<$40
    sta.z vera_layer_mode_tile.mapheight
    lda #>$40
    sta.z vera_layer_mode_tile.mapheight+1
    // [1513] phi vera_layer_mode_tile::layer#14 = 1 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#5] -- vbuz1=vbuc1 
    lda #1
    sta.z vera_layer_mode_tile.layer
    // [1513] phi vera_layer_mode_tile::mapwidth#14 = $80 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#6] -- vwuz1=vbuc1 
    lda #<$80
    sta.z vera_layer_mode_tile.mapwidth
    lda #>$80
    sta.z vera_layer_mode_tile.mapwidth+1
    // [1513] phi vera_layer_mode_tile::color_depth#14 = 1 [phi:bitmap_320_x_240_1BPP::@13->vera_layer_mode_tile#7] -- vbuxx=vbuc1 
    ldx #1
    jsr vera_layer_mode_tile
    // [1409] phi from bitmap_320_x_240_1BPP::@13 to bitmap_320_x_240_1BPP::@14 [phi:bitmap_320_x_240_1BPP::@13->bitmap_320_x_240_1BPP::@14]
    // bitmap_320_x_240_1BPP::@14
    // screenlayer(1)
    // [1410] call screenlayer 
    jsr screenlayer
    // bitmap_320_x_240_1BPP::textcolor1
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1411] vera_layer_set_textcolor::layer#15 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1412] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_1BPP::textcolor1 to vera_layer_set_textcolor [phi:bitmap_320_x_240_1BPP::textcolor1->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_1BPP::textcolor1->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#15 [phi:bitmap_320_x_240_1BPP::textcolor1->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_1BPP::bgcolor1
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1413] vera_layer_set_backcolor::layer#15 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1414] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_1BPP::bgcolor1 to vera_layer_set_backcolor [phi:bitmap_320_x_240_1BPP::bgcolor1->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_1BPP::bgcolor1->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#15 [phi:bitmap_320_x_240_1BPP::bgcolor1->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1415] phi from bitmap_320_x_240_1BPP::bgcolor1 to bitmap_320_x_240_1BPP::@7 [phi:bitmap_320_x_240_1BPP::bgcolor1->bitmap_320_x_240_1BPP::@7]
    // bitmap_320_x_240_1BPP::@7
    // clrscr()
    // [1416] call clrscr 
    jsr clrscr
    // [1417] phi from bitmap_320_x_240_1BPP::@7 to bitmap_320_x_240_1BPP::@15 [phi:bitmap_320_x_240_1BPP::@7->bitmap_320_x_240_1BPP::@15]
    // bitmap_320_x_240_1BPP::@15
    // gotoxy(0,25)
    // [1418] call gotoxy 
    // [222] phi from bitmap_320_x_240_1BPP::@15 to gotoxy [phi:bitmap_320_x_240_1BPP::@15->gotoxy]
    // [222] phi gotoxy::y#35 = $19 [phi:bitmap_320_x_240_1BPP::@15->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$19
    jsr gotoxy
    // [1419] phi from bitmap_320_x_240_1BPP::@15 to bitmap_320_x_240_1BPP::@16 [phi:bitmap_320_x_240_1BPP::@15->bitmap_320_x_240_1BPP::@16]
    // bitmap_320_x_240_1BPP::@16
    // printf("vera in bitmap mode,\n")
    // [1420] call cputs 
    // [267] phi from bitmap_320_x_240_1BPP::@16 to cputs [phi:bitmap_320_x_240_1BPP::@16->cputs]
    // [267] phi cputs::s#124 = string_8 [phi:bitmap_320_x_240_1BPP::@16->cputs#0] -- pbuz1=pbuc1 
    lda #<string_8
    sta.z cputs.s
    lda #>string_8
    sta.z cputs.s+1
    jsr cputs
    // [1421] phi from bitmap_320_x_240_1BPP::@16 to bitmap_320_x_240_1BPP::@17 [phi:bitmap_320_x_240_1BPP::@16->bitmap_320_x_240_1BPP::@17]
    // bitmap_320_x_240_1BPP::@17
    // printf("color depth 1 bits per pixel.\n")
    // [1422] call cputs 
    // [267] phi from bitmap_320_x_240_1BPP::@17 to cputs [phi:bitmap_320_x_240_1BPP::@17->cputs]
    // [267] phi cputs::s#124 = string_9 [phi:bitmap_320_x_240_1BPP::@17->cputs#0] -- pbuz1=pbuc1 
    lda #<string_9
    sta.z cputs.s
    lda #>string_9
    sta.z cputs.s+1
    jsr cputs
    // [1423] phi from bitmap_320_x_240_1BPP::@17 to bitmap_320_x_240_1BPP::@18 [phi:bitmap_320_x_240_1BPP::@17->bitmap_320_x_240_1BPP::@18]
    // bitmap_320_x_240_1BPP::@18
    // printf("in this mode, it is possible to display\n")
    // [1424] call cputs 
    // [267] phi from bitmap_320_x_240_1BPP::@18 to cputs [phi:bitmap_320_x_240_1BPP::@18->cputs]
    // [267] phi cputs::s#124 = string_10 [phi:bitmap_320_x_240_1BPP::@18->cputs#0] -- pbuz1=pbuc1 
    lda #<string_10
    sta.z cputs.s
    lda #>string_10
    sta.z cputs.s+1
    jsr cputs
    // [1425] phi from bitmap_320_x_240_1BPP::@18 to bitmap_320_x_240_1BPP::@19 [phi:bitmap_320_x_240_1BPP::@18->bitmap_320_x_240_1BPP::@19]
    // bitmap_320_x_240_1BPP::@19
    // printf("graphics in 2 colors (black or color).\n")
    // [1426] call cputs 
    // [267] phi from bitmap_320_x_240_1BPP::@19 to cputs [phi:bitmap_320_x_240_1BPP::@19->cputs]
    // [267] phi cputs::s#124 = string_11 [phi:bitmap_320_x_240_1BPP::@19->cputs#0] -- pbuz1=pbuc1 
    lda #<string_11
    sta.z cputs.s
    lda #>string_11
    sta.z cputs.s+1
    jsr cputs
    // bitmap_320_x_240_1BPP::vera_layer_show1
    // *VERA_DC_VIDEO |= vera_layer_enable[layer]
    // [1427] *VERA_DC_VIDEO = *VERA_DC_VIDEO | *vera_layer_enable -- _deref_pbuc1=_deref_pbuc1_bor__deref_pbuc2 
    lda VERA_DC_VIDEO
    ora vera_layer_enable
    sta VERA_DC_VIDEO
    // [1428] phi from bitmap_320_x_240_1BPP::vera_layer_show1 to bitmap_320_x_240_1BPP::@8 [phi:bitmap_320_x_240_1BPP::vera_layer_show1->bitmap_320_x_240_1BPP::@8]
    // bitmap_320_x_240_1BPP::@8
    // bitmap_init(0, 0x00000)
    // [1429] call bitmap_init 
    jsr bitmap_init
    // [1430] phi from bitmap_320_x_240_1BPP::@8 to bitmap_320_x_240_1BPP::@20 [phi:bitmap_320_x_240_1BPP::@8->bitmap_320_x_240_1BPP::@20]
    // bitmap_320_x_240_1BPP::@20
    // bitmap_clear()
    // [1431] call bitmap_clear 
    jsr bitmap_clear
    // [1432] phi from bitmap_320_x_240_1BPP::@20 to bitmap_320_x_240_1BPP::@21 [phi:bitmap_320_x_240_1BPP::@20->bitmap_320_x_240_1BPP::@21]
    // bitmap_320_x_240_1BPP::@21
    // gotoxy(0,29)
    // [1433] call gotoxy 
    // [222] phi from bitmap_320_x_240_1BPP::@21 to gotoxy [phi:bitmap_320_x_240_1BPP::@21->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_1BPP::@21->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_1BPP::textcolor2
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1434] vera_layer_set_textcolor::layer#16 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1435] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_1BPP::textcolor2 to vera_layer_set_textcolor [phi:bitmap_320_x_240_1BPP::textcolor2->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_1BPP::textcolor2->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#16 [phi:bitmap_320_x_240_1BPP::textcolor2->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1436] phi from bitmap_320_x_240_1BPP::textcolor2 to bitmap_320_x_240_1BPP::@9 [phi:bitmap_320_x_240_1BPP::textcolor2->bitmap_320_x_240_1BPP::@9]
    // bitmap_320_x_240_1BPP::@9
    // printf("press a key ...")
    // [1437] call cputs 
    // [267] phi from bitmap_320_x_240_1BPP::@9 to cputs [phi:bitmap_320_x_240_1BPP::@9->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_1BPP::@9->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1438] phi from bitmap_320_x_240_1BPP::@31 bitmap_320_x_240_1BPP::@9 to bitmap_320_x_240_1BPP::@1 [phi:bitmap_320_x_240_1BPP::@31/bitmap_320_x_240_1BPP::@9->bitmap_320_x_240_1BPP::@1]
    // [1438] phi rand_state#148 = rand_state#2 [phi:bitmap_320_x_240_1BPP::@31/bitmap_320_x_240_1BPP::@9->bitmap_320_x_240_1BPP::@1#0] -- register_copy 
    // bitmap_320_x_240_1BPP::@1
  __b1:
    // fgetc()
    // [1439] call fgetc 
    jsr fgetc
    // [1440] fgetc::return#12 = fgetc::return#1
    // bitmap_320_x_240_1BPP::@22
    // [1441] bitmap_320_x_240_1BPP::$27 = fgetc::return#12
    // while(!fgetc())
    // [1442] if(0==bitmap_320_x_240_1BPP::$27) goto bitmap_320_x_240_1BPP::@2 -- 0_eq_vbuaa_then_la1 
    cmp #0
    bne !__b2+
    jmp __b2
  !__b2:
    // bitmap_320_x_240_1BPP::textcolor3
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1443] vera_layer_set_textcolor::layer#17 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1444] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_1BPP::textcolor3 to vera_layer_set_textcolor [phi:bitmap_320_x_240_1BPP::textcolor3->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = WHITE [phi:bitmap_320_x_240_1BPP::textcolor3->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #WHITE
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#17 [phi:bitmap_320_x_240_1BPP::textcolor3->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // bitmap_320_x_240_1BPP::bgcolor2
    // vera_layer_set_backcolor(conio_screen_layer, color)
    // [1445] vera_layer_set_backcolor::layer#16 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1446] call vera_layer_set_backcolor 
    // [214] phi from bitmap_320_x_240_1BPP::bgcolor2 to vera_layer_set_backcolor [phi:bitmap_320_x_240_1BPP::bgcolor2->vera_layer_set_backcolor]
    // [214] phi vera_layer_set_backcolor::color#27 = BLACK [phi:bitmap_320_x_240_1BPP::bgcolor2->vera_layer_set_backcolor#0] -- vbuaa=vbuc1 
    lda #BLACK
    // [214] phi vera_layer_set_backcolor::layer#27 = vera_layer_set_backcolor::layer#16 [phi:bitmap_320_x_240_1BPP::bgcolor2->vera_layer_set_backcolor#1] -- register_copy 
    jsr vera_layer_set_backcolor
    // [1447] phi from bitmap_320_x_240_1BPP::bgcolor2 to bitmap_320_x_240_1BPP::@10 [phi:bitmap_320_x_240_1BPP::bgcolor2->bitmap_320_x_240_1BPP::@10]
    // bitmap_320_x_240_1BPP::@10
    // clrscr()
    // [1448] call clrscr 
    jsr clrscr
    // [1449] phi from bitmap_320_x_240_1BPP::@10 to bitmap_320_x_240_1BPP::@32 [phi:bitmap_320_x_240_1BPP::@10->bitmap_320_x_240_1BPP::@32]
    // bitmap_320_x_240_1BPP::@32
    // gotoxy(0,26)
    // [1450] call gotoxy 
    // [222] phi from bitmap_320_x_240_1BPP::@32 to gotoxy [phi:bitmap_320_x_240_1BPP::@32->gotoxy]
    // [222] phi gotoxy::y#35 = $1a [phi:bitmap_320_x_240_1BPP::@32->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1a
    jsr gotoxy
    // [1451] phi from bitmap_320_x_240_1BPP::@32 to bitmap_320_x_240_1BPP::@33 [phi:bitmap_320_x_240_1BPP::@32->bitmap_320_x_240_1BPP::@33]
    // bitmap_320_x_240_1BPP::@33
    // printf("here you see all the colors possible.\n")
    // [1452] call cputs 
    // [267] phi from bitmap_320_x_240_1BPP::@33 to cputs [phi:bitmap_320_x_240_1BPP::@33->cputs]
    // [267] phi cputs::s#124 = string_13 [phi:bitmap_320_x_240_1BPP::@33->cputs#0] -- pbuz1=pbuc1 
    lda #<string_13
    sta.z cputs.s
    lda #>string_13
    sta.z cputs.s+1
    jsr cputs
    // [1453] phi from bitmap_320_x_240_1BPP::@33 to bitmap_320_x_240_1BPP::@34 [phi:bitmap_320_x_240_1BPP::@33->bitmap_320_x_240_1BPP::@34]
    // bitmap_320_x_240_1BPP::@34
    // gotoxy(0,29)
    // [1454] call gotoxy 
    // [222] phi from bitmap_320_x_240_1BPP::@34 to gotoxy [phi:bitmap_320_x_240_1BPP::@34->gotoxy]
    // [222] phi gotoxy::y#35 = $1d [phi:bitmap_320_x_240_1BPP::@34->gotoxy#0] -- vbuxx=vbuc1 
    ldx #$1d
    jsr gotoxy
    // bitmap_320_x_240_1BPP::textcolor4
    // vera_layer_set_textcolor(conio_screen_layer, color)
    // [1455] vera_layer_set_textcolor::layer#18 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1456] call vera_layer_set_textcolor 
    // [211] phi from bitmap_320_x_240_1BPP::textcolor4 to vera_layer_set_textcolor [phi:bitmap_320_x_240_1BPP::textcolor4->vera_layer_set_textcolor]
    // [211] phi vera_layer_set_textcolor::color#39 = YELLOW [phi:bitmap_320_x_240_1BPP::textcolor4->vera_layer_set_textcolor#0] -- vbuaa=vbuc1 
    lda #YELLOW
    // [211] phi vera_layer_set_textcolor::layer#39 = vera_layer_set_textcolor::layer#18 [phi:bitmap_320_x_240_1BPP::textcolor4->vera_layer_set_textcolor#1] -- register_copy 
    jsr vera_layer_set_textcolor
    // [1457] phi from bitmap_320_x_240_1BPP::textcolor4 to bitmap_320_x_240_1BPP::@11 [phi:bitmap_320_x_240_1BPP::textcolor4->bitmap_320_x_240_1BPP::@11]
    // bitmap_320_x_240_1BPP::@11
    // printf("press a key ...")
    // [1458] call cputs 
    // [267] phi from bitmap_320_x_240_1BPP::@11 to cputs [phi:bitmap_320_x_240_1BPP::@11->cputs]
    // [267] phi cputs::s#124 = string_12 [phi:bitmap_320_x_240_1BPP::@11->cputs#0] -- pbuz1=pbuc1 
    lda #<string_12
    sta.z cputs.s
    lda #>string_12
    sta.z cputs.s+1
    jsr cputs
    // [1459] phi from bitmap_320_x_240_1BPP::@11 to bitmap_320_x_240_1BPP::@3 [phi:bitmap_320_x_240_1BPP::@11->bitmap_320_x_240_1BPP::@3]
    // [1459] phi bitmap_320_x_240_1BPP::color#3 = 0 [phi:bitmap_320_x_240_1BPP::@11->bitmap_320_x_240_1BPP::@3#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1459] phi bitmap_320_x_240_1BPP::x#3 = 0 [phi:bitmap_320_x_240_1BPP::@11->bitmap_320_x_240_1BPP::@3#1] -- vwuz1=vwuc1 
    sta.z x
    sta.z x+1
    // bitmap_320_x_240_1BPP::@3
  __b3:
    // fgetc()
    // [1460] call fgetc 
    jsr fgetc
    // [1461] fgetc::return#13 = fgetc::return#1
    // bitmap_320_x_240_1BPP::@35
    // [1462] bitmap_320_x_240_1BPP::$40 = fgetc::return#13
    // while(!fgetc())
    // [1463] if(0==bitmap_320_x_240_1BPP::$40) goto bitmap_320_x_240_1BPP::@4 -- 0_eq_vbuaa_then_la1 
    cmp #0
    beq __b4
    // [1464] phi from bitmap_320_x_240_1BPP::@35 to bitmap_320_x_240_1BPP::@5 [phi:bitmap_320_x_240_1BPP::@35->bitmap_320_x_240_1BPP::@5]
    // bitmap_320_x_240_1BPP::@5
    // memcpy_in_vram(0, 0xF800, VERA_INC_1, 1, 0xF000, VERA_INC_1, 256*8)
    // [1465] call memcpy_in_vram 
    // [1635] phi from bitmap_320_x_240_1BPP::@5 to memcpy_in_vram [phi:bitmap_320_x_240_1BPP::@5->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = $100*8 [phi:bitmap_320_x_240_1BPP::@5->memcpy_in_vram#0] -- vwuz1=vwuc1 
    lda #<$100*8
    sta.z memcpy_in_vram.num
    lda #>$100*8
    sta.z memcpy_in_vram.num+1
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:bitmap_320_x_240_1BPP::@5->memcpy_in_vram#1] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = (void*) 63488 [phi:bitmap_320_x_240_1BPP::@5->memcpy_in_vram#2] -- pvoz1=pvoc1 
    lda #<$f800
    sta.z memcpy_in_vram.dest
    lda #>$f800
    sta.z memcpy_in_vram.dest+1
    // [1635] phi memcpy_in_vram::src_bank#16 = 1 [phi:bitmap_320_x_240_1BPP::@5->memcpy_in_vram#3] -- vbuyy=vbuc1 
    ldy #1
    // [1635] phi memcpy_in_vram::src#16 = (void*) 61440 [phi:bitmap_320_x_240_1BPP::@5->memcpy_in_vram#4] -- pvoz1=pvoc1 
    lda #<$f000
    sta.z memcpy_in_vram.src
    lda #>$f000
    sta.z memcpy_in_vram.src+1
    jsr memcpy_in_vram
    // bitmap_320_x_240_1BPP::@return
    // }
    // [1466] return 
    rts
    // bitmap_320_x_240_1BPP::@4
  __b4:
    // bitmap_line(x, x, 0, 199, color)
    // [1467] bitmap_line::x0#1 = bitmap_320_x_240_1BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x0
    lda.z x+1
    sta.z bitmap_line.x0+1
    // [1468] bitmap_line::x1#1 = bitmap_320_x_240_1BPP::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_line.x1
    lda.z x+1
    sta.z bitmap_line.x1+1
    // [1469] bitmap_line::c#1 = bitmap_320_x_240_1BPP::color#3 -- vbuxx=vbuz1 
    ldx.z color
    // [1470] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_1BPP::@4 to bitmap_line [phi:bitmap_320_x_240_1BPP::@4->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#1 [phi:bitmap_320_x_240_1BPP::@4->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = $c7 [phi:bitmap_320_x_240_1BPP::@4->bitmap_line#1] -- vwuz1=vbuc1 
    lda #<$c7
    sta.z bitmap_line.y1
    lda #>$c7
    sta.z bitmap_line.y1+1
    // [1832] phi bitmap_line::y0#12 = 0 [phi:bitmap_320_x_240_1BPP::@4->bitmap_line#2] -- vwuz1=vbuc1 
    lda #<0
    sta.z bitmap_line.y0
    sta.z bitmap_line.y0+1
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#1 [phi:bitmap_320_x_240_1BPP::@4->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#1 [phi:bitmap_320_x_240_1BPP::@4->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    // bitmap_320_x_240_1BPP::@36
    // color++;
    // [1471] bitmap_320_x_240_1BPP::color#1 = ++ bitmap_320_x_240_1BPP::color#3 -- vbuz1=_inc_vbuz1 
    inc.z color
    // if(color>1)
    // [1472] if(bitmap_320_x_240_1BPP::color#1<1+1) goto bitmap_320_x_240_1BPP::@38 -- vbuz1_lt_vbuc1_then_la1 
    lda.z color
    cmp #1+1
    bcc __b6
    // [1474] phi from bitmap_320_x_240_1BPP::@36 to bitmap_320_x_240_1BPP::@6 [phi:bitmap_320_x_240_1BPP::@36->bitmap_320_x_240_1BPP::@6]
    // [1474] phi bitmap_320_x_240_1BPP::color#7 = 0 [phi:bitmap_320_x_240_1BPP::@36->bitmap_320_x_240_1BPP::@6#0] -- vbuz1=vbuc1 
    lda #0
    sta.z color
    // [1473] phi from bitmap_320_x_240_1BPP::@36 to bitmap_320_x_240_1BPP::@38 [phi:bitmap_320_x_240_1BPP::@36->bitmap_320_x_240_1BPP::@38]
    // bitmap_320_x_240_1BPP::@38
    // [1474] phi from bitmap_320_x_240_1BPP::@38 to bitmap_320_x_240_1BPP::@6 [phi:bitmap_320_x_240_1BPP::@38->bitmap_320_x_240_1BPP::@6]
    // [1474] phi bitmap_320_x_240_1BPP::color#7 = bitmap_320_x_240_1BPP::color#1 [phi:bitmap_320_x_240_1BPP::@38->bitmap_320_x_240_1BPP::@6#0] -- register_copy 
    // bitmap_320_x_240_1BPP::@6
  __b6:
    // x++;
    // [1475] bitmap_320_x_240_1BPP::x#1 = ++ bitmap_320_x_240_1BPP::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // if(x>319)
    // [1476] if(bitmap_320_x_240_1BPP::x#1<=$13f) goto bitmap_320_x_240_1BPP::@37 -- vwuz1_le_vwuc1_then_la1 
    lda.z x+1
    cmp #>$13f
    bne !+
    lda.z x
    cmp #<$13f
  !:
    bcc __b3
    beq __b3
    // [1459] phi from bitmap_320_x_240_1BPP::@6 to bitmap_320_x_240_1BPP::@3 [phi:bitmap_320_x_240_1BPP::@6->bitmap_320_x_240_1BPP::@3]
    // [1459] phi bitmap_320_x_240_1BPP::color#3 = bitmap_320_x_240_1BPP::color#7 [phi:bitmap_320_x_240_1BPP::@6->bitmap_320_x_240_1BPP::@3#0] -- register_copy 
    // [1459] phi bitmap_320_x_240_1BPP::x#3 = 0 [phi:bitmap_320_x_240_1BPP::@6->bitmap_320_x_240_1BPP::@3#1] -- vwuz1=vbuc1 
    lda #<0
    sta.z x
    sta.z x+1
    jmp __b3
    // [1477] phi from bitmap_320_x_240_1BPP::@6 to bitmap_320_x_240_1BPP::@37 [phi:bitmap_320_x_240_1BPP::@6->bitmap_320_x_240_1BPP::@37]
    // bitmap_320_x_240_1BPP::@37
    // [1459] phi from bitmap_320_x_240_1BPP::@37 to bitmap_320_x_240_1BPP::@3 [phi:bitmap_320_x_240_1BPP::@37->bitmap_320_x_240_1BPP::@3]
    // [1459] phi bitmap_320_x_240_1BPP::color#3 = bitmap_320_x_240_1BPP::color#7 [phi:bitmap_320_x_240_1BPP::@37->bitmap_320_x_240_1BPP::@3#0] -- register_copy 
    // [1459] phi bitmap_320_x_240_1BPP::x#3 = bitmap_320_x_240_1BPP::x#1 [phi:bitmap_320_x_240_1BPP::@37->bitmap_320_x_240_1BPP::@3#1] -- register_copy 
    // [1478] phi from bitmap_320_x_240_1BPP::@22 to bitmap_320_x_240_1BPP::@2 [phi:bitmap_320_x_240_1BPP::@22->bitmap_320_x_240_1BPP::@2]
    // bitmap_320_x_240_1BPP::@2
  __b2:
    // rand()
    // [1479] call rand 
    // [1903] phi from bitmap_320_x_240_1BPP::@2 to rand [phi:bitmap_320_x_240_1BPP::@2->rand]
    // [1903] phi rand_state#50 = rand_state#148 [phi:bitmap_320_x_240_1BPP::@2->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1480] rand::return#2 = rand::return#0
    // bitmap_320_x_240_1BPP::@23
    // modr16u(rand(),320,0)
    // [1481] modr16u::dividend#1 = rand::return#2
    // [1482] call modr16u 
    // [1912] phi from bitmap_320_x_240_1BPP::@23 to modr16u [phi:bitmap_320_x_240_1BPP::@23->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_1BPP::@23->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#1 [phi:bitmap_320_x_240_1BPP::@23->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [1483] modr16u::return#2 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_1
    lda.z modr16u.return+1
    sta.z modr16u.return_1+1
    // bitmap_320_x_240_1BPP::@24
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&1)
    // [1484] bitmap_line::x0#0 = modr16u::return#2
    // rand()
    // [1485] call rand 
    // [1903] phi from bitmap_320_x_240_1BPP::@24 to rand [phi:bitmap_320_x_240_1BPP::@24->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_1BPP::@24->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1486] rand::return#3 = rand::return#0
    // bitmap_320_x_240_1BPP::@25
    // modr16u(rand(),320,0)
    // [1487] modr16u::dividend#2 = rand::return#3
    // [1488] call modr16u 
    // [1912] phi from bitmap_320_x_240_1BPP::@25 to modr16u [phi:bitmap_320_x_240_1BPP::@25->modr16u]
    // [1912] phi modr16u::divisor#28 = $140 [phi:bitmap_320_x_240_1BPP::@25->modr16u#0] -- vwuz1=vwuc1 
    lda #<$140
    sta.z modr16u.divisor
    lda #>$140
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#2 [phi:bitmap_320_x_240_1BPP::@25->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),320,0)
    // [1489] modr16u::return#28 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_2
    lda.z modr16u.return+1
    sta.z modr16u.return_2+1
    // bitmap_320_x_240_1BPP::@26
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&1)
    // [1490] bitmap_line::x1#0 = modr16u::return#28
    // rand()
    // [1491] call rand 
    // [1903] phi from bitmap_320_x_240_1BPP::@26 to rand [phi:bitmap_320_x_240_1BPP::@26->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_1BPP::@26->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1492] rand::return#35 = rand::return#0
    // bitmap_320_x_240_1BPP::@27
    // modr16u(rand(),200,0)
    // [1493] modr16u::dividend#3 = rand::return#35
    // [1494] call modr16u 
    // [1912] phi from bitmap_320_x_240_1BPP::@27 to modr16u [phi:bitmap_320_x_240_1BPP::@27->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_1BPP::@27->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#3 [phi:bitmap_320_x_240_1BPP::@27->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [1495] modr16u::return#29 = modr16u::return#0 -- vwuz1=vwuz2 
    lda.z modr16u.return
    sta.z modr16u.return_3
    lda.z modr16u.return+1
    sta.z modr16u.return_3+1
    // bitmap_320_x_240_1BPP::@28
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&1)
    // [1496] bitmap_line::y0#0 = modr16u::return#29
    // rand()
    // [1497] call rand 
    // [1903] phi from bitmap_320_x_240_1BPP::@28 to rand [phi:bitmap_320_x_240_1BPP::@28->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_1BPP::@28->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1498] rand::return#36 = rand::return#0
    // bitmap_320_x_240_1BPP::@29
    // modr16u(rand(),200,0)
    // [1499] modr16u::dividend#4 = rand::return#36
    // [1500] call modr16u 
    // [1912] phi from bitmap_320_x_240_1BPP::@29 to modr16u [phi:bitmap_320_x_240_1BPP::@29->modr16u]
    // [1912] phi modr16u::divisor#28 = $c8 [phi:bitmap_320_x_240_1BPP::@29->modr16u#0] -- vwuz1=vbuc1 
    lda #<$c8
    sta.z modr16u.divisor
    lda #>$c8
    sta.z modr16u.divisor+1
    // [1912] phi modr16u::dividend#27 = modr16u::dividend#4 [phi:bitmap_320_x_240_1BPP::@29->modr16u#1] -- register_copy 
    jsr modr16u
    // modr16u(rand(),200,0)
    // [1501] modr16u::return#30 = modr16u::return#0
    // bitmap_320_x_240_1BPP::@30
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&1)
    // [1502] bitmap_line::y1#0 = modr16u::return#30
    // rand()
    // [1503] call rand 
    // [1903] phi from bitmap_320_x_240_1BPP::@30 to rand [phi:bitmap_320_x_240_1BPP::@30->rand]
    // [1903] phi rand_state#50 = rand_state#2 [phi:bitmap_320_x_240_1BPP::@30->rand#0] -- register_copy 
    jsr rand
    // rand()
    // [1504] rand::return#37 = rand::return#0
    // bitmap_320_x_240_1BPP::@31
    // [1505] bitmap_320_x_240_1BPP::$37 = rand::return#37
    // bitmap_line(modr16u(rand(),320,0), modr16u(rand(),320,0), modr16u(rand(),200,0), modr16u(rand(),200,0), rand()&1)
    // [1506] bitmap_line::c#0 = bitmap_320_x_240_1BPP::$37 & 1 -- vbuxx=vwuz1_band_vbuc1 
    lda #1
    and.z __37
    tax
    // [1507] call bitmap_line 
    // [1832] phi from bitmap_320_x_240_1BPP::@31 to bitmap_line [phi:bitmap_320_x_240_1BPP::@31->bitmap_line]
    // [1832] phi bitmap_line::c#12 = bitmap_line::c#0 [phi:bitmap_320_x_240_1BPP::@31->bitmap_line#0] -- register_copy 
    // [1832] phi bitmap_line::y1#12 = bitmap_line::y1#0 [phi:bitmap_320_x_240_1BPP::@31->bitmap_line#1] -- register_copy 
    // [1832] phi bitmap_line::y0#12 = bitmap_line::y0#0 [phi:bitmap_320_x_240_1BPP::@31->bitmap_line#2] -- register_copy 
    // [1832] phi bitmap_line::x1#12 = bitmap_line::x1#0 [phi:bitmap_320_x_240_1BPP::@31->bitmap_line#3] -- register_copy 
    // [1832] phi bitmap_line::x0#12 = bitmap_line::x0#0 [phi:bitmap_320_x_240_1BPP::@31->bitmap_line#4] -- register_copy 
    jsr bitmap_line
    jmp __b1
}
  // fgetc
fgetc: {
    .label ch = $79
    // ch
    // [1508] fgetc::ch = 0 -- vbuz1=vbuc1 
    lda #0
    sta.z ch
    // asm
    // asm { jsrGETIN stach  }
    jsr GETIN
    sta ch
    // return ch;
    // [1510] fgetc::return#0 = fgetc::ch -- vbuaa=vbuz1 
    // fgetc::@return
    // }
    // [1511] fgetc::return#1 = fgetc::return#0
    // [1512] return 
    rts
}
  // vera_layer_mode_tile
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
// vera_layer_mode_tile(byte zp($3d) layer, dword zp($3e) mapbase_address, dword zp($42) tilebase_address, word zp($75) mapwidth, word zp($71) mapheight, byte zp($46) tilewidth, byte zp($47) tileheight, byte register(X) color_depth)
vera_layer_mode_tile: {
    .label __1 = $7a
    .label __2 = $86
    .label __4 = $7e
    .label __7 = $80
    .label __8 = $82
    .label __10 = $84
    .label __19 = $7c
    .label __20 = $7d
    .label mapbase_address = $3e
    .label tilebase_address = $42
    .label mapwidth = $75
    .label mapheight = $71
    .label layer = $3d
    .label tilewidth = $46
    .label tileheight = $47
    // case 1:
    //             config |= VERA_LAYER_COLOR_DEPTH_1BPP;
    //             break;
    // [1514] if(vera_layer_mode_tile::color_depth#14==1) goto vera_layer_mode_tile::@5 -- vbuxx_eq_vbuc1_then_la1 
    cpx #1
    beq __b1
    // vera_layer_mode_tile::@1
    // case 2:
    //             config |= VERA_LAYER_COLOR_DEPTH_2BPP;
    //             break;
    // [1515] if(vera_layer_mode_tile::color_depth#14==2) goto vera_layer_mode_tile::@5 -- vbuxx_eq_vbuc1_then_la1 
    cpx #2
    beq __b2
    // vera_layer_mode_tile::@2
    // case 4:
    //             config |= VERA_LAYER_COLOR_DEPTH_4BPP;
    //             break;
    // [1516] if(vera_layer_mode_tile::color_depth#14==4) goto vera_layer_mode_tile::@5 -- vbuxx_eq_vbuc1_then_la1 
    cpx #4
    beq __b3
    // vera_layer_mode_tile::@3
    // case 8:
    //             config |= VERA_LAYER_COLOR_DEPTH_8BPP;
    //             break;
    // [1517] if(vera_layer_mode_tile::color_depth#14!=8) goto vera_layer_mode_tile::@5 -- vbuxx_neq_vbuc1_then_la1 
    cpx #8
    bne __b4
    // [1518] phi from vera_layer_mode_tile::@3 to vera_layer_mode_tile::@4 [phi:vera_layer_mode_tile::@3->vera_layer_mode_tile::@4]
    // vera_layer_mode_tile::@4
    // [1519] phi from vera_layer_mode_tile::@4 to vera_layer_mode_tile::@5 [phi:vera_layer_mode_tile::@4->vera_layer_mode_tile::@5]
    // [1519] phi vera_layer_mode_tile::config#17 = VERA_LAYER_COLOR_DEPTH_8BPP [phi:vera_layer_mode_tile::@4->vera_layer_mode_tile::@5#0] -- vbuxx=vbuc1 
    ldx #VERA_LAYER_COLOR_DEPTH_8BPP
    jmp __b5
    // [1519] phi from vera_layer_mode_tile to vera_layer_mode_tile::@5 [phi:vera_layer_mode_tile->vera_layer_mode_tile::@5]
  __b1:
    // [1519] phi vera_layer_mode_tile::config#17 = VERA_LAYER_COLOR_DEPTH_1BPP [phi:vera_layer_mode_tile->vera_layer_mode_tile::@5#0] -- vbuxx=vbuc1 
    ldx #VERA_LAYER_COLOR_DEPTH_1BPP
    jmp __b5
    // [1519] phi from vera_layer_mode_tile::@1 to vera_layer_mode_tile::@5 [phi:vera_layer_mode_tile::@1->vera_layer_mode_tile::@5]
  __b2:
    // [1519] phi vera_layer_mode_tile::config#17 = VERA_LAYER_COLOR_DEPTH_2BPP [phi:vera_layer_mode_tile::@1->vera_layer_mode_tile::@5#0] -- vbuxx=vbuc1 
    ldx #VERA_LAYER_COLOR_DEPTH_2BPP
    jmp __b5
    // [1519] phi from vera_layer_mode_tile::@2 to vera_layer_mode_tile::@5 [phi:vera_layer_mode_tile::@2->vera_layer_mode_tile::@5]
  __b3:
    // [1519] phi vera_layer_mode_tile::config#17 = VERA_LAYER_COLOR_DEPTH_4BPP [phi:vera_layer_mode_tile::@2->vera_layer_mode_tile::@5#0] -- vbuxx=vbuc1 
    ldx #VERA_LAYER_COLOR_DEPTH_4BPP
    jmp __b5
    // [1519] phi from vera_layer_mode_tile::@3 to vera_layer_mode_tile::@5 [phi:vera_layer_mode_tile::@3->vera_layer_mode_tile::@5]
  __b4:
    // [1519] phi vera_layer_mode_tile::config#17 = 0 [phi:vera_layer_mode_tile::@3->vera_layer_mode_tile::@5#0] -- vbuxx=vbuc1 
    ldx #0
    // vera_layer_mode_tile::@5
  __b5:
    // case 32:
    //             config |= VERA_LAYER_WIDTH_32;
    //             vera_layer_rowshift[layer] = 6;
    //             vera_layer_rowskip[layer] = 64;
    //             break;
    // [1520] if(vera_layer_mode_tile::mapwidth#14==$20) goto vera_layer_mode_tile::@9 -- vwuz1_eq_vbuc1_then_la1 
    lda #$20
    cmp.z mapwidth
    bne !+
    lda.z mapwidth+1
    bne !+
    jmp __b9
  !:
    // vera_layer_mode_tile::@6
    // case 64:
    //             config |= VERA_LAYER_WIDTH_64;
    //             vera_layer_rowshift[layer] = 7;
    //             vera_layer_rowskip[layer] = 128;
    //             break;
    // [1521] if(vera_layer_mode_tile::mapwidth#14==$40) goto vera_layer_mode_tile::@10 -- vwuz1_eq_vbuc1_then_la1 
    lda #$40
    cmp.z mapwidth
    bne !+
    lda.z mapwidth+1
    bne !+
    jmp __b10
  !:
    // vera_layer_mode_tile::@7
    // case 128:
    //             config |= VERA_LAYER_WIDTH_128;
    //             vera_layer_rowshift[layer] = 8;
    //             vera_layer_rowskip[layer] = 256;
    //             break;
    // [1522] if(vera_layer_mode_tile::mapwidth#14==$80) goto vera_layer_mode_tile::@11 -- vwuz1_eq_vbuc1_then_la1 
    lda #$80
    cmp.z mapwidth
    bne !+
    lda.z mapwidth+1
    bne !+
    jmp __b11
  !:
    // vera_layer_mode_tile::@8
    // case 256:
    //             config |= VERA_LAYER_WIDTH_256;
    //             vera_layer_rowshift[layer] = 9;
    //             vera_layer_rowskip[layer] = 512;
    //             break;
    // [1523] if(vera_layer_mode_tile::mapwidth#14!=$100) goto vera_layer_mode_tile::@13 -- vwuz1_neq_vwuc1_then_la1 
    lda.z mapwidth+1
    cmp #>$100
    bne __b13
    lda.z mapwidth
    cmp #<$100
    bne __b13
    // vera_layer_mode_tile::@12
    // config |= VERA_LAYER_WIDTH_256
    // [1524] vera_layer_mode_tile::config#8 = vera_layer_mode_tile::config#17 | VERA_LAYER_WIDTH_256 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_LAYER_WIDTH_256
    tax
    // vera_layer_rowshift[layer] = 9
    // [1525] vera_layer_rowshift[vera_layer_mode_tile::layer#14] = 9 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #9
    ldy.z layer
    sta vera_layer_rowshift,y
    // vera_layer_rowskip[layer] = 512
    // [1526] vera_layer_mode_tile::$16 = vera_layer_mode_tile::layer#14 << 1 -- vbuaa=vbuz1_rol_1 
    tya
    asl
    // [1527] vera_layer_rowskip[vera_layer_mode_tile::$16] = $200 -- pwuc1_derefidx_vbuaa=vwuc2 
    tay
    lda #<$200
    sta vera_layer_rowskip,y
    lda #>$200
    sta vera_layer_rowskip+1,y
    // [1528] phi from vera_layer_mode_tile::@10 vera_layer_mode_tile::@11 vera_layer_mode_tile::@12 vera_layer_mode_tile::@8 vera_layer_mode_tile::@9 to vera_layer_mode_tile::@13 [phi:vera_layer_mode_tile::@10/vera_layer_mode_tile::@11/vera_layer_mode_tile::@12/vera_layer_mode_tile::@8/vera_layer_mode_tile::@9->vera_layer_mode_tile::@13]
    // [1528] phi vera_layer_mode_tile::config#21 = vera_layer_mode_tile::config#6 [phi:vera_layer_mode_tile::@10/vera_layer_mode_tile::@11/vera_layer_mode_tile::@12/vera_layer_mode_tile::@8/vera_layer_mode_tile::@9->vera_layer_mode_tile::@13#0] -- register_copy 
    // vera_layer_mode_tile::@13
  __b13:
    // case 32:
    //             config |= VERA_LAYER_HEIGHT_32;
    //             break;
    // [1529] if(vera_layer_mode_tile::mapheight#14==$20) goto vera_layer_mode_tile::@20 -- vwuz1_eq_vbuc1_then_la1 
    lda #$20
    cmp.z mapheight
    bne !+
    lda.z mapheight+1
    bne !+
    jmp __b20
  !:
    // vera_layer_mode_tile::@14
    // case 64:
    //             config |= VERA_LAYER_HEIGHT_64;
    //             break;
    // [1530] if(vera_layer_mode_tile::mapheight#14==$40) goto vera_layer_mode_tile::@17 -- vwuz1_eq_vbuc1_then_la1 
    lda #$40
    cmp.z mapheight
    bne !+
    lda.z mapheight+1
    bne !+
    jmp __b17
  !:
    // vera_layer_mode_tile::@15
    // case 128:
    //             config |= VERA_LAYER_HEIGHT_128;
    //             break;
    // [1531] if(vera_layer_mode_tile::mapheight#14==$80) goto vera_layer_mode_tile::@18 -- vwuz1_eq_vbuc1_then_la1 
    lda #$80
    cmp.z mapheight
    bne !+
    lda.z mapheight+1
    bne !+
    jmp __b18
  !:
    // vera_layer_mode_tile::@16
    // case 256:
    //             config |= VERA_LAYER_HEIGHT_256;
    //             break;
    // [1532] if(vera_layer_mode_tile::mapheight#14!=$100) goto vera_layer_mode_tile::@20 -- vwuz1_neq_vwuc1_then_la1 
    lda.z mapheight+1
    cmp #>$100
    bne __b20
    lda.z mapheight
    cmp #<$100
    bne __b20
    // vera_layer_mode_tile::@19
    // config |= VERA_LAYER_HEIGHT_256
    // [1533] vera_layer_mode_tile::config#12 = vera_layer_mode_tile::config#21 | VERA_LAYER_HEIGHT_256 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_LAYER_HEIGHT_256
    tax
    // [1534] phi from vera_layer_mode_tile::@13 vera_layer_mode_tile::@16 vera_layer_mode_tile::@17 vera_layer_mode_tile::@18 vera_layer_mode_tile::@19 to vera_layer_mode_tile::@20 [phi:vera_layer_mode_tile::@13/vera_layer_mode_tile::@16/vera_layer_mode_tile::@17/vera_layer_mode_tile::@18/vera_layer_mode_tile::@19->vera_layer_mode_tile::@20]
    // [1534] phi vera_layer_mode_tile::config#25 = vera_layer_mode_tile::config#21 [phi:vera_layer_mode_tile::@13/vera_layer_mode_tile::@16/vera_layer_mode_tile::@17/vera_layer_mode_tile::@18/vera_layer_mode_tile::@19->vera_layer_mode_tile::@20#0] -- register_copy 
    // vera_layer_mode_tile::@20
  __b20:
    // vera_layer_set_config(layer, config)
    // [1535] vera_layer_set_config::layer#0 = vera_layer_mode_tile::layer#14 -- vbuaa=vbuz1 
    lda.z layer
    // [1536] vera_layer_set_config::config#0 = vera_layer_mode_tile::config#25
    // [1537] call vera_layer_set_config 
    // [1929] phi from vera_layer_mode_tile::@20 to vera_layer_set_config [phi:vera_layer_mode_tile::@20->vera_layer_set_config]
    // [1929] phi vera_layer_set_config::config#2 = vera_layer_set_config::config#0 [phi:vera_layer_mode_tile::@20->vera_layer_set_config#0] -- register_copy 
    // [1929] phi vera_layer_set_config::layer#2 = vera_layer_set_config::layer#0 [phi:vera_layer_mode_tile::@20->vera_layer_set_config#1] -- register_copy 
    jsr vera_layer_set_config
    // vera_layer_mode_tile::@27
    // <mapbase_address
    // [1538] vera_layer_mode_tile::$1 = < vera_layer_mode_tile::mapbase_address#15 -- vwuz1=_lo_vduz2 
    lda.z mapbase_address
    sta.z __1
    lda.z mapbase_address+1
    sta.z __1+1
    // vera_mapbase_offset[layer] = <mapbase_address
    // [1539] vera_layer_mode_tile::$19 = vera_layer_mode_tile::layer#14 << 1 -- vbuz1=vbuz2_rol_1 
    lda.z layer
    asl
    sta.z __19
    // [1540] vera_mapbase_offset[vera_layer_mode_tile::$19] = vera_layer_mode_tile::$1 -- pwuc1_derefidx_vbuz1=vwuz2 
    // mapbase
    tay
    lda.z __1
    sta vera_mapbase_offset,y
    lda.z __1+1
    sta vera_mapbase_offset+1,y
    // >mapbase_address
    // [1541] vera_layer_mode_tile::$2 = > vera_layer_mode_tile::mapbase_address#15 -- vwuz1=_hi_vduz2 
    lda.z mapbase_address+2
    sta.z __2
    lda.z mapbase_address+3
    sta.z __2+1
    // vera_mapbase_bank[layer] = (byte)(>mapbase_address)
    // [1542] vera_mapbase_bank[vera_layer_mode_tile::layer#14] = (byte)vera_layer_mode_tile::$2 -- pbuc1_derefidx_vbuz1=_byte_vwuz2 
    ldy.z layer
    lda.z __2
    sta vera_mapbase_bank,y
    // vera_mapbase_address[layer] = mapbase_address
    // [1543] vera_layer_mode_tile::$20 = vera_layer_mode_tile::layer#14 << 2 -- vbuz1=vbuz2_rol_2 
    tya
    asl
    asl
    sta.z __20
    // [1544] vera_mapbase_address[vera_layer_mode_tile::$20] = vera_layer_mode_tile::mapbase_address#15 -- pduc1_derefidx_vbuz1=vduz2 
    tay
    lda.z mapbase_address
    sta vera_mapbase_address,y
    lda.z mapbase_address+1
    sta vera_mapbase_address+1,y
    lda.z mapbase_address+2
    sta vera_mapbase_address+2,y
    lda.z mapbase_address+3
    sta vera_mapbase_address+3,y
    // mapbase_address = mapbase_address >> 1
    // [1545] vera_layer_mode_tile::mapbase_address#0 = vera_layer_mode_tile::mapbase_address#15 >> 1 -- vduz1=vduz1_ror_1 
    lsr.z mapbase_address+3
    ror.z mapbase_address+2
    ror.z mapbase_address+1
    ror.z mapbase_address
    // <mapbase_address
    // [1546] vera_layer_mode_tile::$4 = < vera_layer_mode_tile::mapbase_address#0 -- vwuz1=_lo_vduz2 
    lda.z mapbase_address
    sta.z __4
    lda.z mapbase_address+1
    sta.z __4+1
    // mapbase = >(<mapbase_address)
    // [1547] vera_layer_mode_tile::mapbase#0 = > vera_layer_mode_tile::$4 -- vbuxx=_hi_vwuz1 
    tax
    // vera_layer_set_mapbase(layer,mapbase)
    // [1548] vera_layer_set_mapbase::layer#0 = vera_layer_mode_tile::layer#14 -- vbuaa=vbuz1 
    lda.z layer
    // [1549] vera_layer_set_mapbase::mapbase#0 = vera_layer_mode_tile::mapbase#0
    // [1550] call vera_layer_set_mapbase 
    // [217] phi from vera_layer_mode_tile::@27 to vera_layer_set_mapbase [phi:vera_layer_mode_tile::@27->vera_layer_set_mapbase]
    // [217] phi vera_layer_set_mapbase::mapbase#3 = vera_layer_set_mapbase::mapbase#0 [phi:vera_layer_mode_tile::@27->vera_layer_set_mapbase#0] -- register_copy 
    // [217] phi vera_layer_set_mapbase::layer#3 = vera_layer_set_mapbase::layer#0 [phi:vera_layer_mode_tile::@27->vera_layer_set_mapbase#1] -- register_copy 
    jsr vera_layer_set_mapbase
    // vera_layer_mode_tile::@28
    // <tilebase_address
    // [1551] vera_layer_mode_tile::$7 = < vera_layer_mode_tile::tilebase_address#15 -- vwuz1=_lo_vduz2 
    lda.z tilebase_address
    sta.z __7
    lda.z tilebase_address+1
    sta.z __7+1
    // vera_tilebase_offset[layer] = <tilebase_address
    // [1552] vera_tilebase_offset[vera_layer_mode_tile::$19] = vera_layer_mode_tile::$7 -- pwuc1_derefidx_vbuz1=vwuz2 
    // tilebase
    ldy.z __19
    lda.z __7
    sta vera_tilebase_offset,y
    lda.z __7+1
    sta vera_tilebase_offset+1,y
    // >tilebase_address
    // [1553] vera_layer_mode_tile::$8 = > vera_layer_mode_tile::tilebase_address#15 -- vwuz1=_hi_vduz2 
    lda.z tilebase_address+2
    sta.z __8
    lda.z tilebase_address+3
    sta.z __8+1
    // vera_tilebase_bank[layer] = (byte)>tilebase_address
    // [1554] vera_tilebase_bank[vera_layer_mode_tile::layer#14] = (byte)vera_layer_mode_tile::$8 -- pbuc1_derefidx_vbuz1=_byte_vwuz2 
    ldy.z layer
    lda.z __8
    sta vera_tilebase_bank,y
    // vera_tilebase_address[layer] = tilebase_address
    // [1555] vera_tilebase_address[vera_layer_mode_tile::$20] = vera_layer_mode_tile::tilebase_address#15 -- pduc1_derefidx_vbuz1=vduz2 
    ldy.z __20
    lda.z tilebase_address
    sta vera_tilebase_address,y
    lda.z tilebase_address+1
    sta vera_tilebase_address+1,y
    lda.z tilebase_address+2
    sta vera_tilebase_address+2,y
    lda.z tilebase_address+3
    sta vera_tilebase_address+3,y
    // tilebase_address = tilebase_address >> 1
    // [1556] vera_layer_mode_tile::tilebase_address#0 = vera_layer_mode_tile::tilebase_address#15 >> 1 -- vduz1=vduz1_ror_1 
    lsr.z tilebase_address+3
    ror.z tilebase_address+2
    ror.z tilebase_address+1
    ror.z tilebase_address
    // <tilebase_address
    // [1557] vera_layer_mode_tile::$10 = < vera_layer_mode_tile::tilebase_address#0 -- vwuz1=_lo_vduz2 
    lda.z tilebase_address
    sta.z __10
    lda.z tilebase_address+1
    sta.z __10+1
    // tilebase = >(<tilebase_address)
    // [1558] vera_layer_mode_tile::tilebase#0 = > vera_layer_mode_tile::$10 -- vbuaa=_hi_vwuz1 
    // tilebase &= VERA_LAYER_TILEBASE_MASK
    // [1559] vera_layer_mode_tile::tilebase#1 = vera_layer_mode_tile::tilebase#0 & VERA_LAYER_TILEBASE_MASK -- vbuxx=vbuaa_band_vbuc1 
    and #VERA_LAYER_TILEBASE_MASK
    tax
    // case 8:
    //             tilebase |= VERA_TILEBASE_WIDTH_8;
    //             break;
    // [1560] if(vera_layer_mode_tile::tilewidth#14==8) goto vera_layer_mode_tile::@23 -- vbuz1_eq_vbuc1_then_la1 
    lda #8
    cmp.z tilewidth
    beq __b23
    // vera_layer_mode_tile::@21
    // case 16:
    //             tilebase |= VERA_TILEBASE_WIDTH_16;
    //             break;
    // [1561] if(vera_layer_mode_tile::tilewidth#14!=$10) goto vera_layer_mode_tile::@23 -- vbuz1_neq_vbuc1_then_la1 
    lda #$10
    cmp.z tilewidth
    bne __b23
    // vera_layer_mode_tile::@22
    // tilebase |= VERA_TILEBASE_WIDTH_16
    // [1562] vera_layer_mode_tile::tilebase#3 = vera_layer_mode_tile::tilebase#1 | VERA_TILEBASE_WIDTH_16 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_TILEBASE_WIDTH_16
    tax
    // [1563] phi from vera_layer_mode_tile::@21 vera_layer_mode_tile::@22 vera_layer_mode_tile::@28 to vera_layer_mode_tile::@23 [phi:vera_layer_mode_tile::@21/vera_layer_mode_tile::@22/vera_layer_mode_tile::@28->vera_layer_mode_tile::@23]
    // [1563] phi vera_layer_mode_tile::tilebase#12 = vera_layer_mode_tile::tilebase#1 [phi:vera_layer_mode_tile::@21/vera_layer_mode_tile::@22/vera_layer_mode_tile::@28->vera_layer_mode_tile::@23#0] -- register_copy 
    // vera_layer_mode_tile::@23
  __b23:
    // case 8:
    //             tilebase |= VERA_TILEBASE_HEIGHT_8;
    //             break;
    // [1564] if(vera_layer_mode_tile::tileheight#14==8) goto vera_layer_mode_tile::@26 -- vbuz1_eq_vbuc1_then_la1 
    lda #8
    cmp.z tileheight
    beq __b26
    // vera_layer_mode_tile::@24
    // case 16:
    //             tilebase |= VERA_TILEBASE_HEIGHT_16;
    //             break;
    // [1565] if(vera_layer_mode_tile::tileheight#14!=$10) goto vera_layer_mode_tile::@26 -- vbuz1_neq_vbuc1_then_la1 
    lda #$10
    cmp.z tileheight
    bne __b26
    // vera_layer_mode_tile::@25
    // tilebase |= VERA_TILEBASE_HEIGHT_16
    // [1566] vera_layer_mode_tile::tilebase#5 = vera_layer_mode_tile::tilebase#12 | VERA_TILEBASE_HEIGHT_16 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_TILEBASE_HEIGHT_16
    tax
    // [1567] phi from vera_layer_mode_tile::@23 vera_layer_mode_tile::@24 vera_layer_mode_tile::@25 to vera_layer_mode_tile::@26 [phi:vera_layer_mode_tile::@23/vera_layer_mode_tile::@24/vera_layer_mode_tile::@25->vera_layer_mode_tile::@26]
    // [1567] phi vera_layer_mode_tile::tilebase#10 = vera_layer_mode_tile::tilebase#12 [phi:vera_layer_mode_tile::@23/vera_layer_mode_tile::@24/vera_layer_mode_tile::@25->vera_layer_mode_tile::@26#0] -- register_copy 
    // vera_layer_mode_tile::@26
  __b26:
    // vera_layer_set_tilebase(layer,tilebase)
    // [1568] vera_layer_set_tilebase::layer#0 = vera_layer_mode_tile::layer#14 -- vbuaa=vbuz1 
    lda.z layer
    // [1569] vera_layer_set_tilebase::tilebase#0 = vera_layer_mode_tile::tilebase#10
    // [1570] call vera_layer_set_tilebase 
    // [1934] phi from vera_layer_mode_tile::@26 to vera_layer_set_tilebase [phi:vera_layer_mode_tile::@26->vera_layer_set_tilebase]
    // [1934] phi vera_layer_set_tilebase::tilebase#2 = vera_layer_set_tilebase::tilebase#0 [phi:vera_layer_mode_tile::@26->vera_layer_set_tilebase#0] -- register_copy 
    // [1934] phi vera_layer_set_tilebase::layer#2 = vera_layer_set_tilebase::layer#0 [phi:vera_layer_mode_tile::@26->vera_layer_set_tilebase#1] -- register_copy 
    jsr vera_layer_set_tilebase
    // vera_layer_mode_tile::@return
    // }
    // [1571] return 
    rts
    // vera_layer_mode_tile::@18
  __b18:
    // config |= VERA_LAYER_HEIGHT_128
    // [1572] vera_layer_mode_tile::config#11 = vera_layer_mode_tile::config#21 | VERA_LAYER_HEIGHT_128 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_LAYER_HEIGHT_128
    tax
    jmp __b20
    // vera_layer_mode_tile::@17
  __b17:
    // config |= VERA_LAYER_HEIGHT_64
    // [1573] vera_layer_mode_tile::config#10 = vera_layer_mode_tile::config#21 | VERA_LAYER_HEIGHT_64 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_LAYER_HEIGHT_64
    tax
    jmp __b20
    // vera_layer_mode_tile::@11
  __b11:
    // config |= VERA_LAYER_WIDTH_128
    // [1574] vera_layer_mode_tile::config#7 = vera_layer_mode_tile::config#17 | VERA_LAYER_WIDTH_128 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_LAYER_WIDTH_128
    tax
    // vera_layer_rowshift[layer] = 8
    // [1575] vera_layer_rowshift[vera_layer_mode_tile::layer#14] = 8 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #8
    ldy.z layer
    sta vera_layer_rowshift,y
    // vera_layer_rowskip[layer] = 256
    // [1576] vera_layer_mode_tile::$15 = vera_layer_mode_tile::layer#14 << 1 -- vbuaa=vbuz1_rol_1 
    tya
    asl
    // [1577] vera_layer_rowskip[vera_layer_mode_tile::$15] = $100 -- pwuc1_derefidx_vbuaa=vwuc2 
    tay
    lda #<$100
    sta vera_layer_rowskip,y
    lda #>$100
    sta vera_layer_rowskip+1,y
    jmp __b13
    // vera_layer_mode_tile::@10
  __b10:
    // config |= VERA_LAYER_WIDTH_64
    // [1578] vera_layer_mode_tile::config#6 = vera_layer_mode_tile::config#17 | VERA_LAYER_WIDTH_64 -- vbuxx=vbuxx_bor_vbuc1 
    txa
    ora #VERA_LAYER_WIDTH_64
    tax
    // vera_layer_rowshift[layer] = 7
    // [1579] vera_layer_rowshift[vera_layer_mode_tile::layer#14] = 7 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #7
    ldy.z layer
    sta vera_layer_rowshift,y
    // vera_layer_rowskip[layer] = 128
    // [1580] vera_layer_mode_tile::$14 = vera_layer_mode_tile::layer#14 << 1 -- vbuaa=vbuz1_rol_1 
    tya
    asl
    // [1581] vera_layer_rowskip[vera_layer_mode_tile::$14] = $80 -- pwuc1_derefidx_vbuaa=vbuc2 
    tay
    lda #$80
    sta vera_layer_rowskip,y
    lda #0
    sta vera_layer_rowskip+1,y
    jmp __b13
    // vera_layer_mode_tile::@9
  __b9:
    // vera_layer_rowshift[layer] = 6
    // [1582] vera_layer_rowshift[vera_layer_mode_tile::layer#14] = 6 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #6
    ldy.z layer
    sta vera_layer_rowshift,y
    // vera_layer_rowskip[layer] = 64
    // [1583] vera_layer_mode_tile::$13 = vera_layer_mode_tile::layer#14 << 1 -- vbuaa=vbuz1_rol_1 
    tya
    asl
    // [1584] vera_layer_rowskip[vera_layer_mode_tile::$13] = $40 -- pwuc1_derefidx_vbuaa=vbuc2 
    tay
    lda #$40
    sta vera_layer_rowskip,y
    lda #0
    sta vera_layer_rowskip+1,y
    jmp __b13
}
  // vera_layer_set_text_color_mode
// Set the configuration of the layer text color mode.
// - layer: Value of 0 or 1.
// - color_mode: Specifies the color mode to be VERA_LAYER_CONFIG_16 or VERA_LAYER_CONFIG_256 for text mode.
// vera_layer_set_text_color_mode(byte register(X) color_mode)
vera_layer_set_text_color_mode: {
    .label addr = $86
    // addr = vera_layer_config[layer]
    // [1586] vera_layer_set_text_color_mode::addr#0 = *(vera_layer_config+1<<1) -- pbuz1=_deref_qbuc1 
    lda vera_layer_config+(1<<1)
    sta.z addr
    lda vera_layer_config+(1<<1)+1
    sta.z addr+1
    // *addr &= ~VERA_LAYER_CONFIG_256C
    // [1587] *vera_layer_set_text_color_mode::addr#0 = *vera_layer_set_text_color_mode::addr#0 & ~VERA_LAYER_CONFIG_256C -- _deref_pbuz1=_deref_pbuz1_band_vbuc1 
    lda #VERA_LAYER_CONFIG_256C^$ff
    ldy #0
    and (addr),y
    sta (addr),y
    // *addr |= color_mode
    // [1588] *vera_layer_set_text_color_mode::addr#0 = *vera_layer_set_text_color_mode::addr#0 | vera_layer_set_text_color_mode::color_mode#2 -- _deref_pbuz1=_deref_pbuz1_bor_vbuxx 
    txa
    ora (addr),y
    sta (addr),y
    // vera_layer_set_text_color_mode::@return
    // }
    // [1589] return 
    rts
}
  // vera_layer_get_mapbase_bank
// Get the map base bank of the tiles for the layer.
// - layer: Value of 0 or 1.
// - return: Bank in vera vram.
// vera_layer_get_mapbase_bank(byte register(X) layer)
vera_layer_get_mapbase_bank: {
    // return vera_mapbase_bank[layer];
    // [1590] vera_layer_get_mapbase_bank::return#0 = vera_mapbase_bank[vera_layer_get_mapbase_bank::layer#0] -- vbuaa=pbuc1_derefidx_vbuxx 
    lda vera_mapbase_bank,x
    // vera_layer_get_mapbase_bank::@return
    // }
    // [1591] return 
    rts
}
  // vera_layer_get_mapbase_offset
// Get the map base lower 16-bit address (offset) of the tiles for the layer.
// - layer: Value of 0 or 1.
// - return: Offset in vera vram of the specified bank.
// vera_layer_get_mapbase_offset(byte register(A) layer)
vera_layer_get_mapbase_offset: {
    .label return = $75
    // return vera_mapbase_offset[layer];
    // [1592] vera_layer_get_mapbase_offset::$0 = vera_layer_get_mapbase_offset::layer#0 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [1593] vera_layer_get_mapbase_offset::return#0 = vera_mapbase_offset[vera_layer_get_mapbase_offset::$0] -- vwuz1=pwuc1_derefidx_vbuaa 
    tay
    lda vera_mapbase_offset,y
    sta.z return
    lda vera_mapbase_offset+1,y
    sta.z return+1
    // vera_layer_get_mapbase_offset::@return
    // }
    // [1594] return 
    rts
}
  // vera_layer_get_rowshift
// Get the bit shift value required to skip a whole line fast.
// - layer: Value of 0 or 1.
// - return: Rowshift value to calculate fast from a y value to line offset in tile mode.
// vera_layer_get_rowshift(byte register(X) layer)
vera_layer_get_rowshift: {
    // return vera_layer_rowshift[layer];
    // [1595] vera_layer_get_rowshift::return#0 = vera_layer_rowshift[vera_layer_get_rowshift::layer#0] -- vbuaa=pbuc1_derefidx_vbuxx 
    lda vera_layer_rowshift,x
    // vera_layer_get_rowshift::@return
    // }
    // [1596] return 
    rts
}
  // vera_layer_get_rowskip
// Get the value required to skip a whole line fast.
// - layer: Value of 0 or 1.
// - return: Skip value to calculate fast from a y value to line offset in tile mode.
// vera_layer_get_rowskip(byte register(A) layer)
vera_layer_get_rowskip: {
    .label return = $7e
    // return vera_layer_rowskip[layer];
    // [1597] vera_layer_get_rowskip::$0 = vera_layer_get_rowskip::layer#0 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [1598] vera_layer_get_rowskip::return#0 = vera_layer_rowskip[vera_layer_get_rowskip::$0] -- vwuz1=pwuc1_derefidx_vbuaa 
    tay
    lda vera_layer_rowskip,y
    sta.z return
    lda vera_layer_rowskip+1,y
    sta.z return+1
    // vera_layer_get_rowskip::@return
    // }
    // [1599] return 
    rts
}
  // vera_layer_get_backcolor
// Get the back color for text output. The old back text color setting is returned.
// - layer: Value of 0 or 1.
// - return: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_get_backcolor(byte register(X) layer)
vera_layer_get_backcolor: {
    // return vera_layer_backcolor[layer];
    // [1600] vera_layer_get_backcolor::return#0 = vera_layer_backcolor[vera_layer_get_backcolor::layer#0] -- vbuaa=pbuc1_derefidx_vbuxx 
    lda vera_layer_backcolor,x
    // vera_layer_get_backcolor::@return
    // }
    // [1601] return 
    rts
}
  // vera_layer_get_textcolor
// Get the front color for text output. The old front text color setting is returned.
// - layer: Value of 0 or 1.
// - return: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_get_textcolor(byte register(X) layer)
vera_layer_get_textcolor: {
    // return vera_layer_textcolor[layer];
    // [1602] vera_layer_get_textcolor::return#0 = vera_layer_textcolor[vera_layer_get_textcolor::layer#0] -- vbuaa=pbuc1_derefidx_vbuxx 
    lda vera_layer_textcolor,x
    // vera_layer_get_textcolor::@return
    // }
    // [1603] return 
    rts
}
  // cputc
// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
// cputc(byte zp($78) c)
cputc: {
    .label __16 = $8a
    .label conio_addr = $88
    .label c = $78
    // vera_layer_get_color( conio_screen_layer)
    // [1604] vera_layer_get_color::layer#0 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [1605] call vera_layer_get_color 
    // [1939] phi from cputc to vera_layer_get_color [phi:cputc->vera_layer_get_color]
    // [1939] phi vera_layer_get_color::layer#2 = vera_layer_get_color::layer#0 [phi:cputc->vera_layer_get_color#0] -- register_copy 
    jsr vera_layer_get_color
    // vera_layer_get_color( conio_screen_layer)
    // [1606] vera_layer_get_color::return#3 = vera_layer_get_color::return#2
    // cputc::@7
    // color = vera_layer_get_color( conio_screen_layer)
    // [1607] cputc::color#0 = vera_layer_get_color::return#3 -- vbuxx=vbuaa 
    tax
    // CONIO_SCREEN_TEXT + conio_line_text[conio_screen_layer]
    // [1608] cputc::$15 = conio_screen_layer << 1 -- vbuaa=vbuz1_rol_1 
    lda.z conio_screen_layer
    asl
    // conio_addr = CONIO_SCREEN_TEXT + conio_line_text[conio_screen_layer]
    // [1609] cputc::conio_addr#0 = (byte*)CONIO_SCREEN_TEXT#138 + conio_line_text[cputc::$15] -- pbuz1=pbuz2_plus_pwuc1_derefidx_vbuaa 
    tay
    clc
    lda.z CONIO_SCREEN_TEXT
    adc conio_line_text,y
    sta.z conio_addr
    lda.z CONIO_SCREEN_TEXT+1
    adc conio_line_text+1,y
    sta.z conio_addr+1
    // conio_cursor_x[conio_screen_layer] << 1
    // [1610] cputc::$2 = conio_cursor_x[conio_screen_layer] << 1 -- vbuaa=pbuc1_derefidx_vbuz1_rol_1 
    ldy.z conio_screen_layer
    lda conio_cursor_x,y
    asl
    // conio_addr += conio_cursor_x[conio_screen_layer] << 1
    // [1611] cputc::conio_addr#1 = cputc::conio_addr#0 + cputc::$2 -- pbuz1=pbuz1_plus_vbuaa 
    clc
    adc.z conio_addr
    sta.z conio_addr
    bcc !+
    inc.z conio_addr+1
  !:
    // if(c=='\n')
    // [1612] if(cputc::c#0==' ') goto cputc::@1 -- vbuz1_eq_vbuc1_then_la1 
    lda #'\n'
    cmp.z c
    beq __b1
    // cputc::@2
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [1613] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // <conio_addr
    // [1614] cputc::$4 = < cputc::conio_addr#1 -- vbuaa=_lo_pbuz1 
    lda.z conio_addr
    // *VERA_ADDRX_L = <conio_addr
    // [1615] *VERA_ADDRX_L = cputc::$4 -- _deref_pbuc1=vbuaa 
    // Set address
    sta VERA_ADDRX_L
    // >conio_addr
    // [1616] cputc::$5 = > cputc::conio_addr#1 -- vbuaa=_hi_pbuz1 
    lda.z conio_addr+1
    // *VERA_ADDRX_M = >conio_addr
    // [1617] *VERA_ADDRX_M = cputc::$5 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // CONIO_SCREEN_BANK | VERA_INC_1
    // [1618] cputc::$6 = CONIO_SCREEN_BANK#112 | VERA_INC_1 -- vbuaa=vbuz1_bor_vbuc1 
    lda #VERA_INC_1
    ora.z CONIO_SCREEN_BANK
    // *VERA_ADDRX_H = CONIO_SCREEN_BANK | VERA_INC_1
    // [1619] *VERA_ADDRX_H = cputc::$6 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // *VERA_DATA0 = c
    // [1620] *VERA_DATA0 = cputc::c#0 -- _deref_pbuc1=vbuz1 
    lda.z c
    sta VERA_DATA0
    // *VERA_DATA0 = color
    // [1621] *VERA_DATA0 = cputc::color#0 -- _deref_pbuc1=vbuxx 
    stx VERA_DATA0
    // conio_cursor_x[conio_screen_layer]++;
    // [1622] conio_cursor_x[conio_screen_layer] = ++ conio_cursor_x[conio_screen_layer] -- pbuc1_derefidx_vbuz1=_inc_pbuc1_derefidx_vbuz1 
    ldx.z conio_screen_layer
    inc conio_cursor_x,x
    // scroll_enable = conio_scroll_enable[conio_screen_layer]
    // [1623] cputc::scroll_enable#0 = conio_scroll_enable[conio_screen_layer] -- vbuaa=pbuc1_derefidx_vbuz1 
    ldy.z conio_screen_layer
    lda conio_scroll_enable,y
    // if(scroll_enable)
    // [1624] if(0!=cputc::scroll_enable#0) goto cputc::@5 -- 0_neq_vbuaa_then_la1 
    cmp #0
    bne __b5
    // cputc::@3
    // (unsigned int)conio_cursor_x[conio_screen_layer] == conio_width
    // [1625] cputc::$16 = (word)conio_cursor_x[conio_screen_layer] -- vwuz1=_word_pbuc1_derefidx_vbuz2 
    lda conio_cursor_x,y
    sta.z __16
    lda #0
    sta.z __16+1
    // if((unsigned int)conio_cursor_x[conio_screen_layer] == conio_width)
    // [1626] if(cputc::$16!=conio_width) goto cputc::@return -- vwuz1_neq_vwuz2_then_la1 
    cmp.z conio_width+1
    bne __breturn
    lda.z __16
    cmp.z conio_width
    bne __breturn
    // [1627] phi from cputc::@3 to cputc::@4 [phi:cputc::@3->cputc::@4]
    // cputc::@4
    // cputln()
    // [1628] call cputln 
    jsr cputln
    // cputc::@return
  __breturn:
    // }
    // [1629] return 
    rts
    // cputc::@5
  __b5:
    // if(conio_cursor_x[conio_screen_layer] == CONIO_WIDTH)
    // [1630] if(conio_cursor_x[conio_screen_layer]!=conio_screen_width) goto cputc::@return -- pbuc1_derefidx_vbuz1_neq_vbuz2_then_la1 
    lda.z conio_screen_width
    ldy.z conio_screen_layer
    cmp conio_cursor_x,y
    bne __breturn
    // [1631] phi from cputc::@5 to cputc::@6 [phi:cputc::@5->cputc::@6]
    // cputc::@6
    // cputln()
    // [1632] call cputln 
    jsr cputln
    rts
    // [1633] phi from cputc::@7 to cputc::@1 [phi:cputc::@7->cputc::@1]
    // cputc::@1
  __b1:
    // cputln()
    // [1634] call cputln 
    jsr cputln
    rts
}
  // memcpy_in_vram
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
// memcpy_in_vram(byte zp($48) dest_bank, void* zp($96) dest, byte register(Y) src_bank, byte* zp($94) src, word zp($be) num)
memcpy_in_vram: {
    .label i = $54
    .label dest = $96
    .label src = $94
    .label num = $be
    .label dest_bank = $48
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [1636] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // <src
    // [1637] memcpy_in_vram::$0 = < memcpy_in_vram::src#16 -- vbuaa=_lo_pvoz1 
    lda.z src
    // *VERA_ADDRX_L = <src
    // [1638] *VERA_ADDRX_L = memcpy_in_vram::$0 -- _deref_pbuc1=vbuaa 
    // Set address
    sta VERA_ADDRX_L
    // >src
    // [1639] memcpy_in_vram::$1 = > memcpy_in_vram::src#16 -- vbuaa=_hi_pvoz1 
    lda.z src+1
    // *VERA_ADDRX_M = >src
    // [1640] *VERA_ADDRX_M = memcpy_in_vram::$1 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // src_increment | src_bank
    // [1641] memcpy_in_vram::$2 = VERA_INC_1 | memcpy_in_vram::src_bank#16 -- vbuaa=vbuc1_bor_vbuyy 
    tya
    ora #VERA_INC_1
    // *VERA_ADDRX_H = src_increment | src_bank
    // [1642] *VERA_ADDRX_H = memcpy_in_vram::$2 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // *VERA_CTRL |= VERA_ADDRSEL
    // [1643] *VERA_CTRL = *VERA_CTRL | VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
    // Select DATA1
    lda #VERA_ADDRSEL
    ora VERA_CTRL
    sta VERA_CTRL
    // <dest
    // [1644] memcpy_in_vram::$3 = < memcpy_in_vram::dest#16 -- vbuaa=_lo_pvoz1 
    lda.z dest
    // *VERA_ADDRX_L = <dest
    // [1645] *VERA_ADDRX_L = memcpy_in_vram::$3 -- _deref_pbuc1=vbuaa 
    // Set address
    sta VERA_ADDRX_L
    // >dest
    // [1646] memcpy_in_vram::$4 = > memcpy_in_vram::dest#16 -- vbuaa=_hi_pvoz1 
    lda.z dest+1
    // *VERA_ADDRX_M = >dest
    // [1647] *VERA_ADDRX_M = memcpy_in_vram::$4 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // dest_increment | dest_bank
    // [1648] memcpy_in_vram::$5 = VERA_INC_1 | memcpy_in_vram::dest_bank#16 -- vbuaa=vbuc1_bor_vbuz1 
    lda #VERA_INC_1
    ora.z dest_bank
    // *VERA_ADDRX_H = dest_increment | dest_bank
    // [1649] *VERA_ADDRX_H = memcpy_in_vram::$5 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // [1650] phi from memcpy_in_vram to memcpy_in_vram::@1 [phi:memcpy_in_vram->memcpy_in_vram::@1]
    // [1650] phi memcpy_in_vram::i#2 = 0 [phi:memcpy_in_vram->memcpy_in_vram::@1#0] -- vwuz1=vwuc1 
    lda #<0
    sta.z i
    sta.z i+1
  // Transfer the data
    // memcpy_in_vram::@1
  __b1:
    // for(unsigned int i=0; i<num; i++)
    // [1651] if(memcpy_in_vram::i#2<memcpy_in_vram::num#17) goto memcpy_in_vram::@2 -- vwuz1_lt_vwuz2_then_la1 
    lda.z i+1
    cmp.z num+1
    bcc __b2
    bne !+
    lda.z i
    cmp.z num
    bcc __b2
  !:
    // memcpy_in_vram::@return
    // }
    // [1652] return 
    rts
    // memcpy_in_vram::@2
  __b2:
    // *VERA_DATA1 = *VERA_DATA0
    // [1653] *VERA_DATA1 = *VERA_DATA0 -- _deref_pbuc1=_deref_pbuc2 
    lda VERA_DATA0
    sta VERA_DATA1
    // for(unsigned int i=0; i<num; i++)
    // [1654] memcpy_in_vram::i#1 = ++ memcpy_in_vram::i#2 -- vwuz1=_inc_vwuz1 
    inc.z i
    bne !+
    inc.z i+1
  !:
    // [1650] phi from memcpy_in_vram::@2 to memcpy_in_vram::@1 [phi:memcpy_in_vram::@2->memcpy_in_vram::@1]
    // [1650] phi memcpy_in_vram::i#2 = memcpy_in_vram::i#1 [phi:memcpy_in_vram::@2->memcpy_in_vram::@1#0] -- register_copy 
    jmp __b1
}
  // memcpy_to_vram
// Copy block of memory (from RAM to VRAM)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination in VRAM.
// - vbank: Which 64K VRAM bank to put data into (0/1)
// - vdest: The destination address in VRAM
// - src: The source address in RAM
// - num: The number of bytes to copy
// memcpy_to_vram(byte register(X) vbank, void* zp($94) vdest, void* zp($96) src, word zp($be) num)
memcpy_to_vram: {
    .label end = $be
    .label s = $96
    .label vdest = $94
    .label src = $96
    .label num = $be
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [1656] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // <vdest
    // [1657] memcpy_to_vram::$0 = < memcpy_to_vram::vdest#8 -- vbuaa=_lo_pvoz1 
    lda.z vdest
    // *VERA_ADDRX_L = <vdest
    // [1658] *VERA_ADDRX_L = memcpy_to_vram::$0 -- _deref_pbuc1=vbuaa 
    // Set address
    sta VERA_ADDRX_L
    // >vdest
    // [1659] memcpy_to_vram::$1 = > memcpy_to_vram::vdest#8 -- vbuaa=_hi_pvoz1 
    lda.z vdest+1
    // *VERA_ADDRX_M = >vdest
    // [1660] *VERA_ADDRX_M = memcpy_to_vram::$1 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // VERA_INC_1 | vbank
    // [1661] memcpy_to_vram::$2 = VERA_INC_1 | memcpy_to_vram::vbank#8 -- vbuaa=vbuc1_bor_vbuxx 
    txa
    ora #VERA_INC_1
    // *VERA_ADDRX_H = VERA_INC_1 | vbank
    // [1662] *VERA_ADDRX_H = memcpy_to_vram::$2 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // end = (char*)src+num
    // [1663] memcpy_to_vram::end#0 = (byte*)memcpy_to_vram::src#8 + memcpy_to_vram::num#8 -- pbuz1=pbuz2_plus_vwuz1 
    lda.z end
    clc
    adc.z src
    sta.z end
    lda.z end+1
    adc.z src+1
    sta.z end+1
    // [1664] memcpy_to_vram::s#4 = (byte*)memcpy_to_vram::src#8
    // [1665] phi from memcpy_to_vram memcpy_to_vram::@2 to memcpy_to_vram::@1 [phi:memcpy_to_vram/memcpy_to_vram::@2->memcpy_to_vram::@1]
    // [1665] phi memcpy_to_vram::s#2 = memcpy_to_vram::s#4 [phi:memcpy_to_vram/memcpy_to_vram::@2->memcpy_to_vram::@1#0] -- register_copy 
    // memcpy_to_vram::@1
  __b1:
    // for(char *s = src; s!=end; s++)
    // [1666] if(memcpy_to_vram::s#2!=memcpy_to_vram::end#0) goto memcpy_to_vram::@2 -- pbuz1_neq_pbuz2_then_la1 
    lda.z s+1
    cmp.z end+1
    bne __b2
    lda.z s
    cmp.z end
    bne __b2
    // memcpy_to_vram::@return
    // }
    // [1667] return 
    rts
    // memcpy_to_vram::@2
  __b2:
    // *VERA_DATA0 = *s
    // [1668] *VERA_DATA0 = *memcpy_to_vram::s#2 -- _deref_pbuc1=_deref_pbuz1 
    ldy #0
    lda (s),y
    sta VERA_DATA0
    // for(char *s = src; s!=end; s++)
    // [1669] memcpy_to_vram::s#1 = ++ memcpy_to_vram::s#2 -- pbuz1=_inc_pbuz1 
    inc.z s
    bne !+
    inc.z s+1
  !:
    jmp __b1
}
  // vera_tile_area
// --- TILE FUNCTIONS ---
// vera_tile_area(word zp($54) tileindex, byte zp($78) x, byte zp($77) y, byte zp($d1) w, byte zp($d0) h, byte zp($8f) hflip, byte zp($90) vflip, byte zp($48) offset)
vera_tile_area: {
    .label __4 = $ae
    .label __10 = $ae
    .label vera_vram_address01___0 = $b4
    .label vera_vram_address01___2 = $b6
    .label vera_vram_address01___4 = $b8
    .label mapbase = $50
    .label shift = $8c
    .label rowskip = $8d
    .label hflip = $8f
    .label vflip = $90
    .label offset = $48
    .label index_l = $91
    .label index_h = $48
    .label r = $49
    .label tileindex = $54
    .label x = $78
    .label y = $77
    .label h = $d0
    .label w = $d1
    // mapbase = vera_mapbase_address[layer]
    // [1671] vera_tile_area::mapbase#0 = *vera_mapbase_address -- vduz1=_deref_pduc1 
    lda vera_mapbase_address
    sta.z mapbase
    lda vera_mapbase_address+1
    sta.z mapbase+1
    lda vera_mapbase_address+2
    sta.z mapbase+2
    lda vera_mapbase_address+3
    sta.z mapbase+3
    // shift = vera_layer_rowshift[layer]
    // [1672] vera_tile_area::shift#0 = *vera_layer_rowshift -- vbuz1=_deref_pbuc1 
    lda vera_layer_rowshift
    sta.z shift
    // rowskip = (word)1 << shift
    // [1673] vera_tile_area::rowskip#0 = 1 << vera_tile_area::shift#0 -- vwuz1=vwuc1_rol_vbuz2 
    tay
    lda #<1
    sta.z rowskip
    lda #>1+1
    sta.z rowskip+1
    cpy #0
    beq !e+
  !:
    asl.z rowskip
    rol.z rowskip+1
    dey
    bne !-
  !e:
    // hflip = vera_layer_hflip[hflip]
    // [1674] vera_tile_area::hflip#0 = *vera_layer_hflip -- vbuz1=_deref_pbuc1 
    lda vera_layer_hflip
    sta.z hflip
    // vflip = vera_layer_vflip[vflip]
    // [1675] vera_tile_area::vflip#0 = *vera_layer_vflip -- vbuz1=_deref_pbuc1 
    lda vera_layer_vflip
    sta.z vflip
    // offset = offset << 4
    // [1676] vera_tile_area::offset#0 = vera_tile_area::offset#36 << 4 -- vbuz1=vbuz1_rol_4 
    lda.z offset
    asl
    asl
    asl
    asl
    sta.z offset
    // index_l = <tileindex
    // [1677] vera_tile_area::index_l#0 = < vera_tile_area::tileindex#35 -- vbuz1=_lo_vwuz2 
    lda.z tileindex
    sta.z index_l
    // index_h = >tileindex
    // [1678] vera_tile_area::index_h#0 = > vera_tile_area::tileindex#35 -- vbuaa=_hi_vwuz1 
    lda.z tileindex+1
    // index_h |= hflip
    // [1679] vera_tile_area::index_h#1 = vera_tile_area::index_h#0 | vera_tile_area::hflip#0 -- vbuaa=vbuaa_bor_vbuz1 
    ora.z hflip
    // index_h |= vflip
    // [1680] vera_tile_area::index_h#2 = vera_tile_area::index_h#1 | vera_tile_area::vflip#0 -- vbuaa=vbuaa_bor_vbuz1 
    ora.z vflip
    // index_h |= offset
    // [1681] vera_tile_area::index_h#3 = vera_tile_area::index_h#2 | vera_tile_area::offset#0 -- vbuz1=vbuaa_bor_vbuz1 
    ora.z index_h
    sta.z index_h
    // (word)y << shift
    // [1682] vera_tile_area::$10 = (word)vera_tile_area::y#35 -- vwuz1=_word_vbuz2 
    lda.z y
    sta.z __10
    lda #0
    sta.z __10+1
    // [1683] vera_tile_area::$4 = vera_tile_area::$10 << vera_tile_area::shift#0 -- vwuz1=vwuz1_rol_vbuz2 
    ldy.z shift
    beq !e+
  !:
    asl.z __4
    rol.z __4+1
    dey
    bne !-
  !e:
    // mapbase += ((word)y << shift)
    // [1684] vera_tile_area::mapbase#1 = vera_tile_area::mapbase#0 + vera_tile_area::$4 -- vduz1=vduz1_plus_vwuz2 
    lda.z mapbase
    clc
    adc.z __4
    sta.z mapbase
    lda.z mapbase+1
    adc.z __4+1
    sta.z mapbase+1
    lda.z mapbase+2
    adc #0
    sta.z mapbase+2
    lda.z mapbase+3
    adc #0
    sta.z mapbase+3
    // x << 1
    // [1685] vera_tile_area::$5 = vera_tile_area::x#35 << 1 -- vbuaa=vbuz1_rol_1 
    lda.z x
    asl
    // mapbase += (x << 1)
    // [1686] vera_tile_area::mapbase#2 = vera_tile_area::mapbase#1 + vera_tile_area::$5 -- vduz1=vduz1_plus_vbuaa 
    clc
    adc.z mapbase
    sta.z mapbase
    lda.z mapbase+1
    adc #0
    sta.z mapbase+1
    lda.z mapbase+2
    adc #0
    sta.z mapbase+2
    lda.z mapbase+3
    adc #0
    sta.z mapbase+3
    // [1687] phi from vera_tile_area to vera_tile_area::@1 [phi:vera_tile_area->vera_tile_area::@1]
    // [1687] phi vera_tile_area::mapbase#10 = vera_tile_area::mapbase#2 [phi:vera_tile_area->vera_tile_area::@1#0] -- register_copy 
    // [1687] phi vera_tile_area::r#2 = 0 [phi:vera_tile_area->vera_tile_area::@1#1] -- vbuz1=vbuc1 
    lda #0
    sta.z r
    // vera_tile_area::@1
  __b1:
    // for(byte r=0; r<h; r++)
    // [1688] if(vera_tile_area::r#2<vera_tile_area::h#36) goto vera_tile_area::vera_vram_address01 -- vbuz1_lt_vbuz2_then_la1 
    lda.z r
    cmp.z h
    bcc vera_vram_address01
    // vera_tile_area::@return
    // }
    // [1689] return 
    rts
    // vera_tile_area::vera_vram_address01
  vera_vram_address01:
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [1690] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // <bankaddr
    // [1691] vera_tile_area::vera_vram_address01_$0 = < vera_tile_area::mapbase#10 -- vwuz1=_lo_vduz2 
    lda.z mapbase
    sta.z vera_vram_address01___0
    lda.z mapbase+1
    sta.z vera_vram_address01___0+1
    // <(<bankaddr)
    // [1692] vera_tile_area::vera_vram_address01_$1 = < vera_tile_area::vera_vram_address01_$0 -- vbuaa=_lo_vwuz1 
    lda.z vera_vram_address01___0
    // *VERA_ADDRX_L = <(<bankaddr)
    // [1693] *VERA_ADDRX_L = vera_tile_area::vera_vram_address01_$1 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_L
    // <bankaddr
    // [1694] vera_tile_area::vera_vram_address01_$2 = < vera_tile_area::mapbase#10 -- vwuz1=_lo_vduz2 
    lda.z mapbase
    sta.z vera_vram_address01___2
    lda.z mapbase+1
    sta.z vera_vram_address01___2+1
    // >(<bankaddr)
    // [1695] vera_tile_area::vera_vram_address01_$3 = > vera_tile_area::vera_vram_address01_$2 -- vbuaa=_hi_vwuz1 
    // *VERA_ADDRX_M = >(<bankaddr)
    // [1696] *VERA_ADDRX_M = vera_tile_area::vera_vram_address01_$3 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // >bankaddr
    // [1697] vera_tile_area::vera_vram_address01_$4 = > vera_tile_area::mapbase#10 -- vwuz1=_hi_vduz2 
    lda.z mapbase+2
    sta.z vera_vram_address01___4
    lda.z mapbase+3
    sta.z vera_vram_address01___4+1
    // <(>bankaddr)
    // [1698] vera_tile_area::vera_vram_address01_$5 = < vera_tile_area::vera_vram_address01_$4 -- vbuaa=_lo_vwuz1 
    lda.z vera_vram_address01___4
    // <(>bankaddr) | incr
    // [1699] vera_tile_area::vera_vram_address01_$6 = vera_tile_area::vera_vram_address01_$5 | VERA_INC_1 -- vbuaa=vbuaa_bor_vbuc1 
    ora #VERA_INC_1
    // *VERA_ADDRX_H = <(>bankaddr) | incr
    // [1700] *VERA_ADDRX_H = vera_tile_area::vera_vram_address01_$6 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // [1701] phi from vera_tile_area::vera_vram_address01 to vera_tile_area::@2 [phi:vera_tile_area::vera_vram_address01->vera_tile_area::@2]
    // [1701] phi vera_tile_area::c#2 = 0 [phi:vera_tile_area::vera_vram_address01->vera_tile_area::@2#0] -- vbuyy=vbuc1 
    ldy #0
    // vera_tile_area::@2
  __b2:
    // for(byte c=0; c<w; c++)
    // [1702] if(vera_tile_area::c#2<vera_tile_area::w#41) goto vera_tile_area::@3 -- vbuyy_lt_vbuz1_then_la1 
    cpy.z w
    bcc __b3
    // vera_tile_area::@4
    // mapbase += rowskip
    // [1703] vera_tile_area::mapbase#3 = vera_tile_area::mapbase#10 + vera_tile_area::rowskip#0 -- vduz1=vduz1_plus_vwuz2 
    lda.z mapbase
    clc
    adc.z rowskip
    sta.z mapbase
    lda.z mapbase+1
    adc.z rowskip+1
    sta.z mapbase+1
    lda.z mapbase+2
    adc #0
    sta.z mapbase+2
    lda.z mapbase+3
    adc #0
    sta.z mapbase+3
    // for(byte r=0; r<h; r++)
    // [1704] vera_tile_area::r#1 = ++ vera_tile_area::r#2 -- vbuz1=_inc_vbuz1 
    inc.z r
    // [1687] phi from vera_tile_area::@4 to vera_tile_area::@1 [phi:vera_tile_area::@4->vera_tile_area::@1]
    // [1687] phi vera_tile_area::mapbase#10 = vera_tile_area::mapbase#3 [phi:vera_tile_area::@4->vera_tile_area::@1#0] -- register_copy 
    // [1687] phi vera_tile_area::r#2 = vera_tile_area::r#1 [phi:vera_tile_area::@4->vera_tile_area::@1#1] -- register_copy 
    jmp __b1
    // vera_tile_area::@3
  __b3:
    // *VERA_DATA0 = index_l
    // [1705] *VERA_DATA0 = vera_tile_area::index_l#0 -- _deref_pbuc1=vbuz1 
    lda.z index_l
    sta VERA_DATA0
    // *VERA_DATA0 = index_h
    // [1706] *VERA_DATA0 = vera_tile_area::index_h#3 -- _deref_pbuc1=vbuz1 
    lda.z index_h
    sta VERA_DATA0
    // for(byte c=0; c<w; c++)
    // [1707] vera_tile_area::c#1 = ++ vera_tile_area::c#2 -- vbuyy=_inc_vbuyy 
    iny
    // [1701] phi from vera_tile_area::@3 to vera_tile_area::@2 [phi:vera_tile_area::@3->vera_tile_area::@2]
    // [1701] phi vera_tile_area::c#2 = vera_tile_area::c#1 [phi:vera_tile_area::@3->vera_tile_area::@2#0] -- register_copy 
    jmp __b2
}
  // vera_layer_mode_bitmap
// Set a vera layer in bitmap mode and configure the:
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
// vera_layer_mode_bitmap(word zp($96) mapwidth, word zp($94) color_depth)
vera_layer_mode_bitmap: {
    .label color_depth = $94
    .label tilebase = $4a
    .label mapwidth = $96
    // case 1:
    //             config |= VERA_LAYER_COLOR_DEPTH_1BPP;
    //             break;
    // [1709] if(vera_layer_mode_bitmap::color_depth#6==1) goto vera_layer_mode_bitmap::@5 -- vwuz1_eq_vbuc1_then_la1 
    lda #1
    cmp.z color_depth
    bne !+
    lda.z color_depth+1
    bne !+
    jmp __b1
  !:
    // vera_layer_mode_bitmap::@1
    // case 2:
    //             config |= VERA_LAYER_COLOR_DEPTH_2BPP;
    //             break;
    // [1710] if(vera_layer_mode_bitmap::color_depth#6==2) goto vera_layer_mode_bitmap::@5 -- vwuz1_eq_vbuc1_then_la1 
    lda #2
    cmp.z color_depth
    bne !+
    lda.z color_depth+1
    bne !+
    jmp __b2
  !:
    // vera_layer_mode_bitmap::@2
    // case 4:
    //             config |= VERA_LAYER_COLOR_DEPTH_4BPP;
    //             break;
    // [1711] if(vera_layer_mode_bitmap::color_depth#6==4) goto vera_layer_mode_bitmap::@5 -- vwuz1_eq_vbuc1_then_la1 
    lda #4
    cmp.z color_depth
    bne !+
    lda.z color_depth+1
    bne !+
    jmp __b3
  !:
    // vera_layer_mode_bitmap::@3
    // case 8:
    //             config |= VERA_LAYER_COLOR_DEPTH_8BPP;
    //             break;
    // [1712] if(vera_layer_mode_bitmap::color_depth#6!=8) goto vera_layer_mode_bitmap::@5 -- vwuz1_neq_vwuc1_then_la1 
    lda.z color_depth+1
    cmp #>8
    bne __b4
    lda.z color_depth
    cmp #<8
    bne __b4
    // [1713] phi from vera_layer_mode_bitmap::@3 to vera_layer_mode_bitmap::@4 [phi:vera_layer_mode_bitmap::@3->vera_layer_mode_bitmap::@4]
    // vera_layer_mode_bitmap::@4
    // [1714] phi from vera_layer_mode_bitmap::@4 to vera_layer_mode_bitmap::@5 [phi:vera_layer_mode_bitmap::@4->vera_layer_mode_bitmap::@5]
    // [1714] phi vera_layer_mode_bitmap::config#10 = VERA_LAYER_COLOR_DEPTH_8BPP [phi:vera_layer_mode_bitmap::@4->vera_layer_mode_bitmap::@5#0] -- vbuaa=vbuc1 
    lda #VERA_LAYER_COLOR_DEPTH_8BPP
    jmp __b5
    // [1714] phi from vera_layer_mode_bitmap to vera_layer_mode_bitmap::@5 [phi:vera_layer_mode_bitmap->vera_layer_mode_bitmap::@5]
  __b1:
    // [1714] phi vera_layer_mode_bitmap::config#10 = VERA_LAYER_COLOR_DEPTH_1BPP [phi:vera_layer_mode_bitmap->vera_layer_mode_bitmap::@5#0] -- vbuaa=vbuc1 
    lda #VERA_LAYER_COLOR_DEPTH_1BPP
    jmp __b5
    // [1714] phi from vera_layer_mode_bitmap::@1 to vera_layer_mode_bitmap::@5 [phi:vera_layer_mode_bitmap::@1->vera_layer_mode_bitmap::@5]
  __b2:
    // [1714] phi vera_layer_mode_bitmap::config#10 = VERA_LAYER_COLOR_DEPTH_2BPP [phi:vera_layer_mode_bitmap::@1->vera_layer_mode_bitmap::@5#0] -- vbuaa=vbuc1 
    lda #VERA_LAYER_COLOR_DEPTH_2BPP
    jmp __b5
    // [1714] phi from vera_layer_mode_bitmap::@2 to vera_layer_mode_bitmap::@5 [phi:vera_layer_mode_bitmap::@2->vera_layer_mode_bitmap::@5]
  __b3:
    // [1714] phi vera_layer_mode_bitmap::config#10 = VERA_LAYER_COLOR_DEPTH_4BPP [phi:vera_layer_mode_bitmap::@2->vera_layer_mode_bitmap::@5#0] -- vbuaa=vbuc1 
    lda #VERA_LAYER_COLOR_DEPTH_4BPP
    jmp __b5
    // [1714] phi from vera_layer_mode_bitmap::@3 to vera_layer_mode_bitmap::@5 [phi:vera_layer_mode_bitmap::@3->vera_layer_mode_bitmap::@5]
  __b4:
    // [1714] phi vera_layer_mode_bitmap::config#10 = 0 [phi:vera_layer_mode_bitmap::@3->vera_layer_mode_bitmap::@5#0] -- vbuaa=vbuc1 
    lda #0
    // vera_layer_mode_bitmap::@5
  __b5:
    // config = config | VERA_LAYER_CONFIG_MODE_BITMAP
    // [1715] vera_layer_mode_bitmap::config#11 = vera_layer_mode_bitmap::config#10 | VERA_LAYER_CONFIG_MODE_BITMAP -- vbuxx=vbuaa_bor_vbuc1 
    ora #VERA_LAYER_CONFIG_MODE_BITMAP
    tax
    // vera_tilebase_offset[layer] = <bitmap_address
    // [1716] *vera_tilebase_offset = 0 -- _deref_pwuc1=vwuc2 
    // tilebase
    lda #<0
    sta vera_tilebase_offset
    sta vera_tilebase_offset+1
    // vera_tilebase_bank[layer] = (byte)>bitmap_address
    // [1717] *vera_tilebase_bank = 0 -- _deref_pbuc1=vbuc2 
    sta vera_tilebase_bank
    // vera_tilebase_address[layer] = bitmap_address
    // [1718] *vera_tilebase_address = 0 -- _deref_pduc1=vduc2 
    sta vera_tilebase_address
    sta vera_tilebase_address+1
    lda #<0>>$10
    sta vera_tilebase_address+2
    lda #>0>>$10
    sta vera_tilebase_address+3
    // case 320:
    //             vera_display_set_scale_double();
    //             tilebase |= VERA_TILEBASE_WIDTH_8;
    //             break;
    // [1719] if(vera_layer_mode_bitmap::mapwidth#10==$140) goto vera_layer_mode_bitmap::vera_display_set_scale_double1 -- vwuz1_eq_vwuc1_then_la1 
    lda.z mapwidth
    cmp #<$140
    bne !+
    lda.z mapwidth+1
    cmp #>$140
    beq vera_display_set_scale_double1
  !:
    // vera_layer_mode_bitmap::@6
    // case 640:
    //             vera_display_set_scale_none();
    //             tilebase |= VERA_TILEBASE_WIDTH_16;
    //             break;
    // [1720] if(vera_layer_mode_bitmap::mapwidth#10==$280) goto vera_layer_mode_bitmap::vera_display_set_scale_none1 -- vwuz1_eq_vwuc1_then_la1 
    lda.z mapwidth
    cmp #<$280
    bne !+
    lda.z mapwidth+1
    cmp #>$280
    beq vera_display_set_scale_none1
  !:
    // [1723] phi from vera_layer_mode_bitmap::@6 vera_layer_mode_bitmap::vera_display_set_scale_double1 to vera_layer_mode_bitmap::@7 [phi:vera_layer_mode_bitmap::@6/vera_layer_mode_bitmap::vera_display_set_scale_double1->vera_layer_mode_bitmap::@7]
  __b6:
    // [1723] phi vera_layer_mode_bitmap::tilebase#6 = 0 [phi:vera_layer_mode_bitmap::@6/vera_layer_mode_bitmap::vera_display_set_scale_double1->vera_layer_mode_bitmap::@7#0] -- vbuz1=vbuc1 
    lda #0
    sta.z tilebase
    jmp __b7
    // vera_layer_mode_bitmap::vera_display_set_scale_none1
  vera_display_set_scale_none1:
    // *VERA_DC_HSCALE = 128
    // [1721] *VERA_DC_HSCALE = $80 -- _deref_pbuc1=vbuc2 
    lda #$80
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 128
    // [1722] *VERA_DC_VSCALE = $80 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    // [1723] phi from vera_layer_mode_bitmap::vera_display_set_scale_none1 to vera_layer_mode_bitmap::@7 [phi:vera_layer_mode_bitmap::vera_display_set_scale_none1->vera_layer_mode_bitmap::@7]
    // [1723] phi vera_layer_mode_bitmap::tilebase#6 = VERA_TILEBASE_WIDTH_16 [phi:vera_layer_mode_bitmap::vera_display_set_scale_none1->vera_layer_mode_bitmap::@7#0] -- vbuz1=vbuc1 
    lda #VERA_TILEBASE_WIDTH_16
    sta.z tilebase
    // vera_layer_mode_bitmap::@7
  __b7:
    // vera_layer_set_config(layer, config)
    // [1724] vera_layer_set_config::config#1 = vera_layer_mode_bitmap::config#11
    // [1725] call vera_layer_set_config 
    // [1929] phi from vera_layer_mode_bitmap::@7 to vera_layer_set_config [phi:vera_layer_mode_bitmap::@7->vera_layer_set_config]
    // [1929] phi vera_layer_set_config::config#2 = vera_layer_set_config::config#1 [phi:vera_layer_mode_bitmap::@7->vera_layer_set_config#0] -- register_copy 
    // [1929] phi vera_layer_set_config::layer#2 = 0 [phi:vera_layer_mode_bitmap::@7->vera_layer_set_config#1] -- vbuaa=vbuc1 
    lda #0
    jsr vera_layer_set_config
    // vera_layer_mode_bitmap::@8
    // vera_layer_set_tilebase(layer,tilebase)
    // [1726] vera_layer_set_tilebase::tilebase#1 = vera_layer_mode_bitmap::tilebase#6 -- vbuxx=vbuz1 
    ldx.z tilebase
    // [1727] call vera_layer_set_tilebase 
    // [1934] phi from vera_layer_mode_bitmap::@8 to vera_layer_set_tilebase [phi:vera_layer_mode_bitmap::@8->vera_layer_set_tilebase]
    // [1934] phi vera_layer_set_tilebase::tilebase#2 = vera_layer_set_tilebase::tilebase#1 [phi:vera_layer_mode_bitmap::@8->vera_layer_set_tilebase#0] -- register_copy 
    // [1934] phi vera_layer_set_tilebase::layer#2 = 0 [phi:vera_layer_mode_bitmap::@8->vera_layer_set_tilebase#1] -- vbuaa=vbuc1 
    lda #0
    jsr vera_layer_set_tilebase
    // vera_layer_mode_bitmap::@return
    // }
    // [1728] return 
    rts
    // vera_layer_mode_bitmap::vera_display_set_scale_double1
  vera_display_set_scale_double1:
    // *VERA_DC_HSCALE = 64
    // [1729] *VERA_DC_HSCALE = $40 -- _deref_pbuc1=vbuc2 
    lda #$40
    sta VERA_DC_HSCALE
    // *VERA_DC_VSCALE = 64
    // [1730] *VERA_DC_VSCALE = $40 -- _deref_pbuc1=vbuc2 
    sta VERA_DC_VSCALE
    jmp __b6
}
  // bitmap_init
// Initialize the bitmap plotter tables for a specific bitmap
bitmap_init: {
    .label __7 = $d2
    .label __10 = $96
    .label __13 = $9e
    .label __23 = $ba
    .label __24 = $98
    .label __25 = $a0
    .label __26 = $a6
    .label __28 = $ae
    .label vera_layer_get_color_depth1_config = $bc
    .label bitmask = $4b
    .label x = $be
    .label hdelta = $ac
    .label yoffs = $50
    .label y = $57
    .label __29 = $ba
    .label __30 = $92
    .label __31 = $94
    .label __32 = $98
    .label __33 = $9a
    .label __34 = $9c
    .label __35 = $a0
    .label __36 = $a2
    .label __37 = $a4
    .label __38 = $a6
    .label __39 = $a8
    .label __40 = $aa
    .label __41 = $ae
    // __bitmap_address = address
    // [1731] __bitmap_address = 0 -- vduz1=vbuc1 
    lda #0
    sta.z __bitmap_address
    sta.z __bitmap_address+1
    sta.z __bitmap_address+2
    sta.z __bitmap_address+3
    // __bitmap_layer = layer
    // [1732] __bitmap_layer = 0 -- vbuz1=vbuc1 
    sta.z __bitmap_layer
    // vera_layer_get_color_depth(__bitmap_layer)
    // [1733] bitmap_init::vera_layer_get_color_depth1_layer#0 = __bitmap_layer -- vbuaa=vbuz1 
    // bitmap_init::vera_layer_get_color_depth1
    // config = vera_layer_config[layer]
    // [1734] bitmap_init::vera_layer_get_color_depth1_$1 = bitmap_init::vera_layer_get_color_depth1_layer#0 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [1735] bitmap_init::vera_layer_get_color_depth1_config#0 = vera_layer_config[bitmap_init::vera_layer_get_color_depth1_$1] -- pbuz1=qbuc1_derefidx_vbuaa 
    tay
    lda vera_layer_config,y
    sta.z vera_layer_get_color_depth1_config
    lda vera_layer_config+1,y
    sta.z vera_layer_get_color_depth1_config+1
    // *config & VERA_LAYER_COLOR_DEPTH_MASK
    // [1736] bitmap_init::vera_layer_get_color_depth1_$0 = *bitmap_init::vera_layer_get_color_depth1_config#0 & VERA_LAYER_COLOR_DEPTH_MASK -- vbuaa=_deref_pbuz1_band_vbuc1 
    lda #VERA_LAYER_COLOR_DEPTH_MASK
    ldy #0
    and (vera_layer_get_color_depth1_config),y
    // return (*config & VERA_LAYER_COLOR_DEPTH_MASK);
    // [1737] bitmap_init::vera_layer_get_color_depth1_return#0 = bitmap_init::vera_layer_get_color_depth1_$0
    // bitmap_init::vera_layer_get_color_depth1_@return
    // }
    // [1738] bitmap_init::vera_layer_get_color_depth1_return#1 = bitmap_init::vera_layer_get_color_depth1_return#0
    // bitmap_init::@16
    // vera_layer_get_color_depth(__bitmap_layer)
    // [1739] bitmap_init::$0 = bitmap_init::vera_layer_get_color_depth1_return#1
    // __bitmap_color_depth = vera_layer_get_color_depth(__bitmap_layer)
    // [1740] __bitmap_color_depth = bitmap_init::$0 -- vbuz1=vbuaa 
    sta.z __bitmap_color_depth
    // vera_display_get_hscale()
    // [1741] call vera_display_get_hscale 
    // [1958] phi from bitmap_init::@16 to vera_display_get_hscale [phi:bitmap_init::@16->vera_display_get_hscale]
    jsr vera_display_get_hscale
    // vera_display_get_hscale()
    // [1742] vera_display_get_hscale::return#2 = vera_display_get_hscale::return#0
    // bitmap_init::@17
    // [1743] bitmap_init::$1 = vera_display_get_hscale::return#2
    // __bitmap_hscale = vera_display_get_hscale()
    // [1744] __bitmap_hscale = bitmap_init::$1 -- vbuz1=vbuxx 
    stx.z __bitmap_hscale
    // vera_display_get_vscale()
    // [1745] call vera_display_get_vscale 
    // [1965] phi from bitmap_init::@17 to vera_display_get_vscale [phi:bitmap_init::@17->vera_display_get_vscale]
    jsr vera_display_get_vscale
    // vera_display_get_vscale()
    // [1746] vera_display_get_vscale::return#2 = vera_display_get_vscale::return#0
    // bitmap_init::@18
    // [1747] bitmap_init::$2 = vera_display_get_vscale::return#2
    // __bitmap_vscale = vera_display_get_vscale()
    // [1748] __bitmap_vscale = bitmap_init::$2 -- vbuz1=vbuxx 
    // Returns 1 when 640 and 2 when 320.
    stx.z __bitmap_vscale
    // bitmask = bitmasks[__bitmap_color_depth]
    // [1749] bitmap_init::bitmask#0 = bitmasks[__bitmap_color_depth] -- vbuz1=pbuc1_derefidx_vbuz2 
    // Returns 1 when 480 and 2 when 240.
    ldy.z __bitmap_color_depth
    lda bitmasks,y
    sta.z bitmask
    // bitshift = bitshifts[__bitmap_color_depth]
    // [1750] bitmap_init::bitshift#0 = bitshifts[__bitmap_color_depth] -- vbsxx=pbsc1_derefidx_vbuz1 
    ldx bitshifts,y
    // [1751] phi from bitmap_init::@18 to bitmap_init::@1 [phi:bitmap_init::@18->bitmap_init::@1]
    // [1751] phi bitmap_init::bitshift#10 = bitmap_init::bitshift#0 [phi:bitmap_init::@18->bitmap_init::@1#0] -- register_copy 
    // [1751] phi bitmap_init::bitmask#10 = bitmap_init::bitmask#0 [phi:bitmap_init::@18->bitmap_init::@1#1] -- register_copy 
    // [1751] phi bitmap_init::x#10 = 0 [phi:bitmap_init::@18->bitmap_init::@1#2] -- vwuz1=vwuc1 
    lda #<0
    sta.z x
    sta.z x+1
    // [1751] phi from bitmap_init::@7 to bitmap_init::@1 [phi:bitmap_init::@7->bitmap_init::@1]
    // [1751] phi bitmap_init::bitshift#10 = bitmap_init::bitshift#14 [phi:bitmap_init::@7->bitmap_init::@1#0] -- register_copy 
    // [1751] phi bitmap_init::bitmask#10 = bitmap_init::bitmask#16 [phi:bitmap_init::@7->bitmap_init::@1#1] -- register_copy 
    // [1751] phi bitmap_init::x#10 = bitmap_init::x#1 [phi:bitmap_init::@7->bitmap_init::@1#2] -- register_copy 
    // bitmap_init::@1
  __b1:
    // if(__bitmap_color_depth==0)
    // [1752] if(__bitmap_color_depth!=0) goto bitmap_init::@2 -- vbuz1_neq_0_then_la1 
    lda.z __bitmap_color_depth
    cmp #0
    bne __b2
    // bitmap_init::@8
    // x >> 3
    // [1753] bitmap_init::$7 = bitmap_init::x#10 >> 3 -- vwuz1=vwuz2_ror_3 
    lda.z x+1
    lsr
    sta.z __7+1
    lda.z x
    ror
    sta.z __7
    lsr.z __7+1
    ror.z __7
    lsr.z __7+1
    ror.z __7
    // __bitmap_plot_x[x] = (x >> 3)
    // [1754] bitmap_init::$23 = bitmap_init::x#10 << 1 -- vwuz1=vwuz2_rol_1 
    lda.z x
    asl
    sta.z __23
    lda.z x+1
    rol
    sta.z __23+1
    // [1755] bitmap_init::$29 = __bitmap_plot_x + bitmap_init::$23 -- pwuz1=pwuc1_plus_vwuz1 
    clc
    lda.z __29
    adc #<__bitmap_plot_x
    sta.z __29
    lda.z __29+1
    adc #>__bitmap_plot_x
    sta.z __29+1
    // [1756] *bitmap_init::$29 = bitmap_init::$7 -- _deref_pwuz1=vwuz2 
    ldy #0
    lda.z __7
    sta (__29),y
    iny
    lda.z __7+1
    sta (__29),y
    // __bitmap_plot_bitmask[x] = bitmask
    // [1757] bitmap_init::$30 = __bitmap_plot_bitmask + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitmask
    sta.z __30
    lda.z x+1
    adc #>__bitmap_plot_bitmask
    sta.z __30+1
    // [1758] *bitmap_init::$30 = bitmap_init::bitmask#10 -- _deref_pbuz1=vbuz2 
    lda.z bitmask
    ldy #0
    sta (__30),y
    // __bitmap_plot_bitshift[x] = (byte)bitshift
    // [1759] bitmap_init::$31 = __bitmap_plot_bitshift + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitshift
    sta.z __31
    lda.z x+1
    adc #>__bitmap_plot_bitshift
    sta.z __31+1
    // [1760] *bitmap_init::$31 = (byte)bitmap_init::bitshift#10 -- _deref_pbuz1=vbuxx 
    txa
    sta (__31),y
    // bitshift -= 1
    // [1761] bitmap_init::bitshift#1 = bitmap_init::bitshift#10 - 1 -- vbsxx=vbsxx_minus_1 
    dex
    // bitmask >>= 1
    // [1762] bitmap_init::bitmask#1 = bitmap_init::bitmask#10 >> 1 -- vbuz1=vbuz1_ror_1 
    lsr.z bitmask
    // [1763] phi from bitmap_init::@1 bitmap_init::@8 to bitmap_init::@2 [phi:bitmap_init::@1/bitmap_init::@8->bitmap_init::@2]
    // [1763] phi bitmap_init::bitshift#11 = bitmap_init::bitshift#10 [phi:bitmap_init::@1/bitmap_init::@8->bitmap_init::@2#0] -- register_copy 
    // [1763] phi bitmap_init::bitmask#11 = bitmap_init::bitmask#10 [phi:bitmap_init::@1/bitmap_init::@8->bitmap_init::@2#1] -- register_copy 
    // bitmap_init::@2
  __b2:
    // if(__bitmap_color_depth==1)
    // [1764] if(__bitmap_color_depth!=1) goto bitmap_init::@3 -- vbuz1_neq_vbuc1_then_la1 
    lda #1
    cmp.z __bitmap_color_depth
    bne __b3
    // bitmap_init::@9
    // x >> 2
    // [1765] bitmap_init::$10 = bitmap_init::x#10 >> 2 -- vwuz1=vwuz2_ror_2 
    lda.z x+1
    lsr
    sta.z __10+1
    lda.z x
    ror
    sta.z __10
    lsr.z __10+1
    ror.z __10
    // __bitmap_plot_x[x] = (x >> 2)
    // [1766] bitmap_init::$24 = bitmap_init::x#10 << 1 -- vwuz1=vwuz2_rol_1 
    lda.z x
    asl
    sta.z __24
    lda.z x+1
    rol
    sta.z __24+1
    // [1767] bitmap_init::$32 = __bitmap_plot_x + bitmap_init::$24 -- pwuz1=pwuc1_plus_vwuz1 
    clc
    lda.z __32
    adc #<__bitmap_plot_x
    sta.z __32
    lda.z __32+1
    adc #>__bitmap_plot_x
    sta.z __32+1
    // [1768] *bitmap_init::$32 = bitmap_init::$10 -- _deref_pwuz1=vwuz2 
    ldy #0
    lda.z __10
    sta (__32),y
    iny
    lda.z __10+1
    sta (__32),y
    // __bitmap_plot_bitmask[x] = bitmask
    // [1769] bitmap_init::$33 = __bitmap_plot_bitmask + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitmask
    sta.z __33
    lda.z x+1
    adc #>__bitmap_plot_bitmask
    sta.z __33+1
    // [1770] *bitmap_init::$33 = bitmap_init::bitmask#11 -- _deref_pbuz1=vbuz2 
    lda.z bitmask
    ldy #0
    sta (__33),y
    // __bitmap_plot_bitshift[x] = (byte)bitshift
    // [1771] bitmap_init::$34 = __bitmap_plot_bitshift + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitshift
    sta.z __34
    lda.z x+1
    adc #>__bitmap_plot_bitshift
    sta.z __34+1
    // [1772] *bitmap_init::$34 = (byte)bitmap_init::bitshift#11 -- _deref_pbuz1=vbuxx 
    txa
    sta (__34),y
    // bitshift -= 2
    // [1773] bitmap_init::bitshift#2 = bitmap_init::bitshift#11 - 2 -- vbsxx=vbsxx_minus_2 
    dex
    dex
    // bitmask >>= 2
    // [1774] bitmap_init::bitmask#2 = bitmap_init::bitmask#11 >> 2 -- vbuz1=vbuz1_ror_2 
    lda.z bitmask
    lsr
    lsr
    sta.z bitmask
    // [1775] phi from bitmap_init::@2 bitmap_init::@9 to bitmap_init::@3 [phi:bitmap_init::@2/bitmap_init::@9->bitmap_init::@3]
    // [1775] phi bitmap_init::bitshift#12 = bitmap_init::bitshift#11 [phi:bitmap_init::@2/bitmap_init::@9->bitmap_init::@3#0] -- register_copy 
    // [1775] phi bitmap_init::bitmask#12 = bitmap_init::bitmask#11 [phi:bitmap_init::@2/bitmap_init::@9->bitmap_init::@3#1] -- register_copy 
    // bitmap_init::@3
  __b3:
    // if(__bitmap_color_depth==2)
    // [1776] if(__bitmap_color_depth!=2) goto bitmap_init::@4 -- vbuz1_neq_vbuc1_then_la1 
    lda #2
    cmp.z __bitmap_color_depth
    bne __b4
    // bitmap_init::@10
    // x >> 1
    // [1777] bitmap_init::$13 = bitmap_init::x#10 >> 1 -- vwuz1=vwuz2_ror_1 
    lda.z x+1
    lsr
    sta.z __13+1
    lda.z x
    ror
    sta.z __13
    // __bitmap_plot_x[x] = (x >> 1)
    // [1778] bitmap_init::$25 = bitmap_init::x#10 << 1 -- vwuz1=vwuz2_rol_1 
    lda.z x
    asl
    sta.z __25
    lda.z x+1
    rol
    sta.z __25+1
    // [1779] bitmap_init::$35 = __bitmap_plot_x + bitmap_init::$25 -- pwuz1=pwuc1_plus_vwuz1 
    clc
    lda.z __35
    adc #<__bitmap_plot_x
    sta.z __35
    lda.z __35+1
    adc #>__bitmap_plot_x
    sta.z __35+1
    // [1780] *bitmap_init::$35 = bitmap_init::$13 -- _deref_pwuz1=vwuz2 
    ldy #0
    lda.z __13
    sta (__35),y
    iny
    lda.z __13+1
    sta (__35),y
    // __bitmap_plot_bitmask[x] = bitmask
    // [1781] bitmap_init::$36 = __bitmap_plot_bitmask + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitmask
    sta.z __36
    lda.z x+1
    adc #>__bitmap_plot_bitmask
    sta.z __36+1
    // [1782] *bitmap_init::$36 = bitmap_init::bitmask#12 -- _deref_pbuz1=vbuz2 
    lda.z bitmask
    ldy #0
    sta (__36),y
    // __bitmap_plot_bitshift[x] = (byte)bitshift
    // [1783] bitmap_init::$37 = __bitmap_plot_bitshift + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitshift
    sta.z __37
    lda.z x+1
    adc #>__bitmap_plot_bitshift
    sta.z __37+1
    // [1784] *bitmap_init::$37 = (byte)bitmap_init::bitshift#12 -- _deref_pbuz1=vbuxx 
    txa
    sta (__37),y
    // bitshift -= 4
    // [1785] bitmap_init::bitshift#3 = bitmap_init::bitshift#12 - 4 -- vbsxx=vbsxx_minus_vbsc1 
    txa
    sec
    sbc #4
    tax
    // bitmask >>= 4
    // [1786] bitmap_init::bitmask#3 = bitmap_init::bitmask#12 >> 4 -- vbuz1=vbuz1_ror_4 
    lda.z bitmask
    lsr
    lsr
    lsr
    lsr
    sta.z bitmask
    // [1787] phi from bitmap_init::@10 bitmap_init::@3 to bitmap_init::@4 [phi:bitmap_init::@10/bitmap_init::@3->bitmap_init::@4]
    // [1787] phi bitmap_init::bitmask#13 = bitmap_init::bitmask#3 [phi:bitmap_init::@10/bitmap_init::@3->bitmap_init::@4#0] -- register_copy 
    // [1787] phi bitmap_init::bitshift#13 = bitmap_init::bitshift#3 [phi:bitmap_init::@10/bitmap_init::@3->bitmap_init::@4#1] -- register_copy 
    // bitmap_init::@4
  __b4:
    // if(__bitmap_color_depth==3)
    // [1788] if(__bitmap_color_depth!=3) goto bitmap_init::@5 -- vbuz1_neq_vbuc1_then_la1 
    lda #3
    cmp.z __bitmap_color_depth
    bne __b5
    // bitmap_init::@11
    // __bitmap_plot_x[x] = x
    // [1789] bitmap_init::$26 = bitmap_init::x#10 << 1 -- vwuz1=vwuz2_rol_1 
    lda.z x
    asl
    sta.z __26
    lda.z x+1
    rol
    sta.z __26+1
    // [1790] bitmap_init::$38 = __bitmap_plot_x + bitmap_init::$26 -- pwuz1=pwuc1_plus_vwuz1 
    clc
    lda.z __38
    adc #<__bitmap_plot_x
    sta.z __38
    lda.z __38+1
    adc #>__bitmap_plot_x
    sta.z __38+1
    // [1791] *bitmap_init::$38 = bitmap_init::x#10 -- _deref_pwuz1=vwuz2 
    ldy #0
    lda.z x
    sta (__38),y
    iny
    lda.z x+1
    sta (__38),y
    // __bitmap_plot_bitmask[x] = bitmask
    // [1792] bitmap_init::$39 = __bitmap_plot_bitmask + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitmask
    sta.z __39
    lda.z x+1
    adc #>__bitmap_plot_bitmask
    sta.z __39+1
    // [1793] *bitmap_init::$39 = bitmap_init::bitmask#13 -- _deref_pbuz1=vbuz2 
    lda.z bitmask
    ldy #0
    sta (__39),y
    // __bitmap_plot_bitshift[x] = (byte)bitshift
    // [1794] bitmap_init::$40 = __bitmap_plot_bitshift + bitmap_init::x#10 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitshift
    sta.z __40
    lda.z x+1
    adc #>__bitmap_plot_bitshift
    sta.z __40+1
    // [1795] *bitmap_init::$40 = (byte)bitmap_init::bitshift#13 -- _deref_pbuz1=vbuxx 
    txa
    sta (__40),y
    // bitmap_init::@5
  __b5:
    // if(bitshift<0)
    // [1796] if(bitmap_init::bitshift#13>=0) goto bitmap_init::@6 -- vbsxx_ge_0_then_la1 
    cpx #0
    bpl __b6
    // bitmap_init::@12
    // bitshift = bitshifts[__bitmap_color_depth]
    // [1797] bitmap_init::bitshift#4 = bitshifts[__bitmap_color_depth] -- vbsxx=pbsc1_derefidx_vbuz1 
    ldy.z __bitmap_color_depth
    ldx bitshifts,y
    // [1798] phi from bitmap_init::@12 bitmap_init::@5 to bitmap_init::@6 [phi:bitmap_init::@12/bitmap_init::@5->bitmap_init::@6]
    // [1798] phi bitmap_init::bitshift#14 = bitmap_init::bitshift#4 [phi:bitmap_init::@12/bitmap_init::@5->bitmap_init::@6#0] -- register_copy 
    // bitmap_init::@6
  __b6:
    // if(bitmask==0)
    // [1799] if(bitmap_init::bitmask#13!=0) goto bitmap_init::@7 -- vbuz1_neq_0_then_la1 
    lda.z bitmask
    cmp #0
    bne __b7
    // bitmap_init::@13
    // bitmask = bitmasks[__bitmap_color_depth]
    // [1800] bitmap_init::bitmask#4 = bitmasks[__bitmap_color_depth] -- vbuz1=pbuc1_derefidx_vbuz2 
    ldy.z __bitmap_color_depth
    lda bitmasks,y
    sta.z bitmask
    // [1801] phi from bitmap_init::@13 bitmap_init::@6 to bitmap_init::@7 [phi:bitmap_init::@13/bitmap_init::@6->bitmap_init::@7]
    // [1801] phi bitmap_init::bitmask#16 = bitmap_init::bitmask#4 [phi:bitmap_init::@13/bitmap_init::@6->bitmap_init::@7#0] -- register_copy 
    // bitmap_init::@7
  __b7:
    // for(word x : 0..639)
    // [1802] bitmap_init::x#1 = ++ bitmap_init::x#10 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // [1803] if(bitmap_init::x#1!=$280) goto bitmap_init::@1 -- vwuz1_neq_vwuc1_then_la1 
    lda.z x+1
    cmp #>$280
    beq !__b1+
    jmp __b1
  !__b1:
    lda.z x
    cmp #<$280
    beq !__b1+
    jmp __b1
  !__b1:
    // bitmap_init::@14
    // __bitmap_color_depth<<2
    // [1804] bitmap_init::$3 = __bitmap_color_depth << 2 -- vbuaa=vbuz1_rol_2 
    lda.z __bitmap_color_depth
    asl
    asl
    // (__bitmap_color_depth<<2)+__bitmap_hscale
    // [1805] bitmap_init::$4 = bitmap_init::$3 + __bitmap_hscale -- vbuaa=vbuaa_plus_vbuz1 
    clc
    adc.z __bitmap_hscale
    // hdelta = hdeltas[(__bitmap_color_depth<<2)+__bitmap_hscale]
    // [1806] bitmap_init::$27 = bitmap_init::$4 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [1807] bitmap_init::hdelta#0 = hdeltas[bitmap_init::$27] -- vwuz1=pwuc1_derefidx_vbuaa 
    // This sets the right delta to skip a whole line based on the scale, depending on the color depth.
    tay
    lda hdeltas,y
    sta.z hdelta
    lda hdeltas+1,y
    sta.z hdelta+1
    // yoffs = __bitmap_address
    // [1808] bitmap_init::yoffs#0 = __bitmap_address -- vduz1=vduz2 
    // We start at the bitmap address; The plot_y contains the bitmap address embedded so we know where a line starts.
    lda.z __bitmap_address
    sta.z yoffs
    lda.z __bitmap_address+1
    sta.z yoffs+1
    lda.z __bitmap_address+2
    sta.z yoffs+2
    lda.z __bitmap_address+3
    sta.z yoffs+3
    // [1809] phi from bitmap_init::@14 to bitmap_init::@15 [phi:bitmap_init::@14->bitmap_init::@15]
    // [1809] phi bitmap_init::yoffs#2 = bitmap_init::yoffs#0 [phi:bitmap_init::@14->bitmap_init::@15#0] -- register_copy 
    // [1809] phi bitmap_init::y#2 = 0 [phi:bitmap_init::@14->bitmap_init::@15#1] -- vwuz1=vwuc1 
    lda #<0
    sta.z y
    sta.z y+1
    // [1809] phi from bitmap_init::@15 to bitmap_init::@15 [phi:bitmap_init::@15->bitmap_init::@15]
    // [1809] phi bitmap_init::yoffs#2 = bitmap_init::yoffs#1 [phi:bitmap_init::@15->bitmap_init::@15#0] -- register_copy 
    // [1809] phi bitmap_init::y#2 = bitmap_init::y#1 [phi:bitmap_init::@15->bitmap_init::@15#1] -- register_copy 
    // bitmap_init::@15
  __b15:
    // __bitmap_plot_y[y] = yoffs
    // [1810] bitmap_init::$28 = bitmap_init::y#2 << 2 -- vwuz1=vwuz2_rol_2 
    lda.z y
    asl
    sta.z __28
    lda.z y+1
    rol
    sta.z __28+1
    asl.z __28
    rol.z __28+1
    // [1811] bitmap_init::$41 = __bitmap_plot_y + bitmap_init::$28 -- pduz1=pduc1_plus_vwuz1 
    clc
    lda.z __41
    adc #<__bitmap_plot_y
    sta.z __41
    lda.z __41+1
    adc #>__bitmap_plot_y
    sta.z __41+1
    // [1812] *bitmap_init::$41 = bitmap_init::yoffs#2 -- _deref_pduz1=vduz2 
    ldy #0
    lda.z yoffs
    sta (__41),y
    iny
    lda.z yoffs+1
    sta (__41),y
    iny
    lda.z yoffs+2
    sta (__41),y
    iny
    lda.z yoffs+3
    sta (__41),y
    // yoffs = yoffs + hdelta
    // [1813] bitmap_init::yoffs#1 = bitmap_init::yoffs#2 + bitmap_init::hdelta#0 -- vduz1=vduz1_plus_vwuz2 
    lda.z yoffs
    clc
    adc.z hdelta
    sta.z yoffs
    lda.z yoffs+1
    adc.z hdelta+1
    sta.z yoffs+1
    lda.z yoffs+2
    adc #0
    sta.z yoffs+2
    lda.z yoffs+3
    adc #0
    sta.z yoffs+3
    // for(word y : 0..479)
    // [1814] bitmap_init::y#1 = ++ bitmap_init::y#2 -- vwuz1=_inc_vwuz1 
    inc.z y
    bne !+
    inc.z y+1
  !:
    // [1815] if(bitmap_init::y#1!=$1e0) goto bitmap_init::@15 -- vwuz1_neq_vwuc1_then_la1 
    lda.z y+1
    cmp #>$1e0
    bne __b15
    lda.z y
    cmp #<$1e0
    bne __b15
    // bitmap_init::@return
    // }
    // [1816] return 
    rts
}
  // bitmap_clear
// Clear all graphics on the bitmap
bitmap_clear: {
    .label vdelta = $ac
    .label hdelta = $4e
    .label count = $c0
    // vdelta = vdeltas[__bitmap_vscale]
    // [1817] bitmap_clear::$4 = __bitmap_vscale << 1 -- vbuaa=vbuz1_rol_1 
    lda.z __bitmap_vscale
    asl
    // [1818] bitmap_clear::vdelta#0 = vdeltas[bitmap_clear::$4] -- vwuz1=pwuc1_derefidx_vbuaa 
    tay
    lda vdeltas,y
    sta.z vdelta
    lda vdeltas+1,y
    sta.z vdelta+1
    // __bitmap_color_depth<<2
    // [1819] bitmap_clear::$0 = __bitmap_color_depth << 2 -- vbuaa=vbuz1_rol_2 
    lda.z __bitmap_color_depth
    asl
    asl
    // (__bitmap_color_depth<<2)+__bitmap_hscale
    // [1820] bitmap_clear::$1 = bitmap_clear::$0 + __bitmap_hscale -- vbuaa=vbuaa_plus_vbuz1 
    clc
    adc.z __bitmap_hscale
    // hdelta = hdeltas[(__bitmap_color_depth<<2)+__bitmap_hscale]
    // [1821] bitmap_clear::$5 = bitmap_clear::$1 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [1822] bitmap_clear::hdelta#0 = hdeltas[bitmap_clear::$5] -- vwuz1=pwuc1_derefidx_vbuaa 
    tay
    lda hdeltas,y
    sta.z hdelta
    lda hdeltas+1,y
    sta.z hdelta+1
    // mul16u(hdelta,vdelta)
    // [1823] mul16u::a#1 = bitmap_clear::hdelta#0
    // [1824] mul16u::b#0 = bitmap_clear::vdelta#0
    // [1825] call mul16u 
    jsr mul16u
    // [1826] mul16u::return#2 = mul16u::res#2
    // bitmap_clear::@1
    // count = mul16u(hdelta,vdelta)
    // [1827] bitmap_clear::count#0 = mul16u::return#2
    // memset_vram_address(__bitmap_address,0,count)
    // [1828] memset_vram_address::vdest_address#0 = __bitmap_address -- vduz1=vduz2 
    lda.z __bitmap_address
    sta.z memset_vram_address.vdest_address
    lda.z __bitmap_address+1
    sta.z memset_vram_address.vdest_address+1
    lda.z __bitmap_address+2
    sta.z memset_vram_address.vdest_address+2
    lda.z __bitmap_address+3
    sta.z memset_vram_address.vdest_address+3
    // [1829] memset_vram_address::num#0 = bitmap_clear::count#0
    // [1830] call memset_vram_address 
    jsr memset_vram_address
    // bitmap_clear::@return
    // }
    // [1831] return 
    rts
}
  // bitmap_line
// Draw a line on the bitmap
// bitmap_line(word zp($4e) x0, word zp($ac) x1, word zp($88) y0, word zp($8a) y1, byte register(X) c)
bitmap_line: {
    .label xd = $54
    .label yd = $92
    .label yd_1 = $57
    .label x0 = $4e
    .label x1 = $ac
    .label y0 = $88
    .label y1 = $8a
    // if(x0<x1)
    // [1833] if(bitmap_line::x0#12<bitmap_line::x1#12) goto bitmap_line::@1 -- vwuz1_lt_vwuz2_then_la1 
    lda.z x0+1
    cmp.z x1+1
    bcs !__b1+
    jmp __b1
  !__b1:
    bne !+
    lda.z x0
    cmp.z x1
    bcs !__b1+
    jmp __b1
  !__b1:
  !:
    // bitmap_line::@2
    // xd = x0-x1
    // [1834] bitmap_line::xd#2 = bitmap_line::x0#12 - bitmap_line::x1#12 -- vwuz1=vwuz2_minus_vwuz3 
    lda.z x0
    sec
    sbc.z x1
    sta.z xd
    lda.z x0+1
    sbc.z x1+1
    sta.z xd+1
    // if(y0<y1)
    // [1835] if(bitmap_line::y0#12<bitmap_line::y1#12) goto bitmap_line::@7 -- vwuz1_lt_vwuz2_then_la1 
    lda.z y0+1
    cmp.z y1+1
    bcc __b7
    bne !+
    lda.z y0
    cmp.z y1
    bcc __b7
  !:
    // bitmap_line::@3
    // yd = y0-y1
    // [1836] bitmap_line::yd#2 = bitmap_line::y0#12 - bitmap_line::y1#12 -- vwuz1=vwuz2_minus_vwuz3 
    lda.z y0
    sec
    sbc.z y1
    sta.z yd_1
    lda.z y0+1
    sbc.z y1+1
    sta.z yd_1+1
    // if(yd<xd)
    // [1837] if(bitmap_line::yd#2<bitmap_line::xd#2) goto bitmap_line::@8 -- vwuz1_lt_vwuz2_then_la1 
    cmp.z xd+1
    bcc __b8
    bne !+
    lda.z yd_1
    cmp.z xd
    bcc __b8
  !:
    // bitmap_line::@4
    // bitmap_line_ydxi(y1, x1, y0, yd, xd, c)
    // [1838] bitmap_line_ydxi::y#0 = bitmap_line::y1#12 -- vwuz1=vwuz2 
    lda.z y1
    sta.z bitmap_line_ydxi.y
    lda.z y1+1
    sta.z bitmap_line_ydxi.y+1
    // [1839] bitmap_line_ydxi::x#0 = bitmap_line::x1#12 -- vwuz1=vwuz2 
    lda.z x1
    sta.z bitmap_line_ydxi.x
    lda.z x1+1
    sta.z bitmap_line_ydxi.x+1
    // [1840] bitmap_line_ydxi::y1#0 = bitmap_line::y0#12
    // [1841] bitmap_line_ydxi::yd#0 = bitmap_line::yd#2
    // [1842] bitmap_line_ydxi::xd#0 = bitmap_line::xd#2
    // [1843] bitmap_line_ydxi::c#0 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_ydxi.c
    // [1844] call bitmap_line_ydxi 
    // [1998] phi from bitmap_line::@4 to bitmap_line_ydxi [phi:bitmap_line::@4->bitmap_line_ydxi]
    // [1998] phi bitmap_line_ydxi::y1#6 = bitmap_line_ydxi::y1#0 [phi:bitmap_line::@4->bitmap_line_ydxi#0] -- register_copy 
    // [1998] phi bitmap_line_ydxi::yd#5 = bitmap_line_ydxi::yd#0 [phi:bitmap_line::@4->bitmap_line_ydxi#1] -- register_copy 
    // [1998] phi bitmap_line_ydxi::c#3 = bitmap_line_ydxi::c#0 [phi:bitmap_line::@4->bitmap_line_ydxi#2] -- register_copy 
    // [1998] phi bitmap_line_ydxi::y#6 = bitmap_line_ydxi::y#0 [phi:bitmap_line::@4->bitmap_line_ydxi#3] -- register_copy 
    // [1998] phi bitmap_line_ydxi::x#5 = bitmap_line_ydxi::x#0 [phi:bitmap_line::@4->bitmap_line_ydxi#4] -- register_copy 
    // [1998] phi bitmap_line_ydxi::xd#2 = bitmap_line_ydxi::xd#0 [phi:bitmap_line::@4->bitmap_line_ydxi#5] -- register_copy 
    jsr bitmap_line_ydxi
    // bitmap_line::@return
    // }
    // [1845] return 
    rts
    // bitmap_line::@8
  __b8:
    // bitmap_line_xdyi(x1, y1, x0, xd, yd, c)
    // [1846] bitmap_line_xdyi::x#0 = bitmap_line::x1#12 -- vwuz1=vwuz2 
    lda.z x1
    sta.z bitmap_line_xdyi.x
    lda.z x1+1
    sta.z bitmap_line_xdyi.x+1
    // [1847] bitmap_line_xdyi::y#0 = bitmap_line::y1#12
    // [1848] bitmap_line_xdyi::x1#0 = bitmap_line::x0#12 -- vwuz1=vwuz2 
    lda.z x0
    sta.z bitmap_line_xdyi.x1
    lda.z x0+1
    sta.z bitmap_line_xdyi.x1+1
    // [1849] bitmap_line_xdyi::xd#0 = bitmap_line::xd#2 -- vwuz1=vwuz2 
    lda.z xd
    sta.z bitmap_line_xdyi.xd
    lda.z xd+1
    sta.z bitmap_line_xdyi.xd+1
    // [1850] bitmap_line_xdyi::yd#0 = bitmap_line::yd#2 -- vwuz1=vwuz2 
    lda.z yd_1
    sta.z bitmap_line_xdyi.yd
    lda.z yd_1+1
    sta.z bitmap_line_xdyi.yd+1
    // [1851] bitmap_line_xdyi::c#0 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_xdyi.c
    // [1852] call bitmap_line_xdyi 
    // [2014] phi from bitmap_line::@8 to bitmap_line_xdyi [phi:bitmap_line::@8->bitmap_line_xdyi]
    // [2014] phi bitmap_line_xdyi::x1#6 = bitmap_line_xdyi::x1#0 [phi:bitmap_line::@8->bitmap_line_xdyi#0] -- register_copy 
    // [2014] phi bitmap_line_xdyi::xd#5 = bitmap_line_xdyi::xd#0 [phi:bitmap_line::@8->bitmap_line_xdyi#1] -- register_copy 
    // [2014] phi bitmap_line_xdyi::c#3 = bitmap_line_xdyi::c#0 [phi:bitmap_line::@8->bitmap_line_xdyi#2] -- register_copy 
    // [2014] phi bitmap_line_xdyi::y#5 = bitmap_line_xdyi::y#0 [phi:bitmap_line::@8->bitmap_line_xdyi#3] -- register_copy 
    // [2014] phi bitmap_line_xdyi::x#6 = bitmap_line_xdyi::x#0 [phi:bitmap_line::@8->bitmap_line_xdyi#4] -- register_copy 
    // [2014] phi bitmap_line_xdyi::yd#2 = bitmap_line_xdyi::yd#0 [phi:bitmap_line::@8->bitmap_line_xdyi#5] -- register_copy 
    jsr bitmap_line_xdyi
    rts
    // bitmap_line::@7
  __b7:
    // yd = y1-y0
    // [1853] bitmap_line::yd#1 = bitmap_line::y1#12 - bitmap_line::y0#12 -- vwuz1=vwuz2_minus_vwuz3 
    lda.z y1
    sec
    sbc.z y0
    sta.z yd
    lda.z y1+1
    sbc.z y0+1
    sta.z yd+1
    // if(yd<xd)
    // [1854] if(bitmap_line::yd#1<bitmap_line::xd#2) goto bitmap_line::@9 -- vwuz1_lt_vwuz2_then_la1 
    cmp.z xd+1
    bcc __b9
    bne !+
    lda.z yd
    cmp.z xd
    bcc __b9
  !:
    // bitmap_line::@10
    // bitmap_line_ydxd(y0, x0, y1, yd, xd, c)
    // [1855] bitmap_line_ydxd::y#0 = bitmap_line::y0#12 -- vwuz1=vwuz2 
    lda.z y0
    sta.z bitmap_line_ydxd.y
    lda.z y0+1
    sta.z bitmap_line_ydxd.y+1
    // [1856] bitmap_line_ydxd::x#0 = bitmap_line::x0#12 -- vwuz1=vwuz2 
    lda.z x0
    sta.z bitmap_line_ydxd.x
    lda.z x0+1
    sta.z bitmap_line_ydxd.x+1
    // [1857] bitmap_line_ydxd::y1#0 = bitmap_line::y1#12 -- vwuz1=vwuz2 
    lda.z y1
    sta.z bitmap_line_ydxd.y1
    lda.z y1+1
    sta.z bitmap_line_ydxd.y1+1
    // [1858] bitmap_line_ydxd::yd#0 = bitmap_line::yd#1
    // [1859] bitmap_line_ydxd::xd#0 = bitmap_line::xd#2 -- vwuz1=vwuz2 
    lda.z xd
    sta.z bitmap_line_ydxd.xd
    lda.z xd+1
    sta.z bitmap_line_ydxd.xd+1
    // [1860] bitmap_line_ydxd::c#0 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_ydxd.c
    // [1861] call bitmap_line_ydxd 
    // [2030] phi from bitmap_line::@10 to bitmap_line_ydxd [phi:bitmap_line::@10->bitmap_line_ydxd]
    // [2030] phi bitmap_line_ydxd::y1#6 = bitmap_line_ydxd::y1#0 [phi:bitmap_line::@10->bitmap_line_ydxd#0] -- register_copy 
    // [2030] phi bitmap_line_ydxd::yd#5 = bitmap_line_ydxd::yd#0 [phi:bitmap_line::@10->bitmap_line_ydxd#1] -- register_copy 
    // [2030] phi bitmap_line_ydxd::c#3 = bitmap_line_ydxd::c#0 [phi:bitmap_line::@10->bitmap_line_ydxd#2] -- register_copy 
    // [2030] phi bitmap_line_ydxd::y#7 = bitmap_line_ydxd::y#0 [phi:bitmap_line::@10->bitmap_line_ydxd#3] -- register_copy 
    // [2030] phi bitmap_line_ydxd::x#5 = bitmap_line_ydxd::x#0 [phi:bitmap_line::@10->bitmap_line_ydxd#4] -- register_copy 
    // [2030] phi bitmap_line_ydxd::xd#2 = bitmap_line_ydxd::xd#0 [phi:bitmap_line::@10->bitmap_line_ydxd#5] -- register_copy 
    jsr bitmap_line_ydxd
    rts
    // bitmap_line::@9
  __b9:
    // bitmap_line_xdyd(x1, y1, x0, xd, yd, c)
    // [1862] bitmap_line_xdyd::x#0 = bitmap_line::x1#12 -- vwuz1=vwuz2 
    lda.z x1
    sta.z bitmap_line_xdyd.x
    lda.z x1+1
    sta.z bitmap_line_xdyd.x+1
    // [1863] bitmap_line_xdyd::y#0 = bitmap_line::y1#12 -- vwuz1=vwuz2 
    lda.z y1
    sta.z bitmap_line_xdyd.y
    lda.z y1+1
    sta.z bitmap_line_xdyd.y+1
    // [1864] bitmap_line_xdyd::x1#0 = bitmap_line::x0#12 -- vwuz1=vwuz2 
    lda.z x0
    sta.z bitmap_line_xdyd.x1
    lda.z x0+1
    sta.z bitmap_line_xdyd.x1+1
    // [1865] bitmap_line_xdyd::xd#0 = bitmap_line::xd#2 -- vwuz1=vwuz2 
    lda.z xd
    sta.z bitmap_line_xdyd.xd
    lda.z xd+1
    sta.z bitmap_line_xdyd.xd+1
    // [1866] bitmap_line_xdyd::yd#0 = bitmap_line::yd#1 -- vwuz1=vwuz2 
    lda.z yd
    sta.z bitmap_line_xdyd.yd
    lda.z yd+1
    sta.z bitmap_line_xdyd.yd+1
    // [1867] bitmap_line_xdyd::c#0 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_xdyd.c
    // [1868] call bitmap_line_xdyd 
    // [2046] phi from bitmap_line::@9 to bitmap_line_xdyd [phi:bitmap_line::@9->bitmap_line_xdyd]
    // [2046] phi bitmap_line_xdyd::x1#6 = bitmap_line_xdyd::x1#0 [phi:bitmap_line::@9->bitmap_line_xdyd#0] -- register_copy 
    // [2046] phi bitmap_line_xdyd::xd#5 = bitmap_line_xdyd::xd#0 [phi:bitmap_line::@9->bitmap_line_xdyd#1] -- register_copy 
    // [2046] phi bitmap_line_xdyd::c#3 = bitmap_line_xdyd::c#0 [phi:bitmap_line::@9->bitmap_line_xdyd#2] -- register_copy 
    // [2046] phi bitmap_line_xdyd::y#5 = bitmap_line_xdyd::y#0 [phi:bitmap_line::@9->bitmap_line_xdyd#3] -- register_copy 
    // [2046] phi bitmap_line_xdyd::x#6 = bitmap_line_xdyd::x#0 [phi:bitmap_line::@9->bitmap_line_xdyd#4] -- register_copy 
    // [2046] phi bitmap_line_xdyd::yd#2 = bitmap_line_xdyd::yd#0 [phi:bitmap_line::@9->bitmap_line_xdyd#5] -- register_copy 
    jsr bitmap_line_xdyd
    rts
    // bitmap_line::@1
  __b1:
    // xd = x1-x0
    // [1869] bitmap_line::xd#1 = bitmap_line::x1#12 - bitmap_line::x0#12 -- vwuz1=vwuz2_minus_vwuz3 
    lda.z x1
    sec
    sbc.z x0
    sta.z xd
    lda.z x1+1
    sbc.z x0+1
    sta.z xd+1
    // if(y0<y1)
    // [1870] if(bitmap_line::y0#12<bitmap_line::y1#12) goto bitmap_line::@11 -- vwuz1_lt_vwuz2_then_la1 
    lda.z y0+1
    cmp.z y1+1
    bcc __b11
    bne !+
    lda.z y0
    cmp.z y1
    bcc __b11
  !:
    // bitmap_line::@5
    // yd = y0-y1
    // [1871] bitmap_line::yd#10 = bitmap_line::y0#12 - bitmap_line::y1#12 -- vwuz1=vwuz2_minus_vwuz3 
    lda.z y0
    sec
    sbc.z y1
    sta.z yd
    lda.z y0+1
    sbc.z y1+1
    sta.z yd+1
    // if(yd<xd)
    // [1872] if(bitmap_line::yd#10<bitmap_line::xd#1) goto bitmap_line::@12 -- vwuz1_lt_vwuz2_then_la1 
    cmp.z xd+1
    bcc __b12
    bne !+
    lda.z yd
    cmp.z xd
    bcc __b12
  !:
    // bitmap_line::@6
    // bitmap_line_ydxd(y1, x1, y0, yd, xd, c)
    // [1873] bitmap_line_ydxd::y#1 = bitmap_line::y1#12 -- vwuz1=vwuz2 
    lda.z y1
    sta.z bitmap_line_ydxd.y
    lda.z y1+1
    sta.z bitmap_line_ydxd.y+1
    // [1874] bitmap_line_ydxd::x#1 = bitmap_line::x1#12 -- vwuz1=vwuz2 
    lda.z x1
    sta.z bitmap_line_ydxd.x
    lda.z x1+1
    sta.z bitmap_line_ydxd.x+1
    // [1875] bitmap_line_ydxd::y1#1 = bitmap_line::y0#12 -- vwuz1=vwuz2 
    lda.z y0
    sta.z bitmap_line_ydxd.y1
    lda.z y0+1
    sta.z bitmap_line_ydxd.y1+1
    // [1876] bitmap_line_ydxd::yd#1 = bitmap_line::yd#10
    // [1877] bitmap_line_ydxd::xd#1 = bitmap_line::xd#1 -- vwuz1=vwuz2 
    lda.z xd
    sta.z bitmap_line_ydxd.xd
    lda.z xd+1
    sta.z bitmap_line_ydxd.xd+1
    // [1878] bitmap_line_ydxd::c#1 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_ydxd.c
    // [1879] call bitmap_line_ydxd 
    // [2030] phi from bitmap_line::@6 to bitmap_line_ydxd [phi:bitmap_line::@6->bitmap_line_ydxd]
    // [2030] phi bitmap_line_ydxd::y1#6 = bitmap_line_ydxd::y1#1 [phi:bitmap_line::@6->bitmap_line_ydxd#0] -- register_copy 
    // [2030] phi bitmap_line_ydxd::yd#5 = bitmap_line_ydxd::yd#1 [phi:bitmap_line::@6->bitmap_line_ydxd#1] -- register_copy 
    // [2030] phi bitmap_line_ydxd::c#3 = bitmap_line_ydxd::c#1 [phi:bitmap_line::@6->bitmap_line_ydxd#2] -- register_copy 
    // [2030] phi bitmap_line_ydxd::y#7 = bitmap_line_ydxd::y#1 [phi:bitmap_line::@6->bitmap_line_ydxd#3] -- register_copy 
    // [2030] phi bitmap_line_ydxd::x#5 = bitmap_line_ydxd::x#1 [phi:bitmap_line::@6->bitmap_line_ydxd#4] -- register_copy 
    // [2030] phi bitmap_line_ydxd::xd#2 = bitmap_line_ydxd::xd#1 [phi:bitmap_line::@6->bitmap_line_ydxd#5] -- register_copy 
    jsr bitmap_line_ydxd
    rts
    // bitmap_line::@12
  __b12:
    // bitmap_line_xdyd(x0, y0, x1, xd, yd, c)
    // [1880] bitmap_line_xdyd::x#1 = bitmap_line::x0#12 -- vwuz1=vwuz2 
    lda.z x0
    sta.z bitmap_line_xdyd.x
    lda.z x0+1
    sta.z bitmap_line_xdyd.x+1
    // [1881] bitmap_line_xdyd::y#1 = bitmap_line::y0#12 -- vwuz1=vwuz2 
    lda.z y0
    sta.z bitmap_line_xdyd.y
    lda.z y0+1
    sta.z bitmap_line_xdyd.y+1
    // [1882] bitmap_line_xdyd::x1#1 = bitmap_line::x1#12 -- vwuz1=vwuz2 
    lda.z x1
    sta.z bitmap_line_xdyd.x1
    lda.z x1+1
    sta.z bitmap_line_xdyd.x1+1
    // [1883] bitmap_line_xdyd::xd#1 = bitmap_line::xd#1 -- vwuz1=vwuz2 
    lda.z xd
    sta.z bitmap_line_xdyd.xd
    lda.z xd+1
    sta.z bitmap_line_xdyd.xd+1
    // [1884] bitmap_line_xdyd::yd#1 = bitmap_line::yd#10 -- vwuz1=vwuz2 
    lda.z yd
    sta.z bitmap_line_xdyd.yd
    lda.z yd+1
    sta.z bitmap_line_xdyd.yd+1
    // [1885] bitmap_line_xdyd::c#1 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_xdyd.c
    // [1886] call bitmap_line_xdyd 
    // [2046] phi from bitmap_line::@12 to bitmap_line_xdyd [phi:bitmap_line::@12->bitmap_line_xdyd]
    // [2046] phi bitmap_line_xdyd::x1#6 = bitmap_line_xdyd::x1#1 [phi:bitmap_line::@12->bitmap_line_xdyd#0] -- register_copy 
    // [2046] phi bitmap_line_xdyd::xd#5 = bitmap_line_xdyd::xd#1 [phi:bitmap_line::@12->bitmap_line_xdyd#1] -- register_copy 
    // [2046] phi bitmap_line_xdyd::c#3 = bitmap_line_xdyd::c#1 [phi:bitmap_line::@12->bitmap_line_xdyd#2] -- register_copy 
    // [2046] phi bitmap_line_xdyd::y#5 = bitmap_line_xdyd::y#1 [phi:bitmap_line::@12->bitmap_line_xdyd#3] -- register_copy 
    // [2046] phi bitmap_line_xdyd::x#6 = bitmap_line_xdyd::x#1 [phi:bitmap_line::@12->bitmap_line_xdyd#4] -- register_copy 
    // [2046] phi bitmap_line_xdyd::yd#2 = bitmap_line_xdyd::yd#1 [phi:bitmap_line::@12->bitmap_line_xdyd#5] -- register_copy 
    jsr bitmap_line_xdyd
    rts
    // bitmap_line::@11
  __b11:
    // yd = y1-y0
    // [1887] bitmap_line::yd#11 = bitmap_line::y1#12 - bitmap_line::y0#12 -- vwuz1=vwuz2_minus_vwuz3 
    lda.z y1
    sec
    sbc.z y0
    sta.z yd_1
    lda.z y1+1
    sbc.z y0+1
    sta.z yd_1+1
    // if(yd<xd)
    // [1888] if(bitmap_line::yd#11<bitmap_line::xd#1) goto bitmap_line::@13 -- vwuz1_lt_vwuz2_then_la1 
    cmp.z xd+1
    bcc __b13
    bne !+
    lda.z yd_1
    cmp.z xd
    bcc __b13
  !:
    // bitmap_line::@14
    // bitmap_line_ydxi(y0, x0, y1, yd, xd, c)
    // [1889] bitmap_line_ydxi::y#1 = bitmap_line::y0#12 -- vwuz1=vwuz2 
    lda.z y0
    sta.z bitmap_line_ydxi.y
    lda.z y0+1
    sta.z bitmap_line_ydxi.y+1
    // [1890] bitmap_line_ydxi::x#1 = bitmap_line::x0#12
    // [1891] bitmap_line_ydxi::y1#1 = bitmap_line::y1#12 -- vwuz1=vwuz2 
    lda.z y1
    sta.z bitmap_line_ydxi.y1
    lda.z y1+1
    sta.z bitmap_line_ydxi.y1+1
    // [1892] bitmap_line_ydxi::yd#1 = bitmap_line::yd#11
    // [1893] bitmap_line_ydxi::xd#1 = bitmap_line::xd#1
    // [1894] bitmap_line_ydxi::c#1 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_ydxi.c
    // [1895] call bitmap_line_ydxi 
    // [1998] phi from bitmap_line::@14 to bitmap_line_ydxi [phi:bitmap_line::@14->bitmap_line_ydxi]
    // [1998] phi bitmap_line_ydxi::y1#6 = bitmap_line_ydxi::y1#1 [phi:bitmap_line::@14->bitmap_line_ydxi#0] -- register_copy 
    // [1998] phi bitmap_line_ydxi::yd#5 = bitmap_line_ydxi::yd#1 [phi:bitmap_line::@14->bitmap_line_ydxi#1] -- register_copy 
    // [1998] phi bitmap_line_ydxi::c#3 = bitmap_line_ydxi::c#1 [phi:bitmap_line::@14->bitmap_line_ydxi#2] -- register_copy 
    // [1998] phi bitmap_line_ydxi::y#6 = bitmap_line_ydxi::y#1 [phi:bitmap_line::@14->bitmap_line_ydxi#3] -- register_copy 
    // [1998] phi bitmap_line_ydxi::x#5 = bitmap_line_ydxi::x#1 [phi:bitmap_line::@14->bitmap_line_ydxi#4] -- register_copy 
    // [1998] phi bitmap_line_ydxi::xd#2 = bitmap_line_ydxi::xd#1 [phi:bitmap_line::@14->bitmap_line_ydxi#5] -- register_copy 
    jsr bitmap_line_ydxi
    rts
    // bitmap_line::@13
  __b13:
    // bitmap_line_xdyi(x0, y0, x1, xd, yd, c)
    // [1896] bitmap_line_xdyi::x#1 = bitmap_line::x0#12 -- vwuz1=vwuz2 
    lda.z x0
    sta.z bitmap_line_xdyi.x
    lda.z x0+1
    sta.z bitmap_line_xdyi.x+1
    // [1897] bitmap_line_xdyi::y#1 = bitmap_line::y0#12 -- vwuz1=vwuz2 
    lda.z y0
    sta.z bitmap_line_xdyi.y
    lda.z y0+1
    sta.z bitmap_line_xdyi.y+1
    // [1898] bitmap_line_xdyi::x1#1 = bitmap_line::x1#12
    // [1899] bitmap_line_xdyi::xd#1 = bitmap_line::xd#1 -- vwuz1=vwuz2 
    lda.z xd
    sta.z bitmap_line_xdyi.xd
    lda.z xd+1
    sta.z bitmap_line_xdyi.xd+1
    // [1900] bitmap_line_xdyi::yd#1 = bitmap_line::yd#11 -- vwuz1=vwuz2 
    lda.z yd_1
    sta.z bitmap_line_xdyi.yd
    lda.z yd_1+1
    sta.z bitmap_line_xdyi.yd+1
    // [1901] bitmap_line_xdyi::c#1 = bitmap_line::c#12 -- vbuz1=vbuxx 
    stx.z bitmap_line_xdyi.c
    // [1902] call bitmap_line_xdyi 
    // [2014] phi from bitmap_line::@13 to bitmap_line_xdyi [phi:bitmap_line::@13->bitmap_line_xdyi]
    // [2014] phi bitmap_line_xdyi::x1#6 = bitmap_line_xdyi::x1#1 [phi:bitmap_line::@13->bitmap_line_xdyi#0] -- register_copy 
    // [2014] phi bitmap_line_xdyi::xd#5 = bitmap_line_xdyi::xd#1 [phi:bitmap_line::@13->bitmap_line_xdyi#1] -- register_copy 
    // [2014] phi bitmap_line_xdyi::c#3 = bitmap_line_xdyi::c#1 [phi:bitmap_line::@13->bitmap_line_xdyi#2] -- register_copy 
    // [2014] phi bitmap_line_xdyi::y#5 = bitmap_line_xdyi::y#1 [phi:bitmap_line::@13->bitmap_line_xdyi#3] -- register_copy 
    // [2014] phi bitmap_line_xdyi::x#6 = bitmap_line_xdyi::x#1 [phi:bitmap_line::@13->bitmap_line_xdyi#4] -- register_copy 
    // [2014] phi bitmap_line_xdyi::yd#2 = bitmap_line_xdyi::yd#1 [phi:bitmap_line::@13->bitmap_line_xdyi#5] -- register_copy 
    jsr bitmap_line_xdyi
    rts
}
  // rand
// Returns a pseudo-random number in the range of 0 to RAND_MAX (65535)
// Uses an xorshift pseudorandom number generator that hits all different values
// Information https://en.wikipedia.org/wiki/Xorshift
// Source http://www.retroprogramming.com/2017/07/xorshift-pseudorandom-numbers-in-z80.html
rand: {
    .label __0 = $ae
    .label __1 = $b4
    .label __2 = $b6
    .label return = $8d
    // rand_state << 7
    // [1904] rand::$0 = rand_state#50 << 7 -- vwuz1=vwuz2_rol_7 
    lda.z rand_state_1+1
    lsr
    lda.z rand_state_1
    ror
    sta.z __0+1
    lda #0
    ror
    sta.z __0
    // rand_state ^= rand_state << 7
    // [1905] rand_state#0 = rand_state#50 ^ rand::$0 -- vwuz1=vwuz2_bxor_vwuz3 
    lda.z rand_state_1
    eor.z __0
    sta.z rand_state
    lda.z rand_state_1+1
    eor.z __0+1
    sta.z rand_state+1
    // rand_state >> 9
    // [1906] rand::$1 = rand_state#0 >> 9 -- vwuz1=vwuz2_ror_9 
    lsr
    sta.z __1
    lda #0
    sta.z __1+1
    // rand_state ^= rand_state >> 9
    // [1907] rand_state#1 = rand_state#0 ^ rand::$1 -- vwuz1=vwuz1_bxor_vwuz2 
    lda.z rand_state
    eor.z __1
    sta.z rand_state
    lda.z rand_state+1
    eor.z __1+1
    sta.z rand_state+1
    // rand_state << 8
    // [1908] rand::$2 = rand_state#1 << 8 -- vwuz1=vwuz2_rol_8 
    lda.z rand_state
    sta.z __2+1
    lda #0
    sta.z __2
    // rand_state ^= rand_state << 8
    // [1909] rand_state#2 = rand_state#1 ^ rand::$2 -- vwuz1=vwuz2_bxor_vwuz3 
    lda.z rand_state
    eor.z __2
    sta.z rand_state_1
    lda.z rand_state+1
    eor.z __2+1
    sta.z rand_state_1+1
    // return rand_state;
    // [1910] rand::return#0 = rand_state#2 -- vwuz1=vwuz2 
    lda.z rand_state_1
    sta.z return
    lda.z rand_state_1+1
    sta.z return+1
    // rand::@return
    // }
    // [1911] return 
    rts
}
  // modr16u
// Performs modulo on two 16 bit unsigned ints and an initial remainder
// Returns the remainder.
// The final remainder will be set into the global variable rem16u
// Implemented using simple binary division
// modr16u(word zp($8d) dividend, word zp($54) divisor, word zp($8a) rem)
modr16u: {
    .label rem = $8a
    .label dividend = $8d
    .label quotient = $57
    .label return = $8a
    .label return_1 = $4e
    .label return_2 = $ac
    .label return_3 = $88
    .label divisor = $54
    // [1913] phi from modr16u to modr16u::@1 [phi:modr16u->modr16u::@1]
    // [1913] phi modr16u::i#2 = 0 [phi:modr16u->modr16u::@1#0] -- vbuxx=vbuc1 
    ldx #0
    // [1913] phi modr16u::quotient#3 = 0 [phi:modr16u->modr16u::@1#1] -- vwuz1=vwuc1 
    txa
    sta.z quotient
    sta.z quotient+1
    // [1913] phi modr16u::dividend#25 = modr16u::dividend#27 [phi:modr16u->modr16u::@1#2] -- register_copy 
    // [1913] phi modr16u::rem#27 = 0 [phi:modr16u->modr16u::@1#3] -- vwuz1=vbuc1 
    sta.z rem
    sta.z rem+1
    // [1913] phi from modr16u::@3 to modr16u::@1 [phi:modr16u::@3->modr16u::@1]
    // [1913] phi modr16u::i#2 = modr16u::i#1 [phi:modr16u::@3->modr16u::@1#0] -- register_copy 
    // [1913] phi modr16u::quotient#3 = modr16u::quotient#7 [phi:modr16u::@3->modr16u::@1#1] -- register_copy 
    // [1913] phi modr16u::dividend#25 = modr16u::dividend#0 [phi:modr16u::@3->modr16u::@1#2] -- register_copy 
    // [1913] phi modr16u::rem#27 = modr16u::return#0 [phi:modr16u::@3->modr16u::@1#3] -- register_copy 
    // modr16u::@1
  __b1:
    // rem = rem << 1
    // [1914] modr16u::rem#0 = modr16u::rem#27 << 1 -- vwuz1=vwuz1_rol_1 
    asl.z rem
    rol.z rem+1
    // >dividend
    // [1915] modr16u::$1 = > modr16u::dividend#25 -- vbuaa=_hi_vwuz1 
    lda.z dividend+1
    // >dividend & $80
    // [1916] modr16u::$2 = modr16u::$1 & $80 -- vbuaa=vbuaa_band_vbuc1 
    and #$80
    // if( (>dividend & $80) != 0 )
    // [1917] if(modr16u::$2==0) goto modr16u::@2 -- vbuaa_eq_0_then_la1 
    cmp #0
    beq __b2
    // modr16u::@4
    // rem = rem | 1
    // [1918] modr16u::rem#1 = modr16u::rem#0 | 1 -- vwuz1=vwuz1_bor_vbuc1 
    lda #1
    ora.z rem
    sta.z rem
    // [1919] phi from modr16u::@1 modr16u::@4 to modr16u::@2 [phi:modr16u::@1/modr16u::@4->modr16u::@2]
    // [1919] phi modr16u::rem#28 = modr16u::rem#0 [phi:modr16u::@1/modr16u::@4->modr16u::@2#0] -- register_copy 
    // modr16u::@2
  __b2:
    // dividend = dividend << 1
    // [1920] modr16u::dividend#0 = modr16u::dividend#25 << 1 -- vwuz1=vwuz1_rol_1 
    asl.z dividend
    rol.z dividend+1
    // quotient = quotient << 1
    // [1921] modr16u::quotient#1 = modr16u::quotient#3 << 1 -- vwuz1=vwuz1_rol_1 
    asl.z quotient
    rol.z quotient+1
    // if(rem>=divisor)
    // [1922] if(modr16u::rem#28<modr16u::divisor#28) goto modr16u::@3 -- vwuz1_lt_vwuz2_then_la1 
    lda.z rem+1
    cmp.z divisor+1
    bcc __b3
    bne !+
    lda.z rem
    cmp.z divisor
    bcc __b3
  !:
    // modr16u::@5
    // quotient++;
    // [1923] modr16u::quotient#2 = ++ modr16u::quotient#1 -- vwuz1=_inc_vwuz1 
    inc.z quotient
    bne !+
    inc.z quotient+1
  !:
    // rem = rem - divisor
    // [1924] modr16u::rem#2 = modr16u::rem#28 - modr16u::divisor#28 -- vwuz1=vwuz1_minus_vwuz2 
    lda.z rem
    sec
    sbc.z divisor
    sta.z rem
    lda.z rem+1
    sbc.z divisor+1
    sta.z rem+1
    // [1925] phi from modr16u::@2 modr16u::@5 to modr16u::@3 [phi:modr16u::@2/modr16u::@5->modr16u::@3]
    // [1925] phi modr16u::quotient#7 = modr16u::quotient#1 [phi:modr16u::@2/modr16u::@5->modr16u::@3#0] -- register_copy 
    // [1925] phi modr16u::return#0 = modr16u::rem#28 [phi:modr16u::@2/modr16u::@5->modr16u::@3#1] -- register_copy 
    // modr16u::@3
  __b3:
    // for( char i : 0..15)
    // [1926] modr16u::i#1 = ++ modr16u::i#2 -- vbuxx=_inc_vbuxx 
    inx
    // [1927] if(modr16u::i#1!=$10) goto modr16u::@1 -- vbuxx_neq_vbuc1_then_la1 
    cpx #$10
    bne __b1
    // modr16u::@return
    // }
    // [1928] return 
    rts
}
  // vera_layer_set_config
// Set the configuration of the layer.
// - layer: Value of 0 or 1.
// - config: Specifies the modes which are specified using T256C / 'Bitmap Mode' / 'Color Depth'.
// vera_layer_set_config(byte register(A) layer, byte register(X) config)
vera_layer_set_config: {
    .label addr = $b2
    // addr = vera_layer_config[layer]
    // [1930] vera_layer_set_config::$0 = vera_layer_set_config::layer#2 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [1931] vera_layer_set_config::addr#0 = vera_layer_config[vera_layer_set_config::$0] -- pbuz1=qbuc1_derefidx_vbuaa 
    tay
    lda vera_layer_config,y
    sta.z addr
    lda vera_layer_config+1,y
    sta.z addr+1
    // *addr = config
    // [1932] *vera_layer_set_config::addr#0 = vera_layer_set_config::config#2 -- _deref_pbuz1=vbuxx 
    txa
    ldy #0
    sta (addr),y
    // vera_layer_set_config::@return
    // }
    // [1933] return 
    rts
}
  // vera_layer_set_tilebase
// Set the base of the tiles for the layer with which the conio will interact.
// - layer: Value of 0 or 1.
// - tilebase: Specifies the base address of the tile map.
//   Note that the register only specifies bits 16:11 of the address,
//   so the resulting address in the VERA VRAM is always aligned to a multiple of 2048 bytes!
// vera_layer_set_tilebase(byte register(A) layer, byte register(X) tilebase)
vera_layer_set_tilebase: {
    .label addr = $b2
    // addr = vera_layer_tilebase[layer]
    // [1935] vera_layer_set_tilebase::$0 = vera_layer_set_tilebase::layer#2 << 1 -- vbuaa=vbuaa_rol_1 
    asl
    // [1936] vera_layer_set_tilebase::addr#0 = vera_layer_tilebase[vera_layer_set_tilebase::$0] -- pbuz1=qbuc1_derefidx_vbuaa 
    tay
    lda vera_layer_tilebase,y
    sta.z addr
    lda vera_layer_tilebase+1,y
    sta.z addr+1
    // *addr = tilebase
    // [1937] *vera_layer_set_tilebase::addr#0 = vera_layer_set_tilebase::tilebase#2 -- _deref_pbuz1=vbuxx 
    txa
    ldy #0
    sta (addr),y
    // vera_layer_set_tilebase::@return
    // }
    // [1938] return 
    rts
}
  // vera_layer_get_color
// Get the text and back color for text output in 16 color mode.
// - layer: Value of 0 or 1.
// - return: an 8 bit value with bit 7:4 containing the back color and bit 3:0 containing the front color.
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// vera_layer_get_color(byte register(X) layer)
vera_layer_get_color: {
    .label addr = $b4
    // addr = vera_layer_config[layer]
    // [1940] vera_layer_get_color::$3 = vera_layer_get_color::layer#2 << 1 -- vbuaa=vbuxx_rol_1 
    txa
    asl
    // [1941] vera_layer_get_color::addr#0 = vera_layer_config[vera_layer_get_color::$3] -- pbuz1=qbuc1_derefidx_vbuaa 
    tay
    lda vera_layer_config,y
    sta.z addr
    lda vera_layer_config+1,y
    sta.z addr+1
    // *addr & VERA_LAYER_CONFIG_256C
    // [1942] vera_layer_get_color::$0 = *vera_layer_get_color::addr#0 & VERA_LAYER_CONFIG_256C -- vbuaa=_deref_pbuz1_band_vbuc1 
    lda #VERA_LAYER_CONFIG_256C
    ldy #0
    and (addr),y
    // if( *addr & VERA_LAYER_CONFIG_256C )
    // [1943] if(0!=vera_layer_get_color::$0) goto vera_layer_get_color::@1 -- 0_neq_vbuaa_then_la1 
    cmp #0
    bne __b1
    // vera_layer_get_color::@2
    // vera_layer_backcolor[layer] << 4
    // [1944] vera_layer_get_color::$1 = vera_layer_backcolor[vera_layer_get_color::layer#2] << 4 -- vbuaa=pbuc1_derefidx_vbuxx_rol_4 
    lda vera_layer_backcolor,x
    asl
    asl
    asl
    asl
    // return ((vera_layer_backcolor[layer] << 4) | vera_layer_textcolor[layer]);
    // [1945] vera_layer_get_color::return#1 = vera_layer_get_color::$1 | vera_layer_textcolor[vera_layer_get_color::layer#2] -- vbuaa=vbuaa_bor_pbuc1_derefidx_vbuxx 
    ora vera_layer_textcolor,x
    // [1946] phi from vera_layer_get_color::@1 vera_layer_get_color::@2 to vera_layer_get_color::@return [phi:vera_layer_get_color::@1/vera_layer_get_color::@2->vera_layer_get_color::@return]
    // [1946] phi vera_layer_get_color::return#2 = vera_layer_get_color::return#0 [phi:vera_layer_get_color::@1/vera_layer_get_color::@2->vera_layer_get_color::@return#0] -- register_copy 
    // vera_layer_get_color::@return
    // }
    // [1947] return 
    rts
    // vera_layer_get_color::@1
  __b1:
    // return (vera_layer_textcolor[layer]);
    // [1948] vera_layer_get_color::return#0 = vera_layer_textcolor[vera_layer_get_color::layer#2] -- vbuaa=pbuc1_derefidx_vbuxx 
    lda vera_layer_textcolor,x
    rts
}
  // cputln
// Print a newline
cputln: {
    .label temp = $b6
    // temp = conio_line_text[conio_screen_layer]
    // [1949] cputln::$2 = conio_screen_layer << 1 -- vbuaa=vbuz1_rol_1 
    lda.z conio_screen_layer
    asl
    // [1950] cputln::temp#0 = conio_line_text[cputln::$2] -- vwuz1=pwuc1_derefidx_vbuaa 
    // TODO: This needs to be optimized! other variations don't compile because of sections not available!
    tay
    lda conio_line_text,y
    sta.z temp
    lda conio_line_text+1,y
    sta.z temp+1
    // temp += conio_rowskip
    // [1951] cputln::temp#1 = cputln::temp#0 + conio_rowskip -- vwuz1=vwuz1_plus_vwuz2 
    lda.z temp
    clc
    adc.z conio_rowskip
    sta.z temp
    lda.z temp+1
    adc.z conio_rowskip+1
    sta.z temp+1
    // conio_line_text[conio_screen_layer] = temp
    // [1952] cputln::$3 = conio_screen_layer << 1 -- vbuaa=vbuz1_rol_1 
    lda.z conio_screen_layer
    asl
    // [1953] conio_line_text[cputln::$3] = cputln::temp#1 -- pwuc1_derefidx_vbuaa=vwuz1 
    tay
    lda.z temp
    sta conio_line_text,y
    lda.z temp+1
    sta conio_line_text+1,y
    // conio_cursor_x[conio_screen_layer] = 0
    // [1954] conio_cursor_x[conio_screen_layer] = 0 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #0
    ldy.z conio_screen_layer
    sta conio_cursor_x,y
    // conio_cursor_y[conio_screen_layer]++;
    // [1955] conio_cursor_y[conio_screen_layer] = ++ conio_cursor_y[conio_screen_layer] -- pbuc1_derefidx_vbuz1=_inc_pbuc1_derefidx_vbuz1 
    ldx.z conio_screen_layer
    inc conio_cursor_y,x
    // cscroll()
    // [1956] call cscroll 
    jsr cscroll
    // cputln::@return
    // }
    // [1957] return 
    rts
}
  // vera_display_get_hscale
vera_display_get_hscale: {
    .const scale = 0
    // [1959] phi from vera_display_get_hscale to vera_display_get_hscale::@1 [phi:vera_display_get_hscale->vera_display_get_hscale::@1]
    // [1959] phi vera_display_get_hscale::s#2 = 1 [phi:vera_display_get_hscale->vera_display_get_hscale::@1#0] -- vbuxx=vbuc1 
    ldx #1
    // [1959] phi from vera_display_get_hscale::@2 to vera_display_get_hscale::@1 [phi:vera_display_get_hscale::@2->vera_display_get_hscale::@1]
    // [1959] phi vera_display_get_hscale::s#2 = vera_display_get_hscale::s#1 [phi:vera_display_get_hscale::@2->vera_display_get_hscale::@1#0] -- register_copy 
    // vera_display_get_hscale::@1
  __b1:
    // if(*VERA_DC_HSCALE==hscale[s])
    // [1960] if(*VERA_DC_HSCALE!=vera_display_get_hscale::hscale[vera_display_get_hscale::s#2]) goto vera_display_get_hscale::@2 -- _deref_pbuc1_neq_pbuc2_derefidx_vbuxx_then_la1 
    lda hscale,x
    cmp VERA_DC_HSCALE
    bne __b2
    // [1963] phi from vera_display_get_hscale::@1 to vera_display_get_hscale::@3 [phi:vera_display_get_hscale::@1->vera_display_get_hscale::@3]
    // [1963] phi vera_display_get_hscale::return#0 = vera_display_get_hscale::s#2 [phi:vera_display_get_hscale::@1->vera_display_get_hscale::@3#0] -- register_copy 
    rts
    // vera_display_get_hscale::@2
  __b2:
    // for(byte s:1..3)
    // [1961] vera_display_get_hscale::s#1 = ++ vera_display_get_hscale::s#2 -- vbuxx=_inc_vbuxx 
    inx
    // [1962] if(vera_display_get_hscale::s#1!=4) goto vera_display_get_hscale::@1 -- vbuxx_neq_vbuc1_then_la1 
    cpx #4
    bne __b1
    // [1963] phi from vera_display_get_hscale::@2 to vera_display_get_hscale::@3 [phi:vera_display_get_hscale::@2->vera_display_get_hscale::@3]
    // [1963] phi vera_display_get_hscale::return#0 = vera_display_get_hscale::scale#0 [phi:vera_display_get_hscale::@2->vera_display_get_hscale::@3#0] -- vbuxx=vbuc1 
    ldx #scale
    // vera_display_get_hscale::@3
    // vera_display_get_hscale::@return
    // }
    // [1964] return 
    rts
  .segment Data
    hscale: .byte 0, $80, $40, $20
}
.segment Code
  // vera_display_get_vscale
vera_display_get_vscale: {
    .const scale = 0
    // [1966] phi from vera_display_get_vscale to vera_display_get_vscale::@1 [phi:vera_display_get_vscale->vera_display_get_vscale::@1]
    // [1966] phi vera_display_get_vscale::s#2 = 1 [phi:vera_display_get_vscale->vera_display_get_vscale::@1#0] -- vbuxx=vbuc1 
    ldx #1
    // [1966] phi from vera_display_get_vscale::@2 to vera_display_get_vscale::@1 [phi:vera_display_get_vscale::@2->vera_display_get_vscale::@1]
    // [1966] phi vera_display_get_vscale::s#2 = vera_display_get_vscale::s#1 [phi:vera_display_get_vscale::@2->vera_display_get_vscale::@1#0] -- register_copy 
    // vera_display_get_vscale::@1
  __b1:
    // if(*VERA_DC_VSCALE==vscale[s])
    // [1967] if(*VERA_DC_VSCALE!=vera_display_get_vscale::vscale[vera_display_get_vscale::s#2]) goto vera_display_get_vscale::@2 -- _deref_pbuc1_neq_pbuc2_derefidx_vbuxx_then_la1 
    lda vscale,x
    cmp VERA_DC_VSCALE
    bne __b2
    // [1970] phi from vera_display_get_vscale::@1 to vera_display_get_vscale::@3 [phi:vera_display_get_vscale::@1->vera_display_get_vscale::@3]
    // [1970] phi vera_display_get_vscale::return#0 = vera_display_get_vscale::s#2 [phi:vera_display_get_vscale::@1->vera_display_get_vscale::@3#0] -- register_copy 
    rts
    // vera_display_get_vscale::@2
  __b2:
    // for(byte s:1..3)
    // [1968] vera_display_get_vscale::s#1 = ++ vera_display_get_vscale::s#2 -- vbuxx=_inc_vbuxx 
    inx
    // [1969] if(vera_display_get_vscale::s#1!=4) goto vera_display_get_vscale::@1 -- vbuxx_neq_vbuc1_then_la1 
    cpx #4
    bne __b1
    // [1970] phi from vera_display_get_vscale::@2 to vera_display_get_vscale::@3 [phi:vera_display_get_vscale::@2->vera_display_get_vscale::@3]
    // [1970] phi vera_display_get_vscale::return#0 = vera_display_get_vscale::scale#0 [phi:vera_display_get_vscale::@2->vera_display_get_vscale::@3#0] -- vbuxx=vbuc1 
    ldx #scale
    // vera_display_get_vscale::@3
    // vera_display_get_vscale::@return
    // }
    // [1971] return 
    rts
  .segment Data
    vscale: .byte 0, $80, $40, $20
}
.segment Code
  // mul16u
// Perform binary multiplication of two unsigned 16-bit unsigned ints into a 32-bit unsigned long
// mul16u(word zp($4e) a, word zp($ac) b)
mul16u: {
    .label mb = $50
    .label a = $4e
    .label res = $c0
    .label b = $ac
    .label return = $c0
    // mb = b
    // [1972] mul16u::mb#0 = (dword)mul16u::b#0 -- vduz1=_dword_vwuz2 
    lda.z b
    sta.z mb
    lda.z b+1
    sta.z mb+1
    lda #0
    sta.z mb+2
    sta.z mb+3
    // [1973] phi from mul16u to mul16u::@1 [phi:mul16u->mul16u::@1]
    // [1973] phi mul16u::mb#2 = mul16u::mb#0 [phi:mul16u->mul16u::@1#0] -- register_copy 
    // [1973] phi mul16u::res#2 = 0 [phi:mul16u->mul16u::@1#1] -- vduz1=vduc1 
    sta.z res
    sta.z res+1
    lda #<0>>$10
    sta.z res+2
    lda #>0>>$10
    sta.z res+3
    // [1973] phi mul16u::a#2 = mul16u::a#1 [phi:mul16u->mul16u::@1#2] -- register_copy 
    // mul16u::@1
  __b1:
    // while(a!=0)
    // [1974] if(mul16u::a#2!=0) goto mul16u::@2 -- vwuz1_neq_0_then_la1 
    lda.z a
    ora.z a+1
    bne __b2
    // mul16u::@return
    // }
    // [1975] return 
    rts
    // mul16u::@2
  __b2:
    // a&1
    // [1976] mul16u::$1 = mul16u::a#2 & 1 -- vbuaa=vwuz1_band_vbuc1 
    lda #1
    and.z a
    // if( (a&1) != 0)
    // [1977] if(mul16u::$1==0) goto mul16u::@3 -- vbuaa_eq_0_then_la1 
    cmp #0
    beq __b3
    // mul16u::@4
    // res = res + mb
    // [1978] mul16u::res#1 = mul16u::res#2 + mul16u::mb#2 -- vduz1=vduz1_plus_vduz2 
    lda.z res
    clc
    adc.z mb
    sta.z res
    lda.z res+1
    adc.z mb+1
    sta.z res+1
    lda.z res+2
    adc.z mb+2
    sta.z res+2
    lda.z res+3
    adc.z mb+3
    sta.z res+3
    // [1979] phi from mul16u::@2 mul16u::@4 to mul16u::@3 [phi:mul16u::@2/mul16u::@4->mul16u::@3]
    // [1979] phi mul16u::res#6 = mul16u::res#2 [phi:mul16u::@2/mul16u::@4->mul16u::@3#0] -- register_copy 
    // mul16u::@3
  __b3:
    // a = a>>1
    // [1980] mul16u::a#0 = mul16u::a#2 >> 1 -- vwuz1=vwuz1_ror_1 
    lsr.z a+1
    ror.z a
    // mb = mb<<1
    // [1981] mul16u::mb#1 = mul16u::mb#2 << 1 -- vduz1=vduz1_rol_1 
    asl.z mb
    rol.z mb+1
    rol.z mb+2
    rol.z mb+3
    // [1973] phi from mul16u::@3 to mul16u::@1 [phi:mul16u::@3->mul16u::@1]
    // [1973] phi mul16u::mb#2 = mul16u::mb#1 [phi:mul16u::@3->mul16u::@1#0] -- register_copy 
    // [1973] phi mul16u::res#2 = mul16u::res#6 [phi:mul16u::@3->mul16u::@1#1] -- register_copy 
    // [1973] phi mul16u::a#2 = mul16u::a#0 [phi:mul16u::@3->mul16u::@1#2] -- register_copy 
    jmp __b1
}
  // memset_vram_address
// Set block of dword memory to a value in VRAM.
// Sets num bytes to a value to the memory block pointed to by destination in VRAM.
// - vbank: Which 64K VRAM bank to put data into (0/1)
// - vdest: The destination address in VRAM
// - data: The value to set the vram with.
// - num: The number of bytes to copy
// memset_vram_address(dword zp($c4) vdest_address, dword zp($c0) num)
memset_vram_address: {
    .const data = 0
    .label __0 = $b8
    .label __2 = $ba
    .label __4 = $bc
    .label i = $50
    .label vdest_address = $c4
    .label num = $c0
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [1982] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // <vdest_address
    // [1983] memset_vram_address::$0 = < memset_vram_address::vdest_address#0 -- vwuz1=_lo_vduz2 
    lda.z vdest_address
    sta.z __0
    lda.z vdest_address+1
    sta.z __0+1
    // <(<vdest_address)
    // [1984] memset_vram_address::$1 = < memset_vram_address::$0 -- vbuaa=_lo_vwuz1 
    lda.z __0
    // *VERA_ADDRX_L = <(<vdest_address)
    // [1985] *VERA_ADDRX_L = memset_vram_address::$1 -- _deref_pbuc1=vbuaa 
    // Set address
    sta VERA_ADDRX_L
    // <vdest_address
    // [1986] memset_vram_address::$2 = < memset_vram_address::vdest_address#0 -- vwuz1=_lo_vduz2 
    lda.z vdest_address
    sta.z __2
    lda.z vdest_address+1
    sta.z __2+1
    // >(<vdest_address)
    // [1987] memset_vram_address::$3 = > memset_vram_address::$2 -- vbuaa=_hi_vwuz1 
    // *VERA_ADDRX_M = >(<vdest_address)
    // [1988] *VERA_ADDRX_M = memset_vram_address::$3 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // >vdest_address
    // [1989] memset_vram_address::$4 = > memset_vram_address::vdest_address#0 -- vwuz1=_hi_vduz2 
    lda.z vdest_address+2
    sta.z __4
    lda.z vdest_address+3
    sta.z __4+1
    // <(>vdest_address)
    // [1990] memset_vram_address::$5 = < memset_vram_address::$4 -- vbuaa=_lo_vwuz1 
    lda.z __4
    // *VERA_ADDRX_H = <(>vdest_address)
    // [1991] *VERA_ADDRX_H = memset_vram_address::$5 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // *VERA_ADDRX_H |= VERA_INC_1
    // [1992] *VERA_ADDRX_H = *VERA_ADDRX_H | VERA_INC_1 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
    lda #VERA_INC_1
    ora VERA_ADDRX_H
    sta VERA_ADDRX_H
    // [1993] phi from memset_vram_address to memset_vram_address::@1 [phi:memset_vram_address->memset_vram_address::@1]
    // [1993] phi memset_vram_address::i#2 = 0 [phi:memset_vram_address->memset_vram_address::@1#0] -- vduz1=vduc1 
    lda #<0
    sta.z i
    sta.z i+1
    lda #<0>>$10
    sta.z i+2
    lda #>0>>$10
    sta.z i+3
  // Transfer the data
    // memset_vram_address::@1
  __b1:
    // for(dword i = 0; i<num; i++)
    // [1994] if(memset_vram_address::i#2<memset_vram_address::num#0) goto memset_vram_address::@2 -- vduz1_lt_vduz2_then_la1 
    lda.z i+3
    cmp.z num+3
    bcc __b2
    bne !+
    lda.z i+2
    cmp.z num+2
    bcc __b2
    bne !+
    lda.z i+1
    cmp.z num+1
    bcc __b2
    bne !+
    lda.z i
    cmp.z num
    bcc __b2
  !:
    // memset_vram_address::@return
    // }
    // [1995] return 
    rts
    // memset_vram_address::@2
  __b2:
    // *VERA_DATA0 = data
    // [1996] *VERA_DATA0 = memset_vram_address::data#0 -- _deref_pbuc1=vbuc2 
    lda #data
    sta VERA_DATA0
    // for(dword i = 0; i<num; i++)
    // [1997] memset_vram_address::i#1 = ++ memset_vram_address::i#2 -- vduz1=_inc_vduz1 
    inc.z i
    bne !+
    inc.z i+1
    bne !+
    inc.z i+2
    bne !+
    inc.z i+3
  !:
    // [1993] phi from memset_vram_address::@2 to memset_vram_address::@1 [phi:memset_vram_address::@2->memset_vram_address::@1]
    // [1993] phi memset_vram_address::i#2 = memset_vram_address::i#1 [phi:memset_vram_address::@2->memset_vram_address::@1#0] -- register_copy 
    jmp __b1
}
  // bitmap_line_ydxi
// bitmap_line_ydxi(word zp($ae) y, word zp($4e) x, word zp($88) y1, word zp($57) yd, word zp($54) xd, byte zp($56) c)
bitmap_line_ydxi: {
    .label __6 = $b8
    .label y = $ae
    .label x = $4e
    .label y1 = $88
    .label yd = $57
    .label xd = $54
    .label c = $56
    .label e = $b4
    // e = xd>>1
    // [1999] bitmap_line_ydxi::e#0 = bitmap_line_ydxi::xd#2 >> 1 -- vwuz1=vwuz2_ror_1 
    lda.z xd+1
    lsr
    sta.z e+1
    lda.z xd
    ror
    sta.z e
    // [2000] phi from bitmap_line_ydxi bitmap_line_ydxi::@2 to bitmap_line_ydxi::@1 [phi:bitmap_line_ydxi/bitmap_line_ydxi::@2->bitmap_line_ydxi::@1]
    // [2000] phi bitmap_line_ydxi::e#3 = bitmap_line_ydxi::e#0 [phi:bitmap_line_ydxi/bitmap_line_ydxi::@2->bitmap_line_ydxi::@1#0] -- register_copy 
    // [2000] phi bitmap_line_ydxi::y#3 = bitmap_line_ydxi::y#6 [phi:bitmap_line_ydxi/bitmap_line_ydxi::@2->bitmap_line_ydxi::@1#1] -- register_copy 
    // [2000] phi bitmap_line_ydxi::x#3 = bitmap_line_ydxi::x#5 [phi:bitmap_line_ydxi/bitmap_line_ydxi::@2->bitmap_line_ydxi::@1#2] -- register_copy 
    // bitmap_line_ydxi::@1
  __b1:
    // bitmap_plot(x,y,c)
    // [2001] bitmap_plot::x#2 = bitmap_line_ydxi::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_plot.x
    lda.z x+1
    sta.z bitmap_plot.x+1
    // [2002] bitmap_plot::y#2 = bitmap_line_ydxi::y#3 -- vwuz1=vwuz2 
    lda.z y
    sta.z bitmap_plot.y
    lda.z y+1
    sta.z bitmap_plot.y+1
    // [2003] bitmap_plot::c#3 = bitmap_line_ydxi::c#3 -- vbuxx=vbuz1 
    ldx.z c
    // [2004] call bitmap_plot 
    // [2071] phi from bitmap_line_ydxi::@1 to bitmap_plot [phi:bitmap_line_ydxi::@1->bitmap_plot]
    // [2071] phi bitmap_plot::c#5 = bitmap_plot::c#3 [phi:bitmap_line_ydxi::@1->bitmap_plot#0] -- register_copy 
    // [2071] phi bitmap_plot::y#4 = bitmap_plot::y#2 [phi:bitmap_line_ydxi::@1->bitmap_plot#1] -- register_copy 
    // [2071] phi bitmap_plot::x#4 = bitmap_plot::x#2 [phi:bitmap_line_ydxi::@1->bitmap_plot#2] -- register_copy 
    jsr bitmap_plot
    // bitmap_line_ydxi::@4
    // y++;
    // [2005] bitmap_line_ydxi::y#2 = ++ bitmap_line_ydxi::y#3 -- vwuz1=_inc_vwuz1 
    inc.z y
    bne !+
    inc.z y+1
  !:
    // e = e+xd
    // [2006] bitmap_line_ydxi::e#1 = bitmap_line_ydxi::e#3 + bitmap_line_ydxi::xd#2 -- vwuz1=vwuz1_plus_vwuz2 
    lda.z e
    clc
    adc.z xd
    sta.z e
    lda.z e+1
    adc.z xd+1
    sta.z e+1
    // if(yd<e)
    // [2007] if(bitmap_line_ydxi::yd#5>=bitmap_line_ydxi::e#1) goto bitmap_line_ydxi::@2 -- vwuz1_ge_vwuz2_then_la1 
    cmp.z yd+1
    bne !+
    lda.z e
    cmp.z yd
    beq __b2
  !:
    bcc __b2
    // bitmap_line_ydxi::@3
    // x++;
    // [2008] bitmap_line_ydxi::x#2 = ++ bitmap_line_ydxi::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // e = e - yd
    // [2009] bitmap_line_ydxi::e#2 = bitmap_line_ydxi::e#1 - bitmap_line_ydxi::yd#5 -- vwuz1=vwuz1_minus_vwuz2 
    lda.z e
    sec
    sbc.z yd
    sta.z e
    lda.z e+1
    sbc.z yd+1
    sta.z e+1
    // [2010] phi from bitmap_line_ydxi::@3 bitmap_line_ydxi::@4 to bitmap_line_ydxi::@2 [phi:bitmap_line_ydxi::@3/bitmap_line_ydxi::@4->bitmap_line_ydxi::@2]
    // [2010] phi bitmap_line_ydxi::e#6 = bitmap_line_ydxi::e#2 [phi:bitmap_line_ydxi::@3/bitmap_line_ydxi::@4->bitmap_line_ydxi::@2#0] -- register_copy 
    // [2010] phi bitmap_line_ydxi::x#6 = bitmap_line_ydxi::x#2 [phi:bitmap_line_ydxi::@3/bitmap_line_ydxi::@4->bitmap_line_ydxi::@2#1] -- register_copy 
    // bitmap_line_ydxi::@2
  __b2:
    // y1+1
    // [2011] bitmap_line_ydxi::$6 = bitmap_line_ydxi::y1#6 + 1 -- vwuz1=vwuz2_plus_1 
    clc
    lda.z y1
    adc #1
    sta.z __6
    lda.z y1+1
    adc #0
    sta.z __6+1
    // while (y!=(y1+1))
    // [2012] if(bitmap_line_ydxi::y#2!=bitmap_line_ydxi::$6) goto bitmap_line_ydxi::@1 -- vwuz1_neq_vwuz2_then_la1 
    lda.z y+1
    cmp.z __6+1
    bne __b1
    lda.z y
    cmp.z __6
    bne __b1
    // bitmap_line_ydxi::@return
    // }
    // [2013] return 
    rts
}
  // bitmap_line_xdyi
// bitmap_line_xdyi(word zp($bc) x, word zp($8a) y, word zp($ac) x1, word zp($b8) xd, word zp($b6) yd, byte zp($59) c)
bitmap_line_xdyi: {
    .label __6 = $ba
    .label x = $bc
    .label y = $8a
    .label x1 = $ac
    .label xd = $b8
    .label yd = $b6
    .label c = $59
    .label e = $d2
    // e = yd>>1
    // [2015] bitmap_line_xdyi::e#0 = bitmap_line_xdyi::yd#2 >> 1 -- vwuz1=vwuz2_ror_1 
    lda.z yd+1
    lsr
    sta.z e+1
    lda.z yd
    ror
    sta.z e
    // [2016] phi from bitmap_line_xdyi bitmap_line_xdyi::@2 to bitmap_line_xdyi::@1 [phi:bitmap_line_xdyi/bitmap_line_xdyi::@2->bitmap_line_xdyi::@1]
    // [2016] phi bitmap_line_xdyi::e#3 = bitmap_line_xdyi::e#0 [phi:bitmap_line_xdyi/bitmap_line_xdyi::@2->bitmap_line_xdyi::@1#0] -- register_copy 
    // [2016] phi bitmap_line_xdyi::y#3 = bitmap_line_xdyi::y#5 [phi:bitmap_line_xdyi/bitmap_line_xdyi::@2->bitmap_line_xdyi::@1#1] -- register_copy 
    // [2016] phi bitmap_line_xdyi::x#3 = bitmap_line_xdyi::x#6 [phi:bitmap_line_xdyi/bitmap_line_xdyi::@2->bitmap_line_xdyi::@1#2] -- register_copy 
    // bitmap_line_xdyi::@1
  __b1:
    // bitmap_plot(x,y,c)
    // [2017] bitmap_plot::x#0 = bitmap_line_xdyi::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_plot.x
    lda.z x+1
    sta.z bitmap_plot.x+1
    // [2018] bitmap_plot::y#0 = bitmap_line_xdyi::y#3 -- vwuz1=vwuz2 
    lda.z y
    sta.z bitmap_plot.y
    lda.z y+1
    sta.z bitmap_plot.y+1
    // [2019] bitmap_plot::c#1 = bitmap_line_xdyi::c#3 -- vbuxx=vbuz1 
    ldx.z c
    // [2020] call bitmap_plot 
    // [2071] phi from bitmap_line_xdyi::@1 to bitmap_plot [phi:bitmap_line_xdyi::@1->bitmap_plot]
    // [2071] phi bitmap_plot::c#5 = bitmap_plot::c#1 [phi:bitmap_line_xdyi::@1->bitmap_plot#0] -- register_copy 
    // [2071] phi bitmap_plot::y#4 = bitmap_plot::y#0 [phi:bitmap_line_xdyi::@1->bitmap_plot#1] -- register_copy 
    // [2071] phi bitmap_plot::x#4 = bitmap_plot::x#0 [phi:bitmap_line_xdyi::@1->bitmap_plot#2] -- register_copy 
    jsr bitmap_plot
    // bitmap_line_xdyi::@4
    // x++;
    // [2021] bitmap_line_xdyi::x#2 = ++ bitmap_line_xdyi::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // e = e+yd
    // [2022] bitmap_line_xdyi::e#1 = bitmap_line_xdyi::e#3 + bitmap_line_xdyi::yd#2 -- vwuz1=vwuz1_plus_vwuz2 
    lda.z e
    clc
    adc.z yd
    sta.z e
    lda.z e+1
    adc.z yd+1
    sta.z e+1
    // if(xd<e)
    // [2023] if(bitmap_line_xdyi::xd#5>=bitmap_line_xdyi::e#1) goto bitmap_line_xdyi::@2 -- vwuz1_ge_vwuz2_then_la1 
    cmp.z xd+1
    bne !+
    lda.z e
    cmp.z xd
    beq __b2
  !:
    bcc __b2
    // bitmap_line_xdyi::@3
    // y++;
    // [2024] bitmap_line_xdyi::y#2 = ++ bitmap_line_xdyi::y#3 -- vwuz1=_inc_vwuz1 
    inc.z y
    bne !+
    inc.z y+1
  !:
    // e = e - xd
    // [2025] bitmap_line_xdyi::e#2 = bitmap_line_xdyi::e#1 - bitmap_line_xdyi::xd#5 -- vwuz1=vwuz1_minus_vwuz2 
    lda.z e
    sec
    sbc.z xd
    sta.z e
    lda.z e+1
    sbc.z xd+1
    sta.z e+1
    // [2026] phi from bitmap_line_xdyi::@3 bitmap_line_xdyi::@4 to bitmap_line_xdyi::@2 [phi:bitmap_line_xdyi::@3/bitmap_line_xdyi::@4->bitmap_line_xdyi::@2]
    // [2026] phi bitmap_line_xdyi::e#6 = bitmap_line_xdyi::e#2 [phi:bitmap_line_xdyi::@3/bitmap_line_xdyi::@4->bitmap_line_xdyi::@2#0] -- register_copy 
    // [2026] phi bitmap_line_xdyi::y#6 = bitmap_line_xdyi::y#2 [phi:bitmap_line_xdyi::@3/bitmap_line_xdyi::@4->bitmap_line_xdyi::@2#1] -- register_copy 
    // bitmap_line_xdyi::@2
  __b2:
    // x1+1
    // [2027] bitmap_line_xdyi::$6 = bitmap_line_xdyi::x1#6 + 1 -- vwuz1=vwuz2_plus_1 
    clc
    lda.z x1
    adc #1
    sta.z __6
    lda.z x1+1
    adc #0
    sta.z __6+1
    // while (x!=(x1+1))
    // [2028] if(bitmap_line_xdyi::x#2!=bitmap_line_xdyi::$6) goto bitmap_line_xdyi::@1 -- vwuz1_neq_vwuz2_then_la1 
    lda.z x+1
    cmp.z __6+1
    bne __b1
    lda.z x
    cmp.z __6
    bne __b1
    // bitmap_line_xdyi::@return
    // }
    // [2029] return 
    rts
}
  // bitmap_line_ydxd
// bitmap_line_ydxd(word zp($98) y, word zp($96) x, word zp($94) y1, word zp($92) yd, word zp($ba) xd, byte zp($5a) c)
bitmap_line_ydxd: {
    .label __6 = $bc
    .label y = $98
    .label x = $96
    .label y1 = $94
    .label yd = $92
    .label xd = $ba
    .label c = $5a
    .label e = $9a
    // e = xd>>1
    // [2031] bitmap_line_ydxd::e#0 = bitmap_line_ydxd::xd#2 >> 1 -- vwuz1=vwuz2_ror_1 
    lda.z xd+1
    lsr
    sta.z e+1
    lda.z xd
    ror
    sta.z e
    // [2032] phi from bitmap_line_ydxd bitmap_line_ydxd::@2 to bitmap_line_ydxd::@1 [phi:bitmap_line_ydxd/bitmap_line_ydxd::@2->bitmap_line_ydxd::@1]
    // [2032] phi bitmap_line_ydxd::e#3 = bitmap_line_ydxd::e#0 [phi:bitmap_line_ydxd/bitmap_line_ydxd::@2->bitmap_line_ydxd::@1#0] -- register_copy 
    // [2032] phi bitmap_line_ydxd::y#2 = bitmap_line_ydxd::y#7 [phi:bitmap_line_ydxd/bitmap_line_ydxd::@2->bitmap_line_ydxd::@1#1] -- register_copy 
    // [2032] phi bitmap_line_ydxd::x#3 = bitmap_line_ydxd::x#5 [phi:bitmap_line_ydxd/bitmap_line_ydxd::@2->bitmap_line_ydxd::@1#2] -- register_copy 
    // bitmap_line_ydxd::@1
  __b1:
    // bitmap_plot(x,y,c)
    // [2033] bitmap_plot::x#3 = bitmap_line_ydxd::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_plot.x
    lda.z x+1
    sta.z bitmap_plot.x+1
    // [2034] bitmap_plot::y#3 = bitmap_line_ydxd::y#2 -- vwuz1=vwuz2 
    lda.z y
    sta.z bitmap_plot.y
    lda.z y+1
    sta.z bitmap_plot.y+1
    // [2035] bitmap_plot::c#4 = bitmap_line_ydxd::c#3 -- vbuxx=vbuz1 
    ldx.z c
    // [2036] call bitmap_plot 
    // [2071] phi from bitmap_line_ydxd::@1 to bitmap_plot [phi:bitmap_line_ydxd::@1->bitmap_plot]
    // [2071] phi bitmap_plot::c#5 = bitmap_plot::c#4 [phi:bitmap_line_ydxd::@1->bitmap_plot#0] -- register_copy 
    // [2071] phi bitmap_plot::y#4 = bitmap_plot::y#3 [phi:bitmap_line_ydxd::@1->bitmap_plot#1] -- register_copy 
    // [2071] phi bitmap_plot::x#4 = bitmap_plot::x#3 [phi:bitmap_line_ydxd::@1->bitmap_plot#2] -- register_copy 
    jsr bitmap_plot
    // bitmap_line_ydxd::@4
    // y = y++;
    // [2037] bitmap_line_ydxd::y#3 = ++ bitmap_line_ydxd::y#2 -- vwuz1=_inc_vwuz1 
    inc.z y
    bne !+
    inc.z y+1
  !:
    // e = e+xd
    // [2038] bitmap_line_ydxd::e#1 = bitmap_line_ydxd::e#3 + bitmap_line_ydxd::xd#2 -- vwuz1=vwuz1_plus_vwuz2 
    lda.z e
    clc
    adc.z xd
    sta.z e
    lda.z e+1
    adc.z xd+1
    sta.z e+1
    // if(yd<e)
    // [2039] if(bitmap_line_ydxd::yd#5>=bitmap_line_ydxd::e#1) goto bitmap_line_ydxd::@2 -- vwuz1_ge_vwuz2_then_la1 
    cmp.z yd+1
    bne !+
    lda.z e
    cmp.z yd
    beq __b2
  !:
    bcc __b2
    // bitmap_line_ydxd::@3
    // x--;
    // [2040] bitmap_line_ydxd::x#2 = -- bitmap_line_ydxd::x#3 -- vwuz1=_dec_vwuz1 
    lda.z x
    bne !+
    dec.z x+1
  !:
    dec.z x
    // e = e - yd
    // [2041] bitmap_line_ydxd::e#2 = bitmap_line_ydxd::e#1 - bitmap_line_ydxd::yd#5 -- vwuz1=vwuz1_minus_vwuz2 
    lda.z e
    sec
    sbc.z yd
    sta.z e
    lda.z e+1
    sbc.z yd+1
    sta.z e+1
    // [2042] phi from bitmap_line_ydxd::@3 bitmap_line_ydxd::@4 to bitmap_line_ydxd::@2 [phi:bitmap_line_ydxd::@3/bitmap_line_ydxd::@4->bitmap_line_ydxd::@2]
    // [2042] phi bitmap_line_ydxd::e#6 = bitmap_line_ydxd::e#2 [phi:bitmap_line_ydxd::@3/bitmap_line_ydxd::@4->bitmap_line_ydxd::@2#0] -- register_copy 
    // [2042] phi bitmap_line_ydxd::x#6 = bitmap_line_ydxd::x#2 [phi:bitmap_line_ydxd::@3/bitmap_line_ydxd::@4->bitmap_line_ydxd::@2#1] -- register_copy 
    // bitmap_line_ydxd::@2
  __b2:
    // y1+1
    // [2043] bitmap_line_ydxd::$6 = bitmap_line_ydxd::y1#6 + 1 -- vwuz1=vwuz2_plus_1 
    clc
    lda.z y1
    adc #1
    sta.z __6
    lda.z y1+1
    adc #0
    sta.z __6+1
    // while (y!=(y1+1))
    // [2044] if(bitmap_line_ydxd::y#3!=bitmap_line_ydxd::$6) goto bitmap_line_ydxd::@1 -- vwuz1_neq_vwuz2_then_la1 
    lda.z y+1
    cmp.z __6+1
    bne __b1
    lda.z y
    cmp.z __6
    bne __b1
    // bitmap_line_ydxd::@return
    // }
    // [2045] return 
    rts
}
  // bitmap_line_xdyd
// bitmap_line_xdyd(word zp($a2) x, word zp($a4) y, word zp($a0) x1, word zp($9e) xd, word zp($9c) yd, byte zp($5b) c)
bitmap_line_xdyd: {
    .label __6 = $d2
    .label x = $a2
    .label y = $a4
    .label x1 = $a0
    .label xd = $9e
    .label yd = $9c
    .label c = $5b
    .label e = $a6
    // e = yd>>1
    // [2047] bitmap_line_xdyd::e#0 = bitmap_line_xdyd::yd#2 >> 1 -- vwuz1=vwuz2_ror_1 
    lda.z yd+1
    lsr
    sta.z e+1
    lda.z yd
    ror
    sta.z e
    // [2048] phi from bitmap_line_xdyd bitmap_line_xdyd::@2 to bitmap_line_xdyd::@1 [phi:bitmap_line_xdyd/bitmap_line_xdyd::@2->bitmap_line_xdyd::@1]
    // [2048] phi bitmap_line_xdyd::e#3 = bitmap_line_xdyd::e#0 [phi:bitmap_line_xdyd/bitmap_line_xdyd::@2->bitmap_line_xdyd::@1#0] -- register_copy 
    // [2048] phi bitmap_line_xdyd::y#3 = bitmap_line_xdyd::y#5 [phi:bitmap_line_xdyd/bitmap_line_xdyd::@2->bitmap_line_xdyd::@1#1] -- register_copy 
    // [2048] phi bitmap_line_xdyd::x#3 = bitmap_line_xdyd::x#6 [phi:bitmap_line_xdyd/bitmap_line_xdyd::@2->bitmap_line_xdyd::@1#2] -- register_copy 
    // bitmap_line_xdyd::@1
  __b1:
    // bitmap_plot(x,y,c)
    // [2049] bitmap_plot::x#1 = bitmap_line_xdyd::x#3 -- vwuz1=vwuz2 
    lda.z x
    sta.z bitmap_plot.x
    lda.z x+1
    sta.z bitmap_plot.x+1
    // [2050] bitmap_plot::y#1 = bitmap_line_xdyd::y#3 -- vwuz1=vwuz2 
    lda.z y
    sta.z bitmap_plot.y
    lda.z y+1
    sta.z bitmap_plot.y+1
    // [2051] bitmap_plot::c#2 = bitmap_line_xdyd::c#3 -- vbuxx=vbuz1 
    ldx.z c
    // [2052] call bitmap_plot 
    // [2071] phi from bitmap_line_xdyd::@1 to bitmap_plot [phi:bitmap_line_xdyd::@1->bitmap_plot]
    // [2071] phi bitmap_plot::c#5 = bitmap_plot::c#2 [phi:bitmap_line_xdyd::@1->bitmap_plot#0] -- register_copy 
    // [2071] phi bitmap_plot::y#4 = bitmap_plot::y#1 [phi:bitmap_line_xdyd::@1->bitmap_plot#1] -- register_copy 
    // [2071] phi bitmap_plot::x#4 = bitmap_plot::x#1 [phi:bitmap_line_xdyd::@1->bitmap_plot#2] -- register_copy 
    jsr bitmap_plot
    // bitmap_line_xdyd::@4
    // x++;
    // [2053] bitmap_line_xdyd::x#2 = ++ bitmap_line_xdyd::x#3 -- vwuz1=_inc_vwuz1 
    inc.z x
    bne !+
    inc.z x+1
  !:
    // e = e+yd
    // [2054] bitmap_line_xdyd::e#1 = bitmap_line_xdyd::e#3 + bitmap_line_xdyd::yd#2 -- vwuz1=vwuz1_plus_vwuz2 
    lda.z e
    clc
    adc.z yd
    sta.z e
    lda.z e+1
    adc.z yd+1
    sta.z e+1
    // if(xd<e)
    // [2055] if(bitmap_line_xdyd::xd#5>=bitmap_line_xdyd::e#1) goto bitmap_line_xdyd::@2 -- vwuz1_ge_vwuz2_then_la1 
    cmp.z xd+1
    bne !+
    lda.z e
    cmp.z xd
    beq __b2
  !:
    bcc __b2
    // bitmap_line_xdyd::@3
    // y--;
    // [2056] bitmap_line_xdyd::y#2 = -- bitmap_line_xdyd::y#3 -- vwuz1=_dec_vwuz1 
    lda.z y
    bne !+
    dec.z y+1
  !:
    dec.z y
    // e = e - xd
    // [2057] bitmap_line_xdyd::e#2 = bitmap_line_xdyd::e#1 - bitmap_line_xdyd::xd#5 -- vwuz1=vwuz1_minus_vwuz2 
    lda.z e
    sec
    sbc.z xd
    sta.z e
    lda.z e+1
    sbc.z xd+1
    sta.z e+1
    // [2058] phi from bitmap_line_xdyd::@3 bitmap_line_xdyd::@4 to bitmap_line_xdyd::@2 [phi:bitmap_line_xdyd::@3/bitmap_line_xdyd::@4->bitmap_line_xdyd::@2]
    // [2058] phi bitmap_line_xdyd::e#6 = bitmap_line_xdyd::e#2 [phi:bitmap_line_xdyd::@3/bitmap_line_xdyd::@4->bitmap_line_xdyd::@2#0] -- register_copy 
    // [2058] phi bitmap_line_xdyd::y#6 = bitmap_line_xdyd::y#2 [phi:bitmap_line_xdyd::@3/bitmap_line_xdyd::@4->bitmap_line_xdyd::@2#1] -- register_copy 
    // bitmap_line_xdyd::@2
  __b2:
    // x1+1
    // [2059] bitmap_line_xdyd::$6 = bitmap_line_xdyd::x1#6 + 1 -- vwuz1=vwuz2_plus_1 
    clc
    lda.z x1
    adc #1
    sta.z __6
    lda.z x1+1
    adc #0
    sta.z __6+1
    // while (x!=(x1+1))
    // [2060] if(bitmap_line_xdyd::x#2!=bitmap_line_xdyd::$6) goto bitmap_line_xdyd::@1 -- vwuz1_neq_vwuz2_then_la1 
    lda.z x+1
    cmp.z __6+1
    bne __b1
    lda.z x
    cmp.z __6
    bne __b1
    // bitmap_line_xdyd::@return
    // }
    // [2061] return 
    rts
}
  // cscroll
// Scroll the entire screen if the cursor is beyond the last line
cscroll: {
    // if(conio_cursor_y[conio_screen_layer]>=CONIO_HEIGHT)
    // [2062] if(conio_cursor_y[conio_screen_layer]<conio_screen_height) goto cscroll::@return -- pbuc1_derefidx_vbuz1_lt_vbuz2_then_la1 
    ldy.z conio_screen_layer
    lda conio_cursor_y,y
    cmp.z conio_screen_height
    bcc __b3
    // cscroll::@1
    // if(conio_scroll_enable[conio_screen_layer])
    // [2063] if(0!=conio_scroll_enable[conio_screen_layer]) goto cscroll::@4 -- 0_neq_pbuc1_derefidx_vbuz1_then_la1 
    lda conio_scroll_enable,y
    cmp #0
    bne __b4
    // cscroll::@2
    // if(conio_cursor_y[conio_screen_layer]>=conio_height)
    // [2064] if(conio_cursor_y[conio_screen_layer]<conio_height) goto cscroll::@return -- pbuc1_derefidx_vbuz1_lt_vwuz2_then_la1 
    lda conio_cursor_y,y
    ldy.z conio_height+1
    bne __b3
    cmp.z conio_height
    // [2065] phi from cscroll::@2 to cscroll::@3 [phi:cscroll::@2->cscroll::@3]
    // cscroll::@3
  __b3:
    // cscroll::@return
    // }
    // [2066] return 
    rts
    // [2067] phi from cscroll::@1 to cscroll::@4 [phi:cscroll::@1->cscroll::@4]
    // cscroll::@4
  __b4:
    // insertup()
    // [2068] call insertup 
    jsr insertup
    // cscroll::@5
    // gotoxy( 0, CONIO_HEIGHT-1)
    // [2069] gotoxy::y#2 = conio_screen_height - 1 -- vbuxx=vbuz1_minus_1 
    ldx.z conio_screen_height
    dex
    // [2070] call gotoxy 
    // [222] phi from cscroll::@5 to gotoxy [phi:cscroll::@5->gotoxy]
    // [222] phi gotoxy::y#35 = gotoxy::y#2 [phi:cscroll::@5->gotoxy#0] -- register_copy 
    jsr gotoxy
    rts
}
  // bitmap_plot
// bitmap_plot(word zp($a8) x, word zp($aa) y, byte register(X) c)
bitmap_plot: {
    .label __9 = $be
    .label __10 = $aa
    .label vera_vram_address01___0 = $ca
    .label vera_vram_address01___2 = $cc
    .label vera_vram_address01___4 = $ce
    .label plot_x = $c0
    .label plot_y = $c4
    .label vera_vram_address01_bankaddr = $c0
    .label x = $a8
    .label y = $aa
    .label __12 = $be
    .label __13 = $aa
    .label __14 = $c8
    .label __15 = $a8
    // plot_x = __bitmap_plot_x[x]
    // [2072] bitmap_plot::$9 = bitmap_plot::x#4 << 1 -- vwuz1=vwuz2_rol_1 
    lda.z x
    asl
    sta.z __9
    lda.z x+1
    rol
    sta.z __9+1
    // [2073] bitmap_plot::$12 = __bitmap_plot_x + bitmap_plot::$9 -- pwuz1=pwuc1_plus_vwuz1 
    clc
    lda.z __12
    adc #<__bitmap_plot_x
    sta.z __12
    lda.z __12+1
    adc #>__bitmap_plot_x
    sta.z __12+1
    // [2074] bitmap_plot::plot_x#0 = (dword)*bitmap_plot::$12 -- vduz1=_dword__deref_pwuz2 
    // Needs unsigned int arrays arranged as two underlying char arrays to allow char* plotter_x = plot_x[x]; - and eventually - char* plotter = plot_x[x] + plot_y[y];
    ldy #0
    sty.z plot_x+2
    sty.z plot_x+3
    lda (__12),y
    sta.z plot_x
    iny
    lda (__12),y
    sta.z plot_x+1
    // plot_y = __bitmap_plot_y[y]
    // [2075] bitmap_plot::$10 = bitmap_plot::y#4 << 2 -- vwuz1=vwuz1_rol_2 
    asl.z __10
    rol.z __10+1
    asl.z __10
    rol.z __10+1
    // [2076] bitmap_plot::$13 = __bitmap_plot_y + bitmap_plot::$10 -- pduz1=pduc1_plus_vwuz1 
    clc
    lda.z __13
    adc #<__bitmap_plot_y
    sta.z __13
    lda.z __13+1
    adc #>__bitmap_plot_y
    sta.z __13+1
    // [2077] bitmap_plot::plot_y#0 = *bitmap_plot::$13 -- vduz1=_deref_pduz2 
    ldy #0
    lda (__13),y
    sta.z plot_y
    iny
    lda (__13),y
    sta.z plot_y+1
    iny
    lda (__13),y
    sta.z plot_y+2
    iny
    lda (__13),y
    sta.z plot_y+3
    // plotter = plot_x+plot_y
    // [2078] bitmap_plot::vera_vram_address01_bankaddr#0 = bitmap_plot::plot_x#0 + bitmap_plot::plot_y#0 -- vduz1=vduz1_plus_vduz2 
    lda.z vera_vram_address01_bankaddr
    clc
    adc.z plot_y
    sta.z vera_vram_address01_bankaddr
    lda.z vera_vram_address01_bankaddr+1
    adc.z plot_y+1
    sta.z vera_vram_address01_bankaddr+1
    lda.z vera_vram_address01_bankaddr+2
    adc.z plot_y+2
    sta.z vera_vram_address01_bankaddr+2
    lda.z vera_vram_address01_bankaddr+3
    adc.z plot_y+3
    sta.z vera_vram_address01_bankaddr+3
    // bitshift = __bitmap_plot_bitshift[x]
    // [2079] bitmap_plot::$14 = __bitmap_plot_bitshift + bitmap_plot::x#4 -- pbuz1=pbuc1_plus_vwuz2 
    clc
    lda.z x
    adc #<__bitmap_plot_bitshift
    sta.z __14
    lda.z x+1
    adc #>__bitmap_plot_bitshift
    sta.z __14+1
    // [2080] bitmap_plot::bitshift#0 = *bitmap_plot::$14 -- vbuaa=_deref_pbuz1 
    ldy #0
    lda (__14),y
    // bitshift?c<<(bitshift):c
    // [2081] if(0!=bitmap_plot::bitshift#0) goto bitmap_plot::@1 -- 0_neq_vbuaa_then_la1 
    cmp #0
    bne __b1
    // [2083] phi from bitmap_plot bitmap_plot::@1 to bitmap_plot::@2 [phi:bitmap_plot/bitmap_plot::@1->bitmap_plot::@2]
    // [2083] phi bitmap_plot::c#0 = bitmap_plot::c#5 [phi:bitmap_plot/bitmap_plot::@1->bitmap_plot::@2#0] -- register_copy 
    jmp __b2
    // bitmap_plot::@1
  __b1:
    // [2082] bitmap_plot::$3 = bitmap_plot::c#5 << bitmap_plot::bitshift#0 -- vbuxx=vbuxx_rol_vbuaa 
    tay
    txa
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    tax
    // bitmap_plot::@2
  __b2:
    // bitmap_plot::vera_vram_address01
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [2084] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // <bankaddr
    // [2085] bitmap_plot::vera_vram_address01_$0 = < bitmap_plot::vera_vram_address01_bankaddr#0 -- vwuz1=_lo_vduz2 
    lda.z vera_vram_address01_bankaddr
    sta.z vera_vram_address01___0
    lda.z vera_vram_address01_bankaddr+1
    sta.z vera_vram_address01___0+1
    // <(<bankaddr)
    // [2086] bitmap_plot::vera_vram_address01_$1 = < bitmap_plot::vera_vram_address01_$0 -- vbuaa=_lo_vwuz1 
    lda.z vera_vram_address01___0
    // *VERA_ADDRX_L = <(<bankaddr)
    // [2087] *VERA_ADDRX_L = bitmap_plot::vera_vram_address01_$1 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_L
    // <bankaddr
    // [2088] bitmap_plot::vera_vram_address01_$2 = < bitmap_plot::vera_vram_address01_bankaddr#0 -- vwuz1=_lo_vduz2 
    lda.z vera_vram_address01_bankaddr
    sta.z vera_vram_address01___2
    lda.z vera_vram_address01_bankaddr+1
    sta.z vera_vram_address01___2+1
    // >(<bankaddr)
    // [2089] bitmap_plot::vera_vram_address01_$3 = > bitmap_plot::vera_vram_address01_$2 -- vbuaa=_hi_vwuz1 
    // *VERA_ADDRX_M = >(<bankaddr)
    // [2090] *VERA_ADDRX_M = bitmap_plot::vera_vram_address01_$3 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // >bankaddr
    // [2091] bitmap_plot::vera_vram_address01_$4 = > bitmap_plot::vera_vram_address01_bankaddr#0 -- vwuz1=_hi_vduz2 
    lda.z vera_vram_address01_bankaddr+2
    sta.z vera_vram_address01___4
    lda.z vera_vram_address01_bankaddr+3
    sta.z vera_vram_address01___4+1
    // <(>bankaddr) | incr
    // [2092] bitmap_plot::vera_vram_address01_$6 = < bitmap_plot::vera_vram_address01_$4 -- vbuaa=_lo_vwuz1 
    lda.z vera_vram_address01___4
    // *VERA_ADDRX_H = <(>bankaddr) | incr
    // [2093] *VERA_ADDRX_H = bitmap_plot::vera_vram_address01_$6 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_H
    // bitmap_plot::@3
    // ~__bitmap_plot_bitmask[x]
    // [2094] bitmap_plot::$15 = __bitmap_plot_bitmask + bitmap_plot::x#4 -- pbuz1=pbuc1_plus_vwuz1 
    clc
    lda.z __15
    adc #<__bitmap_plot_bitmask
    sta.z __15
    lda.z __15+1
    adc #>__bitmap_plot_bitmask
    sta.z __15+1
    // [2095] bitmap_plot::$6 = ~ *bitmap_plot::$15 -- vbuaa=_bnot__deref_pbuz1 
    ldy #0
    lda (__15),y
    eor #$ff
    // *VERA_DATA0 & ~__bitmap_plot_bitmask[x]
    // [2096] bitmap_plot::$7 = *VERA_DATA0 & bitmap_plot::$6 -- vbuaa=_deref_pbuc1_band_vbuaa 
    and VERA_DATA0
    // (*VERA_DATA0 & ~__bitmap_plot_bitmask[x]) | c
    // [2097] bitmap_plot::$8 = bitmap_plot::$7 | bitmap_plot::c#0 -- vbuaa=vbuaa_bor_vbuxx 
    stx.z $ff
    ora.z $ff
    // *VERA_DATA0 = (*VERA_DATA0 & ~__bitmap_plot_bitmask[x]) | c
    // [2098] *VERA_DATA0 = bitmap_plot::$8 -- _deref_pbuc1=vbuaa 
    sta VERA_DATA0
    // bitmap_plot::@return
    // }
    // [2099] return 
    rts
}
  // insertup
// Insert a new line, and scroll the upper part of the screen up.
insertup: {
    .label cy = $d0
    .label width = $d1
    .label line = $96
    .label start = $96
    // cy = conio_cursor_y[conio_screen_layer]
    // [2100] insertup::cy#0 = conio_cursor_y[conio_screen_layer] -- vbuz1=pbuc1_derefidx_vbuz2 
    ldy.z conio_screen_layer
    lda conio_cursor_y,y
    sta.z cy
    // width = CONIO_WIDTH * 2
    // [2101] insertup::width#0 = conio_screen_width << 1 -- vbuz1=vbuz2_rol_1 
    lda.z conio_screen_width
    asl
    sta.z width
    // [2102] phi from insertup to insertup::@1 [phi:insertup->insertup::@1]
    // [2102] phi insertup::i#2 = 1 [phi:insertup->insertup::@1#0] -- vbuxx=vbuc1 
    ldx #1
    // insertup::@1
  __b1:
    // for(unsigned byte i=1; i<=cy; i++)
    // [2103] if(insertup::i#2<=insertup::cy#0) goto insertup::@2 -- vbuxx_le_vbuz1_then_la1 
    lda.z cy
    stx.z $ff
    cmp.z $ff
    bcs __b2
    // [2104] phi from insertup::@1 to insertup::@3 [phi:insertup::@1->insertup::@3]
    // insertup::@3
    // clearline()
    // [2105] call clearline 
    jsr clearline
    // insertup::@return
    // }
    // [2106] return 
    rts
    // insertup::@2
  __b2:
    // i-1
    // [2107] insertup::$3 = insertup::i#2 - 1 -- vbuaa=vbuxx_minus_1 
    txa
    sec
    sbc #1
    // line = (i-1) << conio_rowshift
    // [2108] insertup::line#0 = insertup::$3 << conio_rowshift -- vwuz1=vbuaa_rol_vbuz2 
    ldy.z conio_rowshift
    sta.z line
    lda #0
    sta.z line+1
    cpy #0
    beq !e+
  !:
    asl.z line
    rol.z line+1
    dey
    bne !-
  !e:
    // start = CONIO_SCREEN_TEXT + line
    // [2109] insertup::start#0 = (byte*)CONIO_SCREEN_TEXT#138 + insertup::line#0 -- pbuz1=pbuz2_plus_vwuz1 
    lda.z start
    clc
    adc.z CONIO_SCREEN_TEXT
    sta.z start
    lda.z start+1
    adc.z CONIO_SCREEN_TEXT+1
    sta.z start+1
    // start+conio_rowskip
    // [2110] memcpy_in_vram::src#0 = insertup::start#0 + conio_rowskip -- pbuz1=pbuz2_plus_vwuz3 
    lda.z start
    clc
    adc.z conio_rowskip
    sta.z memcpy_in_vram.src
    lda.z start+1
    adc.z conio_rowskip+1
    sta.z memcpy_in_vram.src+1
    // memcpy_in_vram(0, start, VERA_INC_1,  0, start+conio_rowskip, VERA_INC_1, width)
    // [2111] memcpy_in_vram::dest#0 = (void*)insertup::start#0
    // [2112] memcpy_in_vram::num#0 = insertup::width#0 -- vwuz1=vbuz2 
    lda.z width
    sta.z memcpy_in_vram.num
    lda #0
    sta.z memcpy_in_vram.num+1
    // [2113] memcpy_in_vram::src#17 = (void*)memcpy_in_vram::src#0
    // memcpy_in_vram(0, start, VERA_INC_1,  0, start+conio_rowskip, VERA_INC_1, width)
    // [2114] call memcpy_in_vram 
    // [1635] phi from insertup::@2 to memcpy_in_vram [phi:insertup::@2->memcpy_in_vram]
    // [1635] phi memcpy_in_vram::num#17 = memcpy_in_vram::num#0 [phi:insertup::@2->memcpy_in_vram#0] -- register_copy 
    // [1635] phi memcpy_in_vram::dest_bank#16 = 0 [phi:insertup::@2->memcpy_in_vram#1] -- vbuz1=vbuc1 
    sta.z memcpy_in_vram.dest_bank
    // [1635] phi memcpy_in_vram::dest#16 = memcpy_in_vram::dest#0 [phi:insertup::@2->memcpy_in_vram#2] -- register_copy 
    // [1635] phi memcpy_in_vram::src_bank#16 = 0 [phi:insertup::@2->memcpy_in_vram#3] -- vbuyy=vbuc1 
    tay
    // [1635] phi memcpy_in_vram::src#16 = memcpy_in_vram::src#17 [phi:insertup::@2->memcpy_in_vram#4] -- register_copy 
    jsr memcpy_in_vram
    // insertup::@4
    // for(unsigned byte i=1; i<=cy; i++)
    // [2115] insertup::i#1 = ++ insertup::i#2 -- vbuxx=_inc_vbuxx 
    inx
    // [2102] phi from insertup::@4 to insertup::@1 [phi:insertup::@4->insertup::@1]
    // [2102] phi insertup::i#2 = insertup::i#1 [phi:insertup::@4->insertup::@1#0] -- register_copy 
    jmp __b1
}
  // clearline
clearline: {
    .label addr = $d2
    .label c = $ac
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [2116] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    // Select DATA0
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // CONIO_SCREEN_TEXT + conio_line_text[conio_screen_layer]
    // [2117] clearline::$5 = conio_screen_layer << 1 -- vbuaa=vbuz1_rol_1 
    lda.z conio_screen_layer
    asl
    // addr = CONIO_SCREEN_TEXT + conio_line_text[conio_screen_layer]
    // [2118] clearline::addr#0 = (byte*)CONIO_SCREEN_TEXT#138 + conio_line_text[clearline::$5] -- pbuz1=pbuz2_plus_pwuc1_derefidx_vbuaa 
    tay
    clc
    lda.z CONIO_SCREEN_TEXT
    adc conio_line_text,y
    sta.z addr
    lda.z CONIO_SCREEN_TEXT+1
    adc conio_line_text+1,y
    sta.z addr+1
    // <addr
    // [2119] clearline::$1 = < clearline::addr#0 -- vbuaa=_lo_pbuz1 
    lda.z addr
    // *VERA_ADDRX_L = <addr
    // [2120] *VERA_ADDRX_L = clearline::$1 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_L
    // >addr
    // [2121] clearline::$2 = > clearline::addr#0 -- vbuaa=_hi_pbuz1 
    lda.z addr+1
    // *VERA_ADDRX_M = >addr
    // [2122] *VERA_ADDRX_M = clearline::$2 -- _deref_pbuc1=vbuaa 
    sta VERA_ADDRX_M
    // *VERA_ADDRX_H = VERA_INC_1
    // [2123] *VERA_ADDRX_H = VERA_INC_1 -- _deref_pbuc1=vbuc2 
    lda #VERA_INC_1
    sta VERA_ADDRX_H
    // vera_layer_get_color( conio_screen_layer)
    // [2124] vera_layer_get_color::layer#1 = conio_screen_layer -- vbuxx=vbuz1 
    ldx.z conio_screen_layer
    // [2125] call vera_layer_get_color 
    // [1939] phi from clearline to vera_layer_get_color [phi:clearline->vera_layer_get_color]
    // [1939] phi vera_layer_get_color::layer#2 = vera_layer_get_color::layer#1 [phi:clearline->vera_layer_get_color#0] -- register_copy 
    jsr vera_layer_get_color
    // vera_layer_get_color( conio_screen_layer)
    // [2126] vera_layer_get_color::return#4 = vera_layer_get_color::return#2
    // clearline::@4
    // color = vera_layer_get_color( conio_screen_layer)
    // [2127] clearline::color#0 = vera_layer_get_color::return#4 -- vbuxx=vbuaa 
    tax
    // [2128] phi from clearline::@4 to clearline::@1 [phi:clearline::@4->clearline::@1]
    // [2128] phi clearline::c#2 = 0 [phi:clearline::@4->clearline::@1#0] -- vwuz1=vwuc1 
    lda #<0
    sta.z c
    sta.z c+1
    // clearline::@1
  __b1:
    // for( unsigned int c=0;c<CONIO_WIDTH; c++ )
    // [2129] if(clearline::c#2<conio_screen_width) goto clearline::@2 -- vwuz1_lt_vbuz2_then_la1 
    lda.z c+1
    bne !+
    lda.z c
    cmp.z conio_screen_width
    bcc __b2
  !:
    // clearline::@3
    // conio_cursor_x[conio_screen_layer] = 0
    // [2130] conio_cursor_x[conio_screen_layer] = 0 -- pbuc1_derefidx_vbuz1=vbuc2 
    lda #0
    ldy.z conio_screen_layer
    sta conio_cursor_x,y
    // clearline::@return
    // }
    // [2131] return 
    rts
    // clearline::@2
  __b2:
    // *VERA_DATA0 = ' '
    // [2132] *VERA_DATA0 = ' ' -- _deref_pbuc1=vbuc2 
    // Set data
    lda #' '
    sta VERA_DATA0
    // *VERA_DATA0 = color
    // [2133] *VERA_DATA0 = clearline::color#0 -- _deref_pbuc1=vbuxx 
    stx VERA_DATA0
    // for( unsigned int c=0;c<CONIO_WIDTH; c++ )
    // [2134] clearline::c#1 = ++ clearline::c#2 -- vwuz1=_inc_vwuz1 
    inc.z c
    bne !+
    inc.z c+1
  !:
    // [2128] phi from clearline::@2 to clearline::@1 [phi:clearline::@2->clearline::@1]
    // [2128] phi clearline::c#2 = clearline::c#1 [phi:clearline::@2->clearline::@1#0] -- register_copy 
    jmp __b1
}
  // File Data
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
  vera_layer_hflip: .byte 0, 4
  vera_layer_vflip: .byte 0, 8
  vera_layer_config: .word VERA_L0_CONFIG, VERA_L1_CONFIG
  vera_layer_enable: .byte VERA_LAYER0_ENABLE, VERA_LAYER1_ENABLE
  vera_layer_mapbase: .word VERA_L0_MAPBASE, VERA_L1_MAPBASE
  vera_layer_tilebase: .word VERA_L0_TILEBASE, VERA_L1_TILEBASE
  vera_layer_textcolor: .byte WHITE, WHITE
  vera_layer_backcolor: .byte BLUE, BLUE
  // The number of bytes on the screen
  // The current cursor x-position
  conio_cursor_x: .byte 0, 0
  // The current cursor y-position
  conio_cursor_y: .byte 0, 0
  // The current text cursor line start
  conio_line_text: .word 0, 0
  // Is scrolling enabled when outputting beyond the end of the screen (1: yes, 0: no).
  // If disabled the cursor just moves back to (0,0) instead
  conio_scroll_enable: .byte 1, 1
  // Tables for the plotter - initialized by calling bitmap_draw_init();
  __bitmap_plot_x: .fill 2*$280, 0
  __bitmap_plot_y: .fill 4*$1e0, 0
  __bitmap_plot_bitmask: .fill $280, 0
  __bitmap_plot_bitshift: .fill $280, 0
  hdeltas: .word 0, $50, $28, $14, 0, $a0, $50, $28, 0, $140, $a0, $50, 0, $280, $140, $a0
  vdeltas: .word 0, $1e0, $f0, $a0
  bitmasks: .byte $80, $c0, $f0, $ff
  .fill 1, 0
  bitshifts: .byte 7, 6, 4, 0
  .fill 1, 0
  s: .text @"vera in tile mode 8 x 8, color depth 8 bits per pixel.\n"
  .byte 0
  s1: .text @"in this mode, tiles are 8 pixels wide and 8 pixels tall.\n"
  .byte 0
  s2: .text @"each tile can have a variation of 256 colors.\n"
  .byte 0
  s3: .text @"the vera palette of 256 colors, can be used by setting the palette\n"
  .byte 0
  s4: .text @"offset for each tile.\n"
  .byte 0
  s5: .text @"here each column is displaying the same tile, but with different offsets!\n"
  .byte 0
  s6: .text @"each offset aligns to multiples of 16 colors in the palette!.\n"
  .byte 0
  s7: .text @"however, the first color will always be transparent (black).\n"
  .byte 0
  string_0: .text @"each tile can have a variation of 16 colors.\n"
  .byte 0
  string_1: .text @"vera in tile mode 8 x 8, color depth 2 bits per pixel.\n"
  .byte 0
  string_2: .text @"each tile can have a variation of 4 colors.\n"
  .byte 0
  string_3: .text @"each offset aligns to multiples of 16 colors, and only the first 4 colors\n"
  .byte 0
  string_4: .text @"can be used per offset!\n"
  .byte 0
  string_5: .text @"vera in text mode 8 x 8, color depth 1 bits per pixel.\n"
  .byte 0
  string_6: .text @"here we display 6 stars (******) each with a different color.\n"
  .byte 0
  string_7: .text @"in this mode, the background color cannot be set and is always transparent.\n"
  .byte 0
  string_8: .text @"vera in bitmap mode,\n"
  .byte 0
  string_9: .text @"color depth 1 bits per pixel.\n"
  .byte 0
  string_10: .text @"in this mode, it is possible to display\n"
  .byte 0
  string_11: .text @"graphics in 2 colors (black or color).\n"
  .byte 0
  string_12: .text "press a key ..."
  .byte 0
  string_13: .text @"here you see all the colors possible.\n"
  .byte 0
