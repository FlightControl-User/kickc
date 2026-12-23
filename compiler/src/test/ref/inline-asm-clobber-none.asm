  // Commodore 64 PRG executable file
.file [name="inline-asm-clobber-none.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that inline ASM JSR clobbers all registers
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
  // [1] phi main::i#6 = 0 [phi:main->main::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::i#6 = main::i#1 [phi:main::@5->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::j#4 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::j#4 = main::j#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [3] phi main::k#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [3] phi from main::@3 to main::@3 [phi:main::@3->main::@3]
  // [3] phi main::k#2 = main::k#1 [phi:main::@3->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // asm { pha txa pha tya pha jsr$e544 pla tay pla tax pla  }
  pha
  txa
  pha
  tya
  pha
  jsr $e544
  pla
  tay
  pla
  tax
  pla
  // [5] main::k#1 = ++ main::k#2 -- vbuyy=_inc_vbuyy 
  iny
  // [6] if(main::k#1!=$b) goto main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b3
  // main::@4
  // [7] main::j#1 = ++ main::j#4 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::j#1!=$b) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b2
  // main::@5
  // [9] main::i#1 = ++ main::i#6 -- vbuaa=_inc_vbuaa 
  clc
  adc #1
  // [10] if(main::i#1!=$b) goto main::@1 -- vbuaa_neq_vbuc1_then_la1 
  cmp #$b
  bne __b1
  // main::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

