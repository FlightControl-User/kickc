  // Commodore 64 PRG executable file
.file [name="irq-hyperscreen.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A raster IRQ that opens the top/bottom border.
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
  /// $D011 Control Register #1  Bit#3: RSEL Switch betweem 25 or 24 visible rows
  ///          RSEL|  Display window height   | First line  | Last line
  ///          ----+--------------------------+-------------+----------
  ///            0 | 24 text lines/192 pixels |   55 ($37)  | 246 ($f6)
  ///            1 | 25 text lines/200 pixels |   51 ($33)  | 250 ($fa)
  .label VICII_RSEL = 8
  /// VICII IRQ Status/Enable Raster
  // @see #IRQ_ENABLE #IRQ_STATUS
  ///  0 | RST| Reaching a certain raster line. The line is specified by writing
  ///    |    | to register 0xd012 and bit 7 of $d011 and internally stored by
  ///    |    | the VIC for the raster compare. The test for reaching the
  ///    |    | interrupt raster line is done in cycle 0 of every line (for line
  ///    |    | 0, in cycle 1).
  .label IRQ_RASTER = 1
  /// Mask for PROCESSOR_PORT_DDR which allows only memory configuration to be written
  .label PROCPORT_DDR_MEMORY_MASK = 7
  /// RAM in 0xA000, 0xE000 I/O in 0xD000
  .label PROCPORT_RAM_IO = 5
  .label WHITE = 1
  .label RED = 2
  .label OFFSET_STRUCT_MOS6526_CIA_INTERRUPT = $d
  .label OFFSET_STRUCT_MOS6569_VICII_CONTROL1 = $11
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE = $1a
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS = $19
  /// Processor port data direction register
  .label PROCPORT_DDR = 0
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// The CIA#1: keyboard matrix, joystick #1/#2
  .label CIA1 = $dc00
  /// The vector used when the HARDWARE serves IRQ interrupts
  .label HARDWARE_IRQ = $fffe
  .label GHOST_BYTE = $3fff

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [14] *GHOST_BYTE = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta GHOST_BYTE
  // asm { sei  }
  sei
  // [16] *((char *)CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT) = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA1+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT
  // [17] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Set raster line to 0xfa
  lda #$7f
  and VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  // [18] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) = $fa -- _deref_pbuc1=vbuc2 
  lda #$fa
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  // [19] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE) = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  lda #IRQ_RASTER
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_ENABLE
  // [20] *HARDWARE_IRQ = &irq_bottom_1 -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq_bottom_1
  sta HARDWARE_IRQ
  lda #>irq_bottom_1
  sta HARDWARE_IRQ+1
  // [21] *PROCPORT_DDR = PROCPORT_DDR_MEMORY_MASK -- _deref_pbuc1=vbuc2 
  // no kernal or BASIC rom visible
  lda #PROCPORT_DDR_MEMORY_MASK
  sta.z PROCPORT_DDR
  // [22] *PROCPORT = PROCPORT_RAM_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_IO
  sta.z PROCPORT
  // asm { cli  }
  cli
  // [24] phi from main main::@1 to main::@1 [phi:main/main::@1->main::@1]
  // main::@1
__b1:
  jmp __b1
}

    // code segment
.segment Code
  // irq_bottom_1
// Interrupt Routine 1
// void irq_bottom_1()
irq_bottom_1: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  sta rega+1
  // [7] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [8] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) & $ff^VICII_RSEL -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Set screen height to 24 lines - this is done after the border should have started drawing - so it wont start
  lda #$ff^VICII_RSEL
  and VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  // [9] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS) = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Acknowledge the IRQ
  lda #IRQ_RASTER
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS
  // [10] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) = $fd -- _deref_pbuc1=vbuc2 
  // Trigger IRQ 2 at line 0xfd
  lda #$fd
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  // [11] *HARDWARE_IRQ = &irq_bottom_2 -- _deref_qprc1=pprc2 
  lda #<irq_bottom_2
  sta HARDWARE_IRQ
  lda #>irq_bottom_2
  sta HARDWARE_IRQ+1
  // [12] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // irq_bottom_1::@return
  // [13] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
rega:
  lda #0
  rti
}

    // code segment
.segment Code
  // irq_bottom_2
// Interrupt Routine 2
// void irq_bottom_2()
irq_bottom_2: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  sta rega+1
  // [0] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = WHITE -- _deref_pbuc1=vbuc2 
  lda #WHITE
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [1] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) = *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1) | VICII_RSEL -- _deref_pbuc1=_deref_pbuc1_bor_vbuc2 
  // Set screen height back to 25 lines (preparing for the next screen)
  lda #VICII_RSEL
  ora VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL1
  // [2] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS) = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Acknowledge the IRQ
  lda #IRQ_RASTER
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_IRQ_STATUS
  // [3] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER) = $fa -- _deref_pbuc1=vbuc2 
  // Trigger IRQ 1 at line 0xfa
  lda #$fa
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  // [4] *HARDWARE_IRQ = &irq_bottom_1 -- _deref_qprc1=pprc2 
  lda #<irq_bottom_1
  sta HARDWARE_IRQ
  lda #>irq_bottom_1
  sta HARDWARE_IRQ+1
  // [5] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = RED -- _deref_pbuc1=vbuc2 
  lda #RED
  sta VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // irq_bottom_2::@return
  // [6] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
rega:
  lda #0
  rti
}

    // File Data Internal or Ignore

