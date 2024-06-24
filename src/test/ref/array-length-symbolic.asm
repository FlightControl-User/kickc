  // Commodore 64 PRG executable file
.file [name="array-length-symbolic.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates symbolic array lengths
  // Global constants and variables

    // constants
  .label ITEM_COUNT = 3
  .label ITEM_SIZE = 5

    // variables

    // code segment
.segment Code
  // main
// Fills the array item by item with $is, where i is the item# and s is the sub#
// void main()
main: {

    // constants

    // variables

  .label cur_item = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::cur_item#4 = items [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<items
  sta.z cur_item
  lda #>items
  sta.z cur_item+1
  // [1] phi main::item#4 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::cur_item#4 = main::cur_item#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::item#4 = main::item#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::sub#2 = 0 [phi:main::@1->main::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // [2] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [2] phi main::sub#2 = main::sub#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] main::$0 = main::item#4 << 4 -- vbuaa=vbuxx_rol_4 
  txa
  asl
  asl
  asl
  asl
  // [4] main::$1 = main::$0 | main::sub#2 -- vbuaa=vbuaa_bor_vbuyy 
  sty.z $ff
  ora.z $ff
  // [5] main::cur_item#4[main::sub#2] = main::$1 -- pbuz1_derefidx_vbuyy=vbuaa 
  sta (cur_item),y
  // [6] main::sub#1 = ++ main::sub#2 -- vbuyy=_inc_vbuyy 
  iny
  // [7] if(main::sub#1!=ITEM_SIZE-1+1) goto main::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #ITEM_SIZE-1+1
  bne __b2
  // main::@3
  // [8] main::cur_item#1 = main::cur_item#4 + ITEM_SIZE -- pbuz1=pbuz1_plus_vbuc1 
  lda #ITEM_SIZE
  clc
  adc.z cur_item
  sta.z cur_item
  bcc !+
  inc.z cur_item+1
!:
  // [9] main::item#1 = ++ main::item#4 -- vbuxx=_inc_vbuxx 
  inx
  // [10] if(main::item#1!=ITEM_COUNT-1+1) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #ITEM_COUNT-1+1
  bne __b1
  // main::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  items: .byte 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0

