  // Commodore 64 PRG executable file
.file [name="post-increment-problem-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem with post-incrementing inside the while loop condition
// https://gitlab.com/camelot/kickc/-/issues/486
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

    // [0] main::n#0 = *mmap -- vbuaa=_deref_pbuc1 
  lda mmap
  // [1] phi from main main::@2 to main::@1 [phi:main/main::@2->main::@1]
  // [1] phi main::n#2 = main::n#0 [phi:main/main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::n#1 = -- main::n#2 -- vbuxx=_dec_vbuaa 
  tax
  dex
  // [3] if(0!=main::n#2) goto main::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] *((char *) 1024) = main::n#1 -- _deref_pbuc1=vbuxx 
  stx $400
  // [6] main::n#5 = main::n#1 -- vbuaa=vbuxx 
  txa
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  mmap: .byte 2, $5c, $1a, 3, $60, $1a, 7

