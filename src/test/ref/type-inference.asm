  // Commodore 64 PRG executable file
.file [name="type-inference.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test inference of integer types in expressions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label main__0 = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::b#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = -$30 + main::b#2 -- vbuz1=vbuc1_plus_vbuyy 
  tya
  clc
  adc #-$30
  sta.z main__0
  // [3] main::$2 = main::b#2 << 1 -- vbuxx=vbuyy_rol_1 
  tya
  asl
  tax
  // [4] main::screen[main::$2] = main::$0 -- pwuc1_derefidx_vbuxx=vbuz1 
  lda.z main__0
  sta screen,x
  lda #0
  sta screen+1,x
  // [5] main::b#1 = ++ main::b#2 -- vbuyy=_inc_vbuyy 
  iny
  // [6] if(main::b#1!=$15) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$15
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

