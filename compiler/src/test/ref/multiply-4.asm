  // Commodore 64 PRG executable file
.file [name="multiply-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test compile-time and run-time multiplication
// const*var multiplication - converted to shift/add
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::c1#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::c1#2<5) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$2 = main::c1#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [5] main::$3 = main::$2 + main::c1#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [6] main::$4 = main::$3 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [7] main::c3#0 = main::$4 + main::c1#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [8] SCREEN[main::i#2] = main::c3#0 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta SCREEN,y
  // [9] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [10] main::c1#1 = ++ main::c1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::c1#2 = main::c1#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

