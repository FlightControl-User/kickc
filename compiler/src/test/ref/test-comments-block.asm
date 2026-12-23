  // Commodore 64 PRG executable file
.file [name="test-comments-block.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/* Tests that block comments are compiled correctly
 * Has a bunch of comments that will be moved into the generated ASM
 */
  // Global constants and variables

    // constants
  // One of the bytes used for addition
  .label a = 'a'
  // The C64 screen
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
/* The program entry point */
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::b#2 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  ldy #0
// Do some sums
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::b#2 = main::b#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] sum::b#0 = main::b#2 -- vbuaa=vbuyy 
  tya
  // [3] call sum
  jsr sum
  // [4] sum::return#0 = sum::return#1
  // main::@2
  // [5] main::$0 = sum::return#0
  // [6] SCREEN[main::i#2] = main::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  // Output the result on the screen
  sta SCREEN,x
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] main::b#1 = ++ main::b#2 -- vbuyy=_inc_vbuyy 
  iny
  // [9] if(main::b#1!=$b) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b1
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // sum
/** Adds up two bytes and returns the result
 * a - the first byte
 * b - the second byte
 * Returns the sum pf the two bytes
 */
// __register(A) char sum(char a, __register(A) char b)
sum: {

    // constants

    // variables

    // [11] sum::return#1 = a + sum::b#0 -- vbuaa=vbuc1_plus_vbuaa 
  // calculate the sum
  clc
  adc #@a
  // sum::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

