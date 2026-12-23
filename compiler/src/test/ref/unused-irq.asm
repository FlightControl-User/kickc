  // Commodore 64 PRG executable file
.file [name="unused-irq.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Unused interrupts pointing to each other but never used from main loop - should be optimized away
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label HARDWARE_IRQ = $fffe

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [4] *SCREEN = 'x' -- _deref_pbuc1=vbuc2 
  lda #'x'
  sta SCREEN
  // main::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // irq1
// Unused Interrupt Routine
// void irq1()
irq1: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [2] *HARDWARE_IRQ = &irq2 -- _deref_qprc1=pprc2 
  lda #<irq2
  sta HARDWARE_IRQ
  lda #>irq2
  sta HARDWARE_IRQ+1
  // irq1::@return
  // [3] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // code segment
.segment Code
  // irq2
// Unused Interrupt Routine
// void irq2()
irq2: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [0] *HARDWARE_IRQ = &irq1 -- _deref_qprc1=pprc2 
  lda #<irq1
  sta HARDWARE_IRQ
  lda #>irq1
  sta HARDWARE_IRQ+1
  // irq2::@return
  // [1] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // File Data Internal or Ignore

