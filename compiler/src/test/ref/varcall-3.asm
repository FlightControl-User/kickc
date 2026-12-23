  // Commodore 64 PRG executable file
.file [name="varcall-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Larger type parameter & return value
  // Global constants and variables

    // constants
  .label BGCOL = $d020

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label a = 4
  .label a_1 = 2
    // [3] *BGCOL = $102 -- _deref_pwsc1=vwsc2 
  lda #<$102
  sta BGCOL
  lda #>$102
  sta BGCOL+1
  // [4] plus::a = $102 -- vwsz1=vwsc1 
  lda #<$102
  sta.z plus.a
  lda #>$102
  sta.z plus.a+1
  // [5] plus::b = $203 -- vwsz1=vwsc1 
  lda #<$203
  sta.z plus.b
  lda #>$203
  sta.z plus.b+1
  // [6] callexecute plus  -- call_vprc1 
  jsr plus
  // [7] main::a#1 = plus::return -- vwsz1=vwsz2 
  lda.z plus.return
  sta.z a
  lda.z plus.return+1
  sta.z a+1
  // [8] *BGCOL = main::a#1 -- _deref_pwsc1=vwsz1 
  lda.z a
  sta BGCOL
  lda.z a+1
  sta BGCOL+1
  // [9] plus::a = main::a#1 -- vwsz1=vwsz2 
  lda.z a
  sta.z plus.a
  lda.z a+1
  sta.z plus.a+1
  // [10] plus::b = main::a#1
  // [11] callexecute plus  -- call_vprc1 
  jsr plus
  // [12] main::a#2 = plus::return
  // [13] *BGCOL = main::a#2 -- _deref_pwsc1=vwsz1 
  lda.z a_1
  sta BGCOL
  lda.z a_1+1
  sta BGCOL+1
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // plus
// __zp(2) int plus(__zp(2) int a, __zp(4) int b)
plus: {

    // constants

    // variables

  .label a = 2
  .label b = 4
  .label plus__0 = 2
  .label return = 2
    // [0] plus::$0 = plus::a + plus::b -- vwsz1=vwsz1_plus_vwsz2 
  clc
  lda.z plus__0
  adc.z b
  sta.z plus__0
  lda.z plus__0+1
  adc.z b+1
  sta.z plus__0+1
  // [1] plus::return = plus::$0
  // plus::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

