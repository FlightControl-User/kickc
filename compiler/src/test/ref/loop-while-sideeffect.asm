  // Commodore 64 PRG executable file
.file [name="loop-while-sideeffect.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a while()-loop where the condition has a side-effect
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
  // [1] phi main::i#2 = 7 [phi:main->main::@1#0] -- vbuaa=vbuc1 
  lda #7
  // main::@1
__b1:
  // [2] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuaa 
  tax
  inx
  // [3] if(main::i#2!=7) goto main::@2 -- vbuaa_neq_vbuc1_then_la1 
  cmp #7
  bne __b2
  // main::@3
  // [4] SCREEN[main::i#1] = 'x' -- pbuc1_derefidx_vbuxx=vbuc2 
  // The condition-evaluation should increment i - even if when it is not met
  lda #'x'
  sta SCREEN,x
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] SCREEN[main::i#1] = main::i#1 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // [7] main::i#5 = main::i#1 -- vbuaa=vbuxx 
  txa
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#5 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

