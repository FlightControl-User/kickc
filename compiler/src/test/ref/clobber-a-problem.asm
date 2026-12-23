  // Commodore 64 PRG executable file
.file [name="clobber-a-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
  // Global constants and variables

    // constants
  .label DARK_GREY = $b
  .label BLACK = 0
  .label KERNEL_IRQ = $314
  .label BORDER_COLOR = $d020
  .label RASTER = $d012

    // variables

  .label irq_raster_next = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [15] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // main::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // irq
// void irq()
irq: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  sta rega+1
  stx regx+1
  // [5] *BORDER_COLOR = DARK_GREY -- _deref_pbuc1=vbuc2 
  lda #DARK_GREY
  sta BORDER_COLOR
  // [6] irq_raster_next = irq_raster_next + $15 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z irq_raster_next
  axs #-[$15]
  stx.z irq_raster_next
  // [7] irq::raster_next#0 = irq_raster_next -- vbuxx=vbuz1 
// Setup next interrupt
  // [8] irq::$0 = irq::raster_next#0 & 7 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #7
  // [9] if(irq::$0!=0) goto irq::@1 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b1
  // irq::@2
  // [10] irq::raster_next#1 = irq::raster_next#0 - 1 -- vbuxx=vbuxx_minus_1 
  dex
  // [11] phi from irq irq::@2 to irq::@1 [phi:irq/irq::@2->irq::@1]
  // [11] phi irq::raster_next#2 = irq::raster_next#0 [phi:irq/irq::@2->irq::@1#0] -- register_copy 
  // irq::@1
__b1:
  // [12] *RASTER = irq::raster_next#2 -- _deref_pbuc1=vbuxx 
  stx RASTER
  // [13] *BORDER_COLOR = BLACK -- _deref_pbuc1=vbuc2 
  lda #BLACK
  sta BORDER_COLOR
  // irq::@return
  // [14] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
rega:
  lda #0
regx:
  ldx #0
  rti
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] irq_raster_next = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z irq_raster_next
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

