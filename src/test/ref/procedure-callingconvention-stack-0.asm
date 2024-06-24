  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a procedure with calling convention stack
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

    // [5] stackpush(char) = '0' -- _stackpushbyte_=vbuc1 
  lda #'0'
  pha
  // [6] stackpush(char) = 7 -- _stackpushbyte_=vbuc1 
  lda #7
  pha
  // [7] callexecute plus  -- call_vprc1 
  jsr plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [9] main::$0 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // [10] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // plus
// __register(A) char plus(__zp(2) char a, __register(A) char b)
plus: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = 2
    // [0] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a
  // [1] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [2] plus::return#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a
  // plus::@return
  // [3] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [4] return 
  rts
}

    // File Data Internal or Ignore

