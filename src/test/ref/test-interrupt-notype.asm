  // Commodore 64 PRG executable file
.file [name="test-interrupt-notype.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label KERNEL_IRQ = $314
  .label BG_COLOR = $d020
  .label FGCOL = $d021

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [3] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // main::@1
__b1:
  // [4] *FGCOL = ++ *FGCOL -- _deref_pbuc1=_inc__deref_pbuc1 
  inc FGCOL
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
  // asm { lda$dc0d  }
  lda $dc0d
  // irq::@return
  // [2] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // File Data Internal or Ignore

