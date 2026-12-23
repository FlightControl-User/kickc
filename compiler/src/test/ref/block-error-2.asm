  // Commodore 64 PRG executable file
.file [name="block-error-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates error "Sequence does not contain all blocks from the program."
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const move = 1

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::vacant#3 = 1 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #1
  // [1] phi main::pos#2 = 1 [phi:main->main::@1#1] -- vbuaa=vbuc1 
  txa
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::vacant#3 = main::vacant#2 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::pos#2 = main::pos#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::pos#1 = main::pos#2 + main::move -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #move
  // [3] if(0==main::pos#1) goto main::@4 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b2
  // [5] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [5] phi main::vacant#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [4] phi from main::@1 to main::@4 [phi:main::@1->main::@4]
  // main::@4
  // [5] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [5] phi main::vacant#2 = main::vacant#3 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [6] if(0==main::pos#1) goto main::@return -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __breturn
  // main::@3
  // [7] if(0!=main::vacant#2) goto main::@1 -- 0_neq_vbuxx_then_la1 
  cpx #0
  bne __b1
  // main::@return
__breturn:
  // [8] return 
  rts
}

    // File Data Internal or Ignore

