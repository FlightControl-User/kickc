  // Commodore 64 PRG executable file
.file [name="irq-hardware-clobber.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A minimal working raster hardware IRQ with clobber-based register savings
  // Global constants and variables

    // constants
  .label IRQ_RASTER = 1
  .label WHITE = 1
  .label BLACK = 0
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
  // Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  // RAM in $A000, $E000 I/O in $D000
  .label PROCPORT_RAM_IO = $35
  .label HARDWARE_IRQ = $fffe
  .label RASTER = $d012
  .label VICII_CONTROL1 = $d011
  .label IRQ_STATUS = $d019
  .label IRQ_ENABLE = $d01a
  .label BG_COLOR = $d020
  .label FGCOL = $d021
  .label CIA1_INTERRUPT = $dc0d
  // Processor port data direction register
  .label PROCPORT_DDR = 0
  // Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1

    // variables

    // code segment
.segment Code
  // main
// RAM in $A000, $E000 CHAR ROM in $D000
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // [5] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // Disable kernal & basic
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z PROCPORT_DDR
  // [6] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_IO
  sta.z PROCPORT
  // [7] *CIA1_INTERRUPT = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA1_INTERRUPT
  // [8] *VICII_CONTROL1 = *VICII_CONTROL1 | $80 -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Set raster line to $100
  lda #$80
  ora VICII_CONTROL1
  sta VICII_CONTROL1
  // [9] *RASTER = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta RASTER
  // [10] *IRQ_ENABLE = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  lda #IRQ_RASTER
  sta IRQ_ENABLE
  // [11] *HARDWARE_IRQ = &irq -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq
  sta HARDWARE_IRQ
  lda #>irq
  sta HARDWARE_IRQ+1
  // asm { cli  }
  cli
  // main::@1
__b1:
  // [13] *FGCOL = ++ *FGCOL -- _deref_pbuc1=_inc__deref_pbuc1 
  inc FGCOL
  jmp __b1
}

    // code segment
.segment Code
  // irq
// Interrupt Routine
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  sta rega+1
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
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
rega:
  lda #0
  rti
}

    // File Data Internal or Ignore

