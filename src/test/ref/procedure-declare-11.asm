  // Commodore 64 PRG executable file
.file [name="procedure-declare-11.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Pointer to pointer to procedure without typedef (uses a very complex cast)
  // Global constants and variables

    // constants
  // Define const pointer to pointer to no-arg-noreturn procedure
  .label IRQ = $314
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // irq
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [2] *SCREEN = ++ *SCREEN -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN
  // irq::@return
  // [3] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta IRQ
  lda #>irq
  sta IRQ+1
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

