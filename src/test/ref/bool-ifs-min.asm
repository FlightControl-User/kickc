  // Commodore 64 PRG executable file
.file [name="bool-ifs-min.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A test of boolean conditions using && || and !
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$1 = main::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [3] if(main::i#2>=$a) goto main::@2 -- vbuxx_ge_vbuc1_then_la1 
  cpx #$a
  bcs __b2
  // main::@4
  // [4] if(main::$1!=0) goto main::@2 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b2
  // main::@3
  // [5] main::screen[main::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta screen,x
  // main::@2
__b2:
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::i#1!=$15) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$15
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

