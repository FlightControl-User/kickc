  // Commodore 64 PRG executable file
.file [name="number-ternary-fail-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Failing number type resolving in ternary operator
// Currently fails in the ternary operator with number-issues if integer literal is not specified!
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label BASIC = $a000
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::glyph_bits#0 = main::BASIC[main::i#2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda BASIC,x
  // [3] main::$0 = main::glyph_bits#0 & $80 -- vbuaa=vbuaa_band_vbuc1 
  and #$80
  // [4] if(0!=main::$0) goto main::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // [6] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [6] phi main::glyph_bit#0 = 0 [phi:main::@1->main::@3#0] -- vbuaa=vbuc1 
  lda #0
  jmp __b3
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [6] phi main::glyph_bit#0 = 1 [phi:main::@2->main::@3#0] -- vbuaa=vbuc1 
  lda #1
  // main::@3
__b3:
  // [7] main::SCREEN[main::i#2] = main::glyph_bit#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::i#1!=8) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

