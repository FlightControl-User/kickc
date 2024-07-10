  // Commodore 64 PRG executable file
.file [name="loophead-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates a problem where constant loophead unrolling results in an error
// The result is a NullPointerException
// The cause is that the Unroller does not handle the variable opcode correctly.
// The Unroller gets the verwions for opcode wrong because it misses the fact that it is modified inside call to popup_selector()
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// Offending unroll variable
// void main()
main: {

    // constants

    // variables

    // [0] *(screen+$28) = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta screen+$28
  // [1] call popup_selector
  // [4] phi from main to popup_selector [phi:main->popup_selector]
  jsr popup_selector
  // main::@1
  // [2] *(screen+$29) = opcode#10 -- _deref_pbuc1=vbuaa 
  sta screen+$29
  // main::@return
  // [3] return 
  rts
}

    // code segment
.segment Code
  // popup_selector
// void popup_selector()
popup_selector: {

    // constants

    // variables

    // [5] phi from popup_selector to popup_selector::@1 [phi:popup_selector->popup_selector::@1]
  // [5] phi opcode#10 = 'a' [phi:popup_selector->popup_selector::@1#0] -- vbuaa=vbuc1 
  lda #'a'
  // [5] phi popup_selector::k#2 = 0 [phi:popup_selector->popup_selector::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // popup_selector::@1
__b1:
  // [6] if(popup_selector::k#2<2+1) goto popup_selector::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #2+1
  bcc __b2
  // popup_selector::@return
  // [7] return 
  rts
  // popup_selector::@2
__b2:
  // [8] screen[popup_selector::k#2] = 'b' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'b'
  sta screen,x
  // [9] popup_selector::k#1 = ++ popup_selector::k#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] phi from popup_selector::@2 to popup_selector::@1 [phi:popup_selector::@2->popup_selector::@1]
  // [5] phi opcode#10 = 'b' [phi:popup_selector::@2->popup_selector::@1#0] -- vbuaa=vbuc1 
  // [5] phi popup_selector::k#2 = popup_selector::k#1 [phi:popup_selector::@2->popup_selector::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

