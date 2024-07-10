  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// A slightly more complex call
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  .label SCREEN = $400

    // variables

  .label i = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label a = 4
    // [12] phi from main to main::@1 [phi:main->main::@1]
  // [12] phi main::a#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z a
  // [12] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [12] phi main::a#2 = main::a#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [13] main::v#0 = main::a#2 + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z a
  inx
  // [14] stackpush(char) = '0' -- _stackpushbyte_=vbuc1 
  lda #'0'
  pha
  // [15] stackpush(char) = main::v#0 -- _stackpushbyte_=vbuxx 
  txa
  pha
  // [16] callexecute plus  -- call_vprc1 
  jsr plus
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [18] main::w#0 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // [19] main::$2 = main::w#0 + main::a#2 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z a
  // [20] SCREEN[i] = main::$2 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta SCREEN,y
  // [21] main::a#1 = ++ main::a#2 -- vbuz1=_inc_vbuz1 
  inc.z a
  // [22] if(main::a#1!=2) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #2
  cmp.z a
  bne __b1
  // main::@return
  // [23] return 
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

  .label a = 3
    // [5] plus::a#0 = stackidx(char,plus::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a
  // [6] plus::b#0 = stackidx(char,plus::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [7] i = ++ i -- vbuz1=_inc_vbuz1 
  inc.z i
  // [8] plus::return#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a
  // plus::@return
  // [9] stackidx(char,plus::OFFSET_STACK_RETURN_1) = plus::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [10] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] i = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [11] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

