  // Commodore 64 PRG executable file
.file [name="statement-sequence-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests statement sequence  generation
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::c#0 = main::i#2 + 5 -- vbuxx=vbuyy_plus_vbuc1 
  tya
  tax
  axs #-[5]
  // [3] main::$1 = main::i#2 & 1 -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #1
  // [4] if(main::$1==0) goto main::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // main::@4
  // [5] if(main::i#2<5+1) goto main::@2 -- vbuyy_lt_vbuc1_then_la1 
  cpy #5+1
  bcc __b2
  // main::@3
__b3:
  // [6] main::c#1 = ++ main::c#0 -- vbuxx=_inc_vbuxx 
  inx
  // [7] phi from main::@3 main::@4 to main::@2 [phi:main::@3/main::@4->main::@2]
  // [7] phi main::c#2 = main::c#1 [phi:main::@3/main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [8] main::SCREEN[main::i#2] = main::c#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta SCREEN,y
  // [9] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [10] if(main::i#1!=$b) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b1
  // main::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

