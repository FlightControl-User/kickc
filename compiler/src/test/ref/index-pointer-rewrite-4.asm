  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// 8bit array with 8bit index
// Fibonacci calculation uses adjacent indices inside the loop
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *fibs = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta fibs
  // [1] *(fibs+1) = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta fibs+1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [3] if(main::i#2<$19-2) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19-2
  bcc __b2
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::$3 = fibs[main::i#2] + (fibs+1)[main::i#2] -- vbuaa=pbuc1_derefidx_vbuxx_plus_pbuc2_derefidx_vbuxx 
  lda fibs,x
  clc
  adc fibs+1,x
  // [6] (fibs+2)[main::i#2] = main::$3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta fibs+2,x
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [2] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  fibs: .fill $19, 0

