  .file                               [name="call-banked-stack-case-2-close-0.prg", type="prg", segments="Program"]
.segmentdef Program                 [segments="Basic, Code, Data"]
.segmentdef Basic                   [start=$0801]
.segmentdef Code                    [start=$80d]
.segmentdef Data                    [startAfter="Code"]
.segmentdef RAM_Bank1               [start=$A000, min=$A000, max=$BFFF, align=$100]
.segmentdef RAM_Bank2               [start=$A000, min=$A000, max=$BFFF, align=$100]
.segmentdef ROM_Bank1               [start=$C000, min=$C000, max=$FFFF, align=$100]
.segment Basic
:BasicUpstart(main)
.segment Code
.segment Data


    // File Comments
/**
 * @file call-banked-stack-case-2-close-0.c
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be), 
 * @author Jesper Gravgaard
 * @brief Test a procedure with calling convention PHI - case #2 
 * The compiler will not throw an error because close call using __stackcall
 * calling convention is supported.
 * @version 0.1
 * @date 2023-04-11
 * 
 * @copyright Copyright (c) 2023
 * 
 * The following cases exist in banked calling implementations:
 * 
 *   - case #1 - unbanked to unbanked and no banking areas
 *   - case #2 - unbanked to banked to any bank area
 *   - case #3 - banked to unbanked from any bank area
 *   - case #4 - banked to same bank in same bank area
 *   - case #5 - banked to different bank in same bank area
 *   - case #6 - banked to any bank between different bank areas
 * 
 * This brings us to the call types:
 * 
 *   - near = case #1, #3, #4
 *   - close = case #2, #6
 *   - far = case #5 
 * 
 */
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
.segment RAM_Bank1
  // plus
// __register(A) char plus(__zp(2) char a, __register(A) char b)
// __bank(cx16_ram, 1) 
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

