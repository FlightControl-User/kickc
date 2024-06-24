  // Commodore 64 PRG executable file
.file [name="old-keywords.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that bytes and cycles are not keywords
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

  .label clobbers = 2
  .label resource = 3
  .label bytes = 4
  .label i = 5
  .label cycles = 6
  .label uses = 7
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::resource#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z resource
  // [1] phi main::clobbers#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  sta.z clobbers
  // [1] phi main::uses#2 = 0 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  sta.z uses
  // [1] phi main::bytes#2 = 0 [phi:main->main::@1#3] -- vbuz1=vbuc1 
  sta.z bytes
  // [1] phi main::j#6 = 0 [phi:main->main::@1#4] -- vbuyy=vbuc1 
  tay
  // [1] phi main::cycles#2 = 0 [phi:main->main::@1#5] -- vbuz1=vbuc1 
  sta.z cycles
  // [1] phi main::i#2 = 0 [phi:main->main::@1#6] -- vbuz1=vbuc1 
  sta.z i
  // main::@1
__b1:
  // [2] if(main::i#2<$14) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #$14
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] SCREEN[main::j#6] = main::cycles#2 -- pbuc1_derefidx_vbuyy=vbuz1 
  lda.z cycles
  sta SCREEN,y
  // [5] main::j#1 = ++ main::j#6 -- vbuxx=_inc_vbuyy 
  tya
  tax
  inx
  // [6] SCREEN[main::j#1] = main::bytes#2 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z bytes
  sta SCREEN,x
  // [7] main::j#2 = ++ main::j#1 -- vbuxx=_inc_vbuxx 
  inx
  // [8] SCREEN[main::j#2] = main::uses#2 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z uses
  sta SCREEN,x
  // [9] main::j#3 = ++ main::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] SCREEN[main::j#3] = main::clobbers#2 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z clobbers
  sta SCREEN,x
  // [11] main::j#4 = ++ main::j#3 -- vbuxx=_inc_vbuxx 
  inx
  // [12] SCREEN[main::j#4] = main::resource#2 -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z resource
  sta SCREEN,x
  // [13] main::j#5 = ++ main::j#4 -- vbuyy=_inc_vbuxx 
  txa
  tay
  iny
  // [14] main::cycles#1 = main::cycles#2 + 1 -- vbuz1=vbuz1_plus_1 
  inc.z cycles
  // [15] main::bytes#1 = main::bytes#2 + 2 -- vbuz1=vbuz1_plus_2 
  lda.z bytes
  clc
  adc #2
  sta.z bytes
  // [16] main::uses#1 = main::uses#2 + 3 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z uses
  axs #-[3]
  stx.z uses
  // [17] main::clobbers#1 = main::clobbers#2 + 4 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z clobbers
  axs #-[4]
  stx.z clobbers
  // [18] main::resource#1 = main::resource#2 + 5 -- vbuz1=vbuz1_plus_vbuc1 
  lax.z resource
  axs #-[5]
  stx.z resource
  // [19] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::resource#2 = main::resource#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::clobbers#2 = main::clobbers#1 [phi:main::@2->main::@1#1] -- register_copy 
  // [1] phi main::uses#2 = main::uses#1 [phi:main::@2->main::@1#2] -- register_copy 
  // [1] phi main::bytes#2 = main::bytes#1 [phi:main::@2->main::@1#3] -- register_copy 
  // [1] phi main::j#6 = main::j#5 [phi:main::@2->main::@1#4] -- register_copy 
  // [1] phi main::cycles#2 = main::cycles#1 [phi:main::@2->main::@1#5] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#6] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

