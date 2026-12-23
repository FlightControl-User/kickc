  // Commodore 64 PRG executable file
.file [name="irq-idx-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test interrupt routine using a variable between calls (irq_idx)
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// Value that disables all CIA interrupts when stored to the CIA Interrupt registers
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
  /// VICII IRQ Status/Enable Raster
  // @see #IRQ_ENABLE #IRQ_STATUS
  ///  0 | RST| Reaching a certain raster line. The line is specified by writing
  ///    |    | to register 0xd012 and bit 7 of $d011 and internally stored by
  ///    |    | the VIC for the raster compare. The test for reaching the
  ///    |    | interrupt raster line is done in cycle 0 of every line (for line
  ///    |    | 0, in cycle 1).
  .label IRQ_RASTER = 1
  .label VICII_SIZE = $30
  .label IRQ_CHANGE_NEXT = $7f
  .label OFFSET_STRUCT_MOS6526_CIA_INTERRUPT = $d
  /// $D012 RASTER Raster counter
  .label RASTER = $d012
  /// $D011 Control Register #1
  /// - Bit#0-#2: YSCROLL Screen Soft Scroll Vertical
  /// - Bit#3: RSEL Switch betweem 25 or 24 visible rows
  ///          RSEL|  Display window height   | First line  | Last line
  ///          ----+--------------------------+-------------+----------
  ///            0 | 24 text lines/192 pixels |   55 ($37)  | 246 ($f6)
  ///            1 | 25 text lines/200 pixels |   51 ($33)  | 250 ($fa)
  /// - Bit#4: DEN Switch VIC-II output on/off
  /// - Bit#5: BMM Turn Bitmap Mode on/off
  /// - Bit#6: ECM Turn Extended Color Mode on/off
  /// - Bit#7: RST8 9th Bit for $D012 Rasterline counter
  /// Initial Value: %10011011
  .label VICII_CONTROL1 = $d011
  /// VIC II IRQ Status Register
  .label IRQ_STATUS = $d019
  /// VIC II IRQ Enable Register
  .label IRQ_ENABLE = $d01a
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00
  /// The vector used when the KERNAL serves IRQ interrupts
  .label KERNEL_IRQ = $314
  .label SCREEN = $400
  .label VICII_BASE = $d000

    // variables

  .label irq_idx = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // [19] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT) = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT
  // [20] *VICII_CONTROL1 = *VICII_CONTROL1 & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Set raster line to $60
  lda #$7f
  and VICII_CONTROL1
  sta VICII_CONTROL1
  // [21] *RASTER = $60 -- _deref_pbuc1=vbuc2 
  lda #$60
  sta RASTER
  // [22] *IRQ_ENABLE = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  lda #IRQ_RASTER
  sta IRQ_ENABLE
  // [23] *IRQ_STATUS = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Acknowledge any IRQ
  sta IRQ_STATUS
  // [24] *KERNEL_IRQ = &table_driven_irq -- _deref_qprc1=pprc2 
  // Setup the table driven IRQ routine
  lda #<table_driven_irq
  sta KERNEL_IRQ
  lda #>table_driven_irq
  sta KERNEL_IRQ+1
  // asm { cli  }
  cli
  // main::@return
  // [26] return 
  rts
}

    // code segment
.segment Code
  // table_driven_irq
// void table_driven_irq()
table_driven_irq: {

    // constants

    // variables

    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // table_driven_irq::@1
__b1:
  // [6] table_driven_irq::idx#0 = IRQ_CHANGE_IDX[irq_idx] -- vbuaa=pbuc1_derefidx_vbuz1 
  ldy.z irq_idx
  lda IRQ_CHANGE_IDX,y
  // [7] table_driven_irq::val#0 = IRQ_CHANGE_VAL[irq_idx] -- vbuxx=pbuc1_derefidx_vbuz1 
  ldx IRQ_CHANGE_VAL,y
  // [8] irq_idx = ++ irq_idx -- vbuz1=_inc_vbuz1 
  inc.z irq_idx
  // [9] if(table_driven_irq::idx#0<VICII_SIZE) goto table_driven_irq::@2 -- vbuaa_lt_vbuc1_then_la1 
  cmp #VICII_SIZE
  bcc __b2
  // table_driven_irq::@4
  // [10] if(table_driven_irq::idx#0<VICII_SIZE+8) goto table_driven_irq::@3 -- vbuaa_lt_vbuc1_then_la1 
  cmp #VICII_SIZE+8
  bcc __b3
  // table_driven_irq::@5
  // [11] *IRQ_STATUS = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  lda #IRQ_RASTER
  sta IRQ_STATUS
  // [12] *RASTER = table_driven_irq::val#0 -- _deref_pbuc1=vbuxx 
  stx RASTER
  // [13] if(table_driven_irq::val#0>=*RASTER) goto table_driven_irq::@return -- vbuxx_ge__deref_pbuc1_then_la1 
  cpx RASTER
  bcc !__ea81+
  jmp $ea81
!__ea81:
  // table_driven_irq::@6
  // [14] irq_idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z irq_idx
  // table_driven_irq::@return
  // [15] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
  // table_driven_irq::@3
__b3:
  // [16] (SCREEN+-VICII_SIZE+$3f8)[table_driven_irq::idx#0] = table_driven_irq::val#0 -- pbuc1_derefidx_vbuaa=vbuxx 
  tay
  txa
  sta SCREEN+-VICII_SIZE+$3f8,y
  jmp __b1
  // table_driven_irq::@2
__b2:
  // [17] VICII_BASE[table_driven_irq::idx#0] = table_driven_irq::val#0 -- pbuc1_derefidx_vbuaa=vbuxx 
  tay
  txa
  sta VICII_BASE,y
  jmp __b1
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] irq_idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z irq_idx
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  IRQ_CHANGE_IDX: .byte $20, $21, IRQ_CHANGE_NEXT, $20, $21, IRQ_CHANGE_NEXT, $20, $21, IRQ_CHANGE_NEXT, $20, $21, IRQ_CHANGE_NEXT
.segment Data
  IRQ_CHANGE_VAL: .byte $b, $b, $63, 0, 0, $80, 7, 7, $83, 0, 0, $60

