  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a procedure with calling convention stack
// Test casting of parameter types
// Currently fails because the pushed are done based on the actual value instead of the declared parameter type
// https://gitlab.com/camelot/kickc/issues/319
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__0 = 2
    // [5] stackpush(unsigned int) = '0' -- _stackpushword_=vbuc1 
  lda #0
  pha
  lda #<'0'
  pha
  // [6] stackpush(unsigned int) = 7 -- _stackpushword_=vbuc1 
  lda #0
  pha
  lda #<7
  pha
  // [7] callexecute plus  -- call_vprc1 
  jsr plus
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [9] main::$0 = stackpull(unsigned int) -- vwuz1=_stackpullword_ 
  pla
  sta.z main__0
  pla
  sta.z main__0+1
  // [10] *SCREEN = main::$0 -- _deref_pwuc1=vwuz1 
  lda.z main__0
  sta SCREEN
  lda.z main__0+1
  sta SCREEN+1
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // plus
// __zp(2) unsigned int plus(__zp(2) unsigned int a, __zp(4) unsigned int b)
plus: {

    // constants
  .const OFFSET_STACK_A = 2
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_2 = 2

    // variables

  .label a = 2
  .label b = 4
  .label return = 2
    // [0] plus::a#0 = stackidx(unsigned int,plus::OFFSET_STACK_A) -- vwuz1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a
  lda STACK_BASE+OFFSET_STACK_A+1,x
  sta.z a+1
  // [1] plus::b#0 = stackidx(unsigned int,plus::OFFSET_STACK_B) -- vwuz1=_stackidxword_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  sta.z b
  lda STACK_BASE+OFFSET_STACK_B+1,x
  sta.z b+1
  // [2] plus::return#0 = plus::a#0 + plus::b#0 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z return
  adc.z b
  sta.z return
  lda.z return+1
  adc.z b+1
  sta.z return+1
  // plus::@return
  // [3] stackidx(unsigned int,plus::OFFSET_STACK_RETURN_2) = plus::return#0 -- _stackidxword_vbuc1=vwuz1 
  tsx
  lda.z return
  sta STACK_BASE+OFFSET_STACK_RETURN_2,x
  lda.z return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_2+1,x
  // [4] return 
  rts
}

    // File Data Internal or Ignore

