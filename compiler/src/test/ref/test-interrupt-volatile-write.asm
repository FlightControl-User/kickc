  // Commodore 64 PRG executable file
.file [name="test-interrupt-volatile-write.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests that volatile variables can be both read & written inside & outside interrupts
// Currently fails because the modification is optimized away
  // Global constants and variables

    // constants
  .label KERNEL_IRQ = $314
  .label BG_COLOR = $d020

    // variables

  .label col = 2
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
  // main::@1
__b1:
  // [12] if(col<$a+1) goto main::@1 -- vbuz1_lt_vbuc1_then_la1 
  lda.z col
  cmp #$a+1
  bcc __b1
  // main::@2
  // [13] col = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z col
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
  // asm { lda$dc0d  }
  lda $dc0d
  // [6] *BG_COLOR = col -- _deref_pbuc1=vbuz1 
  lda.z col
  sta BG_COLOR
  // [7] if(col!=0) goto irq::@1 -- vbuz1_neq_0_then_la1 
  lda.z col
  bne __b1
  // irq::@2
  // [8] col = col + 2 -- vbuz1=vbuz1_plus_2 
  clc
  adc #2
  sta.z col
  // irq::@return
  // [9] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
  // irq::@1
__b1:
  // [10] col = ++ col -- vbuz1=_inc_vbuz1 
  inc.z col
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
  // [1] col = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z col
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

