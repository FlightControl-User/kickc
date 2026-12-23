  .file [name="zpcode.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$0810]
.segmentdef Data [startAfter="Code"]
.segmentdef ZpCode [start=$80]
.segment Basic
:BasicUpstart(main)
.segment Code


    // File Comments
// Example showing how to use KickAsm segments to compile meant to be transfered to zeropage before execution.
// The linker-file defines the ZpCode segment to be on zeropage and does not include it directly in the PRG-file (by excluding it from the Program segment).
// Instead the compiled code is added as an array of chars in "normal" memory - and transferred to zeropage at the start of the program
  // Global constants and variables

    // constants
  .label RASTER = $d012
  .label BG_COLOR = $d020

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  // Transfer ZP-code to zeropage
  .label zpCode = zpLoop

    // variables

    // asm { sei  }
  sei
  // [7] phi from main to main::@1 [phi:main->main::@1]
  // [7] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [8] if(main::i#2<$14) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$14
  bcc __b2
  // main::@3
__b3:
  // [9] if(*RASTER!=$ff) goto main::@3 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b3
  // [10] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [11] call loop
// Call code in normal memory
  // [17] phi from main::@4 to loop [phi:main::@4->loop]
  jsr loop
  // [12] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [13] call zpLoop
// Call code on zeropage
  // [0] phi from main::@5 to zpLoop [phi:main::@5->zpLoop]
  jsr zpLoop
  // main::@6
  // [14] *BG_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta BG_COLOR
  jmp __b3
  // main::@2
__b2:
  // [15] main::zpCode[main::i#2] = zpCodeData[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda zpCodeData,x
  sta zpCode,x
  // [16] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [7] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // loop
// Code in "normal" memory
// void loop()
loop: {

    // constants

    // variables

    // [18] phi from loop to loop::@1 [phi:loop->loop::@1]
  // [18] phi loop::i#2 = 0 [phi:loop->loop::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [18] phi from loop::@1 to loop::@1 [phi:loop::@1->loop::@1]
  // [18] phi loop::i#2 = loop::i#1 [phi:loop::@1->loop::@1#0] -- register_copy 
  // loop::@1
__b1:
  // [19] *BG_COLOR = -- *BG_COLOR -- _deref_pbuc1=_dec__deref_pbuc1 
  dec BG_COLOR
  // [20] loop::i#1 = ++ loop::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [21] if(loop::i#1!=$65) goto loop::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // loop::@return
  // [22] return 
  rts
}

    // code segment
.segment ZpCode
  // zpLoop
// void zpLoop()
zpLoop: {

    // constants

    // variables

    // [1] phi from zpLoop to zpLoop::@1 [phi:zpLoop->zpLoop::@1]
  // [1] phi zpLoop::i#2 = 0 [phi:zpLoop->zpLoop::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from zpLoop::@1 to zpLoop::@1 [phi:zpLoop::@1->zpLoop::@1]
  // [1] phi zpLoop::i#2 = zpLoop::i#1 [phi:zpLoop::@1->zpLoop::@1#0] -- register_copy 
  // zpLoop::@1
__b1:
  // [2] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // [3] zpLoop::i#1 = ++ zpLoop::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(zpLoop::i#1!=$65) goto zpLoop::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // zpLoop::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
// Array containing the zeropage code to be transferred to zeropage before execution
zpCodeData:
.segmentout [segments="ZpCode"]


