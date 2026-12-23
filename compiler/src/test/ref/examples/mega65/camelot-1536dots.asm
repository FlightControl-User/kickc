  .cpu _45gs02// MEGA65 platform PRG executable starting in MEGA65 mode.
.file [name="camelot-1536dots.prg", type="prg", segments="Program"]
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
// A pretty simple double sine plotter
  // Global constants and variables

    // constants
  /// $47, $53: MEGA65 personality
  .label VICIV_KEY_M65_A = $47
  .label VICIV_KEY_M65_B = $53
  /// 6    FAST  Enable C65 FAST mode (3 .5MHz)
  .label VICIV_FAST = $40
  /// $D054 VIC-IV Control register C
  /// 0 CHR16 enable 16-bit character numbers (two screen bytes per character)
  .label VICIV_CHR16 = 1
  /// 6 VIC-IV:VFAST C65GS FAST mode (48MHz)
  .label VICIV_VFAST = $40
  /// $D06E.0-6 SPRPTRADR sprite pointer address (bits 22 - 16)
  ///   7 SPRPTR16 16-bit sprite pointer mode (allows sprites to be located on any 64 byte boundary in chip RAM)
  .label VICIV_SPRPTR16 = $80
  /// DMA command fill
  .label DMA_COMMAND_FILL = 3
  /// Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  /// RAM in 0xA000, 0xE000 I/O in 0xD000
  .label PROCPORT_RAM_IO = 5
  /// The colors of the C64
  .label BLACK = 0
  .label WHITE = 1
  .label PURPLE = 4
  .label BLUE = 6
  .label DARK_GREY = $b
  // Sine table
  .label SINY1_SIZE = $2dd
  .label SINY2_SIZE = $13d
  .label SINX1_SIZE = $64d
  .label SINX2_SIZE = $223
  .label SIZEOF_UNSIGNED_INT = 2
  .label OFFSET_STRUCT_F018_DMAGIC_EN018B = 3
  .label OFFSET_STRUCT_DMA_LIST_F018B_COUNT = 1
  .label OFFSET_STRUCT_DMA_LIST_F018B_SRC = 3
  .label OFFSET_STRUCT_DMA_LIST_F018B_DEST = 6
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRMB = 4
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRBANK = 2
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRMSB = 1
  .label OFFSET_STRUCT_MEGA65_VICIV_KEY = $2f
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLA = $30
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLB = $31
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLC = $54
  .label OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_LOLO = $6c
  .label OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_LOHI = $6d
  .label OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_HILO = $6e
  .label OFFSET_STRUCT_MEGA65_VICIV_SPRITES_ENABLE = $15
  .label OFFSET_STRUCT_MEGA65_VICIV_SPRITES_PRIORITY = $1b
  .label OFFSET_STRUCT_MEGA65_VICIV_RASTER = $12
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO = $68
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI = $69
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO = $6a
  .label OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_LO = $58
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_HI = $59
  .label OFFSET_STRUCT_MEGA65_VICIV_CHRCOUNT = $5e
  .label OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOLO = $60
  .label OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOHI = $61
  .label OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HILO = $62
  .label OFFSET_STRUCT_MEGA65_VICIV_BG_COLOR = $21
  /// Sprite X position register for sprite #0
  .label SPRITES_XPOS = $d000
  /// Sprite Y position register for sprite #0
  .label SPRITES_YPOS = $d001
  /// Sprite X position MSB register
  .label SPRITES_XMSB = $d010
  /// Sprite colors register for sprite #0
  .label SPRITES_COLOR = $d027
  /// Processor port data direction register
  .label PROCPORT_DDR = 0
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The VIC IV
  .label VICIV = $d000
  /// DMAgic F018 Controller
  .label DMA = $d700
  // Address of the screen
  .label SCREEN = $c800
  // // Absolute address of graphics buffer 1
  .label GRAPHICS1 = $a000
  // // Absolute address of graphics buffer 2
  .label GRAPHICS2 = $7000
  // Pointer to the music init routine
  .label musicInit = MUSIC
  // Pointer to the music play routine
  .label musicPlay = MUSIC+3

    // variables

  .label buffer = 0
  .label graphics_render = 1
  .label sin_x1_idx = 3
  .label sin_x2_idx = 5
  .label sin_y1_idx = 7
  .label sin_y2_idx = 9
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

  .label aVal = $16
  .label xVal = $17
  .label yVal = $18
  .label zVal = $19
    // [64] memoryRemap::aVal = 0 -- vbuz1=vbuc1 
  // lower blocks offset page low
  ldz #0
  stz.z aVal
  // [65] memoryRemap::xVal = 0 -- vbuz1=vbuc1 
  // lower blocks to map + lower blocks offset high nibble
  stz.z xVal
  // [66] memoryRemap::yVal = 0 -- vbuz1=vbuc1 
  // upper blocks offset page
  stz.z yVal
  // [67] memoryRemap::zVal = 0 -- vbuz1=vbuc1 
  // upper blocks to map + upper blocks offset page high nibble
  stz.z zVal
  // asm { ldaaVal ldxxVal ldyyVal ldzzVal map eom  }
  lda aVal
  ldx xVal
  ldy yVal
  map
  eom
  // memoryRemap::@return
  // [69] return 
  rts
}

    // code segment
.segment Code
  // memset_dma
// Fill a memory block within the first 64K memory space using MEGA65 DMagic DMA
// Fills the values of num bytes at the destination with a single byte value.
// - dest The destination address (within the MB and bank)
// - fill The char to fill with
// - num The number of bytes to copy
// void memset_dma(__zp($c) void *dest, char fill, unsigned int num)
memset_dma: {

    // constants

    // variables

  .label dest = $b
    // [123] memset_dma::dmaMode#0 = *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) -- vbuxx=_deref_pbuc1 
  // Remember current F018 A/B mode
  ldx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [124] *((unsigned int *)&memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_COUNT) = (unsigned int)$28*$19*8 -- _deref_pwuc1=vwuc2 
  // Set up command
  lda #<$28*$19*8
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_COUNT
  lda #>$28*$19*8
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_COUNT+1
  // [125] *((char **)&memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_SRC) = (char *)0 -- _deref_qbuc1=pbuc2 
  lda #<0
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_SRC
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_SRC+1
  // [126] *((char **)&memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_DEST) = (char *)memset_dma::dest#3 -- _deref_qbuc1=pbuz1 
  lda.z dest
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_DEST
  lda.z dest+1
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_DEST+1
  // [127] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = 1 -- _deref_pbuc1=vbuc2 
  // Set F018B mode
  ldz #1
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [128] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB) = 0 -- _deref_pbuc1=vbuc2 
  // Set address of DMA list
  ldz #0
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB
  // [129] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK) = 0 -- _deref_pbuc1=vbuc2 
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK
  // [130] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB) = byte1 &memset_dma_command -- _deref_pbuc1=vbuc2 
  ldz #>memset_dma_command
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB
  // [131] *((char *)DMA) = byte0 &memset_dma_command -- _deref_pbuc1=vbuc2 
  // Trigger the DMA (without option lists)
  ldz #<memset_dma_command
  stz DMA
  // [132] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = memset_dma::dmaMode#0 -- _deref_pbuc1=vbuxx 
  // Re-enable F018A mode
  stx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // memset_dma::@return
  // [133] return 
  rts
}

    // code segment
.segment Code
  // lpoke
// Get the low byte from a word/int
// Get the high byte from a word/int
// Poke a byte value into memory
// Peek a byte value from memory
// Poke a value directly into memory
// - addr: The 32bit address to poke to
// - val: The value to poke
// void lpoke(__zp($1d) volatile unsigned long addr, __zp($1c) volatile char val)
lpoke: {

    // constants

    // variables

  .label addr = $d
  .label val = $11
    // asm { ldz#0 ldaval sta((addr)),z  }
  // Use the 45GS02 32-bit addressing mode
  ldz #0
  lda val
  sta ((addr)),z
  // lpoke::@return
  // [180] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toSpritePtr1_return = $ff&toSpritePtr1_sprite/$40
  .const toSpritePtr2_return = $ff&toSpritePtr2_sprite/$40
  .const toSpritePtr3_return = $ff&SPRITES/$40
  .label toSpritePtr1_sprite = SPRITES+$40
  .label toSpritePtr2_sprite = SPRITES+$80

    // variables

    // main::SEI1
  // asm { sei  }
  sei
  // [12] phi from main::SEI1 to main::@6 [phi:main::SEI1->main::@6]
  // main::@6
  // [13] call memoryRemap
  // Map memory to BANK 0 : 0x00XXXX - giving access to I/O
  jsr memoryRemap
  // main::@10
  // [14] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // Disable Kernal & Basic
  ldz #PROCPORT_DDR_MEMORY_MASK
  stz.z PROCPORT_DDR
  // [15] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  ldz #PROCPORT_RAM_IO
  stz.z PROCPORT
  // [16] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY) = VICIV_KEY_M65_A -- _deref_pbuc1=vbuc2 
  // Enable MEGA65 features
  ldz #VICIV_KEY_M65_A
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY
  // [17] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY) = VICIV_KEY_M65_B -- _deref_pbuc1=vbuc2 
  ldz #VICIV_KEY_M65_B
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY
  // [18] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLA) = 0 -- _deref_pbuc1=vbuc2 
  // No C65 ROMs are mapped
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLA
  // [19] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) | VICIV_FAST -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Enable 48MHz fast mode
  lda #VICIV_FAST
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  // [20] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) | VICIV_VFAST -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  lda #VICIV_VFAST
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  // [21] call graphics_mode
  // Initialize graphics
  jsr graphics_mode
  // main::@11
  // [22] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_LOLO) = byte0 SPRITE_PTRS -- _deref_pbuc1=vbuc2 
  // Show sprites
  ldz #<SPRITE_PTRS
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_LOLO
  // [23] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_LOHI) = byte1 SPRITE_PTRS -- _deref_pbuc1=vbuc2 
  ldz #>SPRITE_PTRS
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_LOHI
  // [24] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_HILO) = VICIV_SPRPTR16 -- _deref_pbuc1=vbuc2 
  ldz #VICIV_SPRPTR16
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRPTRADR_HILO
  // [25] phi from main::@11 to main::toSpritePtr1 [phi:main::@11->main::toSpritePtr1]
  // main::toSpritePtr1
  // main::@7
  // [26] *SPRITE_PTRS = main::toSpritePtr1_return#0 -- _deref_pwuc1=vbuc2 
  lda #<toSpritePtr1_return
  sta SPRITE_PTRS
  lda #>toSpritePtr1_return
  sta SPRITE_PTRS+1
  // [27] phi from main::@7 to main::toSpritePtr2 [phi:main::@7->main::toSpritePtr2]
  // main::toSpritePtr2
  // main::@8
  // [28] *(SPRITE_PTRS+1*SIZEOF_UNSIGNED_INT) = main::toSpritePtr2_return#0 -- _deref_pwuc1=vbuc2 
  lda #<toSpritePtr2_return
  sta SPRITE_PTRS+1*SIZEOF_UNSIGNED_INT
  lda #>toSpritePtr2_return
  sta SPRITE_PTRS+1*SIZEOF_UNSIGNED_INT+1
  // [29] phi from main::@8 to main::toSpritePtr3 [phi:main::@8->main::toSpritePtr3]
  // main::toSpritePtr3
  // main::@9
  // [30] *(SPRITE_PTRS+2*SIZEOF_UNSIGNED_INT) = main::toSpritePtr3_return#0 -- _deref_pwuc1=vbuc2 
  lda #<toSpritePtr3_return
  sta SPRITE_PTRS+2*SIZEOF_UNSIGNED_INT
  lda #>toSpritePtr3_return
  sta SPRITE_PTRS+2*SIZEOF_UNSIGNED_INT+1
  // [31] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRITES_ENABLE) = 7 -- _deref_pbuc1=vbuc2 
  ldz #7
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRITES_ENABLE
  // [32] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRITES_PRIORITY) = $ff -- _deref_pbuc1=vbuc2 
  ldz #$ff
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SPRITES_PRIORITY
  // [33] *SPRITES_COLOR = DARK_GREY -- _deref_pbuc1=vbuc2 
  ldz #DARK_GREY
  stz SPRITES_COLOR
  // [34] *(SPRITES_COLOR+1) = DARK_GREY -- _deref_pbuc1=vbuc2 
  stz SPRITES_COLOR+1
  // [35] *(SPRITES_COLOR+2) = DARK_GREY -- _deref_pbuc1=vbuc2 
  stz SPRITES_COLOR+2
  // [36] *SPRITES_YPOS = $e3 -- _deref_pbuc1=vbuc2 
  ldz #$e3
  stz SPRITES_YPOS
  // [37] *(SPRITES_YPOS+2) = $e3 -- _deref_pbuc1=vbuc2 
  stz SPRITES_YPOS+2
  // [38] *(SPRITES_YPOS+4) = $e3 -- _deref_pbuc1=vbuc2 
  stz SPRITES_YPOS+4
  // [39] *SPRITES_XPOS = $2e -- _deref_pbuc1=vbuc2 
  ldz #$2e
  stz SPRITES_XPOS
  // [40] *(SPRITES_XPOS+2) = $2e+$18 -- _deref_pbuc1=vbuc2 
  ldz #$2e+$18
  stz SPRITES_XPOS+2
  // [41] *(SPRITES_XPOS+4) = $19 -- _deref_pbuc1=vbuc2 
  ldz #$19
  stz SPRITES_XPOS+4
  // [42] *SPRITES_XMSB = 3 -- _deref_pbuc1=vbuc2 
  ldz #3
  stz SPRITES_XMSB
  // [43] call init_plot
// Initialize plotter
  // [110] phi from main::@9 to init_plot [phi:main::@9->init_plot]
  jsr init_plot
  // main::@12
  // asm { lda#0  }
  // Initialize SID 
  lda #0
  // [45] callexecute *musicInit  -- call__deref_pprc1 
  jsr musicInit
// Wait for the raster
  // main::@1
__b1:
  // [46] if(*((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_RASTER)!=$e3) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  ldz #$e3
  cpz VICIV+OFFSET_STRUCT_MEGA65_VICIV_RASTER
  bne __b1
  // main::@2
  // [47] buffer = buffer ^ 1 -- vbuz1=vbuz1_bxor_vbuc1 
  // Switch buffer
  lda #1
  eor.z buffer
  sta.z buffer
  // [48] if(buffer==0) goto main::@4 -- vbuz1_eq_0_then_la1 
  // Select charset 
  beq __b4
  // main::@3
  // [49] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO
  // [50] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI) = byte1 GRAPHICS2 -- _deref_pbuc1=vbuc2 
  ldz #>GRAPHICS2
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI
  // [51] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO
  // [52] graphics_render = GRAPHICS1 -- pbuz1=pbuc1 
  lda #<GRAPHICS1
  sta.z graphics_render
  lda #>GRAPHICS1
  sta.z graphics_render+1
  // main::@5
__b5:
  // [53] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR) = BLUE -- _deref_pbuc1=vbuc2 
  ldz #BLUE
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR
  // [54] memset_dma::dest#0 = (void *)graphics_render -- pvoz1=pvoz2 
  lda.z graphics_render
  sta.z memset_dma.dest
  lda.z graphics_render+1
  sta.z memset_dma.dest+1
  // [55] call memset_dma
// Clear the graphics
  // [122] phi from main::@5 to memset_dma [phi:main::@5->memset_dma]
  // [122] phi memset_dma::dest#3 = memset_dma::dest#0 [phi:main::@5->memset_dma#0] -- register_copy 
  jsr memset_dma
  // main::@13
  // [56] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR) = PURPLE -- _deref_pbuc1=vbuc2 
  ldz #PURPLE
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR
  // [57] call render_dots
  // Render some dots
  jsr render_dots
  // main::@14
  // [58] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR) = BLACK -- _deref_pbuc1=vbuc2 
  ldz #BLACK
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR
  // [59] callexecute *musicPlay  -- call__deref_pprc1 
  //Play  SID
  jsr musicPlay
  jmp __b1
  // main::@4
__b4:
  // [60] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO
  // [61] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI) = byte1 GRAPHICS1 -- _deref_pbuc1=vbuc2 
  ldz #>GRAPHICS1
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI
  // [62] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO
  // [63] graphics_render = GRAPHICS2 -- pbuz1=pbuc1 
  lda #<GRAPHICS2
  sta.z graphics_render
  lda #>GRAPHICS2
  sta.z graphics_render+1
  jmp __b5
}

    // code segment
.segment Code
  // init_plot
// void init_plot()
init_plot: {

    // constants

    // variables

  .label gfx = $14
  .label i = $1a
  .label init_plot__4 = $24
  .label init_plot__5 = $24
    // [111] phi from init_plot to init_plot::@1 [phi:init_plot->init_plot::@1]
  // [111] phi init_plot::gfx#2 = 0 [phi:init_plot->init_plot::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z gfx
  sta.z gfx+1
  // [111] phi init_plot::i#2 = 0 [phi:init_plot->init_plot::@1#1] -- vwuz1=vwuc1 
  sta.z i
  sta.z i+1
  // init_plot::@1
__b1:
  // [112] if(init_plot::i#2<$140) goto init_plot::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$140
  bcc __b2
  bne !+
  lda.z i
  cmp #<$140
  bcc __b2
!:
  // init_plot::@return
  // [113] return 
  rts
  // init_plot::@2
__b2:
  // [114] init_plot::$4 = init_plot::i#2 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z i
  asl
  sta.z init_plot__4
  lda.z i+1
  rol
  sta.z init_plot__4+1
  // [115] init_plot::$5 = GFX_OFFSET + init_plot::$4 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z init_plot__5
  clc
  adc #<GFX_OFFSET
  sta.z init_plot__5
  lda.z init_plot__5+1
  adc #>GFX_OFFSET
  sta.z init_plot__5+1
  // [116] *init_plot::$5 = init_plot::gfx#2 -- _deref_pwuz1=vwuz2 
  ldy #0
  lda.z gfx
  sta (init_plot__5),y
  iny
  lda.z gfx+1
  sta (init_plot__5),y
  // [117] init_plot::$1 = init_plot::i#2 & 7 -- vbuaa=vwuz1_band_vbuc1 
  lda #7
  and.z i
  // [118] if(init_plot::$1!=7) goto init_plot::@3 -- vbuaa_neq_vbuc1_then_la1 
  cmp #7
  bne __b3
  // init_plot::@4
  // [119] init_plot::gfx#1 = init_plot::gfx#2 + $c8 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$c8
  clc
  adc.z gfx
  sta.z gfx
  bcc !+
  inc.z gfx+1
!:
  // [120] phi from init_plot::@2 init_plot::@4 to init_plot::@3 [phi:init_plot::@2/init_plot::@4->init_plot::@3]
  // [120] phi init_plot::gfx#5 = init_plot::gfx#2 [phi:init_plot::@2/init_plot::@4->init_plot::@3#0] -- register_copy 
  // init_plot::@3
__b3:
  // [121] init_plot::i#1 = ++ init_plot::i#2 -- vwuz1=_inc_vwuz1 
  inw.z i
  // [111] phi from init_plot::@3 to init_plot::@1 [phi:init_plot::@3->init_plot::@1]
  // [111] phi init_plot::gfx#2 = init_plot::gfx#5 [phi:init_plot::@3->init_plot::@1#0] -- register_copy 
  // [111] phi init_plot::i#2 = init_plot::i#1 [phi:init_plot::@3->init_plot::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // plot
// Do a single plot on the canvas
// void plot(__zp(6) unsigned int x, __register(Z) char y)
plot: {

    // constants

    // variables

  .label plot__0 = $12
  .label plot__3 = $12
  .label plot__4 = $12
  .label x = $14
    // [181] plot::$3 = plot::x#0 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z x
  asl
  sta.z plot__3
  lda.z x+1
  rol
  sta.z plot__3+1
  // [182] plot::$4 = GFX_OFFSET + plot::$3 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z plot__4
  clc
  adc #<GFX_OFFSET
  sta.z plot__4
  lda.z plot__4+1
  adc #>GFX_OFFSET
  sta.z plot__4+1
  // [183] plot::$0 = graphics_render + *plot::$4 -- pbuz1=pbuz2_plus__deref_pwuz1 
  ldy #0
  clc
  lda (plot__0),y
  adc.z graphics_render
  pha
  iny
  lda (plot__0),y
  adc.z graphics_render+1
  sta.z plot__0+1
  pla
  sta.z plot__0
  // [184] plot::$2 = plot::x#0 & 7 -- vbuaa=vwuz1_band_vbuc1 
  lda #7
  and.z x
  // [185] plot::$0[plot::y#0] = plot::$0[plot::y#0] | GFX_BIT[plot::$2] -- pbuz1_derefidx_vbuzz=pbuz1_derefidx_vbuzz_bor_pbuc1_derefidx_vbuaa 
  tax
  tza
  tay
  lda (plot__0),y
  ora GFX_BIT,x
  sta (plot__0),y
  // plot::@return
  // [186] return 
  rts
}

    // code segment
.segment Code
  // render_dots
// void render_dots()
render_dots: {

    // constants

    // variables

  .label i = $22
  .label idx_x1 = $1c
  .label idx_x2 = $b
  .label idx_y1 = $24
  .label idx_y2 = $1a
  .label render_dots__20 = $14
  .label render_dots__21 = $26
  .label render_dots__22 = $14
  .label render_dots__23 = $26
  .label render_dots__24 = $28
  .label render_dots__25 = $2a
    // [134] render_dots::idx_x1#0 = sin_x1_idx -- vwuz1=vwuz2 
  // Plot some dots
  lda.z sin_x1_idx
  sta.z idx_x1
  lda.z sin_x1_idx+1
  sta.z idx_x1+1
  // [135] sin_x1_idx = sin_x1_idx + 1 -- vwuz1=vwuz1_plus_1 
  inw.z sin_x1_idx
  // [136] if(sin_x1_idx<=SINX1_SIZE) goto render_dots::@1 -- vwuz1_le_vwuc1_then_la1 
  lda.z sin_x1_idx+1
  cmp #>SINX1_SIZE
  bne !+
  lda.z sin_x1_idx
  cmp #<SINX1_SIZE
!:
  bcc __b1
  beq __b1
  // render_dots::@4
  // [137] sin_x1_idx = sin_x1_idx - SINX1_SIZE -- vwuz1=vwuz1_minus_vwuc1 
  lda.z sin_x1_idx
  sec
  sbc #<SINX1_SIZE
  sta.z sin_x1_idx
  lda.z sin_x1_idx+1
  sbc #>SINX1_SIZE
  sta.z sin_x1_idx+1
  // render_dots::@1
__b1:
  // [138] render_dots::idx_x2#0 = sin_x2_idx -- vwuz1=vwuz2 
  lda.z sin_x2_idx
  sta.z idx_x2
  lda.z sin_x2_idx+1
  sta.z idx_x2+1
  // [139] sin_x2_idx = sin_x2_idx - 1 -- vwuz1=vwuz1_minus_1 
  lda.z sin_x2_idx
  sec
  sbc #1
  sta.z sin_x2_idx
  lda.z sin_x2_idx+1
  sbc #0
  sta.z sin_x2_idx+1
  // [140] if(sin_x2_idx<=SINX2_SIZE) goto render_dots::@2 -- vwuz1_le_vwuc1_then_la1 
  cmp #>SINX2_SIZE
  bne !+
  lda.z sin_x2_idx
  cmp #<SINX2_SIZE
!:
  bcc __b2
  beq __b2
  // render_dots::@5
  // [141] sin_x2_idx = sin_x2_idx + SINX2_SIZE -- vwuz1=vwuz1_plus_vwuc1 
  lda.z sin_x2_idx
  clc
  adc #<SINX2_SIZE
  sta.z sin_x2_idx
  lda.z sin_x2_idx+1
  adc #>SINX2_SIZE
  sta.z sin_x2_idx+1
  // render_dots::@2
__b2:
  // [142] render_dots::idx_y1#0 = sin_y1_idx -- vwuz1=vwuz2 
  lda.z sin_y1_idx
  sta.z idx_y1
  lda.z sin_y1_idx+1
  sta.z idx_y1+1
  // [143] sin_y1_idx = sin_y1_idx - 1 -- vwuz1=vwuz1_minus_1 
  lda.z sin_y1_idx
  sec
  sbc #1
  sta.z sin_y1_idx
  lda.z sin_y1_idx+1
  sbc #0
  sta.z sin_y1_idx+1
  // [144] if(sin_y1_idx<=SINY1_SIZE) goto render_dots::@3 -- vwuz1_le_vwuc1_then_la1 
  cmp #>SINY1_SIZE
  bne !+
  lda.z sin_y1_idx
  cmp #<SINY1_SIZE
!:
  bcc __b3
  beq __b3
  // render_dots::@6
  // [145] sin_y1_idx = sin_y1_idx + SINY1_SIZE -- vwuz1=vwuz1_plus_vwuc1 
  lda.z sin_y1_idx
  clc
  adc #<SINY1_SIZE
  sta.z sin_y1_idx
  lda.z sin_y1_idx+1
  adc #>SINY1_SIZE
  sta.z sin_y1_idx+1
  // render_dots::@3
__b3:
  // [146] render_dots::idx_y2#0 = sin_y2_idx -- vwuz1=vwuz2 
  lda.z sin_y2_idx
  sta.z idx_y2
  lda.z sin_y2_idx+1
  sta.z idx_y2+1
  // [147] sin_y2_idx = sin_y2_idx + 1 -- vwuz1=vwuz1_plus_1 
  inw.z sin_y2_idx
  // [148] if(sin_y2_idx<=SINY2_SIZE) goto render_dots::@8 -- vwuz1_le_vwuc1_then_la1 
  lda.z sin_y2_idx+1
  cmp #>SINY2_SIZE
  bne !+
  lda.z sin_y2_idx
  cmp #<SINY2_SIZE
!:
  bcc __b4
  beq __b4
  // render_dots::@7
  // [149] sin_y2_idx = sin_y2_idx - SINY2_SIZE -- vwuz1=vwuz1_minus_vwuc1 
  lda.z sin_y2_idx
  sec
  sbc #<SINY2_SIZE
  sta.z sin_y2_idx
  lda.z sin_y2_idx+1
  sbc #>SINY2_SIZE
  sta.z sin_y2_idx+1
  // [150] phi from render_dots::@3 render_dots::@7 to render_dots::@8 [phi:render_dots::@3/render_dots::@7->render_dots::@8]
__b4:
  // [150] phi render_dots::idx_y2#11 = render_dots::idx_y2#0 [phi:render_dots::@3/render_dots::@7->render_dots::@8#0] -- register_copy 
  // [150] phi render_dots::idx_y1#11 = render_dots::idx_y1#0 [phi:render_dots::@3/render_dots::@7->render_dots::@8#1] -- register_copy 
  // [150] phi render_dots::idx_x2#3 = render_dots::idx_x2#0 [phi:render_dots::@3/render_dots::@7->render_dots::@8#2] -- register_copy 
  // [150] phi render_dots::idx_x1#3 = render_dots::idx_x1#0 [phi:render_dots::@3/render_dots::@7->render_dots::@8#3] -- register_copy 
  // [150] phi render_dots::i#10 = 0 [phi:render_dots::@3/render_dots::@7->render_dots::@8#4] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // render_dots::@8
__b8:
  // [151] if(render_dots::i#10<$600) goto render_dots::@9 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$600
  bcc __b9
  bne !+
  lda.z i
  cmp #<$600
  bcc __b9
!:
  // render_dots::@return
  // [152] return 
  rts
  // render_dots::@9
__b9:
  // [153] render_dots::$20 = render_dots::idx_x1#3 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z idx_x1
  asl
  sta.z render_dots__20
  lda.z idx_x1+1
  rol
  sta.z render_dots__20+1
  // [154] render_dots::$21 = render_dots::idx_x2#3 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z idx_x2
  asl
  sta.z render_dots__21
  lda.z idx_x2+1
  rol
  sta.z render_dots__21+1
  // [155] render_dots::$22 = SINX1 + render_dots::$20 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z render_dots__22
  clc
  adc #<SINX1
  sta.z render_dots__22
  lda.z render_dots__22+1
  adc #>SINX1
  sta.z render_dots__22+1
  // [156] render_dots::$23 = SINX2 + render_dots::$21 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z render_dots__23
  clc
  adc #<SINX2
  sta.z render_dots__23
  lda.z render_dots__23+1
  adc #>SINX2
  sta.z render_dots__23+1
  // [157] plot::x#0 = *render_dots::$22 + *render_dots::$23 -- vwuz1=_deref_pwuz1_plus__deref_pwuz2 
  ldy #0
  clc
  lda (plot.x),y
  adc (render_dots__23),y
  pha
  iny
  lda (plot.x),y
  adc (render_dots__23),y
  sta.z plot.x+1
  pla
  sta.z plot.x
  // [158] render_dots::$24 = SINY1 + render_dots::idx_y1#11 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z idx_y1
  clc
  adc #<SINY1
  sta.z render_dots__24
  lda.z idx_y1+1
  adc #>SINY1
  sta.z render_dots__24+1
  // [159] render_dots::$25 = SINY2 + render_dots::idx_y2#11 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z idx_y2
  clc
  adc #<SINY2
  sta.z render_dots__25
  lda.z idx_y2+1
  adc #>SINY2
  sta.z render_dots__25+1
  // [160] plot::y#0 = *render_dots::$24 + *render_dots::$25 -- vbuzz=_deref_pbuz1_plus__deref_pbuz2 
  ldy #0
  lda (render_dots__24),y
  clc
  adc (render_dots__25),y
  taz
  // [161] call plot
  jsr plot
  // render_dots::@18
  // [162] render_dots::idx_x1#1 = render_dots::idx_x1#3 - $b -- vwuz1=vwuz1_minus_vbuc1 
  sec
  lda.z idx_x1
  sbc #$b
  sta.z idx_x1
  lda.z idx_x1+1
  sbc #0
  sta.z idx_x1+1
  // [163] if(render_dots::idx_x1#1<=SINX1_SIZE) goto render_dots::@10 -- vwuz1_le_vwuc1_then_la1 
  cmp #>SINX1_SIZE
  bne !+
  lda.z idx_x1
  cmp #<SINX1_SIZE
!:
  bcc __b10
  beq __b10
  // render_dots::@14
  // [164] render_dots::idx_x1#2 = render_dots::idx_x1#1 + SINX1_SIZE -- vwuz1=vwuz1_plus_vwuc1 
  lda.z idx_x1
  clc
  adc #<SINX1_SIZE
  sta.z idx_x1
  lda.z idx_x1+1
  adc #>SINX1_SIZE
  sta.z idx_x1+1
  // [165] phi from render_dots::@14 render_dots::@18 to render_dots::@10 [phi:render_dots::@14/render_dots::@18->render_dots::@10]
  // [165] phi render_dots::idx_x1#11 = render_dots::idx_x1#2 [phi:render_dots::@14/render_dots::@18->render_dots::@10#0] -- register_copy 
  // render_dots::@10
__b10:
  // [166] render_dots::idx_x2#1 = render_dots::idx_x2#3 + 3 -- vwuz1=vwuz1_plus_vbuc1 
  lda #3
  clc
  adc.z idx_x2
  sta.z idx_x2
  bcc !+
  inc.z idx_x2+1
!:
  // [167] if(render_dots::idx_x2#1<=SINX2_SIZE) goto render_dots::@11 -- vwuz1_le_vwuc1_then_la1 
  lda.z idx_x2+1
  cmp #>SINX2_SIZE
  bne !+
  lda.z idx_x2
  cmp #<SINX2_SIZE
!:
  bcc __b11
  beq __b11
  // render_dots::@15
  // [168] render_dots::idx_x2#2 = render_dots::idx_x2#1 - SINX2_SIZE -- vwuz1=vwuz1_minus_vwuc1 
  lda.z idx_x2
  sec
  sbc #<SINX2_SIZE
  sta.z idx_x2
  lda.z idx_x2+1
  sbc #>SINX2_SIZE
  sta.z idx_x2+1
  // [169] phi from render_dots::@10 render_dots::@15 to render_dots::@11 [phi:render_dots::@10/render_dots::@15->render_dots::@11]
  // [169] phi render_dots::idx_x2#13 = render_dots::idx_x2#1 [phi:render_dots::@10/render_dots::@15->render_dots::@11#0] -- register_copy 
  // render_dots::@11
__b11:
  // [170] render_dots::idx_y1#1 = render_dots::idx_y1#11 + 9 -- vwuz1=vwuz1_plus_vbuc1 
  lda #9
  clc
  adc.z idx_y1
  sta.z idx_y1
  bcc !+
  inc.z idx_y1+1
!:
  // [171] if(render_dots::idx_y1#1<=SINY1_SIZE) goto render_dots::@12 -- vwuz1_le_vwuc1_then_la1 
  lda.z idx_y1+1
  cmp #>SINY1_SIZE
  bne !+
  lda.z idx_y1
  cmp #<SINY1_SIZE
!:
  bcc __b12
  beq __b12
  // render_dots::@16
  // [172] render_dots::idx_y1#2 = render_dots::idx_y1#1 - SINY1_SIZE -- vwuz1=vwuz1_minus_vwuc1 
  lda.z idx_y1
  sec
  sbc #<SINY1_SIZE
  sta.z idx_y1
  lda.z idx_y1+1
  sbc #>SINY1_SIZE
  sta.z idx_y1+1
  // [173] phi from render_dots::@11 render_dots::@16 to render_dots::@12 [phi:render_dots::@11/render_dots::@16->render_dots::@12]
  // [173] phi render_dots::idx_y1#15 = render_dots::idx_y1#1 [phi:render_dots::@11/render_dots::@16->render_dots::@12#0] -- register_copy 
  // render_dots::@12
__b12:
  // [174] render_dots::idx_y2#1 = render_dots::idx_y2#11 - 5 -- vwuz1=vwuz1_minus_vbuc1 
  sec
  lda.z idx_y2
  sbc #5
  sta.z idx_y2
  lda.z idx_y2+1
  sbc #0
  sta.z idx_y2+1
  // [175] if(render_dots::idx_y2#1<=SINY2_SIZE) goto render_dots::@13 -- vwuz1_le_vwuc1_then_la1 
  cmp #>SINY2_SIZE
  bne !+
  lda.z idx_y2
  cmp #<SINY2_SIZE
!:
  bcc __b13
  beq __b13
  // render_dots::@17
  // [176] render_dots::idx_y2#2 = render_dots::idx_y2#1 + SINY2_SIZE -- vwuz1=vwuz1_plus_vwuc1 
  lda.z idx_y2
  clc
  adc #<SINY2_SIZE
  sta.z idx_y2
  lda.z idx_y2+1
  adc #>SINY2_SIZE
  sta.z idx_y2+1
  // [177] phi from render_dots::@12 render_dots::@17 to render_dots::@13 [phi:render_dots::@12/render_dots::@17->render_dots::@13]
  // [177] phi render_dots::idx_y2#9 = render_dots::idx_y2#1 [phi:render_dots::@12/render_dots::@17->render_dots::@13#0] -- register_copy 
  // render_dots::@13
__b13:
  // [178] render_dots::i#1 = ++ render_dots::i#10 -- vwuz1=_inc_vwuz1 
  inw.z i
  // [150] phi from render_dots::@13 to render_dots::@8 [phi:render_dots::@13->render_dots::@8]
  // [150] phi render_dots::idx_y2#11 = render_dots::idx_y2#9 [phi:render_dots::@13->render_dots::@8#0] -- register_copy 
  // [150] phi render_dots::idx_y1#11 = render_dots::idx_y1#15 [phi:render_dots::@13->render_dots::@8#1] -- register_copy 
  // [150] phi render_dots::idx_x2#3 = render_dots::idx_x2#13 [phi:render_dots::@13->render_dots::@8#2] -- register_copy 
  // [150] phi render_dots::idx_x1#3 = render_dots::idx_x1#11 [phi:render_dots::@13->render_dots::@8#3] -- register_copy 
  // [150] phi render_dots::i#10 = render_dots::i#1 [phi:render_dots::@13->render_dots::@8#4] -- register_copy 
  jmp __b8
}

    // code segment
.segment Code
  // graphics_mode
// void graphics_mode()
graphics_mode: {

    // constants

    // variables

  .label ch = $1a
  .label ch_x = $1c
  .label cols = $1e
  .label i = $22
  .label screen = $14
    // [70] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) = VICIV_CHR16|VICIV_VFAST -- _deref_pbuc1=vbuc2 
  // 16-bit text mode
  ldz #VICIV_CHR16|VICIV_VFAST
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  // [71] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) = VICIV_FAST -- _deref_pbuc1=vbuc2 
  // H320, fast CPU
  ldz #VICIV_FAST
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  // [72] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_LO) = $50 -- _deref_pbuc1=vbuc2 
  // 320x200 per char, 16 pixels wide per char
  // = 320/8 x 16 bits = 80 bytes per row
  ldz #$50
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_LO
  // [73] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_HI) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_HI
  // [74] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRCOUNT) = $28 -- _deref_pbuc1=vbuc2 
  // Draw 40 chars per row
  ldz #$28
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRCOUNT
  // [75] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOLO) = 0 -- _deref_pbuc1=vbuc2 
  // Select 2KB screen
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOLO
  // [76] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOHI) = byte1 SCREEN -- _deref_pbuc1=vbuc2 
  ldz #>SCREEN
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOHI
  // [77] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HILO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HILO
  // [78] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO) = 0 -- _deref_pbuc1=vbuc2 
  // Select charset 
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO
  // [79] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI) = byte1 GRAPHICS1 -- _deref_pbuc1=vbuc2 
  ldz #>GRAPHICS1
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI
  // [80] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO
  // [81] phi from graphics_mode to graphics_mode::@1 [phi:graphics_mode->graphics_mode::@1]
  // [81] phi graphics_mode::screen#5 = (unsigned int *)SCREEN [phi:graphics_mode->graphics_mode::@1#0] -- pwuz1=pwuc1 
  lda #<SCREEN
  sta.z screen
  lda #>SCREEN
  sta.z screen+1
  // [81] phi graphics_mode::ch#2 = 0 [phi:graphics_mode->graphics_mode::@1#1] -- vwuz1=vwuc1 
  tza
  sta.z ch
  sta.z ch+1
  // [81] phi graphics_mode::y#2 = 0 [phi:graphics_mode->graphics_mode::@1#2] -- vbuxx=vbuc1 
  tax
  // graphics_mode::@1
__b1:
  // [82] if(graphics_mode::y#2<$19) goto graphics_mode::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // [83] phi from graphics_mode::@1 to graphics_mode::@6 [phi:graphics_mode::@1->graphics_mode::@6]
  // [83] phi graphics_mode::cols#3 = $ff80000 [phi:graphics_mode::@1->graphics_mode::@6#0] -- vduz1=vduc1 
  lda #<$ff80000
  sta.z cols
  lda #>$ff80000
  sta.z cols+1
  lda #<$ff80000>>$10
  sta.z cols+2
  lda #>$ff80000>>$10
  sta.z cols+3
  // [83] phi graphics_mode::i#2 = 0 [phi:graphics_mode::@1->graphics_mode::@6#1] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // graphics_mode::@6
__b6:
  // [84] if(graphics_mode::i#2<$3e8) goto graphics_mode::@7 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$3e8
  bcc __b7
  bne !+
  lda.z i
  cmp #<$3e8
  bcc __b7
!:
  // graphics_mode::@8
  // [85] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR) = 0 -- _deref_pbuc1=vbuc2 
  // Black border and background
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_BORDER_COLOR
  // [86] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BG_COLOR) = 0 -- _deref_pbuc1=vbuc2 
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_BG_COLOR
  // [87] call memset_dma
// Clear the graphics
  // [122] phi from graphics_mode::@8 to memset_dma [phi:graphics_mode::@8->memset_dma]
  // [122] phi memset_dma::dest#3 = (void *)GRAPHICS1 [phi:graphics_mode::@8->memset_dma#0] -- pvoz1=pvoc1 
  lda #<GRAPHICS1
  sta.z memset_dma.dest
  lda #>GRAPHICS1
  sta.z memset_dma.dest+1
  jsr memset_dma
  // [88] phi from graphics_mode::@8 to graphics_mode::@11 [phi:graphics_mode::@8->graphics_mode::@11]
  // graphics_mode::@11
  // [89] call memset_dma
  // [122] phi from graphics_mode::@11 to memset_dma [phi:graphics_mode::@11->memset_dma]
  // [122] phi memset_dma::dest#3 = (void *)GRAPHICS2 [phi:graphics_mode::@11->memset_dma#0] -- pvoz1=pvoc1 
  lda #<GRAPHICS2
  sta.z memset_dma.dest
  lda #>GRAPHICS2
  sta.z memset_dma.dest+1
  jsr memset_dma
  // graphics_mode::@return
  // [90] return 
  rts
  // graphics_mode::@7
__b7:
  // [91] lpoke::addr = graphics_mode::cols#3 -- vduz1=vduz2 
  ldq.z cols
  stq.z lpoke.addr
  // [92] lpoke::val = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z lpoke.val
  // [93] call lpoke
  jsr lpoke
  // graphics_mode::@9
  // [94] graphics_mode::cols#1 = ++ graphics_mode::cols#3 -- vduz1=_inc_vduz1 
  inq.z cols
  // [95] lpoke::addr = graphics_mode::cols#1 -- vduz1=vduz2 
  ldq.z cols
  stq.z lpoke.addr
  // [96] lpoke::val = WHITE -- vbuz1=vbuc1 
  ldz #WHITE
  stz.z lpoke.val
  // [97] call lpoke
  // No extended attributes
  jsr lpoke
  // graphics_mode::@10
  // [98] graphics_mode::cols#2 = ++ graphics_mode::cols#1 -- vduz1=_inc_vduz1 
  inq.z cols
  // [99] graphics_mode::i#1 = ++ graphics_mode::i#2 -- vwuz1=_inc_vwuz1 
  inw.z i
  // [83] phi from graphics_mode::@10 to graphics_mode::@6 [phi:graphics_mode::@10->graphics_mode::@6]
  // [83] phi graphics_mode::cols#3 = graphics_mode::cols#2 [phi:graphics_mode::@10->graphics_mode::@6#0] -- register_copy 
  // [83] phi graphics_mode::i#2 = graphics_mode::i#1 [phi:graphics_mode::@10->graphics_mode::@6#1] -- register_copy 
  jmp __b6
  // graphics_mode::@2
__b2:
  // [100] graphics_mode::ch_x#4 = graphics_mode::ch#2 -- vwuz1=vwuz2 
  lda.z ch
  sta.z ch_x
  lda.z ch+1
  sta.z ch_x+1
  // [101] phi from graphics_mode::@2 to graphics_mode::@3 [phi:graphics_mode::@2->graphics_mode::@3]
  // [101] phi graphics_mode::ch_x#2 = graphics_mode::ch_x#4 [phi:graphics_mode::@2->graphics_mode::@3#0] -- register_copy 
  // [101] phi graphics_mode::x#2 = 0 [phi:graphics_mode::@2->graphics_mode::@3#1] -- vbuzz=vbuc1 
  ldz #0
  // graphics_mode::@3
__b3:
  // [102] if(graphics_mode::x#2<$28) goto graphics_mode::@4 -- vbuzz_lt_vbuc1_then_la1 
  cpz #$28
  bcc __b4
  // graphics_mode::@5
  // [103] graphics_mode::screen#1 = graphics_mode::screen#5 + $28*SIZEOF_UNSIGNED_INT -- pwuz1=pwuz1_plus_vbuc1 
  lda #$28*SIZEOF_UNSIGNED_INT
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [104] graphics_mode::ch#1 = ++ graphics_mode::ch#2 -- vwuz1=_inc_vwuz1 
  inw.z ch
  // [105] graphics_mode::y#1 = ++ graphics_mode::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [81] phi from graphics_mode::@5 to graphics_mode::@1 [phi:graphics_mode::@5->graphics_mode::@1]
  // [81] phi graphics_mode::screen#5 = graphics_mode::screen#1 [phi:graphics_mode::@5->graphics_mode::@1#0] -- register_copy 
  // [81] phi graphics_mode::ch#2 = graphics_mode::ch#1 [phi:graphics_mode::@5->graphics_mode::@1#1] -- register_copy 
  // [81] phi graphics_mode::y#2 = graphics_mode::y#1 [phi:graphics_mode::@5->graphics_mode::@1#2] -- register_copy 
  jmp __b1
  // graphics_mode::@4
__b4:
  // [106] graphics_mode::$8 = graphics_mode::x#2 << 1 -- vbuaa=vbuzz_rol_1 
  tza
  asl
  // [107] graphics_mode::screen#5[graphics_mode::$8] = graphics_mode::ch_x#2 -- pwuz1_derefidx_vbuaa=vwuz2 
  tay
  lda.z ch_x
  sta (screen),y
  iny
  lda.z ch_x+1
  sta (screen),y
  // [108] graphics_mode::ch_x#1 = graphics_mode::ch_x#2 + $19 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$19
  clc
  adc.z ch_x
  sta.z ch_x
  bcc !+
  inc.z ch_x+1
!:
  // [109] graphics_mode::x#1 = ++ graphics_mode::x#2 -- vbuzz=_inc_vbuzz 
  inz
  // [101] phi from graphics_mode::@4 to graphics_mode::@3 [phi:graphics_mode::@4->graphics_mode::@3]
  // [101] phi graphics_mode::ch_x#2 = graphics_mode::ch_x#1 [phi:graphics_mode::@4->graphics_mode::@3#0] -- register_copy 
  // [101] phi graphics_mode::x#2 = graphics_mode::x#1 [phi:graphics_mode::@4->graphics_mode::@3#1] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] buffer = 0 -- vbuz1=vbuc1 
  ldz #0
  stz.z buffer
  // [2] graphics_render = GRAPHICS1 -- pbuz1=pbuc1 
  lda #<GRAPHICS1
  sta.z graphics_render
  lda #>GRAPHICS1
  sta.z graphics_render+1
  // [3] sin_x1_idx = 0 -- vwuz1=vwuc1 
  tza
  sta.z sin_x1_idx
  sta.z sin_x1_idx+1
  // [4] sin_x2_idx = 0 -- vwuz1=vwuc1 
  sta.z sin_x2_idx
  sta.z sin_x2_idx+1
  // [5] sin_y1_idx = 0 -- vwuz1=vwuc1 
  sta.z sin_y1_idx
  sta.z sin_y1_idx+1
  // [6] sin_y2_idx = 0 -- vwuz1=vwuc1 
  sta.z sin_y2_idx
  sta.z sin_y2_idx+1
  // [7] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [8] call main
  // [10] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [9] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
  .align $40
SPRITES:
.var pic = LoadPicture("camelot-sprites.png", List().add($000000, $ffffff))
    .for (var s=0; s<3; s++) {
      .for (var y=0; y<21; y++) {
          .for (var x=0;x<3; x++) {
              .byte pic.getSinglecolorByte(s*3+x,y)
          }
      }
      .byte 0
    }       

.segment Data
  // The sprite pointers
  SPRITE_PTRS: .fill 2*8, 0
.segment Data
  // Graphics bit
  GFX_BIT: .byte $80, $40, $20, $10, 8, 4, 2, 1
.segment Data
  // Offset to graphics for (x, 0)
  GFX_OFFSET: .fill 2*$140, 0
.segment Data
SINY1:
.fill 733+256, round(66.5+66.5*sin(toRadians(360*i/733)))

.segment Data
SINY2:
.fill 317+256, round(33+33*sin(toRadians(360*i/317)))

.segment Data
SINX1:
.fillword 1613+256, round(98+98*sin(toRadians(360*i/1613)))

.segment Data
SINX2:
.fillword 547+256, round(60+60*sin(toRadians(360*i/547)))

.segment Data
  // DMA list entry for filling data
  memset_dma_command: .byte DMA_COMMAND_FILL
  .word 0, 0
  .byte 0
  .word 0
  .byte 0, 0
  .word 0
.segment Data
.pc = $5000 "MUSIC"
// SID tune at an absolute address
MUSIC:
.const music = LoadSid("Thaw_5000.sid")
    .fill music.size, music.getData(i)


