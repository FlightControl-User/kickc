  // Commodore 64 PRG executable file
.file [name="complex-conditional-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test to provoke Exception when using complex || condition
  // Global constants and variables

    // constants
  .label RASTER = $d012
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::@1
__b1:
  // [1] main::key#0 = *RASTER -- vbuaa=_deref_pbuc1 
  lda RASTER
  // [2] if(main::key#0>=$20+1) goto main::@2 -- vbuaa_ge_vbuc1_then_la1 
  cmp #$20+1
  bcs __b3
  // main::@3
  // [3] if(main::key#0>=$40) goto main::@4 -- vbuaa_ge_vbuc1_then_la1 
  cmp #$40
  bcs __b2
  // [5] phi from main::@1 main::@3 to main::@2 [phi:main::@1/main::@3->main::@2]
__b3:
  // [5] phi main::key#2 = 0 [phi:main::@1/main::@3->main::@2#0] -- vbuaa=vbuc1 
  lda #0
  // [4] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [5] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [5] phi main::key#2 = main::key#0 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [6] *SCREEN = main::key#2 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  jmp __b1
}

    // File Data Internal or Ignore

