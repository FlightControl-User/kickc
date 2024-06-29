  // Commodore 64 PRG executable file
.file [name="irq-local-var-overlap-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem where local variables inside an IRQ are assigned the same zeropage as a variable outside the IRQ
  // Global constants and variables

    // constants
  .label IRQ_RASTER = 1
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
  .label KERNEL_IRQ = $314
  .label RASTER = $d012
  .label VICII_CONTROL1 = $d011
  .label IRQ_STATUS = $d019
  .label IRQ_ENABLE = $d01a
  .label BG_COLOR = $d020
  .label FGCOL = $d021
  .label CIA1_INTERRUPT = $dc0d

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 7
  .label j = 8
  .label k = 9
    // asm { sei  }
  sei
  // [18] *CIA1_INTERRUPT = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  // Disable CIA 1 Timer IRQ
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA1_INTERRUPT
  // [19] *VICII_CONTROL1 = *VICII_CONTROL1 & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  // Set raster line to $0fd
  lda #$7f
  and VICII_CONTROL1
  sta VICII_CONTROL1
  // [20] *RASTER = $fd -- _deref_pbuc1=vbuc2 
  lda #$fd
  sta RASTER
  // [21] *IRQ_ENABLE = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  // Enable Raster Interrupt
  lda #IRQ_RASTER
  sta IRQ_ENABLE
  // [22] *KERNEL_IRQ = &irq -- _deref_qprc1=pprc2 
  // Set the IRQ routine
  lda #<irq
  sta KERNEL_IRQ
  lda #>irq
  sta KERNEL_IRQ+1
  // asm { cli  }
  cli
  // [24] phi from main main::@5 to main::@1 [phi:main/main::@5->main::@1]
__b4:
  // [24] phi main::i#7 = 0 [phi:main/main::@5->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [25] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [25] phi main::j#4 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // [25] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [25] phi main::j#4 = main::j#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [26] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [26] phi main::k#2 = 0 [phi:main::@2->main::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z k
  // [26] phi from main::@6 to main::@3 [phi:main::@6->main::@3]
  // [26] phi main::k#2 = main::k#1 [phi:main::@6->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [27] main::$0 = main::i#7 + main::j#4 -- vbuaa=vbuz1_plus_vbuz2 
  lda.z i
  clc
  adc.z j
  // [28] main::$1 = main::$0 + main::k#2 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z k
  // [29] *FGCOL = main::$1 -- _deref_pbuc1=vbuaa 
  sta FGCOL
  // [30] call sub_main
  // [52] phi from main::@3 to sub_main [phi:main::@3->sub_main]
  jsr sub_main
  // main::@6
  // [31] main::k#1 = ++ main::k#2 -- vbuz1=_inc_vbuz1 
  inc.z k
  // [32] if(main::k#1!=$b) goto main::@3 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z k
  bne __b3
  // main::@4
  // [33] main::j#1 = ++ main::j#4 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [34] if(main::j#1!=$b) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z j
  bne __b2
  // main::@5
  // [35] main::i#1 = ++ main::i#7 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [36] if(main::i#1!=$b) goto main::@7 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z i
  bne __b1
  jmp __b4
  // [37] phi from main::@5 to main::@7 [phi:main::@5->main::@7]
  // main::@7
  // [24] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [24] phi main::i#7 = main::i#1 [phi:main::@7->main::@1#0] -- register_copy 
}

    // code segment
.segment Code
  // irq
// void irq()
irq: {

    // constants

    // variables

  .label i = 3
  .label j = 4
  .label k = 5
    // interrupt(isr_rom_min_c64_entry) -- isr_rom_min_c64_entry 
  // [0] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // [1] phi from irq to irq::@1 [phi:irq->irq::@1]
  // [1] phi irq::i#7 = 0 [phi:irq->irq::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi from irq::@5 to irq::@1 [phi:irq::@5->irq::@1]
  // [1] phi irq::i#7 = irq::i#1 [phi:irq::@5->irq::@1#0] -- register_copy 
  // irq::@1
__b1:
  // [2] phi from irq::@1 to irq::@2 [phi:irq::@1->irq::@2]
  // [2] phi irq::j#4 = 0 [phi:irq::@1->irq::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // [2] phi from irq::@4 to irq::@2 [phi:irq::@4->irq::@2]
  // [2] phi irq::j#4 = irq::j#1 [phi:irq::@4->irq::@2#0] -- register_copy 
  // irq::@2
__b2:
  // [3] phi from irq::@2 to irq::@3 [phi:irq::@2->irq::@3]
  // [3] phi irq::k#2 = 0 [phi:irq::@2->irq::@3#0] -- vbuz1=vbuc1 
  lda #0
  sta.z k
  // [3] phi from irq::@7 to irq::@3 [phi:irq::@7->irq::@3]
  // [3] phi irq::k#2 = irq::k#1 [phi:irq::@7->irq::@3#0] -- register_copy 
  // irq::@3
__b3:
  // [4] irq::$2 = irq::i#7 + irq::j#4 -- vbuaa=vbuz1_plus_vbuz2 
  lda.z i
  clc
  adc.z j
  // [5] irq::$3 = irq::$2 + irq::k#2 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z k
  // [6] *FGCOL = irq::$3 -- _deref_pbuc1=vbuaa 
  sta FGCOL
  // [7] call sub_irq
  // [38] phi from irq::@3 to sub_irq [phi:irq::@3->sub_irq]
  jsr sub_irq
  // irq::@7
  // [8] irq::k#1 = ++ irq::k#2 -- vbuz1=_inc_vbuz1 
  inc.z k
  // [9] if(irq::k#1!=$b) goto irq::@3 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z k
  bne __b3
  // irq::@4
  // [10] irq::j#1 = ++ irq::j#4 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [11] if(irq::j#1!=$b) goto irq::@2 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z j
  bne __b2
  // irq::@5
  // [12] irq::i#1 = ++ irq::i#7 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [13] if(irq::i#1!=$b) goto irq::@1 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z i
  bne __b1
  // irq::@6
  // [14] *IRQ_STATUS = IRQ_RASTER -- _deref_pbuc1=vbuc2 
  lda #IRQ_RASTER
  sta IRQ_STATUS
  // [15] *BG_COLOR = -- *BG_COLOR -- _deref_pbuc1=_dec__deref_pbuc1 
  dec BG_COLOR
  // irq::@return
  // [16] return 
  // interrupt(isr_rom_min_c64_exit) -- isr_rom_min_c64_exit 
  jmp $ea81
}

    // code segment
.segment Code
  // sub_main
// void sub_main()
sub_main: {

    // constants

    // variables

  .label i = 6
    // [53] phi from sub_main to sub_main::@1 [phi:sub_main->sub_main::@1]
  // [53] phi sub_main::i#6 = 0 [phi:sub_main->sub_main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [53] phi from sub_main::@5 to sub_main::@1 [phi:sub_main::@5->sub_main::@1]
  // [53] phi sub_main::i#6 = sub_main::i#1 [phi:sub_main::@5->sub_main::@1#0] -- register_copy 
  // sub_main::@1
__b1:
  // [54] phi from sub_main::@1 to sub_main::@2 [phi:sub_main::@1->sub_main::@2]
  // [54] phi sub_main::j#4 = 0 [phi:sub_main::@1->sub_main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [54] phi from sub_main::@4 to sub_main::@2 [phi:sub_main::@4->sub_main::@2]
  // [54] phi sub_main::j#4 = sub_main::j#1 [phi:sub_main::@4->sub_main::@2#0] -- register_copy 
  // sub_main::@2
__b2:
  // [55] phi from sub_main::@2 to sub_main::@3 [phi:sub_main::@2->sub_main::@3]
  // [55] phi sub_main::k#2 = 0 [phi:sub_main::@2->sub_main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [55] phi from sub_main::@3 to sub_main::@3 [phi:sub_main::@3->sub_main::@3]
  // [55] phi sub_main::k#2 = sub_main::k#1 [phi:sub_main::@3->sub_main::@3#0] -- register_copy 
  // sub_main::@3
__b3:
  // [56] sub_main::$0 = sub_main::i#6 + sub_main::j#4 -- vbuaa=vbuz1_plus_vbuxx 
  txa
  clc
  adc.z i
  // [57] sub_main::$1 = sub_main::$0 + sub_main::k#2 -- vbuaa=vbuaa_plus_vbuyy 
  sty.z $ff
  clc
  adc.z $ff
  // [58] *BG_COLOR = sub_main::$1 -- _deref_pbuc1=vbuaa 
  sta BG_COLOR
  // [59] sub_main::k#1 = ++ sub_main::k#2 -- vbuyy=_inc_vbuyy 
  iny
  // [60] if(sub_main::k#1!=$b) goto sub_main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b3
  // sub_main::@4
  // [61] sub_main::j#1 = ++ sub_main::j#4 -- vbuxx=_inc_vbuxx 
  inx
  // [62] if(sub_main::j#1!=$b) goto sub_main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b2
  // sub_main::@5
  // [63] sub_main::i#1 = ++ sub_main::i#6 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [64] if(sub_main::i#1!=$b) goto sub_main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z i
  bne __b1
  // sub_main::@return
  // [65] return 
  rts
}

    // code segment
.segment Code
  // sub_irq
// void sub_irq()
sub_irq: {

    // constants

    // variables

  .label i = 2
    // [39] phi from sub_irq to sub_irq::@1 [phi:sub_irq->sub_irq::@1]
  // [39] phi sub_irq::i#6 = 0 [phi:sub_irq->sub_irq::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [39] phi from sub_irq::@5 to sub_irq::@1 [phi:sub_irq::@5->sub_irq::@1]
  // [39] phi sub_irq::i#6 = sub_irq::i#1 [phi:sub_irq::@5->sub_irq::@1#0] -- register_copy 
  // sub_irq::@1
__b1:
  // [40] phi from sub_irq::@1 to sub_irq::@2 [phi:sub_irq::@1->sub_irq::@2]
  // [40] phi sub_irq::j#4 = 0 [phi:sub_irq::@1->sub_irq::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [40] phi from sub_irq::@4 to sub_irq::@2 [phi:sub_irq::@4->sub_irq::@2]
  // [40] phi sub_irq::j#4 = sub_irq::j#1 [phi:sub_irq::@4->sub_irq::@2#0] -- register_copy 
  // sub_irq::@2
__b2:
  // [41] phi from sub_irq::@2 to sub_irq::@3 [phi:sub_irq::@2->sub_irq::@3]
  // [41] phi sub_irq::k#2 = 0 [phi:sub_irq::@2->sub_irq::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [41] phi from sub_irq::@3 to sub_irq::@3 [phi:sub_irq::@3->sub_irq::@3]
  // [41] phi sub_irq::k#2 = sub_irq::k#1 [phi:sub_irq::@3->sub_irq::@3#0] -- register_copy 
  // sub_irq::@3
__b3:
  // [42] sub_irq::$0 = sub_irq::i#6 + sub_irq::j#4 -- vbuaa=vbuz1_plus_vbuxx 
  txa
  clc
  adc.z i
  // [43] sub_irq::$1 = sub_irq::$0 + sub_irq::k#2 -- vbuaa=vbuaa_plus_vbuyy 
  sty.z $ff
  clc
  adc.z $ff
  // [44] *BG_COLOR = sub_irq::$1 -- _deref_pbuc1=vbuaa 
  sta BG_COLOR
  // [45] sub_irq::k#1 = ++ sub_irq::k#2 -- vbuyy=_inc_vbuyy 
  iny
  // [46] if(sub_irq::k#1!=$b) goto sub_irq::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b3
  // sub_irq::@4
  // [47] sub_irq::j#1 = ++ sub_irq::j#4 -- vbuxx=_inc_vbuxx 
  inx
  // [48] if(sub_irq::j#1!=$b) goto sub_irq::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b2
  // sub_irq::@5
  // [49] sub_irq::i#1 = ++ sub_irq::i#6 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [50] if(sub_irq::i#1!=$b) goto sub_irq::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z i
  bne __b1
  // sub_irq::@return
  // [51] return 
  rts
}

    // File Data Internal or Ignore

