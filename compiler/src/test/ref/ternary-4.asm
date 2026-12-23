  // Commodore 64 PRG executable file
.file [name="ternary-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the ternary operator - complex nested conditional operators
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label b = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#8 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::b#4 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  tya
  sta.z b
  // [1] phi from main::@7 to main::@1 [phi:main::@7->main::@1]
  // [1] phi main::i#8 = main::i#1 [phi:main::@7->main::@1#0] -- register_copy 
  // [1] phi main::b#4 = main::b#1 [phi:main::@7->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::i#2 = main::i#8 [phi:main::@1->main::@2#0] -- register_copy 
  // [2] phi main::v#2 = 0 [phi:main::@1->main::@2#1] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::i#2 = main::i#1 [phi:main::@4->main::@2#0] -- register_copy 
  // [2] phi main::v#2 = main::v#1 [phi:main::@4->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [3] if(0!=main::b#4) goto main::@3 -- 0_neq_vbuz1_then_la1 
  lda.z b
  bne __b3
  // [4] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // [4] phi main::x#0 = 0 [phi:main::@2->main::@4#0] -- vbuaa=vbuc1 
  lda #0
  // main::@4
__b4:
  // [5] main::SCREEN[main::i#2] = main::x#0 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta SCREEN,y
  // [6] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [7] main::v#1 = ++ main::v#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::v#1!=4) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b2
  // main::@7
  // [9] main::b#1 = ++ main::b#4 -- vbuz1=_inc_vbuz1 
  inc.z b
  // [10] if(main::b#1!=4) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #4
  cmp.z b
  bne __b1
  // main::@return
  // [11] return 
  rts
  // main::@3
__b3:
  // [12] main::$1 = main::v#2 & 2 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #2
  // [13] if(0!=main::$1) goto main::@5 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b5
  // [15] phi from main::@3 to main::@6 [phi:main::@3->main::@6]
  // [15] phi main::$13 = $d [phi:main::@3->main::@6#0] -- vbuaa=vbuc1 
  lda #$d
  jmp __b6
  // [14] phi from main::@3 to main::@5 [phi:main::@3->main::@5]
  // main::@5
__b5:
  // [15] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // [15] phi main::$13 = 8 [phi:main::@5->main::@6#0] -- vbuaa=vbuc1 
  lda #8
  // main::@6
__b6:
  // [16] main::$5 = main::$13 << 3 -- vbuaa=vbuaa_rol_3 
  asl
  asl
  asl
  // [17] main::$7 = $18 + main::$5 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #$18
  // [4] phi from main::@6 to main::@4 [phi:main::@6->main::@4]
  // [4] phi main::x#0 = main::$7 [phi:main::@6->main::@4#0] -- register_copy 
  jmp __b4
}

    // File Data Internal or Ignore

