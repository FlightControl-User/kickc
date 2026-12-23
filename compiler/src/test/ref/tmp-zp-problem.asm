  // Commodore 64 PRG executable file
.file [name="tmp-zp-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates a problem where temporary zp-variables are overwrites each other between different "threads"
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// The colors of the C64
  .label BLACK = 0
  .label WHITE = 1
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  /// $D021 Background Color 0
  .label BG_COLOR = $d021
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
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

    // main::SEI1
  // asm { sei  }
  sei
  // main::@7
  // [6] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // main::CLI1
  // asm { cli  }
  cli
  // [8] phi from main::@1 main::CLI1 to main::@1 [phi:main::@1/main::CLI1->main::@1]
__b4:
  // [8] phi main::i#2 = 0 [phi:main::@1/main::CLI1->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [9] if(main::i#2<$a) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b6
  jmp __b4
  // [10] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b6:
  // [10] phi main::j#2 = 0 [phi:main::@1->main::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@2
__b2:
  // [11] if(main::j#2<$a) goto main::@3 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$a
  bcc __b3
  // main::@4
  // [12] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [8] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [13] main::k#0 = main::i#2 + main::j#2 -- vbuaa=vbuxx_plus_vbuyy 
  // i and j are put into X/Y. The A=X+Y fragment uses $ff as temporary storage.
  txa
  sty.z $ff
  clc
  adc.z $ff
  // [14] if(main::k#0<$80+1) goto main::@5 -- vbuaa_lt_vbuc1_then_la1 
  cmp #$80+1
  bcc __b5
  // main::@6
  // [15] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // main::@5
__b5:
  // [16] main::j#1 = ++ main::j#2 -- vbuyy=_inc_vbuyy 
  iny
  // [10] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [10] phi main::j#2 = main::j#1 [phi:main::@5->main::@2#0] -- register_copy 
  jmp __b2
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
  // [1] *ptr = ++ *ptr -- _deref_pbum1=_inc__deref_pbum1 
  ldy ptr
  sty.z $fe
  ldy ptr+1
  sty.z $ff
  ldy #0
  lda ($fe),y
  clc
  adc #1
  sta ($fe),y
  // [2] *BG_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BG_COLOR
  // irq::@return
  // [3] return 
  // interrupt(isr_rom_sys_c64_exit) -- isr_rom_sys_c64_exit 
  jmp $ea31
}

    // File Data Internal or Ignore
.segment Data
  ptr: .word $ff00

