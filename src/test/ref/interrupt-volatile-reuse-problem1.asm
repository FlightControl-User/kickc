  // Commodore 64 PRG executable file
.file [name="interrupt-volatile-reuse-problem1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Illustrates problem where volatiles reuse the same ZP addresses for multiple overlapping volatiles
  // Global constants and variables

    // constants
  .label KERNEL_IRQ = $314
  .label SCREEN = $400

    // variables

  .label col1 = 2
  .label col2 = 3
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [11] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // main::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // irq
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [6] *(SCREEN+$28) = col1 -- _deref_pbuc1=vbuz1 
  lda.z col1
  sta SCREEN+$28
  // [7] col1 = ++ col1 -- vbuz1=_inc_vbuz1 
  inc.z col1
  // [8] *(SCREEN+$29) = col2 -- _deref_pbuc1=vbuz1 
  lda.z col2
  sta SCREEN+$29
  // [9] col2 = ++ col2 -- vbuz1=_inc_vbuz1 
  inc.z col2
  // irq::@return
  // [10] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] col1 = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z col1
  // [2] col2 = 8 -- vbuz1=vbuc1 
  lda #8
  sta.z col2
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

