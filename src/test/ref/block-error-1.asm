  // Commodore 64 PRG executable file
.file [name="block-error-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates error "Block referenced, but not found in program."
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2!=8) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b4
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [4] phi main::pos#2 = 1 [phi:main::@1->main::@2#0] -- vbuaa=vbuc1 
  lda #1
  // [4] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [4] phi main::pos#2 = main::pos#1 [phi:main::@3->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [5] main::pos#1 = main::pos#2 + main::move -- vbuaa=vbuaa_plus_vbuc1 
  clc
  adc #move
  // [6] if(0==main::pos#1) goto main::@3 -- 0_eq_vbuaa_then_la1 
  cmp #0
  // [7] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // main::@4
  // main::@3
  // [8] if(0!=main::pos#1) goto main::@2 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b2
  // main::@5
  // [9] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

