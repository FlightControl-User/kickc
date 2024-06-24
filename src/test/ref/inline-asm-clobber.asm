  // Commodore 64 PRG executable file
.file [name="inline-asm-clobber.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that inline ASM clobbering is taken into account when assigning registers
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label l = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#4 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// First loop with no clobber
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#4 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::j#2 = 0 [phi:main::@1->main::@2#0] -- vbuaa=vbuc1 
  lda #0
  // [2] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [2] phi main::j#2 = main::j#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] SCREEN[main::i#4] = main::j#2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [4] main::j#1 = ++ main::j#2 -- vbuaa=_inc_vbuaa 
  clc
  adc #1
  // [5] if(main::j#1!=$65) goto main::@2 -- vbuaa_neq_vbuc1_then_la1 
  cmp #$65
  bne __b2
  // main::@3
  // [6] main::i#1 = ++ main::i#4 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::i#1!=$65) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // [8] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // [8] phi main::k#4 = 0 [phi:main::@3->main::@4#0] -- vbuyy=vbuc1 
  ldy #0
// Then loop with clobbering A&X
  // [8] phi from main::@6 to main::@4 [phi:main::@6->main::@4]
  // [8] phi main::k#4 = main::k#1 [phi:main::@6->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [9] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // [9] phi main::l#2 = 0 [phi:main::@4->main::@5#0] -- vbuz1=vbuc1 
  lda #0
  sta.z l
  // [9] phi from main::@5 to main::@5 [phi:main::@5->main::@5]
  // [9] phi main::l#2 = main::l#1 [phi:main::@5->main::@5#0] -- register_copy 
  // main::@5
__b5:
  // asm { eor#$55 tax  }
  eor #$55
  tax
  // [11] SCREEN[main::k#4] = main::l#2 -- pbuc1_derefidx_vbuyy=vbuz1 
  lda.z l
  sta SCREEN,y
  // [12] main::l#1 = ++ main::l#2 -- vbuz1=_inc_vbuz1 
  inc.z l
  // [13] if(main::l#1!=$65) goto main::@5 -- vbuz1_neq_vbuc1_then_la1 
  lda #$65
  cmp.z l
  bne __b5
  // main::@6
  // [14] main::k#1 = ++ main::k#4 -- vbuyy=_inc_vbuyy 
  iny
  // [15] if(main::k#1!=$65) goto main::@4 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$65
  bne __b4
  // main::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

