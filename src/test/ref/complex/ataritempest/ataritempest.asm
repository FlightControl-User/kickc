  .cpu _6502.file [name="ataritempest.bin", type="bin", segments="AtariTempest"]
.segmentdef AtariTempest [segments="Code, RomData, Vectors"]
.segmentdef Code [start=$9000, min=$9000, max=$Fff9]
.segmentdef RomData [startAfter="Code", min=$9000, max=$Fff9]
.segmentdef RamData [start=$200, min=$200, max=$7ff]
.segmentdef Vectors [start=$FFFA, min=$FFFA, max=$FFFF, fill]
.segment Code
init:
    // File Comments
// Atari Tempest ROM Development Template
// Each function of the kernal is a no-args function
// The functions are placed in the SYSCALLS table surrounded by JMP and NOP
  // Global constants and variables

    // constants
  .label BG_COLOR = $c01a

    // variables

    // code segment
.segment Code
  // entryPoint
// void entryPoint()
entryPoint: {

    // constants

    // variables

    // [5] phi from entryPoint to entryPoint::@1 [phi:entryPoint->entryPoint::@1]
  // [5] phi entryPoint::i#2 = 0 [phi:entryPoint->entryPoint::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi from entryPoint::@1 to entryPoint::@1 [phi:entryPoint::@1->entryPoint::@1]
  // [5] phi entryPoint::i#2 = entryPoint::i#1 [phi:entryPoint::@1->entryPoint::@1#0] -- register_copy 
  // entryPoint::@1
__b1:
  // [6] SCREEN[entryPoint::i#2] = MESSAGE[entryPoint::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MESSAGE,x
  sta SCREEN,x
  // [7] entryPoint::i#1 = ++ entryPoint::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(entryPoint::i#1!=$32) goto entryPoint::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$32
  bne __b1
  // entryPoint::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // nmiHandler
// void nmiHandler()
nmiHandler: {

    // constants

    // variables

    // interrupt(isr_hardware_clobber_entry) -- isr_hardware_all_entry 
  // [2] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // nmiHandler::@return
  // [3] return 
  // interrupt(isr_hardware_clobber_exit) -- isr_hardware_all_exit 
  rti
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore
.segment RomData
  MESSAGE: .text "hello world"
  .byte 0
.segment RamData
  SCREEN: .fill $32, 0
.segment Vectors
  VECTORS: .word nmiHandler, entryPoint

