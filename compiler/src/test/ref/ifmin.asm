  // Commodore 64 PRG executable file
.file [name="ifmin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal if() test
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#2>=$32) goto main::@2 -- vbuxx_ge_vbuc1_then_la1 
  cpx #$32
  bcs __b2
  // main::@3
  // [3] *SCREEN = main::i#2 -- _deref_pbuc1=vbuxx 
  stx SCREEN
  // main::@2
__b2:
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1<$64) goto main::@1 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$64
  bcc __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

