  // Commodore 64 PRG executable file
.file [name="liverange.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label a = 2
    // [1] call inci
  // [12] phi from main to inci [phi:main->inci]
  // [12] phi i#11 = 0 [phi:main->inci#0] -- vbuyy=vbuc1 
  ldy #0
  jsr inci
  // [2] inci::return#0 = inci::return#2
  // main::@1
  // [3] main::$0 = inci::return#0
  // [4] main::a#1 = 4 + main::$0 -- vbuz1=vbuc1_plus_vbuaa 
  clc
  adc #4
  sta.z a
  // [5] call inci
  // [12] phi from main::@1 to inci [phi:main::@1->inci]
  // [12] phi i#11 = i#12 [phi:main::@1->inci#0] -- register_copy 
  jsr inci
  // [6] inci::return#1 = inci::return#2
  // main::@2
  // [7] main::$2 = inci::return#1
  // [8] main::a#2 = main::a#1 + main::$2 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a
  // [9] *main::SCREEN = i#12 -- _deref_pbuc1=vbuyy 
  sty SCREEN
  // [10] *(main::SCREEN+1) = main::a#2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // inci
// __register(A) char inci()
inci: {

    // constants

    // variables

    // [13] i#12 = i#11 + 7 -- vbuyy=vbuyy_plus_vbuc1 
  tya
  clc
  adc #7
  tay
  // [14] inci::return#2 = i#12 -- vbuaa=vbuyy 
  tya
  // inci::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

