  .cpu _65c02// Commander X16 PRG executable file
.file [name="cx16-rasterbars.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Example program for the Commander X16
// Displays raster bars in the border
  // Global constants and variables

    // constants
  .label VERA_DCSEL = 2
  .label VERA_LINE = 2
  .label isr_vsync = $314
  .label SIZEOF_CHAR = 1
  /// $0314	(RAM) IRQ vector - The vector used when the KERNAL serves IRQ interrupts
  .label KERNEL_IRQ = $314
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
  /// $9F28	IRQLINE_L	IRQ line (7:0)
  /// IRQ_LINE specifies at which line the LINE interrupt will be generated.
  /// Note that bit 8 of this value is present in the IEN register.
  /// For interlaced modes the interrupt will be generated each field and the bit 0 of IRQ_LINE is ignored.
  .label VERA_IRQLINE_L = $9f28
  /// $9F2C	DC_BORDER (DCSEL=0)	Border Color
  .label VERA_DC_BORDER = $9f2c
  /// $9F29	DC_HSTART (DCSEL=1)	Active Display H-Start (9:2)
  .label VERA_DC_HSTART = $9f29
  /// $9F2A	DC_HSTOP (DCSEL=1)	Active Display H-Stop (9:2)
  .label VERA_DC_HSTOP = $9f2a
  /// $9F2B	DC_VSTART (DCSEL=1)	Active Display V-Start (8:1)
  .label VERA_DC_VSTART = $9f2b
  /// $9F2C	DC_VSTOP (DCSEL=1)	Active Display V-Stop (8:1)
  .label VERA_DC_VSTOP = $9f2c

    // variables

  .label cnt = $22
  .label hstart = $23
  .label hstop = $24
  .label sin_idx = $25
  .label vstart = $26
  .label vstop = $27
    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, char c, unsigned int num)
memset: {

    // constants
  .const num = $e6*SIZEOF_CHAR
  .const c = 0
  .label str = BARS
  .label end = str+num

    // variables

  .label dst = $28
    // [59] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [59] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [60] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [61] return 
  rts
  // memset::@2
__b2:
  // [62] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuc1 
  lda #c
  ldy #0
  sta (dst),y
  // [63] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [59] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [59] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::SEI1
  // asm { sei  }
  sei
  // main::@2
  // [53] *KERNEL_IRQ = &irq_line -- _deref_qprc1=pprc2 
  lda #<irq_line
  sta KERNEL_IRQ
  lda #>irq_line
  sta KERNEL_IRQ+1
  // [54] *VERA_IEN = VERA_LINE -- _deref_pbuc1=vbuc2 
  lda #VERA_LINE
  sta VERA_IEN
  // [55] *VERA_IRQLINE_L = 5 -- _deref_pbuc1=vbuc2 
  lda #5
  sta VERA_IRQLINE_L
  // main::CLI1
  // asm { cli  }
  cli
  // [57] phi from main::@1 main::CLI1 to main::@1 [phi:main::@1/main::CLI1->main::@1]
  // main::@1
__b1:
  jmp __b1
}

    // code segment
.segment Code
  // irq_line
// LINE Interrupt Routine
// void irq_line()
irq_line: {

    // constants

    // variables

  .label bar = $28
  .label idx = $2a
    // interrupt(isr_rom_min_cx16_entry) -- isr_rom_min_cx16_entry 
  // [10] *VERA_CTRL = *VERA_CTRL | VERA_DCSEL -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Update the border
  lda #VERA_DCSEL
  ora VERA_CTRL
  sta VERA_CTRL
  // [11] *VERA_DC_HSTART = hstart -- _deref_pbuc1=vbuz1 
  lda.z hstart
  sta VERA_DC_HSTART
  // [12] *VERA_DC_HSTOP = hstop -- _deref_pbuc1=vbuz1 
  lda.z hstop
  sta VERA_DC_HSTOP
  // [13] *VERA_DC_VSTART = vstart -- _deref_pbuc1=vbuz1 
  lda.z vstart
  sta VERA_DC_VSTART
  // [14] *VERA_DC_VSTOP = vstop -- _deref_pbuc1=vbuz1 
  lda.z vstop
  sta VERA_DC_VSTOP
  // [15] *VERA_CTRL = *VERA_CTRL & ~VERA_DCSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Show color raster bars in the border
  lda #VERA_DCSEL^$ff
  and VERA_CTRL
  sta VERA_CTRL
  // [16] phi from irq_line to irq_line::@2 [phi:irq_line->irq_line::@2]
  // [16] phi irq_line::l#2 = 0 [phi:irq_line->irq_line::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // irq_line::@2
__b2:
  // [17] if(irq_line::l#2!=$e6) goto irq_line::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$e6
  bne __b3
  // irq_line::@4
  // [18] cnt = -- cnt -- vbuz1=_dec_vbuz1 
  dec.z cnt
  // [19] if(cnt!=0) goto irq_line::@1 -- vbuz1_neq_0_then_la1 
  lda.z cnt
  bne __b1
  // irq_line::@11
  // [20] cnt = 2 -- vbuz1=vbuc1 
  lda #2
  sta.z cnt
  // [21] if(hstart>=(char)$140/4+1) goto irq_line::@1 -- vbuz1_ge_vbuc1_then_la1 
  lda.z hstart
  cmp #$140/4+1
  bcs __b1
  // irq_line::@12
  // [22] hstart = ++ hstart -- vbuz1=_inc_vbuz1 
  inc.z hstart
  // [23] hstop = -- hstop -- vbuz1=_dec_vbuz1 
  dec.z hstop
  // [24] vstart = ++ vstart -- vbuz1=_inc_vbuz1 
  inc.z vstart
  // [25] vstop = -- vstop -- vbuz1=_dec_vbuz1 
  dec.z vstop
  // [26] phi from irq_line::@11 irq_line::@12 irq_line::@4 to irq_line::@1 [phi:irq_line::@11/irq_line::@12/irq_line::@4->irq_line::@1]
  // irq_line::@1
__b1:
  // [27] call memset
// Animate the bars
  // [58] phi from irq_line::@1 to memset [phi:irq_line::@1->memset]
  jsr memset
  // irq_line::@19
  // [28] irq_line::idx#0 = sin_idx -- vbuz1=vbuz2 
  lda.z sin_idx
  sta.z idx
  // [29] sin_idx = -- sin_idx -- vbuz1=_dec_vbuz1 
  dec.z sin_idx
  // [30] phi from irq_line::@19 to irq_line::@13 [phi:irq_line::@19->irq_line::@13]
  // [30] phi irq_line::idx#2 = irq_line::idx#0 [phi:irq_line::@19->irq_line::@13#0] -- register_copy 
  // [30] phi irq_line::b#2 = 0 [phi:irq_line::@19->irq_line::@13#1] -- vbuxx=vbuc1 
  ldx #0
  // irq_line::@13
__b13:
  // [31] if(irq_line::b#2<8) goto irq_line::@14 -- vbuxx_lt_vbuc1_then_la1 
  cpx #8
  bcc __b14
  // irq_line::@15
  // [32] *VERA_ISR = VERA_LINE -- _deref_pbuc1=vbuc2 
  // Reset the LINE interrupt
  lda #VERA_LINE
  sta VERA_ISR
  // irq_line::@return
  // [33] return 
  // interrupt(isr_rom_min_cx16_exit) -- isr_rom_min_cx16_exit 
  jmp $e049
  // irq_line::@14
__b14:
  // [34] irq_line::bar#0 = BARS + SIN[irq_line::idx#2] -- pbuz1=pbuc1_plus_pbuc2_derefidx_vbuz2 
  ldy.z idx
  lda SIN,y
  clc
  adc #<BARS
  sta.z bar
  lda #>BARS
  adc #0
  sta.z bar+1
  // [35] phi from irq_line::@14 to irq_line::@16 [phi:irq_line::@14->irq_line::@16]
  // [35] phi irq_line::i2#2 = 0 [phi:irq_line::@14->irq_line::@16#0] -- vbuyy=vbuc1 
  ldy #0
  // irq_line::@16
__b16:
  // [36] if(irq_line::i2#2<$20*SIZEOF_CHAR) goto irq_line::@17 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$20*SIZEOF_CHAR
  bcc __b17
  // irq_line::@18
  // [37] irq_line::idx#1 = irq_line::idx#2 + $d -- vbuz1=vbuz1_plus_vbuc1 
  lda #$d
  clc
  adc.z idx
  sta.z idx
  // [38] irq_line::b#1 = ++ irq_line::b#2 -- vbuxx=_inc_vbuxx 
  inx
  // [30] phi from irq_line::@18 to irq_line::@13 [phi:irq_line::@18->irq_line::@13]
  // [30] phi irq_line::idx#2 = irq_line::idx#1 [phi:irq_line::@18->irq_line::@13#0] -- register_copy 
  // [30] phi irq_line::b#2 = irq_line::b#1 [phi:irq_line::@18->irq_line::@13#1] -- register_copy 
  jmp __b13
  // irq_line::@17
__b17:
  // [39] irq_line::bar#0[irq_line::i2#2] = BAR[irq_line::i2#2] -- pbuz1_derefidx_vbuyy=pbuc1_derefidx_vbuyy 
  lda BAR,y
  sta (bar),y
  // [40] irq_line::i2#1 = ++ irq_line::i2#2 -- vbuyy=_inc_vbuyy 
  iny
  // [35] phi from irq_line::@17 to irq_line::@16 [phi:irq_line::@17->irq_line::@16]
  // [35] phi irq_line::i2#2 = irq_line::i2#1 [phi:irq_line::@17->irq_line::@16#0] -- register_copy 
  jmp __b16
  // irq_line::@3
__b3:
  // [41] *VERA_DC_BORDER = BARS[irq_line::l#2] -- _deref_pbuc1=pbuc2_derefidx_vbuxx 
  lda BARS,x
  sta VERA_DC_BORDER
  // [42] phi from irq_line::@3 to irq_line::@5 [phi:irq_line::@3->irq_line::@5]
  // [42] phi irq_line::i#2 = 0 [phi:irq_line::@3->irq_line::@5#0] -- vbuaa=vbuc1 
  lda #0
  // irq_line::@5
__b5:
  // [43] if(irq_line::i#2<$18) goto irq_line::@6 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$18
  bcc __b6
  // irq_line::@7
  // [44] *VERA_DC_BORDER = 0 -- _deref_pbuc1=vbuc2 
  // Wait exactly long enough to go to the next raster line
  lda #0
  sta VERA_DC_BORDER
  // [45] phi from irq_line::@7 to irq_line::@8 [phi:irq_line::@7->irq_line::@8]
  // [45] phi irq_line::i1#2 = 0 [phi:irq_line::@7->irq_line::@8#0] -- vbuaa=vbuc1 
  // irq_line::@8
__b8:
  // [46] if(irq_line::i1#2<$17) goto irq_line::@9 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$17
  bcc __b9
  // irq_line::@10
  // asm { nop nop  }
  // Wait exactly long enough to go to the next raster line
  nop
  nop
  // [48] irq_line::l#1 = ++ irq_line::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [16] phi from irq_line::@10 to irq_line::@2 [phi:irq_line::@10->irq_line::@2]
  // [16] phi irq_line::l#2 = irq_line::l#1 [phi:irq_line::@10->irq_line::@2#0] -- register_copy 
  jmp __b2
  // irq_line::@9
__b9:
  // [49] irq_line::i1#1 = ++ irq_line::i1#2 -- vbuaa=_inc_vbuaa 
  inc
  // [45] phi from irq_line::@9 to irq_line::@8 [phi:irq_line::@9->irq_line::@8]
  // [45] phi irq_line::i1#2 = irq_line::i1#1 [phi:irq_line::@9->irq_line::@8#0] -- register_copy 
  jmp __b8
  // irq_line::@6
__b6:
  // [50] irq_line::i#1 = ++ irq_line::i#2 -- vbuaa=_inc_vbuaa 
  inc
  // [42] phi from irq_line::@6 to irq_line::@5 [phi:irq_line::@6->irq_line::@5]
  // [42] phi irq_line::i#2 = irq_line::i#1 [phi:irq_line::@6->irq_line::@5#0] -- register_copy 
  jmp __b5
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] hstart = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z hstart
  // [2] hstop = (char)$280/4 -- vbuz1=vbuc1 
  lda #$280/4
  sta.z hstop
  // [3] vstart = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z vstart
  // [4] vstop = (char)$1e0/2 -- vbuz1=vbuc1 
  lda #$1e0/2
  sta.z vstop
  // [5] cnt = 2 -- vbuz1=vbuc1 
  lda #2
  sta.z cnt
  // [6] sin_idx = $64 -- vbuz1=vbuc1 
  lda #$64
  sta.z sin_idx
  // [7] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [8] call main
  // [51] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  .align $100
SIN:
.fill 256, 99+99*sin(i*2*PI/256)

.segment Data
  .align $100
  BARS: .fill $e6, 0
.segment Data
  .align $100
  BAR: .byte $10, $11, $12, $13, $14, $15, $16, $17, $18, $19, $1a, $1b, $1c, $1d, $1e, $1f, $1f, $1e, $1d, $1c, $1b, $1a, $19, $18, $17, $16, $15, $14, $13, $12, $11, $10

