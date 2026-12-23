  // Commodore 64 PRG executable file
.file [name="loop-for-empty-body.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a for-loop with an empty body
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
  // [1] phi main::b#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(str[main::b#2]!=0) goto main::@2 -- pbuc1_derefidx_vbuxx_neq_0_then_la1 
  lda str,x
  cmp #0
  bne __b2
  // main::@3
  // [3] main::$0 = '0' + main::b#2 -- vbuxx=vbuc1_plus_vbuxx 
  txa
  axs #-['0']
  // [4] *SCREEN = main::$0 -- _deref_pbuc1=vbuxx 
  // Empty body
  stx SCREEN
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] main::b#1 = ++ main::b#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  str: .text "Hello!"
  .byte 0

