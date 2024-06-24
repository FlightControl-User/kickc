  // Commodore 64 PRG executable file
.file [name="consolidate-constant-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

    // variables

    // main::@1
  // [1] *(screen+$27) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta screen+$27
  // [2] *(screen+$25) = 0 -- _deref_pbuc1=vbuc2 
  sta screen+$25
  // main::@1_1
  // [3] *(screen+$28*1+$27) = 0 -- _deref_pbuc1=vbuc2 
  sta screen+$28*1+$27
  // [4] *(screen+$28*1+$25) = 0 -- _deref_pbuc1=vbuc2 
  sta screen+$28*1+$25
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

