  .file                               [name="call-banked-phi-case-1-near-1.prg", type="prg", segments="Program"]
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
 * @file call-banked-phi-case-1-near-1.c
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be), 
 * @author Jesper Gravgaard
 * @brief Test a procedure with calling convention PHI - case #1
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
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call plus
  // [10] phi from main to plus [phi:main->plus]
  // [10] phi plus::b#2 = 7 [phi:main->plus#0] -- vbuaa=vbuc1 
  lda #7
  // [10] phi plus::a#2 = '0' [phi:main->plus#1] -- vbuxx=vbuc1 
  ldx #'0'
  jsr plus
  // [2] plus::return#0 = plus::return#2
  // main::@1
  // [3] main::$0 = plus::return#0
  // [4] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [5] call plus
  // [10] phi from main::@1 to plus [phi:main::@1->plus]
  // [10] phi plus::b#2 = 6 [phi:main::@1->plus#0] -- vbuaa=vbuc1 
  lda #6
  // [10] phi plus::a#2 = '1' [phi:main::@1->plus#1] -- vbuxx=vbuc1 
  ldx #'1'
  jsr plus
  // [6] plus::return#1 = plus::return#2
  // main::@2
  // [7] main::$1 = plus::return#1
  // [8] *(SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  // near call
  sta SCREEN+1
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // plus
// __register(A) char plus(__register(X) char a, __register(A) char b)
plus: {

    // constants

    // variables

    // [11] add::a#0 = plus::a#2 -- vbuz1=vbuxx 
  stx.z add.a
  // [12] add::b#0 = plus::b#2
  // [13] call add
  jsr add
  // [14] add::return#0 = add::return#1
  // plus::@1
  // [15] plus::return#2 = add::return#0
  // plus::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // add
// __register(A) char add(__zp(2) char a, __register(A) char b)
add: {

    // constants

    // variables

  .label a = 2
    // [17] add::return#1 = add::a#0 + add::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a
  // add::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

