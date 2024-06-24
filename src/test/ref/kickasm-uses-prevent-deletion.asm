  // Commodore 64 PRG executable file
.file [name="kickasm-uses-prevent-deletion.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Ensure that an inline kickasm uses-clause is anough to prevent a function from being deleted
  // Global constants and variables

    // constants
  .label BLACK = 0
  .label WHITE = 1
  .label KERNEL_IRQ = $314
  .label BG_COLOR = $d021

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // kickasm( uses irq uses KERNEL_IRQ) {{ sei         lda #<irq;         sta KERNEL_IRQ         lda #>irq;         sta KERNEL_IRQ+1         cli      }}
  sei
        lda #<irq;
        sta KERNEL_IRQ
        lda #>irq;
        sta KERNEL_IRQ+1
        cli
    
  // main::@return
  // [4] return 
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

