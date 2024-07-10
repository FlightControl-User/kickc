  .cpu _45gs02// MEGA65 platform PRG executable with banked code and data starting in MEGA65 mode.
.file [name="banked-music.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$2001]
.segmentdef Code [start=$2017]
.segmentdef Data [startAfter="Code"]
.segmentdef Banked [segments="CodeBanked, DataBanked"]
.segmentdef CodeBanked [start=$4000]
.segmentdef DataBanked [startAfter="CodeBanked"]
.segment Basic
.byte $0a, $20, $0a, $00, $fe, $02, $20, $30, $00       // 10 BANK 0
.byte $15, $20, $14, $00, $9e, $20                      // 20 SYS 
.text toIntString(main)                                   //         NNNN
.byte $00, $00, $00                                     // 
    // File Comments
// SID music located in another bank being played in a raster IRQ using memory mapping on the MEGA65
// Music is Cybernoid II by Jeroen Tel released in 1988 by Hewson https://csdb.dk/sid/?id=28140
// SID relocated using http://www.linusakesson.net/software/sidreloc/index.php
  // Global constants and variables

    // constants
  /// Value that disables all CIA interrupts when stored to the CIA Interrupt registers
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
  /// VICII IRQ Status/Enable Raster
  // @see #IRQ_ENABLE #IRQ_STATUS
  ///  0 | RST| Reaching a certain raster line. The line is specified by writing
  ///    |    | to register 0xd012 and bit 7 of $d011 and internally stored by
  ///    |    | the VIC for the raster compare. The test for reaching the
  ///    |    | interrupt raster line is done in cycle 0 of every line (for line
  ///    |    | 0, in cycle 1).
  .label IRQ_RASTER = 1
  /// DMA command copy
  .label DMA_COMMAND_COPY = 0
  /// Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  /// RAM in 0xA000, 0xE000 I/O in 0xD000
  .label PROCPORT_RAM_IO = 5
  .label OFFSET_STRUCT_F018_DMAGIC_EN018B = 3
  .label OFFSET_STRUCT_DMA_LIST_F018B_COUNT = 1
  .label OFFSET_STRUCT_DMA_LIST_F018B_SRC = 3
  .label OFFSET_STRUCT_DMA_LIST_F018B_DEST = 6
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRMB = 4
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRBANK = 2
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRMSB = 1
  .label OFFSET_STRUCT_DMA_LIST_F018B_SRC_BANK = 5
  .label OFFSET_STRUCT_DMA_LIST_F018B_DEST_BANK = 8
  .label OFFSET_STRUCT_MOS4569_VICIII_KEY = $2f
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLB = $31
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLC = $54
  .label OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO = $5c
  .label OFFSET_STRUCT_MOS6526_CIA_INTERRUPT = $d
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_CONTROL1 = $11
  .label OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE = $1a
  .label OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS = $19
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  /// Processor port data direction register
  .label PROCPORT_DDR = 0
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// The VIC III MOS 4567/4569
  .label VICIII = $d000
  /// The VIC IV
  .label VICIV = $d000
  /// DMAgic F018 Controller
  .label DMA = $d700
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $800
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00
  /// The vector used when the HARDWARE serves IRQ interrupts
  .label HARDWARE_IRQ = $fffe
  // Address after the end of the music
  .label MUSIC_END = $5200
  // Pointer to the music init routine
  .label musicInit = MUSIC
  // Pointer to the music play routine
  .label musicPlay = MUSIC+3

    // variables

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
// void memoryRemap(__register(Z) char remapBlocks, __zp(3) unsigned int lowerPageOffset, __zp(7) unsigned int upperPageOffset)
memoryRemap: {

    // constants

    // variables

  .label aVal = 0
  .label lowerPageOffset = 1
  .label memoryRemap__1 = 3
  .label memoryRemap__6 = 4
  .label upperPageOffset = 5
  .label xVal = 7
  .label yVal = 8
  .label zVal = 9
    // [44] memoryRemap::aVal = byte0  memoryRemap::lowerPageOffset#4 -- vbuz1=_byte0_vwuz2 
  // lower blocks offset page low
  lda.z lowerPageOffset
  sta.z aVal
  // [45] memoryRemap::$1 = memoryRemap::remapBlocks#4 << 4 -- vbuz1=vbuzz_rol_4 
  tza
  asl
  asl
  asl
  asl
  sta.z memoryRemap__1
  // [46] memoryRemap::$2 = byte1  memoryRemap::lowerPageOffset#4 -- vbuaa=_byte1_vwuz1 
  lda.z lowerPageOffset+1
  // [47] memoryRemap::$3 = memoryRemap::$2 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [48] memoryRemap::xVal = memoryRemap::$1 | memoryRemap::$3 -- vbuz1=vbuz2_bor_vbuaa 
  // lower blocks to map + lower blocks offset high nibble
  ora.z memoryRemap__1
  sta.z xVal
  // [49] memoryRemap::yVal = byte0  memoryRemap::upperPageOffset#4 -- vbuz1=_byte0_vwuz2 
  // upper blocks offset page
  lda.z upperPageOffset
  sta.z yVal
  // [50] memoryRemap::$6 = memoryRemap::remapBlocks#4 & $f0 -- vbuz1=vbuzz_band_vbuc1 
  tza
  and #$f0
  sta.z memoryRemap__6
  // [51] memoryRemap::$7 = byte1  memoryRemap::upperPageOffset#4 -- vbuaa=_byte1_vwuz1 
  lda.z upperPageOffset+1
  // [52] memoryRemap::$8 = memoryRemap::$7 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [53] memoryRemap::zVal = memoryRemap::$6 | memoryRemap::$8 -- vbuz1=vbuz2_bor_vbuaa 
  // upper blocks to map + upper blocks offset page high nibble
  ora.z memoryRemap__6
  sta.z zVal
  // asm { ldaaVal ldxxVal ldyyVal ldzzVal map eom  }
  lda aVal
  ldx xVal
  ldy yVal
  ldz zVal
  map
  eom
  // memoryRemap::@return
  // [55] return 
  rts
}

    // code segment
.segment Code
  // memoryRemapBlock
// Remap a single 8K memory block in the 64K address space of the 6502 to point somewhere else in the first 1MB memory space of the MEGA65.
// All the other 8K memory blocks will not be mapped and will point to their own address in the lowest 64K of the MEGA65 memory.
// blockPage: Page address of the 8K memory block to remap (ie. the block that is remapped is $100 * the passed page address.)
// memoryPage: Page address of the memory that the block should point to in the 1MB memory space of the MEGA65.
// Ie. the memory that will be pointed to is $100 * the passed page address. Only the lower 12bits of the passed value is used.
// void memoryRemapBlock(char blockPage, unsigned int memoryPage)
memoryRemapBlock: {

    // constants
  // Find the page offset (the number of pages to offset the block)
  .const pageOffset = $100-$40
  // Which block is being remapped? (0-7)
  .const block = $40>>5
  .const blockBits = 1<<block

    // variables

    // [41] call memoryRemap
  // [43] phi from memoryRemapBlock to memoryRemap [phi:memoryRemapBlock->memoryRemap]
  // [43] phi memoryRemap::upperPageOffset#4 = memoryRemapBlock::pageOffset#0 [phi:memoryRemapBlock->memoryRemap#0] -- vwuz1=vwuc1 
  lda #<pageOffset
  sta.z memoryRemap.upperPageOffset
  lda #>pageOffset
  sta.z memoryRemap.upperPageOffset+1
  // [43] phi memoryRemap::remapBlocks#4 = memoryRemapBlock::blockBits#0 [phi:memoryRemapBlock->memoryRemap#1] -- vbuzz=vbuc1 
  ldz #blockBits
  // [43] phi memoryRemap::lowerPageOffset#4 = memoryRemapBlock::pageOffset#0 [phi:memoryRemapBlock->memoryRemap#2] -- vwuz1=vwuc1 
  lda #<pageOffset
  sta.z memoryRemap.lowerPageOffset
  lda #>pageOffset
  sta.z memoryRemap.lowerPageOffset+1
  jsr memoryRemap
  // memoryRemapBlock::@return
  // [42] return 
  rts
}

    // code segment
.segment Code
  // memcpy_dma4
// Copy a memory block anywhere in first 4MB memory space using MEGA65 DMagic DMA
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// - dest_bank The 64KB bank for the destination (0-127)
// - dest The destination address (within the MB and bank)
// - src_bank The 64KB bank for the source (0-127)
// - src The source address (within the MB and bank)
// - num The number of bytes to copy
// void memcpy_dma4(char dest_bank, void *dest, char src_bank, void *src, unsigned int num)
memcpy_dma4: {

    // constants
  .const num = MUSIC_END-MUSIC
  .const dest_bank = 1
  .const src_bank = 0
  .label dest = 0
  .label src = upperCodeData

    // variables

    // [56] memcpy_dma4::dmaMode#0 = *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) -- vbuxx=_deref_pbuc1 
  // Remember current F018 A/B mode
  ldx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [57] *((unsigned int *)&memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_COUNT) = memcpy_dma4::num#0 -- _deref_pwuc1=vwuc2 
  // Set up command
  lda #<num
  sta memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_COUNT
  lda #>num
  sta memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_COUNT+1
  // [58] *((char *)&memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_SRC_BANK) = memcpy_dma4::src_bank#0 -- _deref_pbuc1=vbuc2 
  ldz #src_bank
  stz memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_SRC_BANK
  // [59] *((char **)&memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_SRC) = (char *)memcpy_dma4::src#0 -- _deref_qbuc1=pbuc2 
  lda #<src
  sta memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_SRC
  lda #>src
  sta memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_SRC+1
  // [60] *((char *)&memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_DEST_BANK) = memcpy_dma4::dest_bank#0 -- _deref_pbuc1=vbuc2 
  ldz #dest_bank
  stz memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_DEST_BANK
  // [61] *((char **)&memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_DEST) = (char *)memcpy_dma4::dest#0 -- _deref_qbuc1=pbuc2 
  lda #<dest
  sta memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_DEST
  lda #>dest
  sta memcpy_dma_command4+OFFSET_STRUCT_DMA_LIST_F018B_DEST+1
  // [62] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = 1 -- _deref_pbuc1=vbuc2 
  // Set F018B mode
  ldz #1
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [63] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB) = 0 -- _deref_pbuc1=vbuc2 
  // Set address of DMA list
  ldz #0
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB
  // [64] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK) = 0 -- _deref_pbuc1=vbuc2 
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK
  // [65] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB) = byte1 &memcpy_dma_command4 -- _deref_pbuc1=vbuc2 
  ldz #>memcpy_dma_command4
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB
  // [66] *((char *)DMA) = byte0 &memcpy_dma_command4 -- _deref_pbuc1=vbuc2 
  // Trigger the DMA (without option lists)
  ldz #<memcpy_dma_command4
  stz DMA
  // [67] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = memcpy_dma4::dmaMode#0 -- _deref_pbuc1=vbuxx 
  // Re-enable F018A mode
  stx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // memcpy_dma4::@return
  // [68] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  // Stop IRQ's
  sei
  // [12] call memoryRemap
// Map memory to BANK 0 : 0x00XXXX - giving access to I/O
  // [43] phi from main to memoryRemap [phi:main->memoryRemap]
  // [43] phi memoryRemap::upperPageOffset#4 = 0 [phi:main->memoryRemap#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z memoryRemap.upperPageOffset
  sta.z memoryRemap.upperPageOffset+1
  // [43] phi memoryRemap::remapBlocks#4 = 0 [phi:main->memoryRemap#1] -- vbuzz=vbuc1 
  taz
  // [43] phi memoryRemap::lowerPageOffset#4 = 0 [phi:main->memoryRemap#2] -- vwuz1=vbuc1 
  sta.z memoryRemap.lowerPageOffset
  sta.z memoryRemap.lowerPageOffset+1
  jsr memoryRemap
  // main::@5
  // [13] *((char *)VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY) = $47 -- _deref_pbuc1=vbuc2 
  // Enable MEGA65 features
  ldz #$47
  stz VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY
  // [14] *((char *)VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY) = $53 -- _deref_pbuc1=vbuc2 
  ldz #$53
  stz VICIII+OFFSET_STRUCT_MOS4569_VICIII_KEY
  // [15] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) | $40 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Enable 48MHz fast mode
  lda #$40
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  // [16] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) | $40 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  lda #$40
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  // [17] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // no kernal or BASIC rom visible
  ldz #PROCPORT_DDR_MEMORY_MASK
  stz.z PROCPORT_DDR
  // [18] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  ldz #PROCPORT_RAM_IO
  stz.z PROCPORT
  // [19] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO) = 1 -- _deref_pbuc1=vbuc2 
  // open sideborder
  ldz #1
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO
  // [20] call memcpy_dma4
  // Transfer banked code/data to upper memory ($10000)
  jsr memcpy_dma4
  // [21] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [22] call memoryRemapBlock
// Remap [$4000-$5fff] to point to [$10000-$11fff]
  // [40] phi from main::@6 to memoryRemapBlock [phi:main::@6->memoryRemapBlock]
  jsr memoryRemapBlock
  // main::@7
  // asm { lda#0  }
  // Initialize SID 
  lda #0
  // [24] callexecute *musicInit  -- call__deref_pprc1 
  jsr musicInit
  // [25] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // main::@1
  // [26] call memoryRemap
// Reset memory mapping
  // [43] phi from main::@1 to memoryRemap [phi:main::@1->memoryRemap]
  // [43] phi memoryRemap::upperPageOffset#4 = 0 [phi:main::@1->memoryRemap#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z memoryRemap.upperPageOffset
  sta.z memoryRemap.upperPageOffset+1
  // [43] phi memoryRemap::remapBlocks#4 = 0 [phi:main::@1->memoryRemap#1] -- vbuzz=vbuc1 
  taz
  // [43] phi memoryRemap::lowerPageOffset#4 = 0 [phi:main::@1->memoryRemap#2] -- vwuz1=vbuc1 
  sta.z memoryRemap.lowerPageOffset
  sta.z memoryRemap.lowerPageOffset+1
  jsr memoryRemap
  // main::@8
  // [27] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT) = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Set up raster interrupts C64 style
  // Disable CIA 1 Timer IRQ
  ldz #CIA_INTERRUPT_CLEAR_ALL
  stz CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT
  // [28] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) = $ff -- _deref_pbuc1=vbuc2 
  // Set raster line to 0xff
  ldz #$ff
  stz VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  // [29] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  lda #$7f
  and VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  // [30] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE) = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  ldz #IRQ_RASTER
  stz VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE
  // [31] *HARDWARE_IRQ = &irq -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq
  sta HARDWARE_IRQ
  lda #>irq
  sta HARDWARE_IRQ+1
  // asm { cli  }
  // Enable IRQ
  cli
  // [33] phi from main::@8 to main::@2 [phi:main::@8->main::@2]
  // [33] phi main::mem_destroy_i#2 = 0 [phi:main::@8->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@2
__b2:
  // [34] MUSIC[main::mem_destroy_i#2] = ++ MUSIC[main::mem_destroy_i#2] -- pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx 
  inc MUSIC,x
  // [35] main::mem_destroy_i#1 = ++ main::mem_destroy_i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [36] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [36] phi main::i#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
// Show unmapped MUSIC memory
  // main::@3
__b3:
  // [37] if(main::i#2<$f0) goto main::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$f0
  bcc __b4
  // [33] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [33] phi main::mem_destroy_i#2 = main::mem_destroy_i#1 [phi:main::@3->main::@2#0] -- register_copy 
  jmp __b2
  // main::@4
__b4:
  // [38] DEFAULT_SCREEN[main::i#2] = MUSIC[main::i#2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuyy 
  lda MUSIC,y
  sta DEFAULT_SCREEN,y
  // [39] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [36] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [36] phi main::i#2 = main::i#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
}

    // code segment
.segment Code
  // irq
// Raster IRQ routine
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  pha
  phx
  phy
  phz
  // [0] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS) = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Acknowledge the IRQ
  ldz #IRQ_RASTER
  stz VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS
  // [1] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [2] call memoryRemapBlock
// Remap memory to put music at $4000
  // [40] phi from irq to memoryRemapBlock [phi:irq->memoryRemapBlock]
  jsr memoryRemapBlock
  // [3] phi from irq to irq::@4 [phi:irq->irq::@4]
  // irq::@4
  // [4] callexecute *musicPlay  -- call__deref_pprc1 
  // Play remapped SID
  jsr musicPlay
  // [5] phi from irq::@4 to irq::@1 [phi:irq::@4->irq::@1]
  // irq::@1
  // [6] call memoryRemap
// Reset memory mapping
  // [43] phi from irq::@1 to memoryRemap [phi:irq::@1->memoryRemap]
  // [43] phi memoryRemap::upperPageOffset#4 = 0 [phi:irq::@1->memoryRemap#0] -- vwuz1=vbuc1 
  lda #<0
  sta.z memoryRemap.upperPageOffset
  sta.z memoryRemap.upperPageOffset+1
  // [43] phi memoryRemap::remapBlocks#4 = 0 [phi:irq::@1->memoryRemap#1] -- vbuzz=vbuc1 
  taz
  // [43] phi memoryRemap::lowerPageOffset#4 = 0 [phi:irq::@1->memoryRemap#2] -- vwuz1=vbuc1 
  sta.z memoryRemap.lowerPageOffset
  sta.z memoryRemap.lowerPageOffset+1
  jsr memoryRemap
  // irq::@5
  // [7] irq::raster#0 = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) -- vbuaa=_deref_pbuc1 
  // Wait for the next raster line
  lda VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  // irq::@2
__b2:
  // [8] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)==irq::raster#0) goto irq::@2 -- _deref_pbuc1_eq_vbuaa_then_la1 
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  beq __b2
  // irq::@3
  // [9] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = -- *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // irq::@return
  // [10] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
  plz
  ply
  plx
  pla
  rti
}

  // File Data Internal or Ignore
.segment Data
  // Array containing the banked upper memory code/data to be transferred to upper memory before execution
upperCodeData:
.segmentout [segments="Banked"]

.segment Data
  // DMA list entry for copying data in the 1MB memory space
  memcpy_dma_command4: .byte DMA_COMMAND_COPY
  .word 0, 0
  .byte 0
  .word 0
  .byte 0, 0
  .word 0
.segment DataBanked
.pc = $4000 "MUSIC"
// SID tune at an absolute address
MUSIC:
.const music = LoadSid("Cybernoid_II_4000.sid")
    .fill music.size, music.getData(i)


