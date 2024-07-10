  // Commodore 64 PRG executable file
.file [name="typeinference-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// java.lang.NullPointerException during Pass2TypeInference.java
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// Initialize the mulf_sqr multiplication tables with f(x)=int(x*x/2) and g(x) = f(1-x) 
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = $ff - main::i#2 -- vbuxx=vbuc1_minus_vbuyy 
  tya
  eor #$ff
  tax
  axs #-$ff-1
  // [3] table[main::$0] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #0
  sta table,x
  // [4] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] if(main::i#1!=$81) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$81
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  table: .fill $100, 0

