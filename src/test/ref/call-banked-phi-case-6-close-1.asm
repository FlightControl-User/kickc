  .file                               [name="call-banked-phi-case-6-close-1.prg", type="prg", segments="Program"]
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
 * @file call-banked-phi-case-6-close-1.c
 * @author Sven Van de Velde (sven.van.de.velde@telenet.be), 
 * @author Jesper Gravgaard
 * @brief Test a procedure with calling convention PHI - case #6.
 * Implementation using the #pragma bank and nobank directives.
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
  // [10] phi plus::b#2 = 7 [phi:main->plus#0] -- vbuxx=vbuc1 
  ldx #7
  // [10] phi plus::a#2 = '0' [phi:main->plus#1] -- call_phi_close_cx16_ram 
  lda #'0'
  sta.z $ff
  lda.z 0
  pha
  lda #1
  sta.z 0
  lda.z $ff
  jsr plus
  sta.z $ff
  pla
  sta.z 0
  lda.z $ff
  // [2] plus::return#0 = plus::return#2 -- vbuaa=vbuxx 
  txa
  // main::@1
  // [3] main::$0 = plus::return#0
  // [4] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [5] call plus
  // [10] phi from main::@1 to plus [phi:main::@1->plus]
  // [10] phi plus::b#2 = 6 [phi:main::@1->plus#0] -- vbuxx=vbuc1 
  ldx #6
  // [10] phi plus::a#2 = '1' [phi:main::@1->plus#1] -- call_phi_close_cx16_ram 
  lda #'1'
  sta.z $ff
  lda.z 0
  pha
  lda #1
  sta.z 0
  lda.z $ff
  jsr plus
  sta.z $ff
  pla
  sta.z 0
  lda.z $ff
  // [6] plus::return#1 = plus::return#2 -- vbuaa=vbuxx 
  txa
  // main::@2
  // [7] main::$1 = plus::return#1
  // [8] *(SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  // close call
  sta SCREEN+1
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment RAM_Bank1
  // plus
// __register(X) char plus(__register(A) char a, __register(X) char b)
// __bank(cx16_ram, 1) 
plus: {

    // constants

    // variables

    // [11] add::a#0 = plus::a#2 -- vbuz1=vbuaa 
  sta.z add.a
  // [12] add::b#0 = plus::b#2 -- vbuaa=vbuxx 
  txa
  // [13] call add -- call_phi_close_cx16_rom 
  sta.z $ff
  lda.z 1
  pha
  lda #1
  sta.z 1
  lda.z $ff
  jsr add
  sta.z $ff
  pla
  sta.z 1
  lda.z $ff
  // [14] add::return#0 = add::return#1 -- vbuaa=vbuxx 
  txa
  // plus::@1
  // [15] plus::return#2 = add::return#0 -- vbuxx=vbuaa 
  tax
  // plus::@return
  // [16] return 
  rts
}

    // code segment
.segment ROM_Bank1
  // add
// __register(X) char add(__zp(2) char a, __register(A) char b)
// __bank(cx16_rom, 1) 
add: {

    // constants

    // variables

  .label a = 2
    // [17] add::return#1 = add::a#0 + add::b#0 -- vbuxx=vbuz1_plus_vbuaa 
  clc
  adc.z a
  tax
  // add::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

