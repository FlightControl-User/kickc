  .cpu _45gs02// MEGA65 platform PRG executable starting in MEGA65 mode.
.file [name="memorymap-test.prg", type="prg", segments="Program"]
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
// Test the MAP instruction for remapping memory
// See section 2.3.4 in http://www.zimmers.net/cbmpics/cbm/c65/c65manual.txt for a description of the CPU memory remapper of the C65.
// See Appendix G in https://mega.scryptos.com/sharefolder-link/MEGA/MEGA65+filehost/Docs/MEGA65-Book_draft.pdf for a description of the CPU memory remapper of the MEGA65.
/// @file
/// MEGA65 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// Bit representing 8K block #2 of the 64K addressable memory ($4000-$5fff)
  .label MEMORYBLOCK_4000 = 4
  /// Bit representing 8K block #4 of the 64K addressable memory ($8000-$9fff)
  .label MEMORYBLOCK_8000 = $10
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $800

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
    // [34] memoryRemap::aVal = byte0  memoryRemap::lowerPageOffset#2 -- vbuz1=_byte0_vwuz2 
  // lower blocks offset page low
  lda.z lowerPageOffset
  sta.z aVal
  // [35] memoryRemap::$1 = memoryRemap::remapBlocks#2 << 4 -- vbuz1=vbuzz_rol_4 
  tza
  asl
  asl
  asl
  asl
  sta.z memoryRemap__1
  // [36] memoryRemap::$2 = byte1  memoryRemap::lowerPageOffset#2 -- vbuaa=_byte1_vwuz1 
  lda.z lowerPageOffset+1
  // [37] memoryRemap::$3 = memoryRemap::$2 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [38] memoryRemap::xVal = memoryRemap::$1 | memoryRemap::$3 -- vbuz1=vbuz2_bor_vbuaa 
  // lower blocks to map + lower blocks offset high nibble
  ora.z memoryRemap__1
  sta.z xVal
  // [39] memoryRemap::yVal = byte0  memoryRemap::upperPageOffset#2 -- vbuz1=_byte0_vwuz2 
  // upper blocks offset page
  lda.z upperPageOffset
  sta.z yVal
  // [40] memoryRemap::$6 = memoryRemap::remapBlocks#2 & $f0 -- vbuz1=vbuzz_band_vbuc1 
  tza
  and #$f0
  sta.z memoryRemap__6
  // [41] memoryRemap::$7 = byte1  memoryRemap::upperPageOffset#2 -- vbuaa=_byte1_vwuz1 
  lda.z upperPageOffset+1
  // [42] memoryRemap::$8 = memoryRemap::$7 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [43] memoryRemap::zVal = memoryRemap::$6 | memoryRemap::$8 -- vbuz1=vbuz2_bor_vbuaa 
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
  // [45] return 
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
// void memoryRemapBlock(__register(X) char blockPage, unsigned int memoryPage)
memoryRemapBlock: {

    // constants

    // variables

  .label pageOffset = 1
    // [25] memoryRemapBlock::pageOffset#0 = $100 - memoryRemapBlock::blockPage#2 -- vwuz1=vwuc1_minus_vbuxx 
  // Find the page offset (the number of pages to offset the block)
  stx.z $ff
  lda #<$100
  sec
  sbc.z $ff
  sta.z pageOffset
  lda #>$100
  sbc #0
  sta.z pageOffset+1
  // [26] memoryRemapBlock::block#0 = memoryRemapBlock::blockPage#2 >> 5 -- vbuaa=vbuxx_ror_5 
  // Which block is being remapped? (0-7)
  txa
  lsr
  lsr
  lsr
  lsr
  lsr
  // [27] memoryRemapBlock::blockBits#0 = 1 << memoryRemapBlock::block#0 -- vbuaa=vbuc1_rol_vbuaa 
  tay
  lda #1
  cpy #0
  beq !e+
!:
  asl
  dey
  bne !-
!e:
  // [28] memoryRemap::remapBlocks#0 = memoryRemapBlock::blockBits#0 -- vbuzz=vbuaa 
  taz
  // [29] memoryRemap::lowerPageOffset#0 = memoryRemapBlock::pageOffset#0
  // [30] memoryRemap::upperPageOffset#0 = memoryRemapBlock::pageOffset#0 -- vwuz1=vwuz2 
  lda.z pageOffset
  sta.z memoryRemap.upperPageOffset
  lda.z pageOffset+1
  sta.z memoryRemap.upperPageOffset+1
  // [31] call memoryRemap
  // [33] phi from memoryRemapBlock to memoryRemap [phi:memoryRemapBlock->memoryRemap]
  // [33] phi memoryRemap::upperPageOffset#2 = memoryRemap::upperPageOffset#0 [phi:memoryRemapBlock->memoryRemap#0] -- register_copy 
  // [33] phi memoryRemap::remapBlocks#2 = memoryRemap::remapBlocks#0 [phi:memoryRemapBlock->memoryRemap#1] -- register_copy 
  // [33] phi memoryRemap::lowerPageOffset#2 = memoryRemap::lowerPageOffset#0 [phi:memoryRemapBlock->memoryRemap#2] -- register_copy 
  jsr memoryRemap
  // memoryRemapBlock::@return
  // [32] return 
  rts
}

    // code segment
.segment Code
  // memoryRemap256M
// Remap some of the eight 8K memory blocks in the 64K address space of the 6502 to point somewhere else in the entire 256MB memory space of the MEGA65.
// After the remapping the CPU will access the mapped memory whenever it uses instructions that access a remapped block.
// See section 2.3.4 in http://www.zimmers.net/cbmpics/cbm/c65/c65manual.txt for a description of the CPU memory remapper of the C65.
// See Appendix G in file:///Users/jespergravgaard/Downloads/MEGA65-Book_draft%20(5).pdf for a description of the CPU memory remapper of the MEGA65.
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
// The offset is a page offset (meaning it is multiplied by 0x100). Only the lower 20bits of the passed value is used.
// - If block 0 ($0000-$1fff) is remapped it will point to lowerPageOffset*$100.
// - If block 1 ($2000-$3fff) is remapped it will point to lowerPageOffset*$100 + $2000.
// - If block 2 ($4000-$5fff) is remapped it will point to lowerPageOffset*$100 + $4000.
// - If block 3 ($6000-$7fff) is remapped it will point to lowerPageOffset*$100 + $6000.
// upperPageOffset: Offset that will be added to any remapped blocks in the upper 32K of memory (block 4-7).
// The offset is a page offset (meaning it is multiplied by 0x100). Only the lower 20bits of the passed value is used.
// - If block 4 ($8000-$9fff) is remapped it will point to upperPageOffset*$100 + $8000
// - If block 5 ($a000-$bfff) is remapped it will point to upperPageOffset*$100 + $a000.
// - If block 6 ($c000-$dfff) is remapped it will point to upperPageOffset*$100 + $c000.
// - If block 7 ($e000-$ffff) is remapped it will point to upperPageOffset*$100 + $e000.
// void memoryRemap256M(__register(X) char remapBlocks, __zp($11) unsigned long lowerPageOffset, unsigned long upperPageOffset)
memoryRemap256M: {

    // constants

    // variables

  .label aVal = $a
  .label lMb = $b
  .label lowerPageOffset = $c
  .label memoryRemap256M__0 = $10
  .label memoryRemap256M__5 = 3
  .label uMb = $14
  .label xVal = $15
  .label yVal = $16
  .label zVal = $17
    // [47] memoryRemap256M::$0 = memoryRemap256M::lowerPageOffset#2 >> 4 -- vduz1=vduz2_ror_4 
  lda.z lowerPageOffset+3
  lsr
  sta.z memoryRemap256M__0+3
  lda.z lowerPageOffset+2
  ror
  sta.z memoryRemap256M__0+2
  lda.z lowerPageOffset+1
  ror
  sta.z memoryRemap256M__0+1
  lda.z lowerPageOffset
  ror
  sta.z memoryRemap256M__0
  lsr.z memoryRemap256M__0+3
  ror.z memoryRemap256M__0+2
  ror.z memoryRemap256M__0+1
  ror.z memoryRemap256M__0
  lsr.z memoryRemap256M__0+3
  ror.z memoryRemap256M__0+2
  ror.z memoryRemap256M__0+1
  ror.z memoryRemap256M__0
  lsr.z memoryRemap256M__0+3
  ror.z memoryRemap256M__0+2
  ror.z memoryRemap256M__0+1
  ror.z memoryRemap256M__0
  // [48] memoryRemap256M::lMb = byte1  (unsigned int)memoryRemap256M::$0 -- vbuz1=_byte1__word_vduz2 
  // lower blocks offset megabytes
  lda.z memoryRemap256M__0+1
  sta.z lMb
  // [49] memoryRemap256M::uMb = 0 -- vbuz1=vbuc1 
  // upper blocks offset megabytes
  ldz #0
  stz.z uMb
  // [50] memoryRemap256M::aVal = byte0  memoryRemap256M::lowerPageOffset#2 -- vbuz1=_byte0_vduz2 
  // lower blocks offset page low
  lda.z lowerPageOffset
  sta.z aVal
  // [51] memoryRemap256M::$5 = memoryRemap256M::remapBlocks#2 << 4 -- vbuz1=vbuxx_rol_4 
  txa
  asl
  asl
  asl
  asl
  sta.z memoryRemap256M__5
  // [52] memoryRemap256M::$6 = byte1  memoryRemap256M::lowerPageOffset#2 -- vbuaa=_byte1_vduz1 
  lda.z lowerPageOffset+1
  // [53] memoryRemap256M::$7 = memoryRemap256M::$6 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [54] memoryRemap256M::xVal = memoryRemap256M::$5 | memoryRemap256M::$7 -- vbuz1=vbuz2_bor_vbuaa 
  // lower blocks to map + lower blocks offset high nibble
  ora.z memoryRemap256M__5
  sta.z xVal
  // [55] memoryRemap256M::yVal = 0 -- vbuz1=vbuc1 
  // upper blocks offset page
  stz.z yVal
  // [56] memoryRemap256M::$10 = memoryRemap256M::remapBlocks#2 & $f0 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$f0
  // [57] memoryRemap256M::zVal = memoryRemap256M::$10 -- vbuz1=vbuaa 
  // upper blocks to map + upper blocks offset page high nibble
  sta.z zVal
  // asm { ldalMb ldx#$0f ldyuMb ldz#$0f map ldaaVal ldxxVal ldyyVal ldzzVal map eom  }
  lda lMb
  ldx #$f
  ldy uMb
  ldz #$f
  map
  lda aVal
  ldx xVal
  ldy yVal
  ldz zVal
  map
  eom
  // memoryRemap256M::@return
  // [59] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label BLOCK_4000 = $4000
  .label BLOCK_8000 = $8000

    // variables

    // [1] call memoryRemapBlock
// Remap [$4000-$5fff] to point to [$10000-$11fff]
  // [24] phi from main to memoryRemapBlock [phi:main->memoryRemapBlock]
  // [24] phi memoryRemapBlock::blockPage#2 = $40 [phi:main->memoryRemapBlock#0] -- vbuxx=vbuc1 
  ldx #$40
  jsr memoryRemapBlock
  // main::@7
  // [2] *main::BLOCK_4000 = '-' -- _deref_pbuc1=vbuc2 
  // Put '-', '*' into $10000
  ldz #'-'
  stz BLOCK_4000
  // [3] *(main::BLOCK_4000+1) = '*' -- _deref_pbuc1=vbuc2 
  ldz #'*'
  stz BLOCK_4000+1
  // [4] call memoryRemapBlock
// Remap [$8000-$9fff] to point to [$10000-$11fff]
  // [24] phi from main::@7 to memoryRemapBlock [phi:main::@7->memoryRemapBlock]
  // [24] phi memoryRemapBlock::blockPage#2 = $80 [phi:main::@7->memoryRemapBlock#0] -- vbuxx=vbuc1 
  ldx #$80
  jsr memoryRemapBlock
  // main::@8
  // [5] *(main::BLOCK_8000+2) = '-' -- _deref_pbuc1=vbuc2 
  // Put '-', '*' into $10002
  ldz #'-'
  stz BLOCK_8000+2
  // [6] *(main::BLOCK_8000+3) = '*' -- _deref_pbuc1=vbuc2 
  ldz #'*'
  stz BLOCK_8000+3
  // [7] call memoryRemap
// Remap [$4000-$5fff] and [$8000-$9fff] to both point to [$10000-$11fff] (notice usage of page offsets)
  // [33] phi from main::@8 to memoryRemap [phi:main::@8->memoryRemap]
  // [33] phi memoryRemap::upperPageOffset#2 = $80 [phi:main::@8->memoryRemap#0] -- vwuz1=vbuc1 
  lda #<$80
  sta.z memoryRemap.upperPageOffset
  lda #>$80
  sta.z memoryRemap.upperPageOffset+1
  // [33] phi memoryRemap::remapBlocks#2 = MEMORYBLOCK_4000|MEMORYBLOCK_8000 [phi:main::@8->memoryRemap#1] -- vbuzz=vbuc1 
  ldz #MEMORYBLOCK_4000|MEMORYBLOCK_8000
  // [33] phi memoryRemap::lowerPageOffset#2 = $c0 [phi:main::@8->memoryRemap#2] -- vwuz1=vbuc1 
  lda #<$c0
  sta.z memoryRemap.lowerPageOffset
  lda #>$c0
  sta.z memoryRemap.lowerPageOffset+1
  jsr memoryRemap
  // main::@9
  // [8] *(main::BLOCK_8000+4) = *(main::BLOCK_4000+2) -- _deref_pbuc1=_deref_pbuc2 
  // Put '-', '*' into $10004 in a convoluted way
  lda BLOCK_4000+2
  sta BLOCK_8000+4
  // [9] *(main::BLOCK_4000+5) = *(main::BLOCK_8000+1) -- _deref_pbuc1=_deref_pbuc2 
  lda BLOCK_8000+1
  sta BLOCK_4000+5
  // [10] phi from main::@9 to main::@1 [phi:main::@9->main::@1]
  // [10] phi main::i#2 = 0 [phi:main::@9->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// copy the resulting values onto the screen - it should show '-*-*-*'
  // main::@1
__b1:
  // [11] if(main::i#2<6) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #6
  bcc __b2
  // [12] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [13] call memoryRemap256M
// Remap [$4000-$5fff] to point to [$ff80000-$ff81fff] COLORRAM! (notice usage of page offsets)
  // [46] phi from main::@3 to memoryRemap256M [phi:main::@3->memoryRemap256M]
  // [46] phi memoryRemap256M::remapBlocks#2 = MEMORYBLOCK_4000 [phi:main::@3->memoryRemap256M#0] -- vbuxx=vbuc1 
  ldx #MEMORYBLOCK_4000
  // [46] phi memoryRemap256M::lowerPageOffset#2 = $ff800-$40 [phi:main::@3->memoryRemap256M#1] -- vduz1=vduc1 
  lda #<$ff800-$40
  sta.z memoryRemap256M.lowerPageOffset
  lda #>$ff800-$40
  sta.z memoryRemap256M.lowerPageOffset+1
  lda #<$ff800-$40>>$10
  sta.z memoryRemap256M.lowerPageOffset+2
  lda #>$ff800-$40>>$10
  sta.z memoryRemap256M.lowerPageOffset+3
  jsr memoryRemap256M
  // [14] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // [14] phi main::i1#2 = 0 [phi:main::@3->main::@4#0] -- vbuxx=vbuc1 
  ldx #0
// Put colors in the upper screen line
  // main::@4
__b4:
  // [15] if(main::i1#2<$10) goto main::@5 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$10
  bcc __b5
  // [16] phi from main::@4 to main::@6 [phi:main::@4->main::@6]
  // main::@6
  // [17] call memoryRemap256M
// Remap [$4000-$5fff] back to normal memory!
  // [46] phi from main::@6 to memoryRemap256M [phi:main::@6->memoryRemap256M]
  // [46] phi memoryRemap256M::remapBlocks#2 = 0 [phi:main::@6->memoryRemap256M#0] -- vbuxx=vbuc1 
  ldx #0
  // [46] phi memoryRemap256M::lowerPageOffset#2 = 0 [phi:main::@6->memoryRemap256M#1] -- vduz1=vbuc1 
  txa
  sta.z memoryRemap256M.lowerPageOffset
  sta.z memoryRemap256M.lowerPageOffset+1
  sta.z memoryRemap256M.lowerPageOffset+2
  sta.z memoryRemap256M.lowerPageOffset+3
  jsr memoryRemap256M
  // main::@return
  // [18] return 
  rts
  // main::@5
__b5:
  // [19] main::$7 = $40 + main::i1#2 -- vbuaa=vbuc1_plus_vbuxx 
  txa
  clc
  adc #$40
  // [20] main::BLOCK_4000[main::i1#2] = main::$7 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta BLOCK_4000,x
  // [21] main::i1#1 = ++ main::i1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [14] phi from main::@5 to main::@4 [phi:main::@5->main::@4]
  // [14] phi main::i1#2 = main::i1#1 [phi:main::@5->main::@4#0] -- register_copy 
  jmp __b4
  // main::@2
__b2:
  // [22] (DEFAULT_SCREEN+$50-6)[main::i#2] = main::BLOCK_4000[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda BLOCK_4000,x
  sta DEFAULT_SCREEN+$50-6,x
  // [23] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [10] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

