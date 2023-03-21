  // File Comments
// Example program for the Commander X16
// Displays 32 64*64 TUT sprites
  // Upstart
.cpu _65c02
  // Commodore 64 PRG executable file
.file [name="cx16-sprites.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
  // Global Constants & labels
  .const VERA_INC_1 = $10
  .const VERA_DCSEL = 2
  .const VERA_ADDRSEL = 1
  .const VERA_VSYNC = 1
  .const VERA_SPRITES_ENABLE = $40
  .const VERA_PALETTE = $1fa00
  /// Sprite Attributes address in VERA VRAM $1FC00 - $1FFFF
  .const VERA_SPRITE_ATTR = $1fc00
  // Address to use for sprite pixels in VRAM
  .const SPRITE_PIXELS_VRAM = $8000
  // X sine [0;640-64]
  .const SINX_LEN = $f1
  // Y sine [0;480-64]
  .const SINY_LEN = $fb
  .const SIZEOF_STRUCT_VERA_SPRITE = 8
  .const OFFSET_STRUCT_VERA_SPRITE_X = 2
  .const OFFSET_STRUCT_VERA_SPRITE_Y = 4
  .const isr_vsync = $314
  /// $0314	(RAM) IRQ vector - The vector used when the KERNAL serves IRQ interrupts
  .label KERNEL_IRQ = $314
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
  /// $9F25	CTRL Control
  /// Bit 7: Reset
  /// Bit 1: DCSEL
  /// Bit 2: ADDRSEL
  .label VERA_CTRL = $9f25
  /// $9F26	IEN		Interrupt Enable
  /// Bit 7: IRQ line (8)
  /// Bit 3: AFLOW
  /// Bit 2: SPRCOL
  /// Bit 1: LINE
  /// Bit 0: VSYNC
  .label VERA_IEN = $9f26
  /// $9F27	ISR     Interrupt Status
  /// Interrupts will be generated for the interrupt sources set in the lower 4 bits of IEN. ISR will indicate the interrupts that have occurred.
  /// Writing a 1 to one of the lower 3 bits in ISR will clear that interrupt status. AFLOW can only be cleared by filling the audio FIFO for at least 1/4.
  /// Bit 4-7: Sprite Collisions. This field indicates which groups of sprites have collided.
  /// Bit 3: AFLOW
  /// Bit 2: SPRCOL
  /// Bit 1: LINE
  /// Bit 0: VSYNC
  .label VERA_ISR = $9f27
  /// $9F29	DC_VIDEO (DCSEL=0)
  /// Bit 7: Current Field     Read-only bit which reflects the active interlaced field in composite and RGB modes. (0: even, 1: odd)
  /// Bit 6: Sprites Enable	Enable output from the Sprites renderer
  /// Bit 5: Layer1 Enable	    Enable output from the Layer1 renderer
  /// Bit 4: Layer0 Enable	    Enable output from the Layer0 renderer
  /// Bit 2: Chroma Disable    Setting 'Chroma Disable' disables output of chroma in NTSC composite mode and will give a better picture on a monochrome display. (Setting this bit will also disable the chroma output on the S-video output.)
  /// Bit 0-1: Output Mode     0: Video disabled, 1: VGA output, 2: NTSC composite, 3: RGB interlaced, composite sync (via VGA connector)
  .label VERA_DC_VIDEO = $9f29
  .label BRAM = 0
  .label BROM = 1
  // X sine index
  .label sin_idx_x = $39
  // Y sine index
  .label sin_idx_y = $3b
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
    // volatile unsigned int sin_idx_x = 119
    // [3] sin_idx_x = $77 -- vwuz1=vwuc1 
    lda #<$77
    sta.z sin_idx_x
    lda #>$77
    sta.z sin_idx_x+1
    // volatile unsigned int sin_idx_y = 79
    // [4] sin_idx_y = $4f -- vwuz1=vwuc1 
    lda #<$4f
    sta.z sin_idx_y
    lda #>$4f
    sta.z sin_idx_y+1
    // [5] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
    // __start::@1
    // [6] call main
    // [38] phi from __start::@1 to main [phi:__start::@1->main]
    jsr main
    // __start::@return
    // [7] return 
    rts
}
  // irq_vsync
// VSYNC Interrupt Routine
irq_vsync: {
    .const vram_sprite_attr_bank = <VERA_SPRITE_ATTR>>$10
    .label __11 = $32
    .label __12 = $34
    .label i_x = $30
    .label i_y = $2e
    .label vram_sprite_pos = $37
    .label s = $36
    .label __13 = $32
    .label __14 = $34
    // interrupt(isr_rom_sys_cx16_entry) -- isr_rom_sys_cx16_entry 
    // if(++sin_idx_x==SINX_LEN)
    // [8] sin_idx_x = ++ sin_idx_x -- vwuz1=_inc_vwuz1 
    inc.z sin_idx_x
    bne !+
    inc.z sin_idx_x+1
  !:
    // [9] if(sin_idx_x!=SINX_LEN) goto irq_vsync::@1 -- vwuz1_neq_vbuc1_then_la1 
    lda.z sin_idx_x+1
    bne __b1
    lda.z sin_idx_x
    cmp #SINX_LEN
    bne __b1
    // irq_vsync::@3
    // sin_idx_x = 0
    // [10] sin_idx_x = 0 -- vwuz1=vbuc1 
    lda #<0
    sta.z sin_idx_x
    sta.z sin_idx_x+1
    // irq_vsync::@1
  __b1:
    // if(--sin_idx_y==0xffff)
    // [11] sin_idx_y = -- sin_idx_y -- vwuz1=_dec_vwuz1 
    lda.z sin_idx_y
    bne !+
    dec.z sin_idx_y+1
  !:
    dec.z sin_idx_y
    // [12] if(sin_idx_y!=$ffff) goto irq_vsync::@2 -- vwuz1_neq_vwuc1_then_la1 
    lda.z sin_idx_y+1
    cmp #>$ffff
    bne __b2
    lda.z sin_idx_y
    cmp #<$ffff
    bne __b2
    // irq_vsync::@4
    // sin_idx_y = SINY_LEN-1
    // [13] sin_idx_y = SINY_LEN-1 -- vwuz1=vbuc1 
    lda #<SINY_LEN-1
    sta.z sin_idx_y
    lda #>SINY_LEN-1
    sta.z sin_idx_y+1
    // irq_vsync::@2
  __b2:
    // unsigned int i_x = sin_idx_x
    // [14] irq_vsync::i_x#0 = sin_idx_x -- vwuz1=vwuz2 
    lda.z sin_idx_x
    sta.z i_x
    lda.z sin_idx_x+1
    sta.z i_x+1
    // unsigned int i_y = sin_idx_y
    // [15] irq_vsync::i_y#0 = sin_idx_y -- vwuz1=vwuz2 
    lda.z sin_idx_y
    sta.z i_y
    lda.z sin_idx_y+1
    sta.z i_y+1
    // [16] phi from irq_vsync::@2 to irq_vsync::@5 [phi:irq_vsync::@2->irq_vsync::@5]
    // [16] phi irq_vsync::vram_sprite_pos#2 = (char *)word0 VERA_SPRITE_ATTR+2 [phi:irq_vsync::@2->irq_vsync::@5#0] -- pbuz1=pbuc1 
    lda #<VERA_SPRITE_ATTR+2&$ffff
    sta.z vram_sprite_pos
    lda #>VERA_SPRITE_ATTR+2&$ffff
    sta.z vram_sprite_pos+1
    // [16] phi irq_vsync::i_y#3 = irq_vsync::i_y#0 [phi:irq_vsync::@2->irq_vsync::@5#1] -- register_copy 
    // [16] phi irq_vsync::i_x#3 = irq_vsync::i_x#0 [phi:irq_vsync::@2->irq_vsync::@5#2] -- register_copy 
    // [16] phi irq_vsync::s#2 = 0 [phi:irq_vsync::@2->irq_vsync::@5#3] -- vbuz1=vbuc1 
    lda #0
    sta.z s
    // irq_vsync::@5
  __b5:
    // for(char s=0;s<NUM_SPRITES;s++)
    // [17] if(irq_vsync::s#2<$20) goto irq_vsync::@6 -- vbuz1_lt_vbuc1_then_la1 
    lda.z s
    cmp #$20
    bcc __b6
    // irq_vsync::@7
    // *VERA_ISR = VERA_VSYNC
    // [18] *VERA_ISR = VERA_VSYNC -- _deref_pbuc1=vbuc2 
    // Reset the VSYNC interrupt
    lda #VERA_VSYNC
    sta VERA_ISR
    // irq_vsync::@return
    // }
    // [19] return 
    // interrupt(isr_rom_sys_cx16_exit) -- isr_rom_sys_cx16_exit 
    jmp (isr_vsync)
    // irq_vsync::@6
  __b6:
    // SPRITE_ATTR.X = SINX[i_x]
    // [20] irq_vsync::$11 = irq_vsync::i_x#3 << 1 -- vwuz1=vwuz2_rol_1 
    lda.z i_x
    asl
    sta.z __11
    lda.z i_x+1
    rol
    sta.z __11+1
    // [21] irq_vsync::$13 = SINX + irq_vsync::$11 -- pwuz1=pwuc1_plus_vwuz1 
    lda.z __13
    clc
    adc #<SINX
    sta.z __13
    lda.z __13+1
    adc #>SINX
    sta.z __13+1
    // [22] *((unsigned int *)&SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X) = *irq_vsync::$13 -- _deref_pwuc1=_deref_pwuz1 
    ldy #0
    lda (__13),y
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X
    iny
    lda (__13),y
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X+1
    // SPRITE_ATTR.Y = SINY[i_y]
    // [23] irq_vsync::$12 = irq_vsync::i_y#3 << 1 -- vwuz1=vwuz2_rol_1 
    lda.z i_y
    asl
    sta.z __12
    lda.z i_y+1
    rol
    sta.z __12+1
    // [24] irq_vsync::$14 = SINY + irq_vsync::$12 -- pwuz1=pwuc1_plus_vwuz1 
    lda.z __14
    clc
    adc #<SINY
    sta.z __14
    lda.z __14+1
    adc #>SINY
    sta.z __14+1
    // [25] *((unsigned int *)&SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y) = *irq_vsync::$14 -- _deref_pwuc1=_deref_pwuz1 
    ldy #0
    lda (__14),y
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y
    iny
    lda (__14),y
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y+1
    // memcpy_vram_ram((vram_bank_t)vram_sprite_attr_bank, (vram_offset_t)vram_sprite_pos, (ram_ptr_t)&SPRITE_ATTR+2, 4)
    // [26] memcpy_vram_ram::doffset_vram#3 = (unsigned int)irq_vsync::vram_sprite_pos#2 -- vwuz1=vwuz2 
    lda.z vram_sprite_pos
    sta.z memcpy_vram_ram.doffset_vram
    lda.z vram_sprite_pos+1
    sta.z memcpy_vram_ram.doffset_vram+1
    // [27] call memcpy_vram_ram
  // Copy sprite positions to VRAM (the 4 relevant bytes in VERA_SPRITE_ATTR)
    // [57] phi from irq_vsync::@6 to memcpy_vram_ram [phi:irq_vsync::@6->memcpy_vram_ram]
    // [57] phi memcpy_vram_ram::num#4 = 4 [phi:irq_vsync::@6->memcpy_vram_ram#0] -- vwuz1=vbuc1 
    lda #<4
    sta.z memcpy_vram_ram.num
    lda #>4
    sta.z memcpy_vram_ram.num+1
    // [57] phi memcpy_vram_ram::sptr_ram#4 = (char *)&SPRITE_ATTR+2 [phi:irq_vsync::@6->memcpy_vram_ram#1] -- pbuz1=pbuc1 
    lda #<SPRITE_ATTR+2
    sta.z memcpy_vram_ram.sptr_ram
    lda #>SPRITE_ATTR+2
    sta.z memcpy_vram_ram.sptr_ram+1
    // [57] phi memcpy_vram_ram::dbank_vram#4 = irq_vsync::vram_sprite_attr_bank [phi:irq_vsync::@6->memcpy_vram_ram#2] -- vbuz1=vbuc1 
    lda #vram_sprite_attr_bank
    sta.z memcpy_vram_ram.dbank_vram
    // [57] phi memcpy_vram_ram::doffset_vram#4 = memcpy_vram_ram::doffset_vram#3 [phi:irq_vsync::@6->memcpy_vram_ram#3] -- register_copy 
    jsr memcpy_vram_ram
    // irq_vsync::@12
    // vram_sprite_pos += sizeof(SPRITE_ATTR)
    // [28] irq_vsync::vram_sprite_pos#1 = irq_vsync::vram_sprite_pos#2 + SIZEOF_STRUCT_VERA_SPRITE -- pbuz1=pbuz1_plus_vbuc1 
    lda #SIZEOF_STRUCT_VERA_SPRITE
    clc
    adc.z vram_sprite_pos
    sta.z vram_sprite_pos
    bcc !+
    inc.z vram_sprite_pos+1
  !:
    // i_x += 25
    // [29] irq_vsync::i_x#1 = irq_vsync::i_x#3 + $19 -- vwuz1=vwuz1_plus_vbuc1 
    lda #$19
    clc
    adc.z i_x
    sta.z i_x
    bcc !+
    inc.z i_x+1
  !:
    // if(i_x>=SINX_LEN)
    // [30] if(irq_vsync::i_x#1<SINX_LEN) goto irq_vsync::@8 -- vwuz1_lt_vbuc1_then_la1 
    lda.z i_x+1
    bne !+
    lda.z i_x
    cmp #SINX_LEN
    bcc __b8
  !:
    // irq_vsync::@10
    // i_x -= SINX_LEN
    // [31] irq_vsync::i_x#2 = irq_vsync::i_x#1 - SINX_LEN -- vwuz1=vwuz1_minus_vbuc1 
    sec
    lda.z i_x
    sbc #SINX_LEN
    sta.z i_x
    lda.z i_x+1
    sbc #0
    sta.z i_x+1
    // [32] phi from irq_vsync::@10 irq_vsync::@12 to irq_vsync::@8 [phi:irq_vsync::@10/irq_vsync::@12->irq_vsync::@8]
    // [32] phi irq_vsync::i_x#7 = irq_vsync::i_x#2 [phi:irq_vsync::@10/irq_vsync::@12->irq_vsync::@8#0] -- register_copy 
    // irq_vsync::@8
  __b8:
    // i_y += 19
    // [33] irq_vsync::i_y#1 = irq_vsync::i_y#3 + $13 -- vwuz1=vwuz1_plus_vbuc1 
    lda #$13
    clc
    adc.z i_y
    sta.z i_y
    bcc !+
    inc.z i_y+1
  !:
    // if(i_y>=SINY_LEN)
    // [34] if(irq_vsync::i_y#1<SINY_LEN) goto irq_vsync::@9 -- vwuz1_lt_vbuc1_then_la1 
    lda.z i_y+1
    bne !+
    lda.z i_y
    cmp #SINY_LEN
    bcc __b9
  !:
    // irq_vsync::@11
    // i_y -= SINY_LEN
    // [35] irq_vsync::i_y#2 = irq_vsync::i_y#1 - SINY_LEN -- vwuz1=vwuz1_minus_vbuc1 
    sec
    lda.z i_y
    sbc #SINY_LEN
    sta.z i_y
    lda.z i_y+1
    sbc #0
    sta.z i_y+1
    // [36] phi from irq_vsync::@11 irq_vsync::@8 to irq_vsync::@9 [phi:irq_vsync::@11/irq_vsync::@8->irq_vsync::@9]
    // [36] phi irq_vsync::i_y#9 = irq_vsync::i_y#2 [phi:irq_vsync::@11/irq_vsync::@8->irq_vsync::@9#0] -- register_copy 
    // irq_vsync::@9
  __b9:
    // for(char s=0;s<NUM_SPRITES;s++)
    // [37] irq_vsync::s#1 = ++ irq_vsync::s#2 -- vbuz1=_inc_vbuz1 
    inc.z s
    // [16] phi from irq_vsync::@9 to irq_vsync::@5 [phi:irq_vsync::@9->irq_vsync::@5]
    // [16] phi irq_vsync::vram_sprite_pos#2 = irq_vsync::vram_sprite_pos#1 [phi:irq_vsync::@9->irq_vsync::@5#0] -- register_copy 
    // [16] phi irq_vsync::i_y#3 = irq_vsync::i_y#9 [phi:irq_vsync::@9->irq_vsync::@5#1] -- register_copy 
    // [16] phi irq_vsync::i_x#3 = irq_vsync::i_x#7 [phi:irq_vsync::@9->irq_vsync::@5#2] -- register_copy 
    // [16] phi irq_vsync::s#2 = irq_vsync::s#1 [phi:irq_vsync::@9->irq_vsync::@5#3] -- register_copy 
    jmp __b5
}
  // main
main: {
    // Copy 8* sprite attributes to VRAM    
    .label vram_sprite_attr = $2c
    .label s = $2b
    // memcpy_vram_ram((vram_bank_t)BYTE2(SPRITE_PIXELS_VRAM), (vram_offset_t)WORD0(SPRITE_PIXELS_VRAM), (ram_ptr_t)SPRITE_PIXELS, 64*64)
    // [39] call memcpy_vram_ram
  // Copy sprite data to VRAM
    // [57] phi from main to memcpy_vram_ram [phi:main->memcpy_vram_ram]
    // [57] phi memcpy_vram_ram::num#4 = (unsigned int)$40*$40 [phi:main->memcpy_vram_ram#0] -- vwuz1=vwuc1 
    lda #<$40*$40
    sta.z memcpy_vram_ram.num
    lda #>$40*$40
    sta.z memcpy_vram_ram.num+1
    // [57] phi memcpy_vram_ram::sptr_ram#4 = SPRITE_PIXELS [phi:main->memcpy_vram_ram#1] -- pbuz1=pbuc1 
    lda #<SPRITE_PIXELS
    sta.z memcpy_vram_ram.sptr_ram
    lda #>SPRITE_PIXELS
    sta.z memcpy_vram_ram.sptr_ram+1
    // [57] phi memcpy_vram_ram::dbank_vram#4 = 0 [phi:main->memcpy_vram_ram#2] -- vbuz1=vbuc1 
    lda #0
    sta.z memcpy_vram_ram.dbank_vram
    // [57] phi memcpy_vram_ram::doffset_vram#4 = word0 SPRITE_PIXELS_VRAM [phi:main->memcpy_vram_ram#3] -- vwuz1=vwuc1 
    lda #<SPRITE_PIXELS_VRAM&$ffff
    sta.z memcpy_vram_ram.doffset_vram
    lda #>SPRITE_PIXELS_VRAM&$ffff
    sta.z memcpy_vram_ram.doffset_vram+1
    jsr memcpy_vram_ram
    // [40] phi from main to main::@5 [phi:main->main::@5]
    // main::@5
    // memcpy_vram_ram((vram_bank_t)BYTE2(VERA_PALETTE), (vram_offset_t)WORD0(VERA_PALETTE), (ram_ptr_t)SPRITE_PIXELS+64*64, 0x200)
    // [41] call memcpy_vram_ram
  // Copy sprite palette to VRAM
    // [57] phi from main::@5 to memcpy_vram_ram [phi:main::@5->memcpy_vram_ram]
    // [57] phi memcpy_vram_ram::num#4 = $200 [phi:main::@5->memcpy_vram_ram#0] -- vwuz1=vwuc1 
    lda #<$200
    sta.z memcpy_vram_ram.num
    lda #>$200
    sta.z memcpy_vram_ram.num+1
    // [57] phi memcpy_vram_ram::sptr_ram#4 = SPRITE_PIXELS+(unsigned int)$40*$40 [phi:main::@5->memcpy_vram_ram#1] -- pbuz1=pbuc1 
    lda #<SPRITE_PIXELS+$40*$40
    sta.z memcpy_vram_ram.sptr_ram
    lda #>SPRITE_PIXELS+$40*$40
    sta.z memcpy_vram_ram.sptr_ram+1
    // [57] phi memcpy_vram_ram::dbank_vram#4 = byte2 VERA_PALETTE [phi:main::@5->memcpy_vram_ram#2] -- vbuz1=vbuc1 
    lda #<VERA_PALETTE>>$10
    sta.z memcpy_vram_ram.dbank_vram
    // [57] phi memcpy_vram_ram::doffset_vram#4 = word0 VERA_PALETTE [phi:main::@5->memcpy_vram_ram#3] -- vwuz1=vwuc1 
    lda #<VERA_PALETTE&$ffff
    sta.z memcpy_vram_ram.doffset_vram
    lda #>VERA_PALETTE&$ffff
    sta.z memcpy_vram_ram.doffset_vram+1
    jsr memcpy_vram_ram
    // [42] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
    // [42] phi main::vram_sprite_attr#2 = (char *)word0 VERA_SPRITE_ATTR [phi:main::@5->main::@1#0] -- pbuz1=pbuc1 
    lda #<VERA_SPRITE_ATTR&$ffff
    sta.z vram_sprite_attr
    lda #>VERA_SPRITE_ATTR&$ffff
    sta.z vram_sprite_attr+1
    // [42] phi main::s#2 = 0 [phi:main::@5->main::@1#1] -- vbuz1=vbuc1 
    lda #0
    sta.z s
    // main::@1
  __b1:
    // for(char s=0;s<NUM_SPRITES;s++)
    // [43] if(main::s#2<$20) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
    lda.z s
    cmp #$20
    bcc __b2
    // main::@3
    // *VERA_CTRL &= ~VERA_DCSEL
    // [44] *VERA_CTRL = *VERA_CTRL & ~VERA_DCSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    // Enable sprites
    lda #VERA_DCSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // *VERA_DC_VIDEO |= VERA_SPRITES_ENABLE
    // [45] *VERA_DC_VIDEO = *VERA_DC_VIDEO | VERA_SPRITES_ENABLE -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
    lda #VERA_SPRITES_ENABLE
    ora VERA_DC_VIDEO
    sta VERA_DC_VIDEO
    // main::SEI1
    // asm
    // asm { sei  }
    sei
    // main::@4
    // *KERNEL_IRQ = &irq_vsync
    // [47] *KERNEL_IRQ = &irq_vsync -- _deref_qprc1=pprc2 
    lda #<irq_vsync
    sta KERNEL_IRQ
    lda #>irq_vsync
    sta KERNEL_IRQ+1
    // *VERA_IEN = VERA_VSYNC
    // [48] *VERA_IEN = VERA_VSYNC -- _deref_pbuc1=vbuc2 
    lda #VERA_VSYNC
    sta VERA_IEN
    // main::CLI1
    // asm
    // asm { cli  }
    cli
    // main::@return
    // }
    // [50] return 
    rts
    // main::@2
  __b2:
    // SPRITE_ATTR.X += 10
    // [51] *((unsigned int *)&SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X) = *((unsigned int *)&SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X) + $a -- _deref_pwuc1=_deref_pwuc1_plus_vbuc2 
    lda #$a
    clc
    adc SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X
    bcc !+
    inc SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_X+1
  !:
    // SPRITE_ATTR.Y += 10
    // [52] *((unsigned int *)&SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y) = *((unsigned int *)&SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y) + $a -- _deref_pwuc1=_deref_pwuc1_plus_vbuc2 
    lda #$a
    clc
    adc SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y
    sta SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y
    bcc !+
    inc SPRITE_ATTR+OFFSET_STRUCT_VERA_SPRITE_Y+1
  !:
    // memcpy_vram_ram((vram_bank_t)(char)WORD1(VERA_SPRITE_ATTR), (vram_offset_t)vram_sprite_attr, (ram_ptr_t)&SPRITE_ATTR, sizeof(SPRITE_ATTR))
    // [53] memcpy_vram_ram::doffset_vram#2 = (unsigned int)main::vram_sprite_attr#2 -- vwuz1=vwuz2 
    lda.z vram_sprite_attr
    sta.z memcpy_vram_ram.doffset_vram
    lda.z vram_sprite_attr+1
    sta.z memcpy_vram_ram.doffset_vram+1
    // [54] call memcpy_vram_ram
    // [57] phi from main::@2 to memcpy_vram_ram [phi:main::@2->memcpy_vram_ram]
    // [57] phi memcpy_vram_ram::num#4 = SIZEOF_STRUCT_VERA_SPRITE [phi:main::@2->memcpy_vram_ram#0] -- vwuz1=vbuc1 
    lda #<SIZEOF_STRUCT_VERA_SPRITE
    sta.z memcpy_vram_ram.num
    lda #>SIZEOF_STRUCT_VERA_SPRITE
    sta.z memcpy_vram_ram.num+1
    // [57] phi memcpy_vram_ram::sptr_ram#4 = (char *)&SPRITE_ATTR [phi:main::@2->memcpy_vram_ram#1] -- pbuz1=pbuc1 
    lda #<SPRITE_ATTR
    sta.z memcpy_vram_ram.sptr_ram
    lda #>SPRITE_ATTR
    sta.z memcpy_vram_ram.sptr_ram+1
    // [57] phi memcpy_vram_ram::dbank_vram#4 = (char)word1 VERA_SPRITE_ATTR [phi:main::@2->memcpy_vram_ram#2] -- vbuz1=vbuc1 
    lda #VERA_SPRITE_ATTR>>$10
    sta.z memcpy_vram_ram.dbank_vram
    // [57] phi memcpy_vram_ram::doffset_vram#4 = memcpy_vram_ram::doffset_vram#2 [phi:main::@2->memcpy_vram_ram#3] -- register_copy 
    jsr memcpy_vram_ram
    // main::@6
    // vram_sprite_attr += sizeof(SPRITE_ATTR)
    // [55] main::vram_sprite_attr#1 = main::vram_sprite_attr#2 + SIZEOF_STRUCT_VERA_SPRITE -- pbuz1=pbuz1_plus_vbuc1 
    lda #SIZEOF_STRUCT_VERA_SPRITE
    clc
    adc.z vram_sprite_attr
    sta.z vram_sprite_attr
    bcc !+
    inc.z vram_sprite_attr+1
  !:
    // for(char s=0;s<NUM_SPRITES;s++)
    // [56] main::s#1 = ++ main::s#2 -- vbuz1=_inc_vbuz1 
    inc.z s
    // [42] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
    // [42] phi main::vram_sprite_attr#2 = main::vram_sprite_attr#1 [phi:main::@6->main::@1#0] -- register_copy 
    // [42] phi main::s#2 = main::s#1 [phi:main::@6->main::@1#1] -- register_copy 
    jmp __b1
}
  // memcpy_vram_ram
/**
 * @brief Copy block of memory from ram to vram.
 * Copies num bytes from the ram source pointer to the vram bank/offset.
 *
 * @param dbank_vram Destination vram bank.
 * @param doffset_vram The destination vram offset, 0x0000 till 0xFFFF)
 * @param sptr_ram Source pointer in ram.
 * @param num Amount of bytes to copy.
 */
// void memcpy_vram_ram(__zp($26) char dbank_vram, __zp($29) unsigned int doffset_vram, __zp($22) char *sptr_ram, __zp($24) unsigned int num)
memcpy_vram_ram: {
    .label __0 = $27
    .label __1 = $28
    .label __2 = $26
    .label end = $24
    .label s = $22
    .label doffset_vram = $29
    .label dbank_vram = $26
    .label sptr_ram = $22
    .label num = $24
    // *VERA_CTRL &= ~VERA_ADDRSEL
    // [58] *VERA_CTRL = *VERA_CTRL & ~VERA_ADDRSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
    lda #VERA_ADDRSEL^$ff
    and VERA_CTRL
    sta VERA_CTRL
    // BYTE0(doffset_vram)
    // [59] memcpy_vram_ram::$0 = byte0  memcpy_vram_ram::doffset_vram#4 -- vbuz1=_byte0_vwuz2 
    lda.z doffset_vram
    sta.z __0
    // *VERA_ADDRX_L = BYTE0(doffset_vram)
    // [60] *VERA_ADDRX_L = memcpy_vram_ram::$0 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_L
    // BYTE1(doffset_vram)
    // [61] memcpy_vram_ram::$1 = byte1  memcpy_vram_ram::doffset_vram#4 -- vbuz1=_byte1_vwuz2 
    lda.z doffset_vram+1
    sta.z __1
    // *VERA_ADDRX_M = BYTE1(doffset_vram)
    // [62] *VERA_ADDRX_M = memcpy_vram_ram::$1 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_M
    // dbank_vram | VERA_INC_1
    // [63] memcpy_vram_ram::$2 = memcpy_vram_ram::dbank_vram#4 | VERA_INC_1 -- vbuz1=vbuz1_bor_vbuc1 
    lda #VERA_INC_1
    ora.z __2
    sta.z __2
    // *VERA_ADDRX_H = dbank_vram | VERA_INC_1
    // [64] *VERA_ADDRX_H = memcpy_vram_ram::$2 -- _deref_pbuc1=vbuz1 
    sta VERA_ADDRX_H
    // unsigned char *end = (unsigned char *)sptr_ram + num
    // [65] memcpy_vram_ram::end#0 = memcpy_vram_ram::sptr_ram#4 + memcpy_vram_ram::num#4 -- pbuz1=pbuz2_plus_vwuz1 
    // Transfer the data
    clc
    lda.z end
    adc.z sptr_ram
    sta.z end
    lda.z end+1
    adc.z sptr_ram+1
    sta.z end+1
    // [66] phi from memcpy_vram_ram memcpy_vram_ram::@2 to memcpy_vram_ram::@1 [phi:memcpy_vram_ram/memcpy_vram_ram::@2->memcpy_vram_ram::@1]
    // [66] phi memcpy_vram_ram::s#2 = memcpy_vram_ram::sptr_ram#4 [phi:memcpy_vram_ram/memcpy_vram_ram::@2->memcpy_vram_ram::@1#0] -- register_copy 
    // memcpy_vram_ram::@1
  __b1:
    // for (char *s = sptr_ram; s != end; s++)
    // [67] if(memcpy_vram_ram::s#2!=memcpy_vram_ram::end#0) goto memcpy_vram_ram::@2 -- pbuz1_neq_pbuz2_then_la1 
    lda.z s+1
    cmp.z end+1
    bne __b2
    lda.z s
    cmp.z end
    bne __b2
    // memcpy_vram_ram::@return
    // }
    // [68] return 
    rts
    // memcpy_vram_ram::@2
  __b2:
    // *VERA_DATA0 = *s
    // [69] *VERA_DATA0 = *memcpy_vram_ram::s#2 -- _deref_pbuc1=_deref_pbuz1 
    ldy #0
    lda (s),y
    sta VERA_DATA0
    // for (char *s = sptr_ram; s != end; s++)
    // [70] memcpy_vram_ram::s#1 = ++ memcpy_vram_ram::s#2 -- pbuz1=_inc_pbuz1 
    inc.z s
    bne !+
    inc.z s+1
  !:
    jmp __b1
}
  // File Data
.segment Data
  // A 64*64 8bpp TUT sprite and palette
  .align $400
SPRITE_PIXELS:
.var pic = LoadPicture("tut.png")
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
            // Output pixel as palette index
            .byte idx
        }
    }
    .if(nxt_idx>256) .error "Image has too many colours "+nxt_idx
    // Output sprite palette (at offset 64*64 bytes)
    .for(var i=0;i<256;i++) {
        .var rgb = palList.get(i)
        .var red = floor(rgb / [256*256])
        .var green = floor(rgb/256) & 255
        .var blue = rgb & 255
        // bits 4-8: green, bits 0-3 blue
        .byte green&$f0  | blue/16
        // bits bits 0-3 red
        .byte red/16
    }

  .align $100
SINX:
.fillword 256, 288+288*sin(i*2*PI/SINX_LEN)

  .align $100
SINY:
.fillword 256, 208+208*sin(i*2*PI/SINY_LEN)

  // Sprite attributes: 8bpp, in front, 64x64, address SPRITE_PIXELS_VRAM
  SPRITE_ATTR: .word (SPRITE_PIXELS_VRAM/$20&$ffff)|$80, $140-$20, $f0-$20
  .byte $c, $f0
