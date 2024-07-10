  // Commodore 64 PRG executable file
.file [name="derefidx-word-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that array-indexing by a word variable that is a sum of a constant word and a byte is turned back into derefidx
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
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] (main::screen+(unsigned int)$28*$a)[main::i#2] = 'a' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'a'
  sta screen+$28*$a,x
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::i#1!=$28) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

