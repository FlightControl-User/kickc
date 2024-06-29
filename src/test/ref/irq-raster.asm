  // Commodore 64 PRG executable file
.file [name="irq-raster.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A minimal working raster IRQ
  // Global constants and variables

    // constants
  .label IRQ_RASTER = 1
  .label WHITE = 1
  .label BLACK = 0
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
  // [5] *CIA1_INTERRUPT = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA1_INTERRUPT
  // [6] *VICII_CONTROL1 = *VICII_CONTROL1 | $80 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Set raster line to $100
  lda #$80
  ora VICII_CONTROL1
  sta VICII_CONTROL1
  // [7] *RASTER = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta RASTER
  // [8] *IRQ_ENABLE = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  lda #IRQ_RASTER
  sta IRQ_ENABLE
  // [9] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // asm { cli  }
  cli
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // irq
// Interrupt Routine
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [0] *BG_COLOR = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta BG_COLOR
  // [1] *BG_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BG_COLOR
  // [2] *IRQ_STATUS = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Acknowledge the IRQ
  lda #IRQ_RASTER
  sta IRQ_STATUS
  // irq::@return
  // [3] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // File Data Internal or Ignore

