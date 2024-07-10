  // Commodore 64 PRG executable file
.file [name="helloworld2-inline.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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
  .label print22_at = screen+$50

    // variables

    // [1] phi from main to main::print21 [phi:main->main::print21]
  // main::print21
  // [2] phi from main::print21 to main::print21_@1 [phi:main::print21->main::print21_@1]
  // [2] phi main::print21_j#2 = 0 [phi:main::print21->main::print21_@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi main::print21_i#2 = 0 [phi:main::print21->main::print21_@1#1] -- vbuyy=vbuc1 
  ldy #0
  // main::print21_@1
print21___b1:
  // [3] if(0!=main::hello[main::print21_i#2]) goto main::print21_@2 -- 0_neq_pbuc1_derefidx_vbuyy_then_la1 
  lda hello,y
  cmp #0
  bne print21___b2
  // [4] phi from main::print21_@1 to main::print22 [phi:main::print21_@1->main::print22]
  // main::print22
  // [5] phi from main::print22 to main::print22_@1 [phi:main::print22->main::print22_@1]
  // [5] phi main::print22_j#2 = 0 [phi:main::print22->main::print22_@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi main::print22_i#2 = 0 [phi:main::print22->main::print22_@1#1] -- vbuyy=vbuc1 
  ldy #0
  // main::print22_@1
print22___b1:
  // [6] if(0!=main::hello[main::print22_i#2]) goto main::print22_@2 -- 0_neq_pbuc1_derefidx_vbuyy_then_la1 
  lda hello,y
  cmp #0
  bne print22___b2
  // main::@return
  // [7] return 
  rts
  // main::print22_@2
print22___b2:
  // [8] main::print22_at#0[main::print22_j#2] = main::hello[main::print22_i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda hello,y
  sta print22_at,x
  // [9] main::print22_j#1 = main::print22_j#2 + 2 -- vbuxx=vbuxx_plus_2 
  inx
  inx
  // [10] main::print22_i#1 = ++ main::print22_i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] phi from main::print22_@2 to main::print22_@1 [phi:main::print22_@2->main::print22_@1]
  // [5] phi main::print22_j#2 = main::print22_j#1 [phi:main::print22_@2->main::print22_@1#0] -- register_copy 
  // [5] phi main::print22_i#2 = main::print22_i#1 [phi:main::print22_@2->main::print22_@1#1] -- register_copy 
  jmp print22___b1
  // main::print21_@2
print21___b2:
  // [11] screen[main::print21_j#2] = main::hello[main::print21_i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda hello,y
  sta screen,x
  // [12] main::print21_j#1 = main::print21_j#2 + 2 -- vbuxx=vbuxx_plus_2 
  inx
  inx
  // [13] main::print21_i#1 = ++ main::print21_i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [2] phi from main::print21_@2 to main::print21_@1 [phi:main::print21_@2->main::print21_@1]
  // [2] phi main::print21_j#2 = main::print21_j#1 [phi:main::print21_@2->main::print21_@1#0] -- register_copy 
  // [2] phi main::print21_i#2 = main::print21_i#1 [phi:main::print21_@2->main::print21_@1#1] -- register_copy 
  jmp print21___b1
.segment Data
  hello: .text "hello world!"
  .byte 0
}

    // File Data Internal or Ignore

