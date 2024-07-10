  // Commodore 64 PRG executable file
.file [name="unroll-for-min.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal unrolled ranged for() loop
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

    // main::@1
  // [1] *main::SCREEN = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta SCREEN
  // main::@1_1
  // [2] *(main::SCREEN+1) = 'a' -- _deref_pbuc1=vbuc2 
  sta SCREEN+1
  // main::@1_2
  // [3] *(main::SCREEN+2) = 'a' -- _deref_pbuc1=vbuc2 
  sta SCREEN+2
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

