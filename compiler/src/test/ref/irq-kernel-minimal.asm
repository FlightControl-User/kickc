  // Commodore 64 PRG executable file
.file [name="irq-kernel-minimal.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A minimal working IRQ
  // Global constants and variables

    // constants
  /// The colors of the C64
  .label BLACK = 0
  .label WHITE = 1
  /// $D021 Background Color 0
  .label BG_COLOR = $d021
  /// The vector used when the KERNAL serves IRQ interrupts
  .label KERNEL_IRQ = $314

    // variables

    // code segment
.segment Code
  // main
// Setup the IRQ routine
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // [4] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // asm { cli  }
  cli
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // irq
// The Interrupt Handler
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_rom_sys_c64_entry) -- isr_rom_sys_c64_entry 
  // [0] *BG_COLOR = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta BG_COLOR
  // [1] *BG_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BG_COLOR
  // irq::@return
  // [2] return 
  // interrupt(isr_rom_sys_c64_exit) -- isr_rom_sys_c64_exit 
  jmp $ea31
}

    // File Data Internal or Ignore

