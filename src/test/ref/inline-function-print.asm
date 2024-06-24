  // Commodore 64 PRG executable file
.file [name="inline-function-print.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// TEst inlining a slightly complex print function (containing a loop)
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label print2_at = screen+2*$28

    // variables

    // [1] phi from main to main::print1 [phi:main->main::print1]
  // main::print1
  // [2] phi from main::print1 to main::print1_@1 [phi:main::print1->main::print1_@1]
  // [2] phi main::print1_j#2 = 0 [phi:main::print1->main::print1_@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi main::print1_i#2 = 0 [phi:main::print1->main::print1_@1#1] -- vbuyy=vbuc1 
  ldy #0
  // main::print1_@1
print1___b1:
  // [3] if(0!=main::hello[main::print1_i#2]) goto main::print1_@2 -- 0_neq_pbuc1_derefidx_vbuyy_then_la1 
  lda hello,y
  cmp #0
  bne print1___b2
  // [4] phi from main::print1_@1 to main::print2 [phi:main::print1_@1->main::print2]
  // main::print2
  // [5] phi from main::print2 to main::print2_@1 [phi:main::print2->main::print2_@1]
  // [5] phi main::print2_j#2 = 0 [phi:main::print2->main::print2_@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi main::print2_i#2 = 0 [phi:main::print2->main::print2_@1#1] -- vbuyy=vbuc1 
  ldy #0
  // main::print2_@1
print2___b1:
  // [6] if(0!=main::hello[main::print2_i#2]) goto main::print2_@2 -- 0_neq_pbuc1_derefidx_vbuyy_then_la1 
  lda hello,y
  cmp #0
  bne print2___b2
  // main::@return
  // [7] return 
  rts
  // main::print2_@2
print2___b2:
  // [8] main::print2_at#0[main::print2_j#2] = main::hello[main::print2_i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda hello,y
  sta print2_at,x
  // [9] main::print2_j#1 = main::print2_j#2 + 2 -- vbuxx=vbuxx_plus_2 
  inx
  inx
  // [10] main::print2_i#1 = ++ main::print2_i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] phi from main::print2_@2 to main::print2_@1 [phi:main::print2_@2->main::print2_@1]
  // [5] phi main::print2_j#2 = main::print2_j#1 [phi:main::print2_@2->main::print2_@1#0] -- register_copy 
  // [5] phi main::print2_i#2 = main::print2_i#1 [phi:main::print2_@2->main::print2_@1#1] -- register_copy 
  jmp print2___b1
  // main::print1_@2
print1___b2:
  // [11] screen[main::print1_j#2] = main::hello[main::print1_i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda hello,y
  sta screen,x
  // [12] main::print1_j#1 = main::print1_j#2 + 2 -- vbuxx=vbuxx_plus_2 
  inx
  inx
  // [13] main::print1_i#1 = ++ main::print1_i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [2] phi from main::print1_@2 to main::print1_@1 [phi:main::print1_@2->main::print1_@1]
  // [2] phi main::print1_j#2 = main::print1_j#1 [phi:main::print1_@2->main::print1_@1#0] -- register_copy 
  // [2] phi main::print1_i#2 = main::print1_i#1 [phi:main::print1_@2->main::print1_@1#1] -- register_copy 
  jmp print1___b1
.segment Data
  hello: .text "hello world!"
  .byte 0
}

    // File Data Internal or Ignore

