  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating and assigning pointers to non-args no-return functions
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = main::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [3] if(main::$0==0) goto main::@2 -- vbuaa_eq_0_then_la1 
  cmp #0
  // [4] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // main::@2
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=$65) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

