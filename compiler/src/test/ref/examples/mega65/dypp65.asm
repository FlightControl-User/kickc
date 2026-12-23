  .cpu _45gs02// MEGA65 platform PRG executable starting in MEGA65 mode.
.file [name="dypp65.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$2001]
.segmentdef Code [start=$2017]
.segmentdef Data [startAfter="Code"]
.segment Basic
.byte $0a, $20, $0a, $00, $fe, $02, $20, $30, $00       // 10 BANK 0
.byte $15, $20, $14, $00, $9e, $20                      // 20 SYS 
.text toIntString(main)                                   //         NNNN
.byte $00, $00, $00                                     // 
    // File Comments
// DYPP (Different Y Pixel Position) LOGO created using DMA
// Graphics mode is 45x25 full-colour super extended attribute mode text-mode
// Character layout is column-wise giving linear addressing of the graphics (one byte per pixel)
  // Global constants and variables

    // constants
  /// DMA command fill
  .label DMA_COMMAND_FILL = 3
  /// $00 = End of options
  .label DMA_OPTION_END = 0
  /// $0B = Use F018B list format
  .label DMA_OPTION_FORMAT_F018B = $a
  /// $81 $xx = Set MB of destination address
  .label DMA_OPTION_DEST_MB = $81
  .label WHITE = 1
  .label SIZEOF_UNSIGNED_INT = 2
  .label OFFSET_STRUCT_F018_DMAGIC_EN018B = 3
  .label OFFSET_STRUCT_DMA_LIST_F018B_COUNT = 1
  .label OFFSET_STRUCT_DMA_LIST_F018B_SRC = 3
  .label OFFSET_STRUCT_DMA_LIST_F018B_DEST = 6
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRMB = 4
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRBANK = 2
  .label OFFSET_STRUCT_F018_DMAGIC_ADDRMSB = 1
  .label OFFSET_STRUCT_DMA_LIST_F018B_DEST_BANK = 8
  .label OFFSET_STRUCT_F018_DMAGIC_ETRIG = 5
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLB = $31
  .label OFFSET_STRUCT_MEGA65_VICIV_CONTROLC = $54
  .label OFFSET_STRUCT_MEGA65_VICIV_KEY = $2f
  .label OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO = $5c
  .label OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_HI = $5d
  .label OFFSET_STRUCT_MEGA65_VICIV_TBDRPOS_LO = $48
  .label OFFSET_STRUCT_MEGA65_VICIV_TBDRPOS_HI = $49
  .label OFFSET_STRUCT_MEGA65_VICIV_BBDRPOS_LO = $4a
  .label OFFSET_STRUCT_MEGA65_VICIV_BBDRPOS_HI = $4b
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_LO = $58
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_HI = $59
  .label OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO = $4c
  .label OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_HI = $4d
  .label OFFSET_STRUCT_MEGA65_VICIV_CHRCOUNT = $5e
  .label OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOLO = $60
  .label OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOHI = $61
  .label OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HILO = $62
  .label OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HIHI = $63
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO = $68
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI = $69
  .label OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO = $6a
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MEGA65_VICIV_BG_COLOR = $21
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// The VIC IV
  .label VICIV = $d000
  /// DMAgic F018 Controller
  .label DMA = $d700
  // The screen address (45*25*2=0x08ca bytes)
  .label SCREEN = $5000
  // The charset address (45*32*8=0x2d00 bytes)
  .label CHARSET = $6000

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
// void memoryRemap(char remapBlocks, unsigned int lowerPageOffset, unsigned int upperPageOffset)
memoryRemap: {

    // constants

    // variables

  .label aVal = 0
  .label xVal = 1
  .label yVal = 2
  .label zVal = 3
    // [54] memoryRemap::aVal = 0 -- vbuz1=vbuc1 
  // lower blocks offset page low
  ldz #0
  stz.z aVal
  // [55] memoryRemap::xVal = 0 -- vbuz1=vbuc1 
  // lower blocks to map + lower blocks offset high nibble
  stz.z xVal
  // [56] memoryRemap::yVal = 0 -- vbuz1=vbuc1 
  // upper blocks offset page
  stz.z yVal
  // [57] memoryRemap::zVal = 0 -- vbuz1=vbuc1 
  // upper blocks to map + upper blocks offset page high nibble
  stz.z zVal
  // asm { ldaaVal ldxxVal ldyyVal ldzzVal map eom  }
  lda aVal
  ldx xVal
  ldy yVal
  map
  eom
  // memoryRemap::@return
  // [59] return 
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
// void memset_dma(__zp($10) void *dest, __register(Z) char fill, __zp($b) unsigned int num)
memset_dma: {

    // constants

    // variables

  .label dest = 4
  .label num = 6
    // [61] memset_dma::dmaMode#0 = *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) -- vbuxx=_deref_pbuc1 
  // Remember current F018 A/B mode
  ldx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [62] *((unsigned int *)&memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_COUNT) = memset_dma::num#2 -- _deref_pwuc1=vwuz1 
  // Set up command
  lda.z num
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_COUNT
  lda.z num+1
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_COUNT+1
  // [63] *((char **)&memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_SRC) = (char *)memset_dma::fill#2 -- _deref_qbuc1=_ptr_vbuzz 
  tza
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_SRC
  lda #0
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_SRC+1
  // [64] *((char **)&memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_DEST) = (char *)memset_dma::dest#2 -- _deref_qbuc1=pbuz1 
  lda.z dest
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_DEST
  lda.z dest+1
  sta memset_dma_command+OFFSET_STRUCT_DMA_LIST_F018B_DEST+1
  // [65] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = 1 -- _deref_pbuc1=vbuc2 
  // Set F018B mode
  ldz #1
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [66] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB) = 0 -- _deref_pbuc1=vbuc2 
  // Set address of DMA list
  ldz #0
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB
  // [67] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK) = 0 -- _deref_pbuc1=vbuc2 
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK
  // [68] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB) = byte1 &memset_dma_command -- _deref_pbuc1=vbuc2 
  ldz #>memset_dma_command
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB
  // [69] *((char *)DMA) = byte0 &memset_dma_command -- _deref_pbuc1=vbuc2 
  // Trigger the DMA (without option lists)
  ldz #<memset_dma_command
  stz DMA
  // [70] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = memset_dma::dmaMode#0 -- _deref_pbuc1=vbuxx 
  // Re-enable F018A mode
  stx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // memset_dma::@return
  // [71] return 
  rts
}

    // code segment
.segment Code
  // memset_dma256
// Set a memory block anywhere in the entire 256MB memory space using MEGA65 DMagic DMA
// Sets the values of num bytes to the memory block pointed to by destination.
// - dest_mb The MB value for the destination (0-255)
// - dest_bank The 64KB bank for the destination (0-15)
// - dest The destination address (within the MB and bank)
// - num The number of bytes to copy
// void memset_dma256(char dest_mb, char dest_bank, void *dest, char fill, unsigned int num)
memset_dma256: {

    // constants
  .const dest_mb = $ff
  .const dest_bank = 8
  .const num = $2d*$19*2
  .label dest = 0
  .label f018b = memset_dma_command256+4

    // variables

    // [72] memset_dma256::dmaMode#0 = *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) -- vbuxx=_deref_pbuc1 
  // Remember current F018 A/B mode
  ldx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [73] *(memset_dma_command256+1) = memset_dma256::dest_mb#0 -- _deref_pbuc1=vbuc2 
  // Set up command
  ldz #dest_mb
  stz memset_dma_command256+1
  // [74] *((unsigned int *)memset_dma256::f018b#0+OFFSET_STRUCT_DMA_LIST_F018B_COUNT) = memset_dma256::num#0 -- _deref_pwuc1=vwuc2 
  lda #<num
  sta f018b+OFFSET_STRUCT_DMA_LIST_F018B_COUNT
  lda #>num
  sta f018b+OFFSET_STRUCT_DMA_LIST_F018B_COUNT+1
  // [75] *((char *)memset_dma256::f018b#0+OFFSET_STRUCT_DMA_LIST_F018B_DEST_BANK) = memset_dma256::dest_bank#0 -- _deref_pbuc1=vbuc2 
  ldz #dest_bank
  stz f018b+OFFSET_STRUCT_DMA_LIST_F018B_DEST_BANK
  // [76] *((char **)memset_dma256::f018b#0+OFFSET_STRUCT_DMA_LIST_F018B_DEST) = (char *)memset_dma256::dest#0 -- _deref_qbuc1=pbuc2 
  lda #<dest
  sta f018b+OFFSET_STRUCT_DMA_LIST_F018B_DEST
  lda #>dest
  sta f018b+OFFSET_STRUCT_DMA_LIST_F018B_DEST+1
  // [77] *((char **)memset_dma256::f018b#0+OFFSET_STRUCT_DMA_LIST_F018B_SRC) = (char *)WHITE -- _deref_qbuc1=pbuc2 
  // Set fill byte
  lda #<WHITE
  sta f018b+OFFSET_STRUCT_DMA_LIST_F018B_SRC
  lda #>WHITE
  sta f018b+OFFSET_STRUCT_DMA_LIST_F018B_SRC+1
  // [78] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = 1 -- _deref_pbuc1=vbuc2 
  // Set F018B mode
  ldz #1
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // [79] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB) = 0 -- _deref_pbuc1=vbuc2 
  // Set address of DMA list
  ldz #0
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMB
  // [80] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK) = 0 -- _deref_pbuc1=vbuc2 
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRBANK
  // [81] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB) = byte1 memset_dma_command256 -- _deref_pbuc1=vbuc2 
  ldz #>memset_dma_command256
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ADDRMSB
  // [82] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_ETRIG) = byte0 memset_dma_command256 -- _deref_pbuc1=vbuc2 
  // Trigger the DMA (with option lists)
  ldz #<memset_dma_command256
  stz DMA+OFFSET_STRUCT_F018_DMAGIC_ETRIG
  // [83] *((char *)DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B) = memset_dma256::dmaMode#0 -- _deref_pbuc1=vbuxx 
  // Re-enable F018A mode
  stx DMA+OFFSET_STRUCT_F018_DMAGIC_EN018B
  // memset_dma256::@return
  // [84] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label c = 8
  .label erow = $a
  .label logo_dest = $c
  .label logo_src = $e
    // main::SEI1
  // asm { sei  }
  sei
  // [2] phi from main::SEI1 to main::@11 [phi:main::SEI1->main::@11]
  // main::@11
  // [3] call memoryRemap
  // Map memory to BANK 0 : 0x00XXXX - giving access to I/O
  jsr memoryRemap
  // main::@12
  // [4] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) | $40 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Enable 48MHz fast mode
  lda #$40
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  // [5] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) | $40 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  lda #$40
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  // [6] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY) = $47 -- _deref_pbuc1=vbuc2 
  // Enable the VIC 4
  ldz #$47
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY
  // [7] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY) = $53 -- _deref_pbuc1=vbuc2 
  ldz #$53
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_KEY
  // [8] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO) = 0 -- _deref_pbuc1=vbuc2 
  // Set sideborder width=0, disable raster delay and hot registers
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_LO
  // [9] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_HI) = 0 -- _deref_pbuc1=vbuc2 
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SIDBDRWD_HI
  // [10] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TBDRPOS_LO) = 0 -- _deref_pbuc1=vbuc2 
  // Disable top/bottom borders
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_TBDRPOS_LO
  // [11] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TBDRPOS_HI) = 0 -- _deref_pbuc1=vbuc2 
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_TBDRPOS_HI
  // [12] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BBDRPOS_LO) = 0 -- _deref_pbuc1=vbuc2 
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_BBDRPOS_LO
  // [13] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BBDRPOS_HI) = 2 -- _deref_pbuc1=vbuc2 
  ldz #2
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_BBDRPOS_HI
  // [14] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC) | 1 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Enable Super Extended Attribute Mode
  lda #1
  ora VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLC
  // [15] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) = *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB) & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Mode 40x25 chars - will be 45*25 when utilizing the borders
  lda #$7f
  and VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_CONTROLB
  // [16] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_LO) = $5a -- _deref_pbuc1=vbuc2 
  ldz #$5a
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_LO
  // [17] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_HI) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARSTEP_HI
  // [18] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO) = $28 -- _deref_pbuc1=vbuc2 
  // Start text in the left border
  ldz #$28
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_LO
  // [19] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_HI) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_TEXTXPOS_HI
  // [20] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRCOUNT) = $2d -- _deref_pbuc1=vbuc2 
  // Set number of characters to display per row
  ldz #$2d
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHRCOUNT
  // [21] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOLO) = 0 -- _deref_pbuc1=vbuc2 
  // Set exact screen address
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOLO
  // [22] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOHI) = byte1 SCREEN -- _deref_pbuc1=vbuc2 
  ldz #>SCREEN
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_LOHI
  // [23] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HILO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HILO
  // [24] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HIHI) = 0 -- _deref_pbuc1=vbuc2 
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_SCRNPTR_HIHI
  // [25] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO) = 0 -- _deref_pbuc1=vbuc2 
  // Set exact charset address
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOLO
  // [26] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI) = byte1 CHARSET -- _deref_pbuc1=vbuc2 
  ldz #>CHARSET
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_LOHI
  // [27] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO) = 0 -- _deref_pbuc1=vbuc2 
  ldz #0
  stz VICIV+OFFSET_STRUCT_MEGA65_VICIV_CHARPTR_HILO
  // [28] call memset_dma
// Fill the screen with 0
  // [60] phi from main::@12 to memset_dma [phi:main::@12->memset_dma]
  // [60] phi memset_dma::dest#2 = (void *)SCREEN [phi:main::@12->memset_dma#0] -- pvoz1=pvoc1 
  lda #<SCREEN
  sta.z memset_dma.dest
  lda #>SCREEN
  sta.z memset_dma.dest+1
  // [60] phi memset_dma::fill#2 = 0 [phi:main::@12->memset_dma#1] -- vbuzz=vbuc1 
  // [60] phi memset_dma::num#2 = (unsigned int)$2d*$19*2 [phi:main::@12->memset_dma#2] -- vwuz1=vwuc1 
  lda #<$2d*$19*2
  sta.z memset_dma.num
  lda #>$2d*$19*2
  sta.z memset_dma.num+1
  jsr memset_dma
  // [29] phi from main::@12 to main::@13 [phi:main::@12->main::@13]
  // main::@13
  // [30] call memset_dma256
  // Fill the colours with WHITE - directly into $ff80000
  jsr memset_dma256
  // [31] phi from main::@13 to main::@14 [phi:main::@13->main::@14]
  // main::@14
  // [32] call memset_dma
// Fill the charset with 0x55
  // [60] phi from main::@14 to memset_dma [phi:main::@14->memset_dma]
  // [60] phi memset_dma::dest#2 = (void *)CHARSET [phi:main::@14->memset_dma#0] -- pvoz1=pvoc1 
  lda #<CHARSET
  sta.z memset_dma.dest
  lda #>CHARSET
  sta.z memset_dma.dest+1
  // [60] phi memset_dma::fill#2 = $55 [phi:main::@14->memset_dma#1] -- vbuzz=vbuc1 
  ldz #$55
  // [60] phi memset_dma::num#2 = (unsigned int)$2d*$20*8 [phi:main::@14->memset_dma#2] -- vwuz1=vwuc1 
  lda #<$2d*$20*8
  sta.z memset_dma.num
  lda #>$2d*$20*8
  sta.z memset_dma.num+1
  jsr memset_dma
  // [33] phi from main::@14 to main::@1 [phi:main::@14->main::@1]
  // [33] phi main::erow#5 = SCREEN [phi:main::@14->main::@1#0] -- pwuz1=pbuc1 
  lda #<SCREEN
  sta.z erow
  lda #>SCREEN
  sta.z erow+1
  // [33] phi main::r#2 = 0 [phi:main::@14->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [34] if(main::r#2<$19) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
  // [35] phi from main::@1 to main::@6 [phi:main::@1->main::@6]
  // [35] phi main::logo_dest#5 = CHARSET [phi:main::@1->main::@6#0] -- pbuz1=pbuc1 
  lda #<CHARSET
  sta.z logo_dest
  lda #>CHARSET
  sta.z logo_dest+1
  // [35] phi main::logo_src#5 = LOGO [phi:main::@1->main::@6#1] -- pbuz1=pbuc1 
  lda #<LOGO
  sta.z logo_src
  lda #>LOGO
  sta.z logo_src+1
  // [35] phi main::col#2 = 0 [phi:main::@1->main::@6#2] -- vbuxx=vbuc1 
  ldx #0
  // main::@6
__b6:
  // [36] if(main::col#2<$2d) goto main::@7 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$2d
  bcc __b5
  // main::@10
__b10:
  // [37] *((char *)VICIV+OFFSET_STRUCT_MEGA65_VICIV_BG_COLOR) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) -- _deref_pbuc1=_deref_pbuc2 
  lda VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  sta VICIV+OFFSET_STRUCT_MEGA65_VICIV_BG_COLOR
  jmp __b10
  // [38] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
__b5:
  // [38] phi main::y#2 = 0 [phi:main::@6->main::@7#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@7
__b7:
  // [39] if(main::y#2<$19*8) goto main::@8 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$19*8
  bcc __b8
  // main::@9
  // [40] main::logo_dest#1 = main::logo_dest#5 + (unsigned int)$20*8 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z logo_dest
  clc
  adc #<$20*8
  sta.z logo_dest
  lda.z logo_dest+1
  adc #>$20*8
  sta.z logo_dest+1
  // [41] main::logo_src#1 = main::logo_src#5 + $19*8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$19*8
  clc
  adc.z logo_src
  sta.z logo_src
  bcc !+
  inc.z logo_src+1
!:
  // [42] main::col#1 = ++ main::col#2 -- vbuxx=_inc_vbuxx 
  inx
  // [35] phi from main::@9 to main::@6 [phi:main::@9->main::@6]
  // [35] phi main::logo_dest#5 = main::logo_dest#1 [phi:main::@9->main::@6#0] -- register_copy 
  // [35] phi main::logo_src#5 = main::logo_src#1 [phi:main::@9->main::@6#1] -- register_copy 
  // [35] phi main::col#2 = main::col#1 [phi:main::@9->main::@6#2] -- register_copy 
  jmp __b6
  // main::@8
__b8:
  // [43] main::logo_dest#5[main::y#2] = main::logo_src#5[main::y#2] -- pbuz1_derefidx_vbuyy=pbuz2_derefidx_vbuyy 
  lda (logo_src),y
  sta (logo_dest),y
  // [44] main::y#1 = ++ main::y#2 -- vbuyy=_inc_vbuyy 
  iny
  // [38] phi from main::@8 to main::@7 [phi:main::@8->main::@7]
  // [38] phi main::y#2 = main::y#1 [phi:main::@8->main::@7#0] -- register_copy 
  jmp __b7
  // main::@2
__b2:
  // [45] main::c#0 = (unsigned int)main::r#2 -- vwuz1=_word_vbuxx 
  txa
  sta.z c
  lda #0
  sta.z c+1
  // [46] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [46] phi main::c#2 = main::c#0 [phi:main::@2->main::@3#0] -- register_copy 
  // [46] phi main::i#2 = 0 [phi:main::@2->main::@3#1] -- vbuzz=vbuc1 
  taz
  // main::@3
__b3:
  // [47] if(main::i#2<$2d) goto main::@4 -- vbuzz_lt_vbuc1_then_la1 
  cpz #$2d
  bcc __b4
  // main::@5
  // [48] main::erow#1 = main::erow#5 + $2d*SIZEOF_UNSIGNED_INT -- pwuz1=pwuz1_plus_vbuc1 
  lda #$2d*SIZEOF_UNSIGNED_INT
  clc
  adc.z erow
  sta.z erow
  bcc !+
  inc.z erow+1
!:
  // [49] main::r#1 = ++ main::r#2 -- vbuxx=_inc_vbuxx 
  inx
  // [33] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [33] phi main::erow#5 = main::erow#1 [phi:main::@5->main::@1#0] -- register_copy 
  // [33] phi main::r#2 = main::r#1 [phi:main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [50] main::$10 = main::i#2 << 1 -- vbuaa=vbuzz_rol_1 
  tza
  asl
  // [51] main::erow#5[main::$10] = main::c#2 -- pwuz1_derefidx_vbuaa=vwuz2 
  tay
  lda.z c
  sta (erow),y
  iny
  lda.z c+1
  sta (erow),y
  // [52] main::c#1 = main::c#2 + $20 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$20
  clc
  adc.z c
  sta.z c
  bcc !+
  inc.z c+1
!:
  // [53] main::i#1 = ++ main::i#2 -- vbuzz=_inc_vbuzz 
  inz
  // [46] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [46] phi main::c#2 = main::c#1 [phi:main::@4->main::@3#0] -- register_copy 
  // [46] phi main::i#2 = main::i#1 [phi:main::@4->main::@3#1] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
  // DMA list entry with options for setting data in the 256MB memory space
  // Contains DMA options options for setting MB followed by DMA_LIST_F018B struct.
  memset_dma_command256: .byte DMA_OPTION_DEST_MB, 0, DMA_OPTION_FORMAT_F018B, DMA_OPTION_END, DMA_COMMAND_FILL, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0
.segment Data
  // A logo in column-wide linear single-color memory layout
LOGO:
.var pic = LoadPicture("camelot.png", List().add($ffffff, $000000))
	.for (var x=0;x<45; x++)
    	.for (var y=0; y<25*8; y++)
            .byte pic.getSinglecolorByte(x,y)

.segment Data
  // DMA list entry for filling data
  memset_dma_command: .byte DMA_COMMAND_FILL
  .word 0, 0
  .byte 0
  .word 0
  .byte 0, 0
  .word 0

