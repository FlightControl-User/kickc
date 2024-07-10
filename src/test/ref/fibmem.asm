  // Commodore 64 PRG executable file
.file [name="fibmem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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
  // [2] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [3] main::$2 = fibs[main::i#2] + (fibs+1)[main::i#2] -- vbuaa=pbuc1_derefidx_vbuxx_plus_pbuc2_derefidx_vbuxx 
  lda fibs,x
  clc
  adc fibs+1,x
  // [4] (fibs+2)[main::i#2] = main::$2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta fibs+2,x
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1<$f) goto main::@1 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$f
  bcc __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  fibs: .fill $f, 0

