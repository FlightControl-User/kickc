  .cpu _6502// Nintendo Entertainment System (NES) ROM (Mapper 0 NROM, Vertical Mirroring)
// https://sadistech.com/nesromtool/romdoc.html
// https://forums.nesdev.com/viewtopic.php?f=2&t=9896
// https://github.com/gregkrsak/first_nes
.file [name="nes-dxycp.nes", type="bin", segments="NesRom"]
.file [name="nes-dxycp.nes_hdr", type="bin", segments="Header"]
.file [name="nes-dxycp.nes_prg", type="bin", segments="ProgramRom"]
.file [name="nes-dxycp.nes_chr", type="bin", segments="CharacterRom"]
.segmentdef Header  [ start=$0000,       min=$0000, max=$000f, fill ]
.segmentdef Tiles   [ start=$0000,       min=$0000, max=$1fff, fill ]
.segmentdef Code    [ start=$c000,       min=$c000, max=$fff9 ]
.segmentdef Data    [ startAfter="Code", min=$c000, max=$fff9 ]
.segmentdef Vectors [ start=$fffa,       min=$fffa, max=$ffff ]
.segmentdef GameRam [start=$200,max=$7ff, virtual]
.segmentdef ProgramRom [ segments="Code, Data, Vectors" ]
.segmentdef CharacterRom [ segments="Tiles" ]
.segmentdef NesRom
.segment NesRom
.segmentout [ segments="Header" ]
.segmentout [ segments="ProgramRom" ]
.segmentout [ segments="CharacterRom" ]
.segment Header
.text   @"NES\$1a"
.byte   $01           // 1x 16KB ROM (PRG)
.byte   $01           // 1x 8KB VROM (CHR)
.byte   %00000001     // Mapper nibble 0000 == No mapping (a simple 16KB PRG + 8KB CHR game)
                      // Mirroring nibble 0001 == Vertical mirroring only
    // File Comments
// NES DXYCP using sprites
/// @file
/// Nintendo Entertainment System (NES
///
/// https://en.wikipedia.org/wiki/Nintendo_Entertainment_System_(Model_NES-101)
/// https://github.com/gregkrsak/first_nes
/// @file
/// Ricoh 2C02 - NES Picture Processing Unit (PPU)
///
/// Ricoh RP2C02 (NTSC version) / RP2C07 (PAL version),
/// https://en.wikipedia.org/wiki/Picture_Processing_Unit
/// https://wiki.nesdev.com/w/index.php/PPU_registers
/// http://nesdev.com/2C02%20technical%20reference.TXT
/// Based on: https://github.com/gregkrsak/first_nes written by Greg M. Krsak, 2018.
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_SPRITEDATA_TILE = 1
  .label OFFSET_STRUCT_SPRITEDATA_ATTRIBUTES = 2
  .label OFFSET_STRUCT_SPRITEDATA_X = 3
  .label OFFSET_STRUCT_RICOH_2C02_OAMADDR = 3
  .label OFFSET_STRUCT_RICOH_2A03_OAMDMA = $14
  .label OFFSET_STRUCT_RICOH_2A03_DMC_FREQ = $10
  .label OFFSET_STRUCT_RICOH_2C02_PPUMASK = 1
  .label OFFSET_STRUCT_RICOH_2C02_PPUSTATUS = 2
  .label OFFSET_STRUCT_RICOH_2A03_JOY1 = $16
  .label OFFSET_STRUCT_RICOH_2C02_PPUADDR = 6
  .label OFFSET_STRUCT_RICOH_2C02_PPUDATA = 7
  .label OFFSET_STRUCT_RICOH_2C02_PPUSCROLL = 5
  .label SIZEOF_CHAR = 1
  /// $2000-$23bf	$03c0	Name table 0
  .label PPU_NAME_TABLE_0 = $2000
  /// $23c0-$23ff	$0040	Attribute table 0
  .label PPU_ATTRIBUTE_TABLE_0 = $23c0
  /// $3000-$3eff	$0f00	Mirrors of $2000-$2eff
  /// $3f00-$3f1f	$0020	Palette RAM indexes
  .label PPU_PALETTE = $3f00
  /// PPU Status Register for reading in ASM
  .label PPU_PPUSTATUS = $2002
  /// APU Frame Counter
  /// generates low-frequency clocks for the channels and an optional 60 Hz interrupt.
  /// https://wiki.nesdev.com/w/index.php/APU_Frame_Counter
  /// ------+-----+---------------------------------------------------------------
  ///  $4017 |	 W  | FR_COUNTER Frame Counter	Set mode and interrupt
  ///  ------+-----+---------------------------------------------------------------
  ///        |   7	| Sequencer mode: 0 selects 4-step sequence, 1 selects 5-step sequence
  ///        |   6	| Interrupt inhibit flag. If set, the frame interrupt flag is cleared, otherwise it is unaffected.
  ///  ------+-----+---------------------------------------------------------------
  /// Side effects	After 3 or 4 CPU clock cycles*, the timer is reset.
  /// If the mode flag is set, then both "quarter frame" and "half frame" signals are also generated.
  .label FR_COUNTER = $4017
  /// Pointer to the start of RAM memory
  .label MEMORY = 0
  /// NES Picture Processing Unit (PPU)
  .label PPU = $2000
  /// NES CPU and audion processing unit (APU)
  .label APU = $4000

    // variables

  .label x_sin_idx = 0
  .label x_sin_idx_2 = 1
  .label y_sin_idx = 2
    // code segment
.segment Code
  // readJoy1
// Read Standard Controller #1
// Returns a byte representing the pushed buttons
// - bit 0: right
// - bit 1: left
// - bit 2: down
// - bit 3: up
// - bit 4: start
// - bit 5: select
// - bit 6: B
// - bit 7: A
// __register(A) char readJoy1()
readJoy1: {

    // constants

    // variables

  .label readJoy1__1 = 9
    // [87] *((char *)APU+OFFSET_STRUCT_RICOH_2A03_JOY1) = 1 -- _deref_pbuc1=vbuc2 
  // Latch the controller buttons
  lda #1
  sta APU+OFFSET_STRUCT_RICOH_2A03_JOY1
  // [88] *((char *)APU+OFFSET_STRUCT_RICOH_2A03_JOY1) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta APU+OFFSET_STRUCT_RICOH_2A03_JOY1
  // [89] phi from readJoy1 to readJoy1::@1 [phi:readJoy1->readJoy1::@1]
  // [89] phi readJoy1::joy#2 = 0 [phi:readJoy1->readJoy1::@1#0] -- vbuaa=vbuc1 
  // [89] phi readJoy1::i#2 = 0 [phi:readJoy1->readJoy1::@1#1] -- vbuxx=vbuc1 
  tax
  // readJoy1::@1
__b1:
  // [90] if(readJoy1::i#2<8) goto readJoy1::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #8
  bcc __b2
  // readJoy1::@return
  // [91] return 
  rts
  // readJoy1::@2
__b2:
  // [92] readJoy1::$1 = readJoy1::joy#2 << 1 -- vbuz1=vbuaa_rol_1 
  asl
  sta.z readJoy1__1
  // [93] readJoy1::$2 = *((char *)APU+OFFSET_STRUCT_RICOH_2A03_JOY1) & 1 -- vbuaa=_deref_pbuc1_band_vbuc2 
  lda #1
  and APU+OFFSET_STRUCT_RICOH_2A03_JOY1
  // [94] readJoy1::joy#1 = readJoy1::$1 | readJoy1::$2 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z readJoy1__1
  // [95] readJoy1::i#1 = ++ readJoy1::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [89] phi from readJoy1::@2 to readJoy1::@1 [phi:readJoy1::@2->readJoy1::@1]
  // [89] phi readJoy1::joy#2 = readJoy1::joy#1 [phi:readJoy1::@2->readJoy1::@1#0] -- register_copy 
  // [89] phi readJoy1::i#2 = readJoy1::i#1 [phi:readJoy1::@2->readJoy1::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // ppuDataFill
// Fill a number of bytes in the PPU memory
// - ppuData : Pointer in the PPU memory
// - size : The number of bytes to transfer
// void ppuDataFill(void * const ppuData, __register(X) char val, __zp(6) unsigned int size)
ppuDataFill: {

    // constants

    // variables

  .label i = 7
  .label ppuDataPrepare1_ppuData = 5
  .label size = 3
    // ppuDataFill::ppuDataPrepare1
  // [107] ppuDataFill::ppuDataPrepare1_$0 = byte1  ppuDataFill::ppuDataPrepare1_ppuData#0 -- vbuaa=_byte1_pvoz1 
  lda.z ppuDataPrepare1_ppuData+1
  // [108] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR) = ppuDataFill::ppuDataPrepare1_$0 -- _deref_pbuc1=vbuaa 
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR
  // [109] ppuDataFill::ppuDataPrepare1_$1 = byte0  ppuDataFill::ppuDataPrepare1_ppuData#0 -- vbuaa=_byte0_pvoz1 
  lda.z ppuDataPrepare1_ppuData
  // [110] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR) = ppuDataFill::ppuDataPrepare1_$1 -- _deref_pbuc1=vbuaa 
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR
  // [111] phi from ppuDataFill::ppuDataPrepare1 to ppuDataFill::@1 [phi:ppuDataFill::ppuDataPrepare1->ppuDataFill::@1]
  // [111] phi ppuDataFill::i#2 = 0 [phi:ppuDataFill::ppuDataPrepare1->ppuDataFill::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
// Transfer to PPU
  // ppuDataFill::@1
__b1:
  // [112] if(ppuDataFill::i#2<ppuDataFill::size#3) goto ppuDataFill::ppuDataPut1 -- vwuz1_lt_vwuz2_then_la1 
  lda.z i+1
  cmp.z size+1
  bcc ppuDataPut1
  bne !+
  lda.z i
  cmp.z size
  bcc ppuDataPut1
!:
  // ppuDataFill::@return
  // [113] return 
  rts
  // ppuDataFill::ppuDataPut1
ppuDataPut1:
  // [114] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUDATA) = ppuDataFill::val#4 -- _deref_pbuc1=vbuxx 
  stx PPU+OFFSET_STRUCT_RICOH_2C02_PPUDATA
  // ppuDataFill::@2
  // [115] ppuDataFill::i#1 = ++ ppuDataFill::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [111] phi from ppuDataFill::@2 to ppuDataFill::@1 [phi:ppuDataFill::@2->ppuDataFill::@1]
  // [111] phi ppuDataFill::i#2 = ppuDataFill::i#1 [phi:ppuDataFill::@2->ppuDataFill::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // ppuDataTransfer
// Transfer a number of bytes from the CPU memory to the PPU memory
// - ppuData : Pointer in the PPU memory
// - cpuData : Pointer to the CPU memory (RAM of ROM)
// - size : The number of bytes to transfer
// void ppuDataTransfer(void * const ppuData, void * const cpuData, unsigned int size)
ppuDataTransfer: {

    // constants
  .const size = $20*SIZEOF_CHAR
  .label ppuData = PPU_PALETTE
  .label cpuData = PALETTE

    // variables

  .label cpuSrc = 3
  .label i = 5
    // ppuDataTransfer::ppuDataPrepare1
  // [97] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR) = byte1 ppuDataTransfer::ppuData#0 -- _deref_pbuc1=vbuc2 
  lda #>ppuData
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR
  // [98] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUADDR
  // [99] phi from ppuDataTransfer::ppuDataPrepare1 to ppuDataTransfer::@1 [phi:ppuDataTransfer::ppuDataPrepare1->ppuDataTransfer::@1]
  // [99] phi ppuDataTransfer::cpuSrc#2 = (char *)ppuDataTransfer::cpuData#0 [phi:ppuDataTransfer::ppuDataPrepare1->ppuDataTransfer::@1#0] -- pbuz1=pbuc1 
  lda #<cpuData
  sta.z cpuSrc
  lda #>cpuData
  sta.z cpuSrc+1
  // [99] phi ppuDataTransfer::i#2 = 0 [phi:ppuDataTransfer::ppuDataPrepare1->ppuDataTransfer::@1#1] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // ppuDataTransfer::@1
__b1:
  // [100] if(ppuDataTransfer::i#2<ppuDataTransfer::size#0) goto ppuDataTransfer::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>size
  bcc __b2
  bne !+
  lda.z i
  cmp #<size
  bcc __b2
!:
  // ppuDataTransfer::@return
  // [101] return 
  rts
  // ppuDataTransfer::@2
__b2:
  // [102] ppuDataTransfer::ppuDataPut1_val#0 = *ppuDataTransfer::cpuSrc#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (cpuSrc),y
  // ppuDataTransfer::ppuDataPut1
  // [103] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUDATA) = ppuDataTransfer::ppuDataPut1_val#0 -- _deref_pbuc1=vbuaa 
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUDATA
  // ppuDataTransfer::@3
  // [104] ppuDataTransfer::cpuSrc#1 = ++ ppuDataTransfer::cpuSrc#2 -- pbuz1=_inc_pbuz1 
  inc.z cpuSrc
  bne !+
  inc.z cpuSrc+1
!:
  // [105] ppuDataTransfer::i#1 = ++ ppuDataTransfer::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [99] phi from ppuDataTransfer::@3 to ppuDataTransfer::@1 [phi:ppuDataTransfer::@3->ppuDataTransfer::@1]
  // [99] phi ppuDataTransfer::cpuSrc#2 = ppuDataTransfer::cpuSrc#1 [phi:ppuDataTransfer::@3->ppuDataTransfer::@1#0] -- register_copy 
  // [99] phi ppuDataTransfer::i#2 = ppuDataTransfer::i#1 [phi:ppuDataTransfer::@3->ppuDataTransfer::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// RESET Called when the NES is reset, including when it is turned on.
// void main()
main: {

    // constants

    // variables

    // main::initNES1
  // asm { cld ldx#$ff txs  }
  cld
  ldx #$ff
  txs
  // main::initNES1_disableVideoOutput1
  // [47] *((char *)PPU) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta PPU
  // [48] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUMASK) = 0 -- _deref_pbuc1=vbuc2 
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUMASK
  // main::initNES1_disableAudioOutput1
  // [49] *FR_COUNTER = $40 -- _deref_pbuc1=vbuc2 
  lda #$40
  sta FR_COUNTER
  // [50] *((char *)APU+OFFSET_STRUCT_RICOH_2A03_DMC_FREQ) = $40 -- _deref_pbuc1=vbuc2 
  sta APU+OFFSET_STRUCT_RICOH_2A03_DMC_FREQ
  // main::initNES1_clearVBlankFlag1
  // asm { ldaPPU_PPUSTATUS  }
  lda PPU_PPUSTATUS
  // [52] phi from main::initNES1_clearVBlankFlag1 to main::initNES1_waitForVBlank1 [phi:main::initNES1_clearVBlankFlag1->main::initNES1_waitForVBlank1]
  // main::initNES1_waitForVBlank1
initNES1_waitForVBlank1:
  // main::initNES1_waitForVBlank1_@1
  // [53] main::initNES1_waitForVBlank1_$0 = *((volatile char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUSTATUS) & $80 -- vbuaa=_deref_pbuc1_band_vbuc2 
  lda #$80
  and PPU+OFFSET_STRUCT_RICOH_2C02_PPUSTATUS
  // [54] if(0==main::initNES1_waitForVBlank1_$0) goto main::initNES1_waitForVBlank1_@1 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq initNES1_waitForVBlank1
  // [55] phi from main::initNES1_waitForVBlank1_@1 to main::initNES1_@1 [phi:main::initNES1_waitForVBlank1_@1->main::initNES1_@1]
  // [55] phi main::initNES1_i#2 = 0 [phi:main::initNES1_waitForVBlank1_@1->main::initNES1_@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [55] phi from main::initNES1_@1 to main::initNES1_@1 [phi:main::initNES1_@1->main::initNES1_@1]
  // [55] phi main::initNES1_i#2 = main::initNES1_i#1 [phi:main::initNES1_@1->main::initNES1_@1#0] -- register_copy 
  // main::initNES1_@1
initNES1___b1:
  // [56] MEMORY[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #0
  sta.z MEMORY,x
  // [57] (MEMORY+$100)[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  sta MEMORY+$100,x
  // [58] (MEMORY+$200)[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  sta MEMORY+$200,x
  // [59] (MEMORY+$300)[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  sta MEMORY+$300,x
  // [60] (MEMORY+$400)[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  sta MEMORY+$400,x
  // [61] (MEMORY+$500)[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  sta MEMORY+$500,x
  // [62] (MEMORY+$600)[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  sta MEMORY+$600,x
  // [63] (MEMORY+$700)[main::initNES1_i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  sta MEMORY+$700,x
  // [64] main::initNES1_i#1 = ++ main::initNES1_i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [65] if(0!=main::initNES1_i#1) goto main::initNES1_@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne initNES1___b1
  // [66] phi from main::initNES1_@1 to main::initNES1_waitForVBlank2 [phi:main::initNES1_@1->main::initNES1_waitForVBlank2]
  // main::initNES1_waitForVBlank2
initNES1_waitForVBlank2:
  // main::initNES1_waitForVBlank2_@1
  // [67] main::initNES1_waitForVBlank2_$0 = *((volatile char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUSTATUS) & $80 -- vbuaa=_deref_pbuc1_band_vbuc2 
  lda #$80
  and PPU+OFFSET_STRUCT_RICOH_2C02_PPUSTATUS
  // [68] if(0==main::initNES1_waitForVBlank2_$0) goto main::initNES1_waitForVBlank2_@1 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq initNES1_waitForVBlank2
  // main::initNES1_@7
  // asm { ldaPPU_PPUSTATUS  }
  lda PPU_PPUSTATUS
  // [70] phi from main::initNES1_@7 to main::@4 [phi:main::initNES1_@7->main::@4]
  // main::@4
  // [71] call ppuDataTransfer
// Transfer the palette
  // [96] phi from main::@4 to ppuDataTransfer [phi:main::@4->ppuDataTransfer]
  jsr ppuDataTransfer
  // [72] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [73] call ppuDataFill
// Fill the PPU attribute table
  // [106] phi from main::@5 to ppuDataFill [phi:main::@5->ppuDataFill]
  // [106] phi ppuDataFill::val#4 = '*' [phi:main::@5->ppuDataFill#0] -- vbuxx=vbuc1 
  ldx #'*'
  // [106] phi ppuDataFill::size#3 = (unsigned int)$20*$1e [phi:main::@5->ppuDataFill#1] -- vwuz1=vwuc1 
  lda #<$20*$1e
  sta.z ppuDataFill.size
  lda #>$20*$1e
  sta.z ppuDataFill.size+1
  // [106] phi ppuDataFill::ppuDataPrepare1_ppuData#0 = (void * const )PPU_NAME_TABLE_0 [phi:main::@5->ppuDataFill#2] -- pvoz1=pvoc1 
  lda #<PPU_NAME_TABLE_0
  sta.z ppuDataFill.ppuDataPrepare1_ppuData
  lda #>PPU_NAME_TABLE_0
  sta.z ppuDataFill.ppuDataPrepare1_ppuData+1
  jsr ppuDataFill
  // [74] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [75] call ppuDataFill
  // [106] phi from main::@6 to ppuDataFill [phi:main::@6->ppuDataFill]
  // [106] phi ppuDataFill::val#4 = 0 [phi:main::@6->ppuDataFill#0] -- vbuxx=vbuc1 
  ldx #0
  // [106] phi ppuDataFill::size#3 = $40 [phi:main::@6->ppuDataFill#1] -- vwuz1=vbuc1 
  lda #<$40
  sta.z ppuDataFill.size
  lda #>$40
  sta.z ppuDataFill.size+1
  // [106] phi ppuDataFill::ppuDataPrepare1_ppuData#0 = (void * const )PPU_ATTRIBUTE_TABLE_0 [phi:main::@6->ppuDataFill#2] -- pvoz1=pvoc1 
  lda #<PPU_ATTRIBUTE_TABLE_0
  sta.z ppuDataFill.ppuDataPrepare1_ppuData
  lda #>PPU_ATTRIBUTE_TABLE_0
  sta.z ppuDataFill.ppuDataPrepare1_ppuData+1
  jsr ppuDataFill
  // [76] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [76] phi main::s#2 = 0 [phi:main::@6->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// Initialize Sprite Buffer with the SPRITE data
  // main::@1
__b1:
  // [77] if(main::s#2<$40) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$40
  bcc __b2
  // main::enableVideoOutput1
  // [78] *((char *)PPU) = $80 -- _deref_pbuc1=vbuc2 
  lda #$80
  sta PPU
  // [79] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUMASK) = $1e -- _deref_pbuc1=vbuc2 
  lda #$1e
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUMASK
  // [80] phi from main::@3 main::enableVideoOutput1 to main::@3 [phi:main::@3/main::enableVideoOutput1->main::@3]
__b3:
// Infinite loop
  // main::@3
  jmp __b3
  // main::@2
__b2:
  // [81] main::$7 = main::s#2 << 2 -- vbuyy=vbuxx_rol_2 
  txa
  asl
  asl
  tay
  // [82] ((char *)SPRITE_BUFFER)[main::$7] = 0 -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #0
  sta SPRITE_BUFFER,y
  // [83] ((char *)SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_TILE)[main::$7] = MESSAGE[main::s#2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda MESSAGE,x
  sta SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_TILE,y
  // [84] ((char *)SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_ATTRIBUTES)[main::$7] = 2 -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #2
  sta SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_ATTRIBUTES,y
  // [85] ((char *)SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_X)[main::$7] = 0 -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #0
  sta SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_X,y
  // [86] main::s#1 = ++ main::s#2 -- vbuxx=_inc_vbuxx 
  inx
  // [76] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [76] phi main::s#2 = main::s#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // vblank
// NMI Called when the PPU refreshes the screen (also known as the V-Blank period)
// void vblank()
vblank: {

    // constants

    // variables

  .label s = $a
  .label vblank__17 = $b
  .label vblank__19 = $b
  .label vblank__23 = $c
  .label vblank__25 = $c
  .label vblank__28 = $d
  .label x_idx = $b
  .label x_idx_2 = $c
  .label y_idx = $e
    // interrupt(isr_hardware_all_entry) -- isr_hardware_all_entry 
  pha
  txa
  pha
  tya
  pha
  // [7] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUSCROLL) = 0 -- _deref_pbuc1=vbuc2 
  // Set scroll
  lda #0
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUSCROLL
  // [8] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_PPUSCROLL) = 0 -- _deref_pbuc1=vbuc2 
  sta PPU+OFFSET_STRUCT_RICOH_2C02_PPUSCROLL
  // vblank::ppuSpriteBufferDmaTransfer1
  // [9] *((char *)PPU+OFFSET_STRUCT_RICOH_2C02_OAMADDR) = 0 -- _deref_pbuc1=vbuc2 
  sta PPU+OFFSET_STRUCT_RICOH_2C02_OAMADDR
  // [10] *((char *)APU+OFFSET_STRUCT_RICOH_2A03_OAMDMA) = byte1 SPRITE_BUFFER -- _deref_pbuc1=vbuc2 
  lda #>SPRITE_BUFFER
  sta APU+OFFSET_STRUCT_RICOH_2A03_OAMDMA
  // [11] phi from vblank::ppuSpriteBufferDmaTransfer1 to vblank::@14 [phi:vblank::ppuSpriteBufferDmaTransfer1->vblank::@14]
  // vblank::@14
  // [12] call readJoy1
  // Read controller 1
  jsr readJoy1
  // [13] readJoy1::return#2 = readJoy1::joy#2
  // vblank::@15
  // [14] vblank::joy#0 = readJoy1::return#2
  // [15] if(0==vblank::joy#0) goto vblank::@1 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b1
  // vblank::@return
__breturn:
  // [16] return 
  // interrupt(isr_hardware_all_exit) -- isr_hardware_all_exit 
  pla
  tay
  pla
  tax
  pla
  rti
  // vblank::@1
__b1:
  // [17] vblank::y_idx#0 = y_sin_idx -- vbuz1=vbuz2 
  // Update sprite positions
  lda.z y_sin_idx
  sta.z y_idx
  // [18] y_sin_idx = ++ y_sin_idx -- vbuz1=_inc_vbuz1 
  inc.z y_sin_idx
  // [19] if(x_sin_idx==$ee) goto vblank::@3 -- vbuz1_eq_vbuc1_then_la1 
  lda #$ee
  cmp.z x_sin_idx
  beq __b2
  // vblank::@2
  // [20] vblank::$5 = x_sin_idx + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z x_sin_idx
  inx
  // [21] phi from vblank::@2 to vblank::@3 [phi:vblank::@2->vblank::@3]
  // [21] phi vblank::$7 = vblank::$5 [phi:vblank::@2->vblank::@3#0] -- register_copy 
  jmp __b3
  // [21] phi from vblank::@1 to vblank::@3 [phi:vblank::@1->vblank::@3]
__b2:
  // [21] phi vblank::$7 = 0 [phi:vblank::@1->vblank::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // vblank::@3
__b3:
  // [22] x_sin_idx = vblank::$7 -- vbuz1=vbuxx 
  stx.z x_sin_idx
  // [23] vblank::x_idx#0 = x_sin_idx -- vbuz1=vbuz2 
  txa
  sta.z x_idx
  // [24] if(x_sin_idx_2==$58) goto vblank::@5 -- vbuz1_eq_vbuc1_then_la1 
  lda #$58
  cmp.z x_sin_idx_2
  beq __b4
  // vblank::@4
  // [25] vblank::$10 = x_sin_idx_2 + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z x_sin_idx_2
  inx
  // [26] phi from vblank::@4 to vblank::@5 [phi:vblank::@4->vblank::@5]
  // [26] phi vblank::$12 = vblank::$10 [phi:vblank::@4->vblank::@5#0] -- register_copy 
  jmp __b5
  // [26] phi from vblank::@3 to vblank::@5 [phi:vblank::@3->vblank::@5]
__b4:
  // [26] phi vblank::$12 = 0 [phi:vblank::@3->vblank::@5#0] -- vbuxx=vbuc1 
  ldx #0
  // vblank::@5
__b5:
  // [27] x_sin_idx_2 = vblank::$12 -- vbuz1=vbuxx 
  stx.z x_sin_idx_2
  // [28] vblank::x_idx_2#0 = x_sin_idx_2 -- vbuz1=vbuz2 
  txa
  sta.z x_idx_2
  // [29] phi from vblank::@5 to vblank::@6 [phi:vblank::@5->vblank::@6]
  // [29] phi vblank::x_idx_2#2 = vblank::x_idx_2#0 [phi:vblank::@5->vblank::@6#0] -- register_copy 
  // [29] phi vblank::x_idx#2 = vblank::x_idx#0 [phi:vblank::@5->vblank::@6#1] -- register_copy 
  // [29] phi vblank::y_idx#2 = vblank::y_idx#0 [phi:vblank::@5->vblank::@6#2] -- register_copy 
  // [29] phi vblank::s#2 = 0 [phi:vblank::@5->vblank::@6#3] -- vbuz1=vbuc1 
  lda #0
  sta.z s
  // vblank::@6
__b6:
  // [30] if(vblank::s#2<$40) goto vblank::@7 -- vbuz1_lt_vbuc1_then_la1 
  lda.z s
  cmp #$40
  bcc __b7
  jmp __breturn
  // vblank::@7
__b7:
  // [31] vblank::$28 = vblank::s#2 << 2 -- vbuz1=vbuz2_rol_2 
  lda.z s
  asl
  asl
  sta.z vblank__28
  // [32] ((char *)SPRITE_BUFFER)[vblank::$28] = SINTABLE_240[vblank::y_idx#2] -- pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuz2 
  ldy.z y_idx
  lda SINTABLE_240,y
  ldy.z vblank__28
  sta SPRITE_BUFFER,y
  // [33] vblank::y_idx#1 = vblank::y_idx#2 - 4 -- vbuz1=vbuz1_minus_vbuc1 
  lax.z y_idx
  axs #4
  stx.z y_idx
  // [34] vblank::$14 = SINTABLE_184[vblank::x_idx#2] + SINTABLE_64[vblank::x_idx_2#2] -- vbuaa=pbuc1_derefidx_vbuz1_plus_pbuc2_derefidx_vbuz2 
  ldy.z x_idx
  lda SINTABLE_184,y
  ldy.z x_idx_2
  clc
  adc SINTABLE_64,y
  // [35] ((char *)SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_X)[vblank::$28] = vblank::$14 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z vblank__28
  sta SPRITE_BUFFER+OFFSET_STRUCT_SPRITEDATA_X,y
  // [36] if(vblank::x_idx#2<3) goto vblank::@8 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x_idx
  cmp #3
  bcc __b8
  // vblank::@9
  // [37] vblank::$17 = vblank::x_idx#2 - 3 -- vbuz1=vbuz1_minus_vbuc1 
  lax.z vblank__17
  axs #3
  stx.z vblank__17
  // [38] phi from vblank::@8 vblank::@9 to vblank::@10 [phi:vblank::@8/vblank::@9->vblank::@10]
  // [38] phi vblank::x_idx#1 = vblank::$19 [phi:vblank::@8/vblank::@9->vblank::@10#0] -- register_copy 
  // vblank::@10
__b10:
  // [39] if(vblank::x_idx_2#2>=$56) goto vblank::@11 -- vbuz1_ge_vbuc1_then_la1 
  lda.z x_idx_2
  cmp #$56
  bcs __b11
  // vblank::@12
  // [40] vblank::$23 = vblank::x_idx_2#2 + 3 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z vblank__23
  axs #-[3]
  stx.z vblank__23
  // [41] phi from vblank::@11 vblank::@12 to vblank::@13 [phi:vblank::@11/vblank::@12->vblank::@13]
  // [41] phi vblank::x_idx_2#1 = vblank::$25 [phi:vblank::@11/vblank::@12->vblank::@13#0] -- register_copy 
  // vblank::@13
__b13:
  // [42] vblank::s#1 = ++ vblank::s#2 -- vbuz1=_inc_vbuz1 
  inc.z s
  // [29] phi from vblank::@13 to vblank::@6 [phi:vblank::@13->vblank::@6]
  // [29] phi vblank::x_idx_2#2 = vblank::x_idx_2#1 [phi:vblank::@13->vblank::@6#0] -- register_copy 
  // [29] phi vblank::x_idx#2 = vblank::x_idx#1 [phi:vblank::@13->vblank::@6#1] -- register_copy 
  // [29] phi vblank::y_idx#2 = vblank::y_idx#1 [phi:vblank::@13->vblank::@6#2] -- register_copy 
  // [29] phi vblank::s#2 = vblank::s#1 [phi:vblank::@13->vblank::@6#3] -- register_copy 
  jmp __b6
  // vblank::@11
__b11:
  // [43] vblank::$25 = vblank::x_idx_2#2 - $56 -- vbuz1=vbuz1_minus_vbuc1 
  lax.z vblank__25
  axs #$56
  stx.z vblank__25
  jmp __b13
  // vblank::@8
__b8:
  // [44] vblank::$19 = vblank::x_idx#2 + $ec -- vbuz1=vbuz1_plus_vbuc1 
  lax.z vblank__19
  axs #-[$ec]
  stx.z vblank__19
  jmp __b10
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] y_sin_idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z y_sin_idx
  // [2] x_sin_idx = $49 -- vbuz1=vbuc1 
  lda #$49
  sta.z x_sin_idx
  // [3] x_sin_idx_2 = $52 -- vbuz1=vbuc1 
  lda #$52
  sta.z x_sin_idx_2
  // [4] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [5] call main
  // [45] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // The DXYCP message  0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef
  MESSAGE: .text "rex-of-camelot-presents-a-dxycp-on-nintendo-entertainment-system"
.segment Data
  // Color Palette
  PALETTE: .byte 1, $21, $f, $30, 1, $21, $f, $30, 1, $21, $f, $30, 1, $21, $f, $30, 1, $f, $30, 8, 1, $f, $18, 8, 1, $30, $37, $1a, $f, $f, $f, $f
.segment Data
  // Sine Table (0-239)
SINTABLE_240:
.fill $100, round(115.5+107.5*sin(2*PI*i/256))

.segment Data
  // Sine Table (0-63)
SINTABLE_64:
.fill 89, round(52.5+52.5*sin(2*PI*i/89))

.segment Data
  // Sine Table (0-183)
SINTABLE_184:
.fill 239, round(71.5+71.5*sin(2*PI*i/239))

.segment Tiles
TILES:
.var filechargen = LoadBinary("characters.901225-01.bin")
     .for(var c=0; c<256; c++) {
        // Plane 0
        .fill 8, filechargen.get(c*8+i)
        // Plane 1
        .fill 8, 0
    }

.segment GameRam
  .align $100
  SPRITE_BUFFER: .fill 4*$100, 0
.segment Vectors
  VECTORS: .word vblank, main, 0

