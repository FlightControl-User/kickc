  // Commodore 64 PRG executable file
.file [name="test-comments-loop.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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
  // [1] phi main::b#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// Do some sums
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::SCREEN[main::b#2] = 'a' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'a'
  sta SCREEN,x
  // [3] main::b#1 = ++ main::b#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::b#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

