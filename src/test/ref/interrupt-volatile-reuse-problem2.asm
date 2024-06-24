  // Commodore 64 PRG executable file
.file [name="interrupt-volatile-reuse-problem2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Illustrates problem where volatiles reuse ZP addresses of other variables
  // Global constants and variables

    // constants
  .label KERNEL_IRQ = $314
  .label IRQ_STATUS = $d019
  .label SCREEN = $400

    // variables

  .label col1 = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label y = 3
    // [10] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // [11] phi from main main::@5 to main::@1 [phi:main/main::@5->main::@1]
__b4:
  // [11] phi main::x#6 = 0 [phi:main/main::@5->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [12] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [12] phi main::y#4 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [12] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [12] phi main::y#4 = main::y#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [13] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [13] phi main::a#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [13] phi from main::@3 to main::@3 [phi:main::@3->main::@3]
  // [13] phi main::a#2 = main::a#1 [phi:main::@3->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [14] main::$0 = main::a#2 + main::y#4 -- vbuaa=vbuyy_plus_vbuz1 
  tya
  clc
  adc.z y
  // [15] SCREEN[main::x#6] = main::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [16] main::a#1 = ++ main::a#2 -- vbuyy=_inc_vbuyy 
  iny
  // [17] if(main::a#1!=$b) goto main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b3
  // main::@4
  // [18] main::y#1 = ++ main::y#4 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [19] if(main::y#1!=$b) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z y
  bne __b2
  // main::@5
  // [20] main::x#1 = ++ main::x#6 -- vbuxx=_inc_vbuxx 
  inx
  // [21] if(main::x#1!=$b) goto main::@6 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  jmp __b4
  // [22] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [11] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [11] phi main::x#6 = main::x#1 [phi:main::@6->main::@1#0] -- register_copy 
}

    // code segment
.segment Code
  // irq
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [5] *IRQ_STATUS = 1 -- _deref_pbuc1=vbuc2 
  // Acknowledge the IRQ
  lda #1
  sta IRQ_STATUS
  // asm { lda$dc0d  }
  lda $dc0d
  // [7] *(SCREEN+$28) = col1 -- _deref_pbuc1=vbuz1 
  lda.z col1
  sta SCREEN+$28
  // [8] col1 = ++ col1 -- vbuz1=_inc_vbuz1 
  inc.z col1
  // irq::@return
  // [9] return 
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
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

