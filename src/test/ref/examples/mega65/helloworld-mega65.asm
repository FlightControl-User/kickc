  .cpu _45gs02// MEGA65 platform PRG executable starting in MEGA65 mode.
.file [name="helloworld-mega65.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$2001]
.segmentdef Code [start=$2017]
.segmentdef Data [startAfter="Code"]
.segment Basic
.byte $0a, $20, $0a, $00, $fe, $02, $20, $30, $00       // 10 BANK 0
.byte $15, $20, $14, $00, $9e, $20                      // 20 SYS 
.text toIntString(__start)                                   //         NNNN
.byte $00, $00, $00                                     // 
    // File Comments
// Hello World for MEGA 65 - using stdio.h and conio.h
/// @file
/// Functions for performing input and output.
  // Global constants and variables

    // constants
  /// Map 2nd KB of colour RAM $DC00-$DFFF (hiding CIA's)
  .label CRAM2K = 1
  .label STACK_BASE = $103
  /// I/O Personality selection
  .label IO_KEY = $d02f
  /// C65 Banking Register
  .label IO_BANK = $d030
  /// Color Ram
  .label COLORRAM = $d800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $800

    // variables

  .label conio_cursor_x = 0
  .label conio_cursor_y = 1
  .label conio_line_color = 2
  .label conio_line_text = 4
  .label conio_textcolor = 6
    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(4) void *destination, __zp(2) void *source, unsigned int num)
memcpy: {

    // constants

    // variables

  .label destination = $d
  .label dst = $d
  .label source = $f
  .label src = $f
  .label src_end = $11
    // [91] memcpy::src_end#0 = (char *)memcpy::source#2 + (unsigned int)$19*$50-$50 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z source
  clc
  adc #<$19*$50-$50
  sta.z src_end
  lda.z source+1
  adc #>$19*$50-$50
  sta.z src_end+1
  // [92] memcpy::src#4 = (char *)memcpy::source#2
  // [93] memcpy::dst#4 = (char *)memcpy::destination#2
  // [94] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [94] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [94] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [95] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [96] return 
  rts
  // memcpy::@2
__b2:
  // [97] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [98] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inw.z dst
  // [99] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
  inw.z src
  jmp __b1
}

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(Z) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = $f
  .label end = $d
  .label str = $f
    // memset::@1
  // [101] memset::end#0 = (char *)memset::str#3 + $50 -- pbuz1=pbuz2_plus_vbuc1 
  lda #$50
  clc
  adc.z str
  sta.z end
  lda #0
  adc.z str+1
  sta.z end+1
  // [102] memset::dst#4 = (char *)memset::str#3
  // [103] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [103] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [104] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [105] return 
  rts
  // memset::@3
__b3:
  // [106] *memset::dst#2 = memset::c#4 -- _deref_pbuz1=vbuzz 
  tza
  ldy #0
  sta (dst),y
  // [107] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inw.z dst
  jmp __b2
}

    // code segment
.segment Code
  // gotoxy
// Set the cursor to the specified position
// void gotoxy(char x, __register(A) char y)
gotoxy: {

    // constants

    // variables

  .label gotoxy__5 = 7
  .label gotoxy__6 = 9
  .label gotoxy__7 = 9
  .label gotoxy__8 = $b
  .label gotoxy__9 = 9
  .label line_offset = 9
    // [45] if(gotoxy::y#3<$19+1) goto gotoxy::@3 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19+1
  bcc __b2
  // [47] phi from gotoxy to gotoxy::@1 [phi:gotoxy->gotoxy::@1]
  // [47] phi gotoxy::y#4 = 0 [phi:gotoxy->gotoxy::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [46] phi from gotoxy to gotoxy::@3 [phi:gotoxy->gotoxy::@3]
  // gotoxy::@3
  // [47] phi from gotoxy::@3 to gotoxy::@1 [phi:gotoxy::@3->gotoxy::@1]
  // [47] phi gotoxy::y#4 = gotoxy::y#3 [phi:gotoxy::@3->gotoxy::@1#0] -- register_copy 
  // gotoxy::@1
  // gotoxy::@2
__b2:
  // [48] conio_cursor_x = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z conio_cursor_x
  // [49] conio_cursor_y = gotoxy::y#4 -- vbuz1=vbuaa 
  sta.z conio_cursor_y
  // [50] gotoxy::$7 = (unsigned int)gotoxy::y#4 -- vwuz1=_word_vbuaa 
  sta.z gotoxy__7
  tza
  sta.z gotoxy__7+1
  // [51] gotoxy::$8 = gotoxy::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z gotoxy__7
  asl
  sta.z gotoxy__8
  lda.z gotoxy__7+1
  rol
  sta.z gotoxy__8+1
  asl.z gotoxy__8
  rol.z gotoxy__8+1
  // [52] gotoxy::$9 = gotoxy::$8 + gotoxy::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z gotoxy__9
  adc.z gotoxy__8
  sta.z gotoxy__9
  lda.z gotoxy__9+1
  adc.z gotoxy__8+1
  sta.z gotoxy__9+1
  // [53] gotoxy::line_offset#0 = gotoxy::$9 << 4 -- vwuz1=vwuz1_rol_4 
  asw line_offset
  asw line_offset
  asw line_offset
  asw line_offset
  // [54] gotoxy::$5 = DEFAULT_SCREEN + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z line_offset
  clc
  adc #<DEFAULT_SCREEN
  sta.z gotoxy__5
  lda.z line_offset+1
  adc #>DEFAULT_SCREEN
  sta.z gotoxy__5+1
  // [55] conio_line_text = gotoxy::$5 -- pbuz1=pbuz2 
  lda.z gotoxy__5
  sta.z conio_line_text
  lda.z gotoxy__5+1
  sta.z conio_line_text+1
  // [56] gotoxy::$6 = COLORRAM + gotoxy::line_offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z gotoxy__6
  clc
  adc #<COLORRAM
  sta.z gotoxy__6
  lda.z gotoxy__6+1
  adc #>COLORRAM
  sta.z gotoxy__6+1
  // [57] conio_line_color = gotoxy::$6 -- pbuz1=pbuz2 
  lda.z gotoxy__6
  sta.z conio_line_color
  lda.z gotoxy__6+1
  sta.z conio_line_color+1
  // gotoxy::@return
  // [58] return 
  rts
}

    // code segment
.segment Code
  // cputc
// Output one character at the current cursor position
// Moves the cursor forward. Scrolls the entire screen if needed
// void cputc(__register(A) char c)
cputc: {

    // constants
  .const OFFSET_STACK_C = 0

    // variables

    // [24] cputc::c#0 = stackidx(char,cputc::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [25] if(cputc::c#0==' ') goto cputc::@1 -- vbuaa_eq_vbuc1_then_la1 
  cmp #'\n'
  beq __b1
  // cputc::@2
  // [26] conio_line_text[conio_cursor_x] = cputc::c#0 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldz conio_cursor_x
  sta (conio_line_text),z
  // [27] conio_line_color[conio_cursor_x] = conio_textcolor#15 -- pbuz1_derefidx_vbuz2=vbuz3 
  lda.z conio_textcolor
  sta (conio_line_color),z
  // [28] conio_cursor_x = ++ conio_cursor_x -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_x
  // [29] if(conio_cursor_x!=$50) goto cputc::@return -- vbuz1_neq_vbuc1_then_la1 
  ldz #$50
  cpz.z conio_cursor_x
  bne __breturn
  // [30] phi from cputc::@2 to cputc::@3 [phi:cputc::@2->cputc::@3]
  // cputc::@3
  // [31] call cputln
  jsr cputln
  // cputc::@return
__breturn:
  // [32] return 
  rts
  // [33] phi from cputc to cputc::@1 [phi:cputc->cputc::@1]
  // cputc::@1
__b1:
  // [34] call cputln
  jsr cputln
  rts
}

    // code segment
.segment Code
  // cputln
// Print a newline
// void cputln()
cputln: {

    // constants

    // variables

    // [59] conio_line_text = conio_line_text + $50 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$50
  clc
  adc.z conio_line_text
  sta.z conio_line_text
  bcc !+
  inc.z conio_line_text+1
!:
  // [60] conio_line_color = conio_line_color + $50 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$50
  clc
  adc.z conio_line_color
  sta.z conio_line_color
  bcc !+
  inc.z conio_line_color+1
!:
  // [61] conio_cursor_x = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z conio_cursor_x
  // [62] conio_cursor_y = ++ conio_cursor_y -- vbuz1=_inc_vbuz1 
  inc.z conio_cursor_y
  // [63] call cscroll
  jsr cscroll
  // cputln::@return
  // [64] return 
  rts
}

    // code segment
.segment Code
  // memoryRemap
// Remap some of the eight 8K memory blocks in the 64K address space of the 6502 to point somewhere else in the first 1MB memory space of the MEGA65.
// After the remapping the CPU will access the mapped memory whenever it uses instructions that access a remapped block.
// See section 2.3.4 in http://www.zimmers.net/cbmpics/cbm/c65/c65manual.txt for a description of the CPU memory remapper of the C65.
// remapBlocks: Indicates which 8K blocks of the 6502 address space to remap. Each bit represents one 8K block
// - bit 0  Memory block $0000-$1fff. Use constant MEMORYBLOCK_0000.
// - bit 1  Memory block $2000-$3fff. Use constant MEMORYBLOCK_2000.
// - bit 2  Memory block $4000-$5fff. Use constant MEMORYBLOCK_4000.
// - bit 3  Memory block $6000-$7fff. Use constant MEMORYBLOCK_6000.
// - bit 4  Memory block $8000-$9fff. Use constant MEMORYBLOCK_8000.
// - bit 5  Memory block $a000-$bfff. Use constant MEMORYBLOCK_A000.
// - bit 6  Memory block $c000-$dfff. Use constant MEMORYBLOCK_C000.
// - bit 7  Memory block $e000-$ffff. Use constant MEMORYBLOCK_E000.
// lowerPageOffset: Offset that will be added to any remapped blocks in the lower 32K of memory (block 0-3).
// The offset is a page offset (meaning it is multiplied by 0x100). Only the lower 12bits of the passed value is used.
// - If block 0 ($0000-$1fff) is remapped it will point to lowerPageOffset*$100.
// - If block 1 ($2000-$3fff) is remapped it will point to lowerPageOffset*$100 + $2000.
// - If block 2 ($4000-$5fff) is remapped it will point to lowerPageOffset*$100 + $4000.
// - If block 3 ($6000-$7fff) is remapped it will point to lowerPageOffset*$100 + $6000.
// upperPageOffset: Offset that will be added to any remapped blocks in the upper 32K of memory (block 4-7).
// The offset is a page offset (meaning it is multiplied by 0x100). Only the lower 12bits of the passed value is used.
// - If block 4 ($8000-$9fff) is remapped it will point to upperPageOffset*$100 + $8000
// - If block 5 ($a000-$bfff) is remapped it will point to upperPageOffset*$100 + $a000.
// - If block 6 ($c000-$dfff) is remapped it will point to upperPageOffset*$100 + $c000.
// - If block 7 ($e000-$ffff) is remapped it will point to upperPageOffset*$100 + $e000.
// void memoryRemap(char remapBlocks, unsigned int lowerPageOffset, unsigned int upperPageOffset)
memoryRemap: {

    // constants

    // variables

  .label aVal = $13
  .label xVal = $14
  .label yVal = $15
  .label zVal = $16
    // [38] memoryRemap::aVal = 0 -- vbuz1=vbuc1 
  // lower blocks offset page low
  ldz #0
  stz.z aVal
  // [39] memoryRemap::xVal = 0 -- vbuz1=vbuc1 
  // lower blocks to map + lower blocks offset high nibble
  stz.z xVal
  // [40] memoryRemap::yVal = 0 -- vbuz1=vbuc1 
  // upper blocks offset page
  stz.z yVal
  // [41] memoryRemap::zVal = 0 -- vbuz1=vbuc1 
  // upper blocks to map + upper blocks offset page high nibble
  stz.z zVal
  // asm { ldaaVal ldxxVal ldyyVal ldzzVal map eom  }
  lda aVal
  ldx xVal
  ldy yVal
  map
  eom
  // memoryRemap::@return
  // [43] return 
  rts
}

    // code segment
.segment Code
  // cscroll
// Scroll the entire screen if the cursor is beyond the last line
// void cscroll()
cscroll: {

    // constants

    // variables

    // [74] if(conio_cursor_y!=$19) goto cscroll::@return -- vbuz1_neq_vbuc1_then_la1 
  ldz #$19
  cpz.z conio_cursor_y
  bne __breturn
  // cscroll::@1
  // [75] if(0!=conio_scroll_enable#11) goto cscroll::@3 -- 0_neq_vbuyy_then_la1 
  cpy #0
  bne __b3
  // [76] phi from cscroll::@1 to cscroll::@2 [phi:cscroll::@1->cscroll::@2]
  // cscroll::@2
  // [77] call gotoxy
  // [44] phi from cscroll::@2 to gotoxy [phi:cscroll::@2->gotoxy]
  // [44] phi gotoxy::y#3 = 0 [phi:cscroll::@2->gotoxy#0] -- vbuaa=vbuc1 
  lda #0
  jsr gotoxy
  // cscroll::@return
__breturn:
  // [78] return 
  rts
  // [79] phi from cscroll::@1 to cscroll::@3 [phi:cscroll::@1->cscroll::@3]
  // cscroll::@3
__b3:
  // [80] call memcpy
  // [90] phi from cscroll::@3 to memcpy [phi:cscroll::@3->memcpy]
  // [90] phi memcpy::destination#2 = (void *)DEFAULT_SCREEN [phi:cscroll::@3->memcpy#0] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memcpy.destination
  lda #>DEFAULT_SCREEN
  sta.z memcpy.destination+1
  // [90] phi memcpy::source#2 = (void *)DEFAULT_SCREEN+$50 [phi:cscroll::@3->memcpy#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$50
  sta.z memcpy.source
  lda #>DEFAULT_SCREEN+$50
  sta.z memcpy.source+1
  jsr memcpy
  // [81] phi from cscroll::@3 to cscroll::@4 [phi:cscroll::@3->cscroll::@4]
  // cscroll::@4
  // [82] call memcpy
  // [90] phi from cscroll::@4 to memcpy [phi:cscroll::@4->memcpy]
  // [90] phi memcpy::destination#2 = (void *)COLORRAM [phi:cscroll::@4->memcpy#0] -- pvoz1=pvoc1 
  lda #<COLORRAM
  sta.z memcpy.destination
  lda #>COLORRAM
  sta.z memcpy.destination+1
  // [90] phi memcpy::source#2 = (void *)COLORRAM+$50 [phi:cscroll::@4->memcpy#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$50
  sta.z memcpy.source
  lda #>COLORRAM+$50
  sta.z memcpy.source+1
  jsr memcpy
  // [83] phi from cscroll::@4 to cscroll::@5 [phi:cscroll::@4->cscroll::@5]
  // cscroll::@5
  // [84] call memset
  // [100] phi from cscroll::@5 to memset [phi:cscroll::@5->memset]
  // [100] phi memset::c#4 = ' ' [phi:cscroll::@5->memset#0] -- vbuzz=vbuc1 
  ldz #' '
  // [100] phi memset::str#3 = (void *)DEFAULT_SCREEN+(unsigned int)$19*$50-$50 [phi:cscroll::@5->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN+$19*$50-$50
  sta.z memset.str
  lda #>DEFAULT_SCREEN+$19*$50-$50
  sta.z memset.str+1
  jsr memset
  // cscroll::@6
  // [85] memset::c#1 = conio_textcolor#15 -- vbuzz=vbuz1 
  ldz conio_textcolor
  // [86] call memset
  // [100] phi from cscroll::@6 to memset [phi:cscroll::@6->memset]
  // [100] phi memset::c#4 = memset::c#1 [phi:cscroll::@6->memset#0] -- register_copy 
  // [100] phi memset::str#3 = (void *)COLORRAM+(unsigned int)$19*$50-$50 [phi:cscroll::@6->memset#1] -- pvoz1=pvoc1 
  lda #<COLORRAM+$19*$50-$50
  sta.z memset.str
  lda #>COLORRAM+$19*$50-$50
  sta.z memset.str+1
  jsr memset
  // cscroll::@7
  // [87] conio_line_text = conio_line_text - $50 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_text
  sbc #$50
  sta.z conio_line_text
  lda.z conio_line_text+1
  sbc #0
  sta.z conio_line_text+1
  // [88] conio_line_color = conio_line_color - $50 -- pbuz1=pbuz1_minus_vbuc1 
  sec
  lda.z conio_line_color
  sbc #$50
  sta.z conio_line_color
  lda.z conio_line_color+1
  sbc #0
  sta.z conio_line_color+1
  // [89] conio_cursor_y = -- conio_cursor_y -- vbuz1=_dec_vbuz1 
  dec.z conio_cursor_y
  rts
}

    // code segment
.segment Code
  // conio_mega65_init
// Enable 2K Color ROM
// void conio_mega65_init()
conio_mega65_init: {

    // constants
  // Position cursor at current line
  .label BASIC_CURSOR_LINE = $eb

    // variables

    // conio_mega65_init::SEI1
  // asm { sei  }
  sei
  // [11] phi from conio_mega65_init::SEI1 to conio_mega65_init::@2 [phi:conio_mega65_init::SEI1->conio_mega65_init::@2]
  // conio_mega65_init::@2
  // [12] call memoryRemap
  // Map memory to BANK 0 : 0x00XXXX - giving access to I/O
  jsr memoryRemap
  // conio_mega65_init::@3
  // [13] *IO_KEY = $47 -- _deref_pbuc1=vbuc2 
  // Enable the VIC 4
  ldz #$47
  stz IO_KEY
  // [14] *IO_KEY = $53 -- _deref_pbuc1=vbuc2 
  ldz #$53
  stz IO_KEY
  // [15] *IO_BANK = *IO_BANK | CRAM2K -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Enable 2K Color RAM
  lda #CRAM2K
  ora IO_BANK
  sta IO_BANK
  // [16] conio_mega65_init::line#0 = *conio_mega65_init::BASIC_CURSOR_LINE + 1 -- vbuaa=_deref_pbuc1_plus_1 
  lda.z BASIC_CURSOR_LINE
  inc
  // [17] if(conio_mega65_init::line#0<$19) goto conio_mega65_init::@4 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$19
  bcc __b1
  // [19] phi from conio_mega65_init::@3 to conio_mega65_init::@1 [phi:conio_mega65_init::@3->conio_mega65_init::@1]
  // [19] phi conio_mega65_init::line#2 = $19-1 [phi:conio_mega65_init::@3->conio_mega65_init::@1#0] -- vbuaa=vbuc1 
  lda #$19-1
  // [18] phi from conio_mega65_init::@3 to conio_mega65_init::@4 [phi:conio_mega65_init::@3->conio_mega65_init::@4]
  // conio_mega65_init::@4
  // [19] phi from conio_mega65_init::@4 to conio_mega65_init::@1 [phi:conio_mega65_init::@4->conio_mega65_init::@1]
  // [19] phi conio_mega65_init::line#2 = conio_mega65_init::line#0 [phi:conio_mega65_init::@4->conio_mega65_init::@1#0] -- register_copy 
  // conio_mega65_init::@1
__b1:
  // [20] gotoxy::y#2 = conio_mega65_init::line#2
  // [21] call gotoxy
  // [44] phi from conio_mega65_init::@1 to gotoxy [phi:conio_mega65_init::@1->gotoxy]
  // [44] phi gotoxy::y#3 = gotoxy::y#2 [phi:conio_mega65_init::@1->gotoxy#0] -- register_copy 
  jsr gotoxy
  // conio_mega65_init::@return
  // [22] return 
  rts
}

    // code segment
.segment Code
  // printf_str
/// Print a NUL-terminated string
// void printf_str(void (*putc)(char), __zp($15) const char *s)
printf_str: {

    // constants

    // variables

  .label s = $17
    // [66] phi from printf_str to printf_str::@1 [phi:printf_str->printf_str::@1]
  // [66] phi printf_str::s#2 = main::s [phi:printf_str->printf_str::@1#0] -- pbuz1=pbuc1 
  lda #<main.s
  sta.z s
  lda #>main.s
  sta.z s+1
  // printf_str::@1
__b1:
  // [67] printf_str::c#1 = *printf_str::s#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (s),y
  // [68] printf_str::s#0 = ++ printf_str::s#2 -- pbuz1=_inc_pbuz1 
  inw.z s
  // [69] if(0!=printf_str::c#1) goto printf_str::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // printf_str::@return
  // [70] return 
  rts
  // printf_str::@2
__b2:
  // [71] stackpush(char) = printf_str::c#1 -- _stackpushbyte_=vbuaa 
  pha
  // [72] callexecute cputc  -- call_vprc1 
  jsr cputc
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [66] phi from printf_str::@2 to printf_str::@1 [phi:printf_str::@2->printf_str::@1]
  // [66] phi printf_str::s#2 = printf_str::s#0 [phi:printf_str::@2->printf_str::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
//#define __STDIO_ERROR
// void main()
main: {

    // constants

    // variables

    // [36] call printf_str
  // [65] phi from main to printf_str [phi:main->printf_str]
  jsr printf_str
  // main::@return
  // [37] return 
  rts
.segment Data
  s: .text "hello world!"
  .byte 0
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] conio_cursor_x = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z conio_cursor_x
  // [2] conio_cursor_y = 0 -- vbuz1=vbuc1 
  stz.z conio_cursor_y
  // [3] conio_line_text = DEFAULT_SCREEN -- pbuz1=pbuc1 
  lda #<DEFAULT_SCREEN
  sta.z conio_line_text
  lda #>DEFAULT_SCREEN
  sta.z conio_line_text+1
  // [4] conio_line_color = COLORRAM -- pbuz1=pbuc1 
  lda #<COLORRAM
  sta.z conio_line_color
  lda #>COLORRAM
  sta.z conio_line_color+1
  // [5] call conio_mega65_init
  // [9] phi from __start::__init1 to conio_mega65_init [phi:__start::__init1->conio_mega65_init]
  jsr conio_mega65_init
  // [6] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [7] call main
  // [35] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

