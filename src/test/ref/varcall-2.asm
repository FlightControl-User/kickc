  // Commodore 64 PRG executable file
.file [name="varcall-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Return value
  // Global constants and variables

    // constants
  .label BGCOL = $d021

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [3] *BGCOL = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta BGCOL
  // [4] plus::a = 1 -- vbuz1=vbuc1 
  sta.z plus.a
  // [5] plus::b = 1 -- vbuz1=vbuc1 
  sta.z plus.b
  // [6] callexecute plus  -- call_vprc1 
  jsr plus
  // [7] main::a#1 = plus::return -- vbuaa=vbuz1 
  lda.z plus.return
  // [8] *BGCOL = main::a#1 -- _deref_pbuc1=vbuaa 
  sta BGCOL
  // [9] plus::a = main::a#1 -- vbuz1=vbuaa 
  sta.z plus.a
  // [10] plus::b = main::a#1 -- vbuz1=vbuaa 
  sta.z plus.b
  // [11] callexecute plus  -- call_vprc1 
  jsr plus
  // [12] main::a#2 = plus::return -- vbuaa=vbuz1 
  lda.z plus.return
  // [13] *BGCOL = main::a#2 -- _deref_pbuc1=vbuaa 
  sta BGCOL
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // plus
// __zp(3) char plus(__zp(4) char a, __zp(2) char b)
plus: {

    // constants

    // variables

  .label a = 2
  .label b = 3
  .label return = 4
    // [0] plus::$0 = plus::a + plus::b -- vbuaa=vbuz1_plus_vbuz2 
  lda.z a
  clc
  adc.z b
  // [1] plus::return = plus::$0 -- vbuz1=vbuaa 
  sta.z return
  // plus::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

