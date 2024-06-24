  // Commodore 64 PRG executable file
.file [name="infloop-error.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Results in infinite compile loop as the compiler keeps trying to remove the same (empty) alias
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::max#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::min#2 = $ff [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #$ff
  // [1] phi main::pos#2 = 0 [phi:main->main::@1#2] -- vbuaa=vbuc1 
  tya
  // main::@1
  // main::@2
__b2:
  // [2] main::pos#1 = ++ main::pos#2 -- vbuaa=_inc_vbuaa 
  clc
  adc #1
  // [3] if(main::pos#1>=main::min#2) goto main::@3 -- vbuaa_ge_vbuxx_then_la1 
  stx.z $ff
  cmp.z $ff
  bcs __b3
  // main::@5
  // [4] main::min#9 = main::pos#1 -- vbuxx=vbuaa 
  tax
  // [5] phi from main::@2 main::@5 to main::@3 [phi:main::@2/main::@5->main::@3]
  // [5] phi main::min#3 = main::min#2 [phi:main::@2/main::@5->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [6] if(main::pos#1<=main::max#2) goto main::@4 -- vbuaa_le_vbuyy_then_la1 
  sta.z $ff
  cpy.z $ff
  bcs __b4
  // main::@6
  // [7] main::max#9 = main::pos#1 -- vbuyy=vbuaa 
  tay
  // [8] phi from main::@3 main::@6 to main::@4 [phi:main::@3/main::@6->main::@4]
  // [8] phi main::max#3 = main::max#2 [phi:main::@3/main::@6->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [9] *SCREEN = main::min#3 -- _deref_pbuc1=vbuxx 
  stx SCREEN
  // [10] *(SCREEN+1) = main::max#3 -- _deref_pbuc1=vbuyy 
  sty SCREEN+1
  // [11] *(SCREEN+2) = main::pos#1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+2
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::max#2 = main::max#3 [phi:main::@4->main::@1#0] -- register_copy 
  // [1] phi main::min#2 = main::min#3 [phi:main::@4->main::@1#1] -- register_copy 
  // [1] phi main::pos#2 = main::pos#1 [phi:main::@4->main::@1#2] -- register_copy 
  jmp __b2
}

    // File Data Internal or Ignore

