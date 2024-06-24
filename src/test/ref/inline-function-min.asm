  // Commodore 64 PRG executable file
.file [name="inline-function-min.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test minimal inline function
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const sum1_a = 2
  .const sum1_b = 1
  .const sum2_a = $a
  .const sum2_b = 3
  .const sum3_a = 4
  .const sum3_b = 8
  .const sum1_return = sum1_a+sum1_b
  .const sum2_return = sum2_a+sum2_b
  .const sum3_return = sum3_a+sum3_b

    // variables

    // [1] phi from main to main::sum1 [phi:main->main::sum1]
  // main::sum1
  // main::@1
  // [2] *screen = main::sum1_return#0 -- _deref_pbuc1=vbuc2 
  lda #sum1_return
  sta screen
  // [3] phi from main::@1 to main::sum2 [phi:main::@1->main::sum2]
  // main::sum2
  // main::@2
  // [4] *(screen+1) = main::sum2_return#0 -- _deref_pbuc1=vbuc2 
  lda #sum2_return
  sta screen+1
  // [5] phi from main::@2 to main::sum3 [phi:main::@2->main::sum3]
  // main::sum3
  // main::@3
  // [6] *(screen+2) = main::sum3_return#0 -- _deref_pbuc1=vbuc2 
  lda #sum3_return
  sta screen+2
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

