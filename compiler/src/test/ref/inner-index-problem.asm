  // Commodore 64 PRG executable file
.file [name="inner-index-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates a problem with inner indexes into arrays where the elemt size>1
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<5) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$2 = main::i#2 << 1 -- vbuyy=vbuxx_rol_1 
  txa
  asl
  tay
  // [5] v[main::$2] = v[main::$2] + 5 -- pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_plus_vbuc2 
  clc
  lda v,y
  adc #5
  sta v,y
  lda v+1,y
  adc #0
  sta v+1,y
  // [6] x[main::$2] = x[main::$2] + v[main::$2] -- pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_plus_pwuc2_derefidx_vbuyy 
  clc
  lda x,y
  adc v,y
  sta x,y
  lda x+1,y
  adc v+1,y
  sta x+1,y
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  v: .fill 2*5, 0
.segment Data
  x: .fill 2*5, 0

