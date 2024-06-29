  // Commodore 64 PRG executable file
.file [name="irq-volatile-bool-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem where a volatile bool modified at the end of an IRQ is not stored properly
// because it is assigned to the A register
  // Global constants and variables

    // constants
  .label IRQ_RASTER = 1
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
  .label KERNEL_IRQ = $314
  .label RASTER = $d012
  .label VICII_CONTROL1 = $d011
  .label IRQ_STATUS = $d019
  .label IRQ_ENABLE = $d01a
  .label BG_COLOR = $d020
  .label CIA1_INTERRUPT = $dc0d

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // [7] *CIA1_INTERRUPT = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA1_INTERRUPT
  // [8] *VICII_CONTROL1 = *VICII_CONTROL1 & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Set raster line to $0fd
  lda #$7f
  and VICII_CONTROL1
  sta VICII_CONTROL1
  // [9] *RASTER = $fd -- _deref_pbuc1=vbuc2 
  lda #$fd
  sta RASTER
  // [10] *IRQ_ENABLE = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  lda #IRQ_RASTER
  sta IRQ_ENABLE
  // [11] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // asm { cli  }
  cli
  // main::@1
__b1:
  // [13] if(*RASTER>=$14) goto main::@1 -- _deref_pbuc1_ge_vbuc2_then_la1 
  lda RASTER
  cmp #$14
  bcs __b1
  // [14] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  jmp __b1
}

    // code segment
.segment Code
  // irq
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [0] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // [1] *IRQ_STATUS = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  lda #IRQ_RASTER
  sta IRQ_STATUS
  // [2] if(*RASTER<$32+1) goto irq::@1 -- _deref_pbuc1_lt_vbuc2_then_la1 
  lda RASTER
  cmp #$32+1
  // [3] phi from irq to irq::@2 [phi:irq->irq::@2]
  // irq::@2
  // irq::@1
  // [4] *BG_COLOR = -- *BG_COLOR -- _deref_pbuc1=_dec__deref_pbuc1 
  dec BG_COLOR
  // irq::@return
  // [5] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // File Data Internal or Ignore

