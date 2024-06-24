  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-13.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a procedure with calling convention stack
// Recursion that works (no local variables)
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

    // [10] stackpush(char) = 6 -- _stackpushbyte_=vbuc1 
  lda #6
  pha
  // [11] callexecute pow2  -- call_vprc1 
  jsr pow2
  // [12] main::$0 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // [13] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // pow2
// __register(A) char pow2(__register(A) char n)
pow2: {

    // constants
  .const OFFSET_STACK_N = 0
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

    // [0] pow2::n#0 = stackidx(char,pow2::OFFSET_STACK_N) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_N,x
  // [1] if(pow2::n#0==0) goto pow2::@return -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b1
  // pow2::@1
  // [2] pow2::$1 = pow2::n#0 - 1 -- vbuaa=vbuaa_minus_1 
  sec
  sbc #1
  // [3] stackpush(char) = pow2::$1 -- _stackpushbyte_=vbuaa 
  pha
  // [4] callexecute pow2  -- call_vprc1 
  jsr pow2
  // [5] pow2::c#0 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // [6] pow2::return#1 = pow2::c#0 + pow2::c#0 -- vbuaa=vbuaa_plus_vbuaa 
  asl
  // [7] phi from pow2::@1 to pow2::@return [phi:pow2::@1->pow2::@return]
  // [7] phi pow2::return#2 = pow2::return#1 [phi:pow2::@1->pow2::@return#0] -- register_copy 
  jmp __breturn
  // [7] phi from pow2 to pow2::@return [phi:pow2->pow2::@return]
__b1:
  // [7] phi pow2::return#2 = 1 [phi:pow2->pow2::@return#0] -- vbuaa=vbuc1 
  lda #1
  // pow2::@return
__breturn:
  // [8] stackidx(char,pow2::OFFSET_STACK_RETURN_0) = pow2::return#2 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [9] return 
  rts
}

    // File Data Internal or Ignore

