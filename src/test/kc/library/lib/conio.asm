  // File Comments
  // Library
.namespace conio {
  // Upstart
.cpu _65c02
  
#if __conio__
#else
.segmentdef Basic                   [start=$0801]
.segmentdef Code                    [start=$80d]
.segmentdef CodeConIO               [startAfter="Code"]
.segmentdef Data                    [startAfter="CodeConIO"]
.segmentdef DataConIO               [startAfter="Data"]

.segment Basic
:BasicUpstart(__start)
#endif
  // Global Constants & labels
  .const WHITE = 1
  .const BLUE = 6
  ///< Read a character from the current channel for input.
  .const CBM_GETIN = $ffe4
  ///< Close a logical file.
  .const CBM_CLRCHN = $ffcc
  ///< Load a logical file.
  .const CBM_PLOT = $fff0
  .const VERA_INC_1 = $10
  .const VERA_ADDRSEL = 1
  .const VERA_LAYER_WIDTH_MASK = $30
  .const VERA_LAYER_HEIGHT_MASK = $c0
  .const STACK_BASE = $103
  .const isr_vsync = $314
  .const SIZEOF_STRUCT___1 = $8f
  /// $9F20 VRAM Address (7:0)
  .label VERA_ADDRX_L = $9f20
  /// $9F21 VRAM Address (15:8)
  .label VERA_ADDRX_M = $9f21
  /// $9F22 VRAM Address (7:0)
  /// Bit 4-7: Address Increment  The following is the amount incremented per value value:increment
  ///                             0:0, 1:1, 2:2, 3:4, 4:8, 5:16, 6:32, 7:64, 8:128, 9:256, 10:512, 11:40, 12:80, 13:160, 14:320, 15:640
  /// Bit 3: DECR Setting the DECR bit, will decrement instead of increment by the value set by the 'Address Increment' field.
  /// Bit 0: VRAM Address (16)
  .label VERA_ADDRX_H = $9f22
  /// $9F23	DATA0	VRAM Data port 0
  .label VERA_DATA0 = $9f23
  /// $9F24	DATA1	VRAM Data port 1
  .label VERA_DATA1 = $9f24
  /// $9F25	CTRL Control
  /// Bit 7: Reset
  /// Bit 1: DCSEL
  /// Bit 2: ADDRSEL
  .label VERA_CTRL = $9f25
  /// $9F2A	DC_HSCALE (DCSEL=0)	Active Display H-Scale
  .label VERA_DC_HSCALE = $9f2a
  /// $9F2B	DC_VSCALE (DCSEL=0)	Active Display V-Scale
  .label VERA_DC_VSCALE = $9f2b
  /// $9F2C	DC_BORDER (DCSEL=0)	Border Color
  .label VERA_DC_BORDER = $9f2c
  /// $9F2D	L0_CONFIG   Layer 0 Configuration
  .label VERA_L0_CONFIG = $9f2d
  /// $9F2E	L0_MAPBASE	    Layer 0 Map Base Address (16:9)
  .label VERA_L0_MAPBASE = $9f2e
  /// $9F34	L1_CONFIG   Layer 1 Configuration
  .label VERA_L1_CONFIG = $9f34
  /// $9F35	L1_MAPBASE	    Layer 1 Map Base Address (16:9)
  .label VERA_L1_MAPBASE = $9f35
  .label BRAM = 0
  .label BROM = 1
.segment Code
  // __start
__start: {
    // __start::__init1
    // __export volatile __address(0x00) unsigned char BRAM = 0
    // [1] BRAM = 0 -- vbuz1=vbuc1 
    lda #0
    sta.z BRAM
    // __export volatile __address(0x01) unsigned char BROM = 4
    // [2] BROM = 4 -- vbuz1=vbuc1 
    lda #4
    sta.z BROM
    // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
    // __start::@1
    // #pragma constructor_for(conio_x16_init, cputc, clrscr, cscroll)
    // [4] call conio_x16_init
    // [38] phi from __start::@1 to conio_x16_init [phi:__start::@1->conio_x16_init]
    jsr conio_x16_init
    // __start::@return
    // [5] return 
    rts
}
.segment CodeConIO
  // screenlayer1
// Set the layer with which the conio will interact.
screenlayer1: {
    // screenlayer(1, *VERA_L1_MAPBASE, *VERA_L1_CONFIG)
    // [6] screenlayer::mapbase#1 = *VERA_L1_MAPBASE -- vbum1=_deref_pbuc1 
    lda VERA_L1_MAPBASE
    sta screenlayer.mapbase
    // [7] screenlayer::config#1 = *VERA_L1_CONFIG -- vbum1=_deref_pbuc1 
    lda VERA_L1_CONFIG
    sta screenlayer.config
    // [8] call screenlayer
    // [231] phi from screenlayer1 to screenlayer [phi:screenlayer1->screenlayer]
    // [231] phi screenlayer::config#2 = screenlayer::config#1 [phi:screenlayer1->screenlayer#0] -- register_copy 
    // [231] phi screenlayer::mapbase#2 = screenlayer::mapbase#1 [phi:screenlayer1->screenlayer#1] -- register_copy 
    jsr screenlayer
    // screenlayer1::@return
    // }
    // [9] return 
    rts
}
  // screenlayer0
// Set the layer with which the conio will interact.
// - layer: value of 0 or 1.
screenlayer0: {
    // screenlayer(0, *VERA_L0_MAPBASE, *VERA_L0_CONFIG)
    // [10] screenlayer::mapbase#0 = *VERA_L0_MAPBASE -- vbum1=_deref_pbuc1 
    lda VERA_L0_MAPBASE
    sta screenlayer.mapbase
    // [11] screenlayer::config#0 = *VERA_L0_CONFIG -- vbum1=_deref_pbuc1 
    lda VERA_L0_CONFIG
    sta screenlayer.config
    // [12] call screenlayer
    // [231] phi from screenlayer0 to screenlayer [phi:screenlayer0->screenlayer]
    // [231] phi screenlayer::config#2 = screenlayer::config#0 [phi:screenlayer0->screenlayer#0] -- register_copy 
    // [231] phi screenlayer::mapbase#2 = screenlayer::mapbase#0 [phi:screenlayer0->screenlayer#1] -- register_copy 
    jsr screenlayer
    // screenlayer0::@return
    // }
    // [13] return 
    rts
}
  // cpeekcxy
// char cpeekcxy(__mem() char x, __mem() char y)
cpeekcxy: {
    .const OFFSET_STACK_X = 1
    .const OFFSET_STACK_Y = 0
    .const OFFSET_STACK_RETURN_1 = 1
    // [14] cpeekcxy::x#0 = stackidx(char,cpeekcxy::OFFSET_STACK_X) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_X,x
    sta x
    // [15] cpeekcxy::y#0 = stackidx(char,cpeekcxy::OFFSET_STACK_Y) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_Y,x
    sta y
    // gotoxy(x,y)
    // [16] stackpush(char) = cpeekcxy::x#0 -- _stackpushbyte_=vbum1 
    lda x
    pha
    // [17] stackpush(char) = cpeekcxy::y#0 -- _stackpushbyte_=vbum1 
    lda y
    pha
    // [18] callexecute gotoxy  -- call_vprc1 
    jsr gotoxy
    // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
    pla
    pla
    // cpeekcxy::cpeekc1
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [20] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // BYTE0(__conio.offset)
    // [21] cpeekcxy::cpeekc1_$0 = byte0  *((unsigned int *)&__conio+$13) -- vbum1=_byte0__deref_pwuc1 
    lda __conio+$13
    sta cpeekc1_cpeekcxy__0
    // *VERA_ADDRX_L = BYTE0(__conio.offset)
    // [22] *VERA_ADDRX_L = cpeekcxy::cpeekc1_$0 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_L
    // BYTE1(__conio.offset)
    // [23] cpeekcxy::cpeekc1_$1 = byte1  *((unsigned int *)&__conio+$13) -- vbum1=_byte1__deref_pwuc1 
    lda __conio+$13+1
    sta cpeekc1_cpeekcxy__1
    // *VERA_ADDRX_M = BYTE1(__conio.offset)
    // [24] *VERA_ADDRX_M = cpeekcxy::cpeekc1_$1 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_M
    // __conio.mapbase_bank | VERA_INC_0
    // [25] cpeekcxy::cpeekc1_$2 = *((char *)&__conio+5) -- vbum1=_deref_pbuc1 
    lda __conio+5
    sta cpeekc1_cpeekcxy__2
    // *VERA_ADDRX_H = __conio.mapbase_bank | VERA_INC_0
    // [26] *VERA_ADDRX_H = cpeekcxy::cpeekc1_$2 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_H
    // return *VERA_DATA0;
    // [27] cpeekcxy::cpeekc1_return#0 = *VERA_DATA0 -- vbum1=_deref_pbuc1 
    lda VERA_DATA0
    sta cpeekc1_return
    // cpeekcxy::@return
    // }
    // [28] stackidx(char,cpeekcxy::OFFSET_STACK_RETURN_1) = cpeekcxy::cpeekc1_return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_1,x
    // [29] return 
    rts
  .segment DataConIO
    cpeekc1_cpeekcxy__0: .byte 0
    cpeekc1_cpeekcxy__1: .byte 0
    cpeekc1_cpeekcxy__2: .byte 0
    x: .byte 0
    y: .byte 0
    cpeekc1_return: .byte 0
}
.segment CodeConIO
  // cpeekc
cpeekc: {
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [30] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // BYTE0(__conio.offset)
    // [31] cpeekc::$0 = byte0  *((unsigned int *)&__conio+$13) -- vbum1=_byte0__deref_pwuc1 
    lda __conio+$13
    sta cpeekc__0
    // *VERA_ADDRX_L = BYTE0(__conio.offset)
    // [32] *VERA_ADDRX_L = cpeekc::$0 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_L
    // BYTE1(__conio.offset)
    // [33] cpeekc::$1 = byte1  *((unsigned int *)&__conio+$13) -- vbum1=_byte1__deref_pwuc1 
    lda __conio+$13+1
    sta cpeekc__1
    // *VERA_ADDRX_M = BYTE1(__conio.offset)
    // [34] *VERA_ADDRX_M = cpeekc::$1 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_M
    // __conio.mapbase_bank | VERA_INC_0
    // [35] cpeekc::$2 = *((char *)&__conio+5) -- vbum1=_deref_pbuc1 
    lda __conio+5
    sta cpeekc__2
    // *VERA_ADDRX_H = __conio.mapbase_bank | VERA_INC_0
    // [36] *VERA_ADDRX_H = cpeekc::$2 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_H
    // cpeekc::@return
    // }
    // [37] return 
    rts
  .segment DataConIO
    cpeekc__0: .byte 0
    cpeekc__1: .byte 0
    cpeekc__2: .byte 0
}
.segment CodeConIO
  // conio_x16_init
/// Set initial screen values.
conio_x16_init: {
    // screenlayer1()
    // [39] call screenlayer1
    jsr screenlayer1
    // conio_x16_init::@1
    // textcolor(CONIO_TEXTCOLOR_DEFAULT)
    // [40] stackpush(char) = WHITE -- _stackpushbyte_=vbuc1 
    lda #WHITE
    pha
    // [41] callexecute textcolor  -- call_vprc1 
    jsr textcolor
    // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
    pla
    // bgcolor(CONIO_BACKCOLOR_DEFAULT)
    // [43] stackpush(char) = BLUE -- _stackpushbyte_=vbuc1 
    lda #BLUE
    pha
    // [44] callexecute bgcolor  -- call_vprc1 
    jsr bgcolor
    // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
    pla
    // cursor(0)
    // [46] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
    lda #0
    pha
    // [47] callexecute cursor  -- call_vprc1 
    jsr cursor
    // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
    pla
    // cbm_k_plot_get()
    // [49] call cbm_k_plot_get
    jsr cbm_k_plot_get
    // [50] cbm_k_plot_get::return#2 = cbm_k_plot_get::return#0
    // conio_x16_init::@2
    // [51] conio_x16_init::$4 = cbm_k_plot_get::return#2
    // BYTE1(cbm_k_plot_get())
    // [52] conio_x16_init::$5 = byte1  conio_x16_init::$4 -- vbum1=_byte1_vwum2 
    lda conio_x16_init__4+1
    sta conio_x16_init__5
    // __conio.cursor_x = BYTE1(cbm_k_plot_get())
    // [53] *((char *)&__conio) = conio_x16_init::$5 -- _deref_pbuc1=vbum1 
    sta __conio
    // cbm_k_plot_get()
    // [54] call cbm_k_plot_get
    jsr cbm_k_plot_get
    // [55] cbm_k_plot_get::return#3 = cbm_k_plot_get::return#0
    // conio_x16_init::@3
    // [56] conio_x16_init::$6 = cbm_k_plot_get::return#3
    // BYTE0(cbm_k_plot_get())
    // [57] conio_x16_init::$7 = byte0  conio_x16_init::$6 -- vbum1=_byte0_vwum2 
    lda conio_x16_init__6
    sta conio_x16_init__7
    // __conio.cursor_y = BYTE0(cbm_k_plot_get())
    // [58] *((char *)&__conio+1) = conio_x16_init::$7 -- _deref_pbuc1=vbum1 
    sta __conio+1
    // gotoxy(__conio.cursor_x, __conio.cursor_y)
    // [59] stackpush(char) = *((char *)&__conio) -- _stackpushbyte_=_deref_pbuc1 
    lda __conio
    pha
    // [60] stackpush(char) = *((char *)&__conio+1) -- _stackpushbyte_=_deref_pbuc1 
    lda __conio+1
    pha
    // [61] callexecute gotoxy  -- call_vprc1 
    jsr gotoxy
    // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
    pla
    pla
    // __conio.scroll[0] = 1
    // [63] *((char *)&__conio+$f) = 1 -- _deref_pbuc1=vbuc2 
    lda #1
    sta __conio+$f
    // __conio.scroll[1] = 1
    // [64] *((char *)&__conio+$f+1) = 1 -- _deref_pbuc1=vbuc2 
    sta __conio+$f+1
    // conio_x16_init::@return
    // }
    // [65] return 
    rts
  .segment DataConIO
    .label conio_x16_init__4 = cbm_k_plot_get.return
    conio_x16_init__5: .byte 0
    .label conio_x16_init__6 = cbm_k_plot_get.return
    conio_x16_init__7: .byte 0
}
.segment CodeConIO
  // scroll
// If onoff is 1, scrolling is enabled when outputting past the end of the screen
// If onoff is 0, scrolling is disabled and the cursor instead moves to (0,0)
// The function returns the old scroll setting.
// __mem() char scroll(__mem() char onoff)
scroll: {
    .const OFFSET_STACK_ONOFF = 0
    .const OFFSET_STACK_RETURN_0 = 0
    // [66] scroll::onoff#0 = stackidx(char,scroll::OFFSET_STACK_ONOFF) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_ONOFF,x
    sta onoff
    // char old = __conio.scroll[__conio.layer]
    // [67] scroll::return#0 = ((char *)&__conio+$f)[*((char *)&__conio+2)] -- vbum1=pbuc1_derefidx_(_deref_pbuc2) 
    ldy __conio+2
    lda __conio+$f,y
    sta return
    // __conio.scroll[__conio.layer] = onoff
    // [68] ((char *)&__conio+$f)[*((char *)&__conio+2)] = scroll::onoff#0 -- pbuc1_derefidx_(_deref_pbuc2)=vbum1 
    lda onoff
    sta __conio+$f,y
    // scroll::@return
    // }
    // [69] stackidx(char,scroll::OFFSET_STACK_RETURN_0) = scroll::return#0 -- _stackidxbyte_vbuc1=vbum1 
    lda return
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [70] return 
    rts
  .segment DataConIO
    onoff: .byte 0
    return: .byte 0
}
.segment CodeConIO
  // cursor
// If onoff is 1, a cursor is displayed when waiting for keyboard input.
// If onoff is 0, the cursor is hidden when waiting for keyboard input.
// The function returns the old cursor setting.
// __mem() char cursor(__mem() char onoff)
cursor: {
    .const OFFSET_STACK_ONOFF = 0
    .const OFFSET_STACK_RETURN_0 = 0
    // [71] cursor::onoff#0 = stackidx(char,cursor::OFFSET_STACK_ONOFF) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_ONOFF,x
    sta onoff
    // char old = __conio.cursor
    // [72] cursor::return#0 = *((char *)&__conio+$c) -- vbum1=_deref_pbuc1 
    // not supported in CX16
    lda __conio+$c
    sta return
    // __conio.cursor = onoff
    // [73] *((char *)&__conio+$c) = cursor::onoff#0 -- _deref_pbuc1=vbum1 
    lda onoff
    sta __conio+$c
    // cursor::@return
    // }
    // [74] stackidx(char,cursor::OFFSET_STACK_RETURN_0) = cursor::return#0 -- _stackidxbyte_vbuc1=vbum1 
    lda return
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [75] return 
    rts
  .segment DataConIO
    onoff: .byte 0
    return: .byte 0
}
.segment CodeConIO
  // kbhit
// Returns a value if a key is pressed.
kbhit: {
    .const OFFSET_STACK_RETURN_0 = 0
    // kbhit::cbm_k_clrchn1
    // asm
    // asm { jsrCBM_CLRCHN  }
    jsr CBM_CLRCHN
    // [78] phi from kbhit::cbm_k_clrchn1 to kbhit::@1 [phi:kbhit::cbm_k_clrchn1->kbhit::@1]
    // kbhit::@1
    // cbm_k_getin()
    // [79] call cbm_k_getin
    jsr cbm_k_getin
    // [80] cbm_k_getin::return#0 = cbm_k_getin::return#2
    // kbhit::@2
    // [81] kbhit::return#0 = cbm_k_getin::return#0
    // kbhit::@return
    // }
    // [82] stackidx(char,kbhit::OFFSET_STACK_RETURN_0) = kbhit::return#0 -- _stackidxbyte_vbuc1=vbum1 
    lda return
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [83] return 
    rts
  .segment DataConIO
    .label return = cbm_k_getin.return
}
.segment CodeConIO
  // bordercolor
// Set the color for the border.
// __mem() char bordercolor(char color)
bordercolor: {
    .const OFFSET_STACK_RETURN_0 = 0
    // __conio.bordercolor = *VERA_DC_BORDER
    // [84] *((char *)&__conio+$e) = *VERA_DC_BORDER -- _deref_pbuc1=_deref_pbuc2 
    lda VERA_DC_BORDER
    sta __conio+$e
    // return __conio.bordercolor = *VERA_DC_BORDER;
    // [85] bordercolor::return#0 = *((char *)&__conio+$e) -- vbum1=_deref_pbuc1 
    sta return
    // bordercolor::@return
    // }
    // [86] stackidx(char,bordercolor::OFFSET_STACK_RETURN_0) = bordercolor::return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [87] return 
    rts
  .segment DataConIO
    return: .byte 0
}
.segment CodeConIO
  // bgcolor
// Set the back color for text output.
// - color: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// __mem() char bgcolor(__mem() char color)
bgcolor: {
    .const OFFSET_STACK_COLOR = 0
    .const OFFSET_STACK_RETURN_0 = 0
    // [88] bgcolor::color#0 = stackidx(char,bgcolor::OFFSET_STACK_COLOR) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_COLOR,x
    sta color
    // __conio.color & 0x0F
    // [89] bgcolor::$0 = *((char *)&__conio+$d) & $f -- vbum1=_deref_pbuc1_band_vbuc2 
    lda #$f
    and __conio+$d
    sta bgcolor__0
    // color << 4
    // [90] bgcolor::$1 = bgcolor::color#0 << 4 -- vbum1=vbum1_rol_4 
    lda bgcolor__1
    asl
    asl
    asl
    asl
    sta bgcolor__1
    // __conio.color & 0x0F | color << 4
    // [91] bgcolor::$2 = bgcolor::$0 | bgcolor::$1 -- vbum1=vbum1_bor_vbum2 
    lda bgcolor__2
    ora bgcolor__1
    sta bgcolor__2
    // __conio.color = __conio.color & 0x0F | color << 4
    // [92] *((char *)&__conio+$d) = bgcolor::$2 -- _deref_pbuc1=vbum1 
    sta __conio+$d
    // return __conio.color = __conio.color & 0x0F | color << 4;
    // [93] bgcolor::return#0 = *((char *)&__conio+$d) -- vbum1=_deref_pbuc1 
    sta return
    // bgcolor::@return
    // }
    // [94] stackidx(char,bgcolor::OFFSET_STACK_RETURN_0) = bgcolor::return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [95] return 
    rts
  .segment DataConIO
    bgcolor__0: .byte 0
    .label bgcolor__1 = color
    .label bgcolor__2 = bgcolor__0
    color: .byte 0
    return: .byte 0
}
.segment CodeConIO
  // textcolor
// Set the front color for text output. The old front text color setting is returned.
// - color: a 4 bit value ( decimal between 0 and 15).
//   This will only work when the VERA is in 16 color mode!
//   Note that on the VERA, the transparent color has value 0.
// __mem() char textcolor(__mem() char color)
textcolor: {
    .const OFFSET_STACK_COLOR = 0
    .const OFFSET_STACK_RETURN_0 = 0
    // [96] textcolor::color#0 = stackidx(char,textcolor::OFFSET_STACK_COLOR) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_COLOR,x
    sta color
    // __conio.color & 0xF0
    // [97] textcolor::$0 = *((char *)&__conio+$d) & $f0 -- vbum1=_deref_pbuc1_band_vbuc2 
    lda #$f0
    and __conio+$d
    sta textcolor__0
    // __conio.color & 0xF0 | color
    // [98] textcolor::$1 = textcolor::$0 | textcolor::color#0 -- vbum1=vbum2_bor_vbum1 
    lda textcolor__1
    ora textcolor__0
    sta textcolor__1
    // __conio.color = __conio.color & 0xF0 | color
    // [99] *((char *)&__conio+$d) = textcolor::$1 -- _deref_pbuc1=vbum1 
    sta __conio+$d
    // return __conio.color = __conio.color & 0xF0 | color;
    // [100] textcolor::return#0 = *((char *)&__conio+$d) -- vbum1=_deref_pbuc1 
    sta return
    // textcolor::@return
    // }
    // [101] stackidx(char,textcolor::OFFSET_STACK_RETURN_0) = textcolor::return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [102] return 
    rts
  .segment DataConIO
    textcolor__0: .byte 0
    .label textcolor__1 = color
    color: .byte 0
    return: .byte 0
}
.segment CodeConIO
  // cputsxy
// Move cursor and output a NUL-terminated string
// Same as "gotoxy (x, y); puts (s);"
// void cputsxy(__mem() char x, __mem() char y, __mem() const char *s)
cputsxy: {
    .const OFFSET_STACK_X = 3
    .const OFFSET_STACK_Y = 2
    .const OFFSET_STACK_S = 0
    // [103] cputsxy::x#0 = stackidx(char,cputsxy::OFFSET_STACK_X) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_X,x
    sta x
    // [104] cputsxy::y#0 = stackidx(char,cputsxy::OFFSET_STACK_Y) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_Y,x
    sta y
    // [105] cputsxy::s#0 = stackidx(const char *,cputsxy::OFFSET_STACK_S) -- pbum1=_stackidxptr_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_S,x
    sta s
    lda STACK_BASE+OFFSET_STACK_S+1,x
    sta s+1
    // gotoxy(x, y)
    // [106] stackpush(char) = cputsxy::x#0 -- _stackpushbyte_=vbum1 
    lda x
    pha
    // [107] stackpush(char) = cputsxy::y#0 -- _stackpushbyte_=vbum1 
    lda y
    pha
    // [108] callexecute gotoxy  -- call_vprc1 
    jsr gotoxy
    // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
    pla
    pla
    // cputs(s)
    // [110] stackpush(const char *) = cputsxy::s#0 -- _stackpushptr_=pbum1 
    lda s+1
    pha
    lda s
    pha
    // [111] callexecute cputs  -- call_vprc1 
    jsr cputs
    // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
    pla
    pla
    // cputsxy::@return
    // }
    // [113] return 
    rts
  .segment DataConIO
    x: .byte 0
    y: .byte 0
    s: .word 0
}
.segment CodeConIO
  // cputs
// Output a NUL-terminated string at the current cursor position
// void cputs(__mem() const char *s)
cputs: {
    .const OFFSET_STACK_S = 0
    // [114] cputs::s#0 = stackidx(const char *,cputs::OFFSET_STACK_S) -- pbum1=_stackidxptr_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_S,x
    sta s
    lda STACK_BASE+OFFSET_STACK_S+1,x
    sta s+1
    // [115] phi from cputs cputs::@2 to cputs::@1 [phi:cputs/cputs::@2->cputs::@1]
    // [115] phi cputs::s#2 = cputs::s#0 [phi:cputs/cputs::@2->cputs::@1#0] -- register_copy 
    // cputs::@1
  __b1:
    // while(c=*s++)
    // [116] cputs::c#1 = *cputs::s#2 -- vbum1=_deref_pbum2 
    ldy s
    sty.z $fe
    ldy s+1
    sty.z $ff
    ldy #0
    lda ($fe),y
    sta c
    // [117] cputs::s#1 = ++ cputs::s#2 -- pbum1=_inc_pbum1 
    inc s
    bne !+
    inc s+1
  !:
    // [118] if(0!=cputs::c#1) goto cputs::@2 -- 0_neq_vbum1_then_la1 
    lda c
    bne __b2
    // cputs::@return
    // }
    // [119] return 
    rts
    // cputs::@2
  __b2:
    // cputc(c)
    // [120] stackpush(char) = cputs::c#1 -- _stackpushbyte_=vbum1 
    lda c
    pha
    // [121] callexecute cputc  -- call_vprc1 
    jsr cputc
    // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
    pla
    jmp __b1
  .segment DataConIO
    s: .word 0
    c: .byte 0
}
.segment CodeConIO
  // cputcxy
// Move cursor and output one character
// Same as "gotoxy (x, y); cputc (c);"
// void cputcxy(__mem() char x, __mem() char y, __mem() char c)
cputcxy: {
    .const OFFSET_STACK_X = 2
    .const OFFSET_STACK_Y = 1
    .const OFFSET_STACK_C = 0
    // [123] cputcxy::x#0 = stackidx(char,cputcxy::OFFSET_STACK_X) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_X,x
    sta x
    // [124] cputcxy::y#0 = stackidx(char,cputcxy::OFFSET_STACK_Y) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_Y,x
    sta y
    // [125] cputcxy::c#0 = stackidx(char,cputcxy::OFFSET_STACK_C) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_C,x
    sta c
    // gotoxy(x, y)
    // [126] stackpush(char) = cputcxy::x#0 -- _stackpushbyte_=vbum1 
    lda x
    pha
    // [127] stackpush(char) = cputcxy::y#0 -- _stackpushbyte_=vbum1 
    lda y
    pha
    // [128] callexecute gotoxy  -- call_vprc1 
    jsr gotoxy
    // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
    pla
    pla
    // cputc(c)
    // [130] stackpush(char) = cputcxy::c#0 -- _stackpushbyte_=vbum1 
    lda c
    pha
    // [131] callexecute cputc  -- call_vprc1 
    jsr cputc
    // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
    pla
    // cputcxy::@return
    // }
    // [133] return 
    rts
  .segment DataConIO
    x: .byte 0
    y: .byte 0
    c: .byte 0
}
.segment CodeConIO
  // cputln
// Print a newline
cputln: {
    .label cputln__3 = $c
    // __conio.cursor_x = 0
    // [134] *((char *)&__conio) = 0 -- _deref_pbuc1=vbuc2 
    lda #0
    sta __conio
    // __conio.cursor_y++;
    // [135] *((char *)&__conio+1) = ++ *((char *)&__conio+1) -- _deref_pbuc1=_inc__deref_pbuc1 
    inc __conio+1
    // __conio.offset = __conio.offsets[__conio.cursor_y]
    // [136] cputln::$3 = *((char *)&__conio+1) << 1 -- vbuz1=_deref_pbuc1_rol_1 
    lda __conio+1
    asl
    sta.z cputln__3
    // [137] *((unsigned int *)&__conio+$13) = ((unsigned int *)&__conio+$15)[cputln::$3] -- _deref_pwuc1=pwuc2_derefidx_vbuz1 
    tay
    lda __conio+$15,y
    sta __conio+$13
    lda __conio+$15+1,y
    sta __conio+$13+1
    // if(__conio.scroll[__conio.layer])
    // [138] if(0==((char *)&__conio+$f)[*((char *)&__conio+2)]) goto cputln::@return -- 0_eq_pbuc1_derefidx_(_deref_pbuc2)_then_la1 
    ldy __conio+2
    lda __conio+$f,y
    cmp #0
    beq __breturn
    // [139] phi from cputln to cputln::@1 [phi:cputln->cputln::@1]
    // cputln::@1
    // cscroll()
    // [140] call cscroll
    jsr cscroll
    // cputln::@return
  __breturn:
    // }
    // [141] return 
    rts
}
  // cputc
// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
// void cputc(__mem() char c)
cputc: {
    .const OFFSET_STACK_C = 0
    // [142] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_C,x
    sta c
    // if(c=='\n')
    // [143] if(cputc::c#0==' 'pm) goto cputc::@1 -- vbum1_eq_vbuc1_then_la1 
  .encoding "petscii_mixed"
    lda #'\n'
    cmp c
    beq __b1
    // cputc::@2
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [144] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // BYTE0(__conio.offset)
    // [145] cputc::$1 = byte0  *((unsigned int *)&__conio+$13) -- vbum1=_byte0__deref_pwuc1 
    lda __conio+$13
    sta cputc__1
    // *VERA_ADDRX_L = BYTE0(__conio.offset)
    // [146] *VERA_ADDRX_L = cputc::$1 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_L
    // BYTE1(__conio.offset)
    // [147] cputc::$2 = byte1  *((unsigned int *)&__conio+$13) -- vbum1=_byte1__deref_pwuc1 
    lda __conio+$13+1
    sta cputc__2
    // *VERA_ADDRX_M = BYTE1(__conio.offset)
    // [148] *VERA_ADDRX_M = cputc::$2 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_M
    // __conio.mapbase_bank | VERA_INC_1
    // [149] cputc::$3 = *((char *)&__conio+5) | VERA_INC_1 -- vbum1=_deref_pbuc1_bor_vbuc2 
    lda #VERA_INC_1
    ora __conio+5
    sta cputc__3
    // *VERA_ADDRX_H = __conio.mapbase_bank | VERA_INC_1
    // [150] *VERA_ADDRX_H = cputc::$3 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_H
    // *VERA_DATA0 = c
    // [151] *VERA_DATA0 = cputc::c#0 -- _deref_pbuc1=vbum1 
    lda c
    sta VERA_DATA0
    // *VERA_DATA0 = __conio.color
    // [152] *VERA_DATA0 = *((char *)&__conio+$d) -- _deref_pbuc1=_deref_pbuc2 
    lda __conio+$d
    sta VERA_DATA0
    // if(!__conio.hscroll[__conio.layer])
    // [153] if(0==((char *)&__conio+$11)[*((char *)&__conio+2)]) goto cputc::@5 -- 0_eq_pbuc1_derefidx_(_deref_pbuc2)_then_la1 
    ldy __conio+2
    lda __conio+$11,y
    cmp #0
    beq __b5
    // cputc::@3
    // if(__conio.cursor_x >= __conio.mapwidth)
    // [154] if(*((char *)&__conio)>=*((char *)&__conio+8)) goto cputc::@6 -- _deref_pbuc1_ge__deref_pbuc2_then_la1 
    lda __conio
    cmp __conio+8
    bcs __b6
    // cputc::@4
    // __conio.cursor_x++;
    // [155] *((char *)&__conio) = ++ *((char *)&__conio) -- _deref_pbuc1=_inc__deref_pbuc1 
    inc __conio
    // __conio.offset++;
    // [156] *((unsigned int *)&__conio+$13) = ++ *((unsigned int *)&__conio+$13) -- _deref_pwuc1=_inc__deref_pwuc1 
    inc __conio+$13
    bne !+
    inc __conio+$13+1
  !:
    // [157] *((unsigned int *)&__conio+$13) = ++ *((unsigned int *)&__conio+$13) -- _deref_pwuc1=_inc__deref_pwuc1 
    inc __conio+$13
    bne !+
    inc __conio+$13+1
  !:
    // cputc::@return
    // }
    // [158] return 
    rts
    // [159] phi from cputc::@3 to cputc::@6 [phi:cputc::@3->cputc::@6]
    // cputc::@6
  __b6:
    // cputln()
    // [160] call cputln
    jsr cputln
    rts
    // cputc::@5
  __b5:
    // if(__conio.cursor_x >= __conio.width)
    // [161] if(*((char *)&__conio)>=*((char *)&__conio+6)) goto cputc::@7 -- _deref_pbuc1_ge__deref_pbuc2_then_la1 
    lda __conio
    cmp __conio+6
    bcs __b7
    // cputc::@8
    // __conio.cursor_x++;
    // [162] *((char *)&__conio) = ++ *((char *)&__conio) -- _deref_pbuc1=_inc__deref_pbuc1 
    inc __conio
    // __conio.offset++;
    // [163] *((unsigned int *)&__conio+$13) = ++ *((unsigned int *)&__conio+$13) -- _deref_pwuc1=_inc__deref_pwuc1 
    inc __conio+$13
    bne !+
    inc __conio+$13+1
  !:
    // [164] *((unsigned int *)&__conio+$13) = ++ *((unsigned int *)&__conio+$13) -- _deref_pwuc1=_inc__deref_pwuc1 
    inc __conio+$13
    bne !+
    inc __conio+$13+1
  !:
    rts
    // [165] phi from cputc::@5 to cputc::@7 [phi:cputc::@5->cputc::@7]
    // cputc::@7
  __b7:
    // cputln()
    // [166] call cputln
    jsr cputln
    rts
    // [167] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
    // cputc::@1
  __b1:
    // cputln()
    // [168] call cputln
    jsr cputln
    rts
  .segment DataConIO
    cputc__1: .byte 0
    cputc__2: .byte 0
    cputc__3: .byte 0
    c: .byte 0
}
.segment CodeConIO
  // screensizey
// Return the current screen size y height.
screensizey: {
    .const OFFSET_STACK_RETURN_0 = 0
    // return __conio.height;
    // [169] screensizey::return#0 = *((char *)&__conio+7) -- vbum1=_deref_pbuc1 
    lda __conio+7
    sta return
    // screensizey::@return
    // }
    // [170] stackidx(char,screensizey::OFFSET_STACK_RETURN_0) = screensizey::return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [171] return 
    rts
  .segment DataConIO
    return: .byte 0
}
.segment CodeConIO
  // screensizex
// Return the current screen size x width.
screensizex: {
    .const OFFSET_STACK_RETURN_0 = 0
    // return __conio.width;
    // [172] screensizex::return#0 = *((char *)&__conio+6) -- vbum1=_deref_pbuc1 
    lda __conio+6
    sta return
    // screensizex::@return
    // }
    // [173] stackidx(char,screensizex::OFFSET_STACK_RETURN_0) = screensizex::return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [174] return 
    rts
  .segment DataConIO
    return: .byte 0
}
.segment CodeConIO
  // screensize
// Return the current screen size.
// void screensize(__mem() char *x, __mem() char *y)
screensize: {
    .const OFFSET_STACK_X = 2
    .const OFFSET_STACK_Y = 0
    // [175] screensize::x#0 = stackidx(char *,screensize::OFFSET_STACK_X) -- pbum1=_stackidxptr_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_X,x
    sta x
    lda STACK_BASE+OFFSET_STACK_X+1,x
    sta x+1
    // [176] screensize::y#0 = stackidx(char *,screensize::OFFSET_STACK_Y) -- pbum1=_stackidxptr_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_Y,x
    sta y
    lda STACK_BASE+OFFSET_STACK_Y+1,x
    sta y+1
    // char hscale = (*VERA_DC_HSCALE) >> 7
    // [177] screensize::hscale#0 = *VERA_DC_HSCALE >> 7 -- vbum1=_deref_pbuc1_ror_7 
    // VERA returns in VERA_DC_HSCALE the value of 128 when 80 columns is used in text mode,
    // and the value of 64 when 40 columns is used in text mode.
    // Basically, 40 columns mode in the VERA is a double scan mode.
    // Same for the VERA_DC_VSCALE mode, but then the subdivision is 60 or 30 rows.
    // I still need to test the other modes, but this will suffice for now for the pure text modes.
    lda VERA_DC_HSCALE
    rol
    rol
    and #1
    sta hscale
    // 40 << hscale
    // [178] screensize::$1 = $28 << screensize::hscale#0 -- vbum1=vbuc1_rol_vbum1 
    lda #$28
    ldy screensize__1
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    sta screensize__1
    // (40 << hscale)-1
    // [179] screensize::$2 = screensize::$1 - 1 -- vbum1=vbum1_minus_1 
    dec screensize__2
    // *x = (40 << hscale)-1
    // [180] *screensize::x#0 = screensize::$2 -- _deref_pbum1=vbum2 
    lda screensize__2
    ldy x
    sty.z $fe
    ldy x+1
    sty.z $ff
    ldy #0
    sta ($fe),y
    // char vscale = (*VERA_DC_VSCALE) >> 7
    // [181] screensize::vscale#0 = *VERA_DC_VSCALE >> 7 -- vbum1=_deref_pbuc1_ror_7 
    lda VERA_DC_VSCALE
    rol
    rol
    and #1
    sta vscale
    // 30 << vscale
    // [182] screensize::$4 = $1e << screensize::vscale#0 -- vbum1=vbuc1_rol_vbum1 
    lda #$1e
    ldy screensize__4
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    sta screensize__4
    // (30 << vscale)-1
    // [183] screensize::$5 = screensize::$4 - 1 -- vbum1=vbum1_minus_1 
    dec screensize__5
    // *y = (30 << vscale)-1
    // [184] *screensize::y#0 = screensize::$5 -- _deref_pbum1=vbum2 
    lda screensize__5
    ldy y
    sty.z $fe
    ldy y+1
    sty.z $ff
    ldy #0
    sta ($fe),y
    // screensize::@return
    // }
    // [185] return 
    rts
  .segment DataConIO
    .label screensize__1 = hscale
    .label screensize__2 = hscale
    .label screensize__4 = vscale
    .label screensize__5 = vscale
    x: .word 0
    y: .word 0
    hscale: .byte 0
    vscale: .byte 0
}
.segment CodeConIO
  // wherey
// Return the y position of the cursor
wherey: {
    .const OFFSET_STACK_RETURN_0 = 0
    // return __conio.cursor_y;
    // [186] wherey::return#0 = *((char *)&__conio+1) -- vbum1=_deref_pbuc1 
    lda __conio+1
    sta return
    // wherey::@return
    // }
    // [187] stackidx(char,wherey::OFFSET_STACK_RETURN_0) = wherey::return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [188] return 
    rts
  .segment DataConIO
    return: .byte 0
}
.segment CodeConIO
  // wherex
// Return the x position of the cursor
wherex: {
    .const OFFSET_STACK_RETURN_0 = 0
    // return __conio.cursor_x;
    // [189] wherex::return#0 = *((char *)&__conio) -- vbum1=_deref_pbuc1 
    lda __conio
    sta return
    // wherex::@return
    // }
    // [190] stackidx(char,wherex::OFFSET_STACK_RETURN_0) = wherex::return#0 -- _stackidxbyte_vbuc1=vbum1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [191] return 
    rts
  .segment DataConIO
    return: .byte 0
}
.segment CodeConIO
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(__mem() char x, __mem() char y)
gotoxy: {
    .const OFFSET_STACK_X = 1
    .const OFFSET_STACK_Y = 0
    // (x>=__conio.width)?__conio.width:x
    // [192] gotoxy::x#0 = stackidx(char,gotoxy::OFFSET_STACK_X) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_X,x
    sta x
    // [193] gotoxy::y#0 = stackidx(char,gotoxy::OFFSET_STACK_Y) -- vbum1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_Y,x
    sta y
    // [194] if(gotoxy::x#0>=*((char *)&__conio+6)) goto gotoxy::@1 -- vbum1_ge__deref_pbuc1_then_la1 
    lda x
    cmp __conio+6
    bcs __b1
    // [196] phi from gotoxy gotoxy::@1 to gotoxy::@2 [phi:gotoxy/gotoxy::@1->gotoxy::@2]
    // [196] phi gotoxy::$3 = gotoxy::x#0 [phi:gotoxy/gotoxy::@1->gotoxy::@2#0] -- register_copy 
    jmp __b2
    // gotoxy::@1
  __b1:
    // [195] gotoxy::$2 = *((char *)&__conio+6) -- vbum1=_deref_pbuc1 
    lda __conio+6
    sta gotoxy__2
    // gotoxy::@2
  __b2:
    // __conio.cursor_x = (x>=__conio.width)?__conio.width:x
    // [197] *((char *)&__conio) = gotoxy::$3 -- _deref_pbuc1=vbum1 
    lda gotoxy__3
    sta __conio
    // (y>=__conio.height)?__conio.height:y
    // [198] if(gotoxy::y#0>=*((char *)&__conio+7)) goto gotoxy::@3 -- vbum1_ge__deref_pbuc1_then_la1 
    lda y
    cmp __conio+7
    bcs __b3
    // gotoxy::@4
    // [199] gotoxy::$14 = gotoxy::y#0 -- vbum1=vbum2 
    sta gotoxy__14
    // [200] phi from gotoxy::@3 gotoxy::@4 to gotoxy::@5 [phi:gotoxy::@3/gotoxy::@4->gotoxy::@5]
    // [200] phi gotoxy::$7 = gotoxy::$6 [phi:gotoxy::@3/gotoxy::@4->gotoxy::@5#0] -- register_copy 
    // gotoxy::@5
  __b5:
    // __conio.cursor_y = (y>=__conio.height)?__conio.height:y
    // [201] *((char *)&__conio+1) = gotoxy::$7 -- _deref_pbuc1=vbum1 
    lda gotoxy__7
    sta __conio+1
    // __conio.cursor_x << 1
    // [202] gotoxy::$8 = *((char *)&__conio) << 1 -- vbum1=_deref_pbuc1_rol_1 
    lda __conio
    asl
    sta gotoxy__8
    // __conio.offsets[y] + __conio.cursor_x << 1
    // [203] gotoxy::$10 = gotoxy::y#0 << 1 -- vbum1=vbum1_rol_1 
    asl gotoxy__10
    // [204] gotoxy::$9 = ((unsigned int *)&__conio+$15)[gotoxy::$10] + gotoxy::$8 -- vwum1=pwuc1_derefidx_vbum2_plus_vbum3 
    ldy gotoxy__10
    clc
    adc __conio+$15,y
    sta gotoxy__9
    lda __conio+$15+1,y
    adc #0
    sta gotoxy__9+1
    // __conio.offset = __conio.offsets[y] + __conio.cursor_x << 1
    // [205] *((unsigned int *)&__conio+$13) = gotoxy::$9 -- _deref_pwuc1=vwum1 
    lda gotoxy__9
    sta __conio+$13
    lda gotoxy__9+1
    sta __conio+$13+1
    // gotoxy::@return
    // }
    // [206] return 
    rts
    // gotoxy::@3
  __b3:
    // (y>=__conio.height)?__conio.height:y
    // [207] gotoxy::$6 = *((char *)&__conio+7) -- vbum1=_deref_pbuc1 
    lda __conio+7
    sta gotoxy__6
    jmp __b5
  .segment DataConIO
    .label gotoxy__2 = gotoxy__3
    gotoxy__3: .byte 0
    .label gotoxy__6 = gotoxy__7
    gotoxy__7: .byte 0
    gotoxy__8: .byte 0
    gotoxy__9: .word 0
    .label gotoxy__10 = y
    .label x = gotoxy__3
    y: .byte 0
    .label gotoxy__14 = gotoxy__7
}
.segment CodeConIO
  // clrscr
// clears the screen and moves the cursor to the upper left-hand corner of the screen.
clrscr: {
    // unsigned int line_text = __conio.mapbase_offset
    // [208] clrscr::line_text#0 = *((unsigned int *)&__conio+3) -- vwum1=_deref_pwuc1 
    lda __conio+3
    sta line_text
    lda __conio+3+1
    sta line_text+1
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [209] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // __conio.mapbase_bank | VERA_INC_1
    // [210] clrscr::$0 = *((char *)&__conio+5) | VERA_INC_1 -- vbum1=_deref_pbuc1_bor_vbuc2 
    lda #VERA_INC_1
    ora __conio+5
    sta clrscr__0
    // *VERA_ADDRX_H = __conio.mapbase_bank | VERA_INC_1
    // [211] *VERA_ADDRX_H = clrscr::$0 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_H
    // unsigned char l = __conio.mapheight
    // [212] clrscr::l#0 = *((char *)&__conio+9) -- vbum1=_deref_pbuc1 
    lda __conio+9
    sta l
    // [213] phi from clrscr clrscr::@3 to clrscr::@1 [phi:clrscr/clrscr::@3->clrscr::@1]
    // [213] phi clrscr::l#4 = clrscr::l#0 [phi:clrscr/clrscr::@3->clrscr::@1#0] -- register_copy 
    // [213] phi clrscr::ch#0 = clrscr::line_text#0 [phi:clrscr/clrscr::@3->clrscr::@1#1] -- register_copy 
    // clrscr::@1
  __b1:
    // BYTE0(ch)
    // [214] clrscr::$1 = byte0  clrscr::ch#0 -- vbum1=_byte0_vwum2 
    lda ch
    sta clrscr__1
    // *VERA_ADDRX_L = BYTE0(ch)
    // [215] *VERA_ADDRX_L = clrscr::$1 -- _deref_pbuc1=vbum1 
    // Set address
    sta VERA_ADDRX_L
    // BYTE1(ch)
    // [216] clrscr::$2 = byte1  clrscr::ch#0 -- vbum1=_byte1_vwum2 
    lda ch+1
    sta clrscr__2
    // *VERA_ADDRX_M = BYTE1(ch)
    // [217] *VERA_ADDRX_M = clrscr::$2 -- _deref_pbuc1=vbum1 
    sta VERA_ADDRX_M
    // unsigned char c = __conio.mapwidth+1
    // [218] clrscr::c#0 = *((char *)&__conio+8) + 1 -- vbum1=_deref_pbuc1_plus_1 
    lda __conio+8
    inc
    sta c
    // [219] phi from clrscr::@1 clrscr::@2 to clrscr::@2 [phi:clrscr::@1/clrscr::@2->clrscr::@2]
    // [219] phi clrscr::c#2 = clrscr::c#0 [phi:clrscr::@1/clrscr::@2->clrscr::@2#0] -- register_copy 
    // clrscr::@2
  __b2:
    // *VERA_DATA0 = ' '
    // [220] *VERA_DATA0 = ' 'pm -- _deref_pbuc1=vbuc2 
    lda #' '
    sta VERA_DATA0
    // *VERA_DATA0 = __conio.color
    // [221] *VERA_DATA0 = *((char *)&__conio+$d) -- _deref_pbuc1=_deref_pbuc2 
    lda __conio+$d
    sta VERA_DATA0
    // c--;
    // [222] clrscr::c#1 = -- clrscr::c#2 -- vbum1=_dec_vbum1 
    dec c
    // while(c)
    // [223] if(0!=clrscr::c#1) goto clrscr::@2 -- 0_neq_vbum1_then_la1 
    lda c
    bne __b2
    // clrscr::@3
    // line_text += __conio.rowskip
    // [224] clrscr::line_text#1 = clrscr::ch#0 + *((unsigned int *)&__conio+$a) -- vwum1=vwum1_plus__deref_pwuc1 
    clc
    lda line_text
    adc __conio+$a
    sta line_text
    lda line_text+1
    adc __conio+$a+1
    sta line_text+1
    // l--;
    // [225] clrscr::l#1 = -- clrscr::l#4 -- vbum1=_dec_vbum1 
    dec l
    // while(l)
    // [226] if(0!=clrscr::l#1) goto clrscr::@1 -- 0_neq_vbum1_then_la1 
    lda l
    bne __b1
    // clrscr::@4
    // __conio.cursor_x = 0
    // [227] *((char *)&__conio) = 0 -- _deref_pbuc1=vbuc2 
    lda #0
    sta __conio
    // __conio.cursor_y = 0
    // [228] *((char *)&__conio+1) = 0 -- _deref_pbuc1=vbuc2 
    sta __conio+1
    // __conio.offset = __conio.mapbase_offset
    // [229] *((unsigned int *)&__conio+$13) = *((unsigned int *)&__conio+3) -- _deref_pwuc1=_deref_pwuc2 
    lda __conio+3
    sta __conio+$13
    lda __conio+3+1
    sta __conio+$13+1
    // clrscr::@return
    // }
    // [230] return 
    rts
  .segment DataConIO
    clrscr__0: .byte 0
    clrscr__1: .byte 0
    clrscr__2: .byte 0
    .label line_text = ch
    l: .byte 0
    ch: .word 0
    c: .byte 0
}
.segment CodeConIO
  // screenlayer
// --- layer management in VERA ---
// void screenlayer(char layer, __mem() char mapbase, __mem() char config)
screenlayer: {
    // __mem char vera_dc_hscale_temp = *VERA_DC_HSCALE
    // [232] screenlayer::vera_dc_hscale_temp#0 = *VERA_DC_HSCALE -- vbum1=_deref_pbuc1 
    lda VERA_DC_HSCALE
    sta vera_dc_hscale_temp
    // __mem char vera_dc_vscale_temp = *VERA_DC_VSCALE
    // [233] screenlayer::vera_dc_vscale_temp#0 = *VERA_DC_VSCALE -- vbum1=_deref_pbuc1 
    lda VERA_DC_VSCALE
    sta vera_dc_vscale_temp
    // __conio.layer = 0
    // [234] *((char *)&__conio+2) = 0 -- _deref_pbuc1=vbuc2 
    lda #0
    sta __conio+2
    // mapbase >> 7
    // [235] screenlayer::$0 = screenlayer::mapbase#2 >> 7 -- vbum1=vbum2_ror_7 
    lda mapbase
    rol
    rol
    and #1
    sta screenlayer__0
    // __conio.mapbase_bank = mapbase >> 7
    // [236] *((char *)&__conio+5) = screenlayer::$0 -- _deref_pbuc1=vbum1 
    sta __conio+5
    // (mapbase)<<1
    // [237] screenlayer::$1 = screenlayer::mapbase#2 << 1 -- vbum1=vbum1_rol_1 
    asl screenlayer__1
    // MAKEWORD((mapbase)<<1,0)
    // [238] screenlayer::$2 = screenlayer::$1 w= 0 -- vwum1=vbum2_word_vbuc1 
    lda #0
    ldy screenlayer__1
    sty screenlayer__2+1
    sta screenlayer__2
    // __conio.mapbase_offset = MAKEWORD((mapbase)<<1,0)
    // [239] *((unsigned int *)&__conio+3) = screenlayer::$2 -- _deref_pwuc1=vwum1 
    sta __conio+3
    tya
    sta __conio+3+1
    // config & VERA_LAYER_WIDTH_MASK
    // [240] screenlayer::$7 = screenlayer::config#2 & VERA_LAYER_WIDTH_MASK -- vbum1=vbum2_band_vbuc1 
    lda #VERA_LAYER_WIDTH_MASK
    and config
    sta screenlayer__7
    // (config & VERA_LAYER_WIDTH_MASK) >> 4
    // [241] screenlayer::$8 = screenlayer::$7 >> 4 -- vbum1=vbum1_ror_4 
    lda screenlayer__8
    lsr
    lsr
    lsr
    lsr
    sta screenlayer__8
    // __conio.mapwidth = VERA_LAYER_DIM[ (config & VERA_LAYER_WIDTH_MASK) >> 4]
    // [242] *((char *)&__conio+8) = screenlayer::VERA_LAYER_DIM[screenlayer::$8] -- _deref_pbuc1=pbuc2_derefidx_vbum1 
    tay
    lda VERA_LAYER_DIM,y
    sta __conio+8
    // config & VERA_LAYER_HEIGHT_MASK
    // [243] screenlayer::$5 = screenlayer::config#2 & VERA_LAYER_HEIGHT_MASK -- vbum1=vbum1_band_vbuc1 
    lda #VERA_LAYER_HEIGHT_MASK
    and screenlayer__5
    sta screenlayer__5
    // (config & VERA_LAYER_HEIGHT_MASK) >> 6
    // [244] screenlayer::$6 = screenlayer::$5 >> 6 -- vbum1=vbum1_ror_6 
    lda screenlayer__6
    rol
    rol
    rol
    and #3
    sta screenlayer__6
    // __conio.mapheight = VERA_LAYER_DIM[ (config & VERA_LAYER_HEIGHT_MASK) >> 6]
    // [245] *((char *)&__conio+9) = screenlayer::VERA_LAYER_DIM[screenlayer::$6] -- _deref_pbuc1=pbuc2_derefidx_vbum1 
    tay
    lda VERA_LAYER_DIM,y
    sta __conio+9
    // __conio.rowskip = VERA_LAYER_SKIP[(config & VERA_LAYER_WIDTH_MASK)>>4]
    // [246] screenlayer::$16 = screenlayer::$8 << 1 -- vbum1=vbum1_rol_1 
    asl screenlayer__16
    // [247] *((unsigned int *)&__conio+$a) = screenlayer::VERA_LAYER_SKIP[screenlayer::$16] -- _deref_pwuc1=pwuc2_derefidx_vbum1 
    // __conio.rowshift = ((config & VERA_LAYER_WIDTH_MASK)>>4)+6;
    ldy screenlayer__16
    lda VERA_LAYER_SKIP,y
    sta __conio+$a
    lda VERA_LAYER_SKIP+1,y
    sta __conio+$a+1
    // vera_dc_hscale_temp == 0x80
    // [248] screenlayer::$9 = screenlayer::vera_dc_hscale_temp#0 == $80 -- vbom1=vbum2_eq_vbuc1 
    lda vera_dc_hscale_temp
    eor #$80
    beq !+
    lda #1
  !:
    eor #1
    sta screenlayer__9
    // 40 << (char)(vera_dc_hscale_temp == 0x80)
    // [249] screenlayer::$18 = (char)screenlayer::$9
    // [250] screenlayer::$10 = $28 << screenlayer::$18 -- vbum1=vbuc1_rol_vbum1 
    lda #$28
    ldy screenlayer__10
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    sta screenlayer__10
    // (40 << (char)(vera_dc_hscale_temp == 0x80))-1
    // [251] screenlayer::$11 = screenlayer::$10 - 1 -- vbum1=vbum1_minus_1 
    dec screenlayer__11
    // __conio.width = (40 << (char)(vera_dc_hscale_temp == 0x80))-1
    // [252] *((char *)&__conio+6) = screenlayer::$11 -- _deref_pbuc1=vbum1 
    lda screenlayer__11
    sta __conio+6
    // vera_dc_vscale_temp == 0x80
    // [253] screenlayer::$12 = screenlayer::vera_dc_vscale_temp#0 == $80 -- vbom1=vbum2_eq_vbuc1 
    lda vera_dc_vscale_temp
    eor #$80
    beq !+
    lda #1
  !:
    eor #1
    sta screenlayer__12
    // 30 << (char)(vera_dc_vscale_temp == 0x80)
    // [254] screenlayer::$19 = (char)screenlayer::$12
    // [255] screenlayer::$13 = $1e << screenlayer::$19 -- vbum1=vbuc1_rol_vbum1 
    lda #$1e
    ldy screenlayer__13
    cpy #0
    beq !e+
  !:
    asl
    dey
    bne !-
  !e:
    sta screenlayer__13
    // (30 << (char)(vera_dc_vscale_temp == 0x80))-1
    // [256] screenlayer::$14 = screenlayer::$13 - 1 -- vbum1=vbum1_minus_1 
    dec screenlayer__14
    // __conio.height = (30 << (char)(vera_dc_vscale_temp == 0x80))-1
    // [257] *((char *)&__conio+7) = screenlayer::$14 -- _deref_pbuc1=vbum1 
    lda screenlayer__14
    sta __conio+7
    // unsigned int mapbase_offset = __conio.mapbase_offset
    // [258] screenlayer::mapbase_offset#0 = *((unsigned int *)&__conio+3) -- vwum1=_deref_pwuc1 
    lda __conio+3
    sta mapbase_offset
    lda __conio+3+1
    sta mapbase_offset+1
    // [259] phi from screenlayer to screenlayer::@1 [phi:screenlayer->screenlayer::@1]
    // [259] phi screenlayer::mapbase_offset#2 = screenlayer::mapbase_offset#0 [phi:screenlayer->screenlayer::@1#0] -- register_copy 
    // [259] phi screenlayer::y#2 = 0 [phi:screenlayer->screenlayer::@1#1] -- vbum1=vbuc1 
    lda #0
    sta y
    // screenlayer::@1
  __b1:
    // for(register char y=0; y<=__conio.height; y++)
    // [260] if(screenlayer::y#2<=*((char *)&__conio+7)) goto screenlayer::@2 -- vbum1_le__deref_pbuc1_then_la1 
    lda __conio+7
    cmp y
    bcs __b2
    // screenlayer::@return
    // }
    // [261] return 
    rts
    // screenlayer::@2
  __b2:
    // __conio.offsets[y] = mapbase_offset
    // [262] screenlayer::$17 = screenlayer::y#2 << 1 -- vbum1=vbum2_rol_1 
    lda y
    asl
    sta screenlayer__17
    // [263] ((unsigned int *)&__conio+$15)[screenlayer::$17] = screenlayer::mapbase_offset#2 -- pwuc1_derefidx_vbum1=vwum2 
    tay
    lda mapbase_offset
    sta __conio+$15,y
    lda mapbase_offset+1
    sta __conio+$15+1,y
    // mapbase_offset += __conio.rowskip
    // [264] screenlayer::mapbase_offset#1 = screenlayer::mapbase_offset#2 + *((unsigned int *)&__conio+$a) -- vwum1=vwum1_plus__deref_pwuc1 
    clc
    lda mapbase_offset
    adc __conio+$a
    sta mapbase_offset
    lda mapbase_offset+1
    adc __conio+$a+1
    sta mapbase_offset+1
    // for(register char y=0; y<=__conio.height; y++)
    // [265] screenlayer::y#1 = ++ screenlayer::y#2 -- vbum1=_inc_vbum1 
    inc y
    // [259] phi from screenlayer::@2 to screenlayer::@1 [phi:screenlayer::@2->screenlayer::@1]
    // [259] phi screenlayer::mapbase_offset#2 = screenlayer::mapbase_offset#1 [phi:screenlayer::@2->screenlayer::@1#0] -- register_copy 
    // [259] phi screenlayer::y#2 = screenlayer::y#1 [phi:screenlayer::@2->screenlayer::@1#1] -- register_copy 
    jmp __b1
  .segment DataConIO
    VERA_LAYER_DIM: .byte $1f, $3f, $7f, $ff
    VERA_LAYER_SKIP: .word $40, $80, $100, $200
    screenlayer__0: .byte 0
    .label screenlayer__1 = mapbase
    screenlayer__2: .word 0
    .label screenlayer__5 = config
    .label screenlayer__6 = config
    screenlayer__7: .byte 0
    .label screenlayer__8 = screenlayer__7
    screenlayer__9: .byte 0
    .label screenlayer__10 = screenlayer__9
    .label screenlayer__11 = screenlayer__9
    screenlayer__12: .byte 0
    .label screenlayer__13 = screenlayer__12
    .label screenlayer__14 = screenlayer__12
    .label screenlayer__16 = screenlayer__7
    screenlayer__17: .byte 0
    .label screenlayer__18 = screenlayer__9
    .label screenlayer__19 = screenlayer__12
    vera_dc_hscale_temp: .byte 0
    vera_dc_vscale_temp: .byte 0
    mapbase_offset: .word 0
    y: .byte 0
    mapbase: .byte 0
    config: .byte 0
}
.segment CodeConIO
  // cbm_k_plot_get
/**
 * @brief Get current x and y cursor position.
 * @return An unsigned int where the hi byte is the x coordinate and the low byte is the y coordinate of the screen position.
 */
cbm_k_plot_get: {
    // __mem unsigned char x
    // [266] cbm_k_plot_get::x = 0 -- vbum1=vbuc1 
    lda #0
    sta x
    // __mem unsigned char y
    // [267] cbm_k_plot_get::y = 0 -- vbum1=vbuc1 
    sta y
    // kickasm
    // kickasm( uses cbm_k_plot_get::x uses cbm_k_plot_get::y uses CBM_PLOT) {{ sec         jsr CBM_PLOT         stx y         sty x      }}
    sec
        jsr CBM_PLOT
        stx y
        sty x
    
    // MAKEWORD(x,y)
    // [269] cbm_k_plot_get::return#0 = cbm_k_plot_get::x w= cbm_k_plot_get::y -- vwum1=vbum2_word_vbum3 
    lda x
    sta return+1
    lda y
    sta return
    // cbm_k_plot_get::@return
    // }
    // [270] return 
    rts
  .segment DataConIO
    x: .byte 0
    y: .byte 0
    return: .word 0
}
.segment CodeConIO
  // cbm_k_getin
/**
 * @brief Scan a character from keyboard without pressing enter.
 * 
 * @return char The character read.
 */
cbm_k_getin: {
    // __mem unsigned char ch
    // [271] cbm_k_getin::ch = 0 -- vbum1=vbuc1 
    lda #0
    sta ch
    // asm
    // asm { jsrCBM_GETIN stach  }
    jsr CBM_GETIN
    sta ch
    // return ch;
    // [273] cbm_k_getin::return#1 = cbm_k_getin::ch -- vbum1=vbum2 
    sta return
    // cbm_k_getin::@return
    // }
    // [274] cbm_k_getin::return#2 = cbm_k_getin::return#1
    // [275] return 
    rts
  .segment DataConIO
    ch: .byte 0
    return: .byte 0
}
.segment CodeConIO
  // cscroll
// Scroll the entire screen if the cursor is beyond the last line
cscroll: {
    // if(__conio.cursor_y>__conio.height)
    // [276] if(*((char *)&__conio+1)<=*((char *)&__conio+7)) goto cscroll::@return -- _deref_pbuc1_le__deref_pbuc2_then_la1 
    lda __conio+7
    cmp __conio+1
    bcs __breturn
    // cscroll::@1
    // if(__conio.scroll[__conio.layer])
    // [277] if(0!=((char *)&__conio+$f)[*((char *)&__conio+2)]) goto cscroll::@4 -- 0_neq_pbuc1_derefidx_(_deref_pbuc2)_then_la1 
    ldy __conio+2
    lda __conio+$f,y
    cmp #0
    bne __b4
    // cscroll::@2
    // if(__conio.cursor_y>__conio.height)
    // [278] if(*((char *)&__conio+1)<=*((char *)&__conio+7)) goto cscroll::@return -- _deref_pbuc1_le__deref_pbuc2_then_la1 
    lda __conio+7
    cmp __conio+1
    bcs __breturn
    // cscroll::@3
    // gotoxy(0,0)
    // [279] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
    lda #0
    pha
    // [280] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
    pha
    // [281] callexecute gotoxy  -- call_vprc1 
    jsr gotoxy
    // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
    pla
    pla
    // cscroll::@return
  __breturn:
    // }
    // [283] return 
    rts
    // [284] phi from cscroll::@1 to cscroll::@4 [phi:cscroll::@1->cscroll::@4]
    // cscroll::@4
  __b4:
    // insertup(1)
    // [285] call insertup
    jsr insertup
    // cscroll::@5
    // gotoxy( 0, __conio.height)
    // [286] stackpush(char) = 0 -- _stackpushbyte_=vbuc1 
    lda #0
    pha
    // [287] stackpush(char) = *((char *)&__conio+7) -- _stackpushbyte_=_deref_pbuc1 
    lda __conio+7
    pha
    // [288] callexecute gotoxy  -- call_vprc1 
    jsr gotoxy
    // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
    pla
    pla
    // clearline()
    // [290] call clearline
    jsr clearline
    rts
}
  // insertup
// Insert a new line, and scroll the upper part of the screen up.
// void insertup(char rows)
insertup: {
    .label insertup__4 = 2
    .label insertup__6 = $f
    .label insertup__7 = 2
    .label y = $c
    // __conio.width+1
    // [291] insertup::$0 = *((char *)&__conio+6) + 1 -- vbum1=_deref_pbuc1_plus_1 
    lda __conio+6
    inc
    sta insertup__0
    // unsigned char width = (__conio.width+1) * 2
    // [292] insertup::width#0 = insertup::$0 << 1 -- vbum1=vbum1_rol_1 
    // {asm{.byte $db}}
    asl width
    // [293] phi from insertup to insertup::@1 [phi:insertup->insertup::@1]
    // [293] phi insertup::y#2 = 0 [phi:insertup->insertup::@1#0] -- vbuz1=vbuc1 
    lda #0
    sta.z y
    // insertup::@1
  __b1:
    // for(unsigned char y=0; y<__conio.cursor_y; y++)
    // [294] if(insertup::y#2<*((char *)&__conio+1)) goto insertup::@2 -- vbuz1_lt__deref_pbuc1_then_la1 
    lda.z y
    cmp __conio+1
    bcc __b2
    // [295] phi from insertup::@1 to insertup::@3 [phi:insertup::@1->insertup::@3]
    // insertup::@3
    // clearline()
    // [296] call clearline
    jsr clearline
    // insertup::@return
    // }
    // [297] return 
    rts
    // insertup::@2
  __b2:
    // y+1
    // [298] insertup::$4 = insertup::y#2 + 1 -- vbuz1=vbuz2_plus_1 
    lda.z y
    inc
    sta.z insertup__4
    // memcpy8_vram_vram(__conio.mapbase_bank, __conio.offsets[y], __conio.mapbase_bank, __conio.offsets[y+1], width)
    // [299] insertup::$6 = insertup::y#2 << 1 -- vbuz1=vbuz2_rol_1 
    lda.z y
    asl
    sta.z insertup__6
    // [300] insertup::$7 = insertup::$4 << 1 -- vbuz1=vbuz1_rol_1 
    asl.z insertup__7
    // [301] memcpy8_vram_vram::dbank_vram#0 = *((char *)&__conio+5) -- vbuz1=_deref_pbuc1 
    lda __conio+5
    sta.z memcpy8_vram_vram.dbank_vram
    // [302] memcpy8_vram_vram::doffset_vram#0 = ((unsigned int *)&__conio+$15)[insertup::$6] -- vwuz1=pwuc1_derefidx_vbuz2 
    ldy.z insertup__6
    lda __conio+$15,y
    sta.z memcpy8_vram_vram.doffset_vram
    lda __conio+$15+1,y
    sta.z memcpy8_vram_vram.doffset_vram+1
    // [303] memcpy8_vram_vram::sbank_vram#0 = *((char *)&__conio+5) -- vbuz1=_deref_pbuc1 
    lda __conio+5
    sta.z memcpy8_vram_vram.sbank_vram
    // [304] memcpy8_vram_vram::soffset_vram#0 = ((unsigned int *)&__conio+$15)[insertup::$7] -- vwuz1=pwuc1_derefidx_vbuz2 
    ldy.z insertup__7
    lda __conio+$15,y
    sta.z memcpy8_vram_vram.soffset_vram
    lda __conio+$15+1,y
    sta.z memcpy8_vram_vram.soffset_vram+1
    // [305] memcpy8_vram_vram::num8#1 = insertup::width#0 -- vbuz1=vbum2 
    lda width
    sta.z memcpy8_vram_vram.num8_1
    // [306] call memcpy8_vram_vram
    jsr memcpy8_vram_vram
    // insertup::@4
    // for(unsigned char y=0; y<__conio.cursor_y; y++)
    // [307] insertup::y#1 = ++ insertup::y#2 -- vbuz1=_inc_vbuz1 
    inc.z y
    // [293] phi from insertup::@4 to insertup::@1 [phi:insertup::@4->insertup::@1]
    // [293] phi insertup::y#2 = insertup::y#1 [phi:insertup::@4->insertup::@1#0] -- register_copy 
    jmp __b1
  .segment DataConIO
    insertup__0: .byte 0
    .label width = insertup__0
}
.segment CodeConIO
  // clearline
clearline: {
    .label clearline__0 = 4
    .label clearline__1 = 6
    .label clearline__2 = 7
    .label clearline__3 = 5
    .label addr = $d
    .label c = 2
    // unsigned int addr = __conio.offsets[__conio.cursor_y]
    // [308] clearline::$3 = *((char *)&__conio+1) << 1 -- vbuz1=_deref_pbuc1_rol_1 
    lda __conio+1
    asl
    sta.z clearline__3
    // [309] clearline::addr#0 = ((unsigned int *)&__conio+$15)[clearline::$3] -- vwuz1=pwuc1_derefidx_vbuz2 
    tay
    lda __conio+$15,y
    sta.z addr
    lda __conio+$15+1,y
    sta.z addr+1
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [310] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // BYTE0(addr)
    // [311] clearline::$0 = byte0  clearline::addr#0 -- vbuz1=_byte0_vwuz2 
    lda.z addr
    sta.z clearline__0
    // *VERA_ADDRX_L = BYTE0(addr)
    // [312] *VERA_ADDRX_L = clearline::$0 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_L
    // BYTE1(addr)
    // [313] clearline::$1 = byte1  clearline::addr#0 -- vbuz1=_byte1_vwuz2 
    lda.z addr+1
    sta.z clearline__1
    // *VERA_ADDRX_M = BYTE1(addr)
    // [314] *VERA_ADDRX_M = clearline::$1 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_M
    // __conio.mapbase_bank | VERA_INC_1
    // [315] clearline::$2 = *((char *)&__conio+5) | VERA_INC_1 -- vbuz1=_deref_pbuc1_bor_vbuc2 
    lda #VERA_INC_1
    ora __conio+5
    sta.z clearline__2
    // *VERA_ADDRX_H = __conio.mapbase_bank | VERA_INC_1
    // [316] *VERA_ADDRX_H = clearline::$2 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_H
    // register unsigned char c=__conio.width
    // [317] clearline::c#0 = *((char *)&__conio+6) -- vbuz1=_deref_pbuc1 
    lda __conio+6
    sta.z c
    // [318] phi from clearline clearline::@1 to clearline::@1 [phi:clearline/clearline::@1->clearline::@1]
    // [318] phi clearline::c#2 = clearline::c#0 [phi:clearline/clearline::@1->clearline::@1#0] -- register_copy 
    // clearline::@1
  __b1:
    // *VERA_DATA0 = ' '
    // [319] *VERA_DATA0 = ' 'pm -- _deref_pbuc1=vbuc2 
    lda #' '
    sta VERA_DATA0
    // *VERA_DATA0 = __conio.color
    // [320] *VERA_DATA0 = *((char *)&__conio+$d) -- _deref_pbuc1=_deref_pbuc2 
    lda __conio+$d
    sta VERA_DATA0
    // c--;
    // [321] clearline::c#1 = -- clearline::c#2 -- vbuz1=_dec_vbuz1 
    dec.z c
    // while(c)
    // [322] if(0!=clearline::c#1) goto clearline::@1 -- 0_neq_vbuz1_then_la1 
    lda.z c
    bne __b1
    // clearline::@return
    // }
    // [323] return 
    rts
}
  // memcpy8_vram_vram
/**
 * @brief Copy a block of memory in VRAM from a source to a target destination.
 * This function is designed to copy maximum 255 bytes of memory in one step.
 * If more than 255 bytes need to be copied, use the memcpy_vram_vram function.
 *
 * @see memcpy_vram_vram
 *
 * @param dbank_vram Bank of the destination location in vram.
 * @param doffset_vram Offset of the destination location in vram.
 * @param sbank_vram Bank of the source location in vram.
 * @param soffset_vram Offset of the source location in vram.
 * @param num16 Specified the amount of bytes to be copied.
 */
// void memcpy8_vram_vram(__zp(5) char dbank_vram, __zp($d) unsigned int doffset_vram, __zp(4) char sbank_vram, __zp($a) unsigned int soffset_vram, __zp(3) char num8)
memcpy8_vram_vram: {
    .label memcpy8_vram_vram__0 = 6
    .label memcpy8_vram_vram__1 = 7
    .label memcpy8_vram_vram__2 = 4
    .label memcpy8_vram_vram__3 = 8
    .label memcpy8_vram_vram__4 = 9
    .label memcpy8_vram_vram__5 = 5
    .label num8 = 3
    .label dbank_vram = 5
    .label doffset_vram = $d
    .label sbank_vram = 4
    .label soffset_vram = $a
    .label num8_1 = 2
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [324] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // BYTE0(soffset_vram)
    // [325] memcpy8_vram_vram::$0 = byte0  memcpy8_vram_vram::soffset_vram#0 -- vbuz1=_byte0_vwuz2 
    lda.z soffset_vram
    sta.z memcpy8_vram_vram__0
    // *VERA_ADDRX_L = BYTE0(soffset_vram)
    // [326] *VERA_ADDRX_L = memcpy8_vram_vram::$0 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_L
    // BYTE1(soffset_vram)
    // [327] memcpy8_vram_vram::$1 = byte1  memcpy8_vram_vram::soffset_vram#0 -- vbuz1=_byte1_vwuz2 
    lda.z soffset_vram+1
    sta.z memcpy8_vram_vram__1
    // *VERA_ADDRX_M = BYTE1(soffset_vram)
    // [328] *VERA_ADDRX_M = memcpy8_vram_vram::$1 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_M
    // sbank_vram | VERA_INC_1
    // [329] memcpy8_vram_vram::$2 = memcpy8_vram_vram::sbank_vram#0 | VERA_INC_1 -- vbuz1=vbuz1_bor_vbuc1 
    lda #VERA_INC_1
    ora.z memcpy8_vram_vram__2
    sta.z memcpy8_vram_vram__2
    // *VERA_ADDRX_H = sbank_vram | VERA_INC_1
    // [330] *VERA_ADDRX_H = memcpy8_vram_vram::$2 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_H
    // *VERA_CTRL |= VERA_ADDRSEL
    // [331] *VERA_CTRL = *VERA_CTRL | VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
    lda #VERA_ADDRSEL
    ora VERA_CTRL
    sta VERA_CTRL
    // BYTE0(doffset_vram)
    // [332] memcpy8_vram_vram::$3 = byte0  memcpy8_vram_vram::doffset_vram#0 -- vbuz1=_byte0_vwuz2 
    lda.z doffset_vram
    sta.z memcpy8_vram_vram__3
    // *VERA_ADDRX_L = BYTE0(doffset_vram)
    // [333] *VERA_ADDRX_L = memcpy8_vram_vram::$3 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_L
    // BYTE1(doffset_vram)
    // [334] memcpy8_vram_vram::$4 = byte1  memcpy8_vram_vram::doffset_vram#0 -- vbuz1=_byte1_vwuz2 
    lda.z doffset_vram+1
    sta.z memcpy8_vram_vram__4
    // *VERA_ADDRX_M = BYTE1(doffset_vram)
    // [335] *VERA_ADDRX_M = memcpy8_vram_vram::$4 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_M
    // dbank_vram | VERA_INC_1
    // [336] memcpy8_vram_vram::$5 = memcpy8_vram_vram::dbank_vram#0 | VERA_INC_1 -- vbuz1=vbuz1_bor_vbuc1 
    lda #VERA_INC_1
    ora.z memcpy8_vram_vram__5
    sta.z memcpy8_vram_vram__5
    // *VERA_ADDRX_H = dbank_vram | VERA_INC_1
    // [337] *VERA_ADDRX_H = memcpy8_vram_vram::$5 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_H
    // [338] phi from memcpy8_vram_vram memcpy8_vram_vram::@2 to memcpy8_vram_vram::@1 [phi:memcpy8_vram_vram/memcpy8_vram_vram::@2->memcpy8_vram_vram::@1]
  __b1:
    // [338] phi memcpy8_vram_vram::num8#2 = memcpy8_vram_vram::num8#1 [phi:memcpy8_vram_vram/memcpy8_vram_vram::@2->memcpy8_vram_vram::@1#0] -- register_copy 
  // the size is only a byte, this is the fastest loop!
    // memcpy8_vram_vram::@1
    // while (num8--)
    // [339] memcpy8_vram_vram::num8#0 = -- memcpy8_vram_vram::num8#2 -- vbuz1=_dec_vbuz2 
    ldy.z num8_1
    dey
    sty.z num8
    // [340] if(0!=memcpy8_vram_vram::num8#2) goto memcpy8_vram_vram::@2 -- 0_neq_vbuz1_then_la1 
    lda.z num8_1
    bne __b2
    // memcpy8_vram_vram::@return
    // }
    // [341] return 
    rts
    // memcpy8_vram_vram::@2
  __b2:
    // *VERA_DATA1 = *VERA_DATA0
    // [342] *VERA_DATA1 = *VERA_DATA0 -- _deref_pbuc1=_deref_pbuc2 
    lda VERA_DATA0
    sta VERA_DATA1
    // [343] memcpy8_vram_vram::num8#6 = memcpy8_vram_vram::num8#0 -- vbuz1=vbuz2 
    lda.z num8
    sta.z num8_1
    jmp __b1
}
  // File Data
.segment DataConIO
  funcs: .word clrscr, gotoxy, wherex, wherey, screensize, screensizex, screensizey, cputc, cputln, cputcxy, cputs, cputsxy, textcolor, bgcolor, bordercolor, kbhit, cursor, scroll, screenlayer0, screenlayer1, cpeekc, cpeekcxy
  __conio: .fill SIZEOF_STRUCT___1, 0
}
