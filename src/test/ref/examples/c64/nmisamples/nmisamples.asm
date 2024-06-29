  // Commodore 64 PRG executable file
.file [name="nmisamples.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// NMI Sample Player using the SID volume register
// Code by Scan of Desire (Richard-William Loerakker)
// Sample from ART OF NOISE: MOMENTS IN LOVE
  // Global constants and variables

    // constants
  /// Value that disables all CIA interrupts when stored to the CIA Interrupt registers
  .label CIA_INTERRUPT_CLEAR_ALL = $7f
  .label SAMPLE_SIZE = $6100
  .label OFFSET_STRUCT_MOS6526_CIA_INTERRUPT = $d
  .label OFFSET_STRUCT_MOS6526_CIA_TIMER_A = 4
  .label OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL = $e
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  .label OFFSET_STRUCT_MOS6581_SID_VOLUME_FILTER_MODE = $18
  /// The SID MOS 6581/8580
  .label SID = $d400
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  /// The CIA#2: Serial bus, RS-232, VIC memory bank
  .label CIA2 = $dd00
  /// CIA#2 Interrupt for reading in ASM
  .label CIA2_INTERRUPT = $dd0d
  /// The vector used when the KERNAL serves NMI interrupts
  .label KERNEL_NMI = $318

    // variables

  .label sample = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { lda#$ff sta$d406 sta$d40d sta$d414 lda#$49 sta$d404 sta$d40b sta$d412  }
  // Boosting 8580 Digis
  // See https://gist.github.com/munshkr/30f35e39905e63876ff7 (line 909)
  lda #$ff
  sta $d406
  sta $d40d
  sta $d414
  lda #$49
  sta $d404
  sta $d40b
  sta $d412
  // asm { sei  }
  sei
  // [25] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT) = CIA_INTERRUPT_CLEAR_ALL -- _deref_pbuc1=vbuc2 
  lda #CIA_INTERRUPT_CLEAR_ALL
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT
  // [26] *KERNEL_NMI = &nmi -- _deref_qprc1=pprc2 
  lda #<nmi
  sta KERNEL_NMI
  lda #>nmi
  sta KERNEL_NMI+1
  // [27] *((unsigned int *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A) = $88 -- _deref_pwuc1=vbuc2 
  lda #<$88
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A
  lda #>$88
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A+1
  // [28] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT) = $81 -- _deref_pbuc1=vbuc2 
  // speed
  lda #$81
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_INTERRUPT
  // [29] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL) = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_TIMER_A_CONTROL
  // asm { cli  }
  cli
  // main::@return
  // [31] return 
  rts
}

    // code segment
.segment Code
  // nmi
// void nmi()
nmi: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  sta rega+1
  sty regy+1
  // [16] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // asm { ldaCIA2_INTERRUPT  }
  lda CIA2_INTERRUPT
  // [18] nmi::$1 = *sample & $f -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #$f
  ldy #0
  and (sample),y
  // [19] *((char *)SID+OFFSET_STRUCT_MOS6581_SID_VOLUME_FILTER_MODE) = nmi::$1 -- _deref_pbuc1=vbuaa 
  sta SID+OFFSET_STRUCT_MOS6581_SID_VOLUME_FILTER_MODE
  // [20] *KERNEL_NMI = &nmi2 -- _deref_qprc1=pprc2 
  lda #<nmi2
  sta KERNEL_NMI
  lda #>nmi2
  sta KERNEL_NMI+1
  // [21] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = -- *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // nmi::@return
  // [22] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
rega:
  lda #0
regy:
  ldy #0
  rti
}

    // code segment
.segment Code
  // nmi2
// void nmi2()
nmi2: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  sta rega+1
  sty regy+1
  // [5] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // asm { ldaCIA2_INTERRUPT  }
  lda CIA2_INTERRUPT
  // [7] nmi2::$1 = *sample >> 4 -- vbuaa=_deref_pbuz1_ror_4 
  ldy #0
  lda (sample),y
  lsr
  lsr
  lsr
  lsr
  // [8] *((char *)SID+OFFSET_STRUCT_MOS6581_SID_VOLUME_FILTER_MODE) = nmi2::$1 -- _deref_pbuc1=vbuaa 
  sta SID+OFFSET_STRUCT_MOS6581_SID_VOLUME_FILTER_MODE
  // [9] sample = ++ sample -- pbuz1=_inc_pbuz1 
  inc.z sample
  bne !+
  inc.z sample+1
!:
  // [10] nmi2::$2 = byte1  sample -- vbuaa=_byte1_pbuz1 
  lda.z sample+1
  // [11] if(nmi2::$2!=byte1 SAMPLE+$6100) goto nmi2::@1 -- vbuaa_neq_vbuc1_then_la1 
  cmp #>SAMPLE+$6100
  bne __b1
  // nmi2::@2
  // [12] sample = SAMPLE -- pbuz1=pbuc1 
  lda #<SAMPLE
  sta.z sample
  lda #>SAMPLE
  sta.z sample+1
  // nmi2::@1
__b1:
  // [13] *KERNEL_NMI = &nmi -- _deref_qprc1=pprc2 
  lda #<nmi
  sta KERNEL_NMI
  lda #>nmi
  sta KERNEL_NMI+1
  // [14] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = -- *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // nmi2::@return
  // [15] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
rega:
  lda #0
regy:
  ldy #0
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
  // [1] sample = SAMPLE -- pbuz1=pbuc1 
  lda #<SAMPLE
  sta.z sample
  lda #>SAMPLE
  sta.z sample+1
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
SAMPLE:
.import binary "moments_sample.bin" 

