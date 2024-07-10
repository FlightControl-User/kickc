  // Commodore 64 PRG executable file
.file [name="print-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

    // [1] call ln
  // [9] phi from main to ln [phi:main->ln]
  // [9] phi line#13 = $40 [phi:main->ln#0] -- vbuaa=vbuc1 
  lda #$40
  jsr ln
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call ln
  // [9] phi from main::@1 to ln [phi:main::@1->ln]
  // [9] phi line#13 = line#14 [phi:main::@1->ln#0] -- register_copy 
  jsr ln
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call ln
  // [9] phi from main::@2 to ln [phi:main::@2->ln]
  // [9] phi line#13 = line#14 [phi:main::@2->ln#0] -- register_copy 
  jsr ln
  // main::@3
  // [6] *SCREEN = line#14 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [7] *(SCREEN+$28) = line#14 -- _deref_pbuc1=vbuaa 
  sta SCREEN+$28
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // ln
// void ln()
ln: {

    // constants

    // variables

    // [10] line#14 = line#13 + 2 -- vbuaa=vbuaa_plus_2 
  clc
  adc #2
  // ln::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

