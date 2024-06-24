  // Commodore 64 PRG executable file
.file [name="ptrtestmin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test all types of pointers
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  // A constant pointer
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::b#2 = 0 [phi:main->main::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [1] phi main::i#2 = 2 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #2
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // main::@3
  // [3] *(main::SCREEN+$3e7) = main::b#2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+$3e7
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::b#1 = main::SCREEN[main::i#2] -- vbuaa=pbuc1_derefidx_vbuxx 
  lda SCREEN,x
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

