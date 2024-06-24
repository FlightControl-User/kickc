  // Commodore 64 PRG executable file
.file [name="inline-function-if.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test inlining a slightly complex print function (containing an if)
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
  .const toUpper1_ch = 'c'
  .const toUpper2_ch = 'm'
  .const toUpper1_return = toUpper1_ch+$40

    // variables

    // [1] phi from main to main::toUpper1 [phi:main->main::toUpper1]
  // main::toUpper1
  // main::@1
  // [2] *screen = main::toUpper1_return#0 -- _deref_pbuc1=vbuc2 
  lda #toUpper1_return
  sta screen
  // [3] phi from main::@1 to main::toUpper2 [phi:main::@1->main::toUpper2]
  // main::toUpper2
  // main::@2
  // [4] *(screen+1) = main::toUpper2_ch#0 -- _deref_pbuc1=vbuc2 
  lda #toUpper2_ch
  sta screen+1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

