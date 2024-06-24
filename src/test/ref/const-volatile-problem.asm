  // Commodore 64 PRG executable file
.file [name="const-volatile-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Demonstrates problem where a pointer with constant value is never assigned - because it is only used in an IRQ
// PLEX_SCREEN_PTR1 is never assigned - while PLEX_SCREEN_PTR2 receives it's value.
// PLEX_SCREEN_PTR2 is saved by only being assigned once - thus is is identified as a constant.
// All assignments for PLEX_SCREEN_PTR1 are optimized away because it is only used in the IRQ.
// A potential fix is https://gitlab.com/camelot/kickc/-/issues/430
  // Global constants and variables

    // constants
  .label IRQ = $314
  .label PLEX_SCREEN_PTR2 = $500

    // variables

  .label idx = 2
  .label PLEX_SCREEN_PTR1 = 3
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [10] *IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta IRQ
  lda #>irq
  sta IRQ+1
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

    // interrupt(isr_rom_sys_c64_entry) -- isr_rom_sys_c64_entry 
  // [6] PLEX_SCREEN_PTR1#6[idx] = ++ PLEX_SCREEN_PTR1#6[idx] -- pbuz1_derefidx_vbuz2=_inc_pbuz1_derefidx_vbuz2 
  ldy.z idx
  clc
  lda (PLEX_SCREEN_PTR1),y
  adc #1
  sta (PLEX_SCREEN_PTR1),y
  // [7] PLEX_SCREEN_PTR2[idx] = ++ PLEX_SCREEN_PTR2[idx] -- pbuc1_derefidx_vbuz1=_inc_pbuc1_derefidx_vbuz1 
  ldx.z idx
  inc PLEX_SCREEN_PTR2,x
  // [8] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // irq::@return
  // [9] return 
  // interrupt(isr_rom_sys_c64_exit) -- isr_rom_sys_c64_exit 
  jmp $ea31
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

