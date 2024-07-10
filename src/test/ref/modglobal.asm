  // Commodore 64 PRG executable file
.file [name="modglobal.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label cnt = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call inccnt
  // [13] phi from main to inccnt [phi:main->inccnt]
  // [13] phi cnt3#11 = 0 [phi:main->inccnt#0] -- vbuxx=vbuc1 
  ldx #0
  // [13] phi cnt2#11 = 0 [phi:main->inccnt#1] -- vbuyy=vbuc1 
  ldy #0
  // [13] phi cnt#12 = 0 [phi:main->inccnt#2] -- vbuaa=vbuc1 
  txa
  jsr inccnt
  // [2] inccnt::return#0 = inccnt::return#2
  // main::@1
  // [3] main::$0 = inccnt::return#0
  // [4] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [5] cnt#1 = ++ cnt#13 -- vbuaa=_inc_vbuz1 
  lda.z cnt
  clc
  adc #1
  // [6] call inccnt
  // [13] phi from main::@1 to inccnt [phi:main::@1->inccnt]
  // [13] phi cnt3#11 = cnt3#12 [phi:main::@1->inccnt#0] -- register_copy 
  // [13] phi cnt2#11 = cnt2#12 [phi:main::@1->inccnt#1] -- register_copy 
  // [13] phi cnt#12 = cnt#1 [phi:main::@1->inccnt#2] -- register_copy 
  jsr inccnt
  // [7] inccnt::return#1 = inccnt::return#2
  // main::@2
  // [8] main::$1 = inccnt::return#1
  // [9] *(SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // [10] *(SCREEN+2) = cnt2#12 -- _deref_pbuc1=vbuyy 
  sty SCREEN+2
  // [11] *(SCREEN+3) = cnt3#12 -- _deref_pbuc1=vbuxx 
  stx SCREEN+3
  // main::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // inccnt
// __register(A) char inccnt()
inccnt: {

    // constants

    // variables

    // [14] cnt#13 = ++ cnt#12 -- vbuz1=_inc_vbuaa 
  clc
  adc #1
  sta.z cnt
  // [15] cnt2#12 = ++ cnt2#11 -- vbuyy=_inc_vbuyy 
  iny
  // [16] cnt3#12 = ++ cnt3#11 -- vbuxx=_inc_vbuxx 
  inx
  // [17] inccnt::return#2 = cnt#13 -- vbuaa=vbuz1 
  // inccnt::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

