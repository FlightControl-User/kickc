  // Commodore 64 PRG executable file
.file [name="assignment-chained.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that chained assignments work as intended
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [0] *main::screen = 'c' -- _deref_pbuc1=vbuc2 
  lda #'c'
  sta screen
  // [1] *(main::screen+$28) = 'c' -- _deref_pbuc1=vbuc2 
  sta screen+$28
  // [2] *(main::screen+1) = 'm' -- _deref_pbuc1=vbuc2 
  lda #'m'
  sta screen+1
  // [3] main::a#2 = *(main::screen+1) -- vbuaa=_deref_pbuc1 
  // [4] *(main::screen+$29) = main::a#2 -- _deref_pbuc1=vbuaa 
  sta screen+$29
  // [5] *(main::screen+2) = 1+'l' -- _deref_pbuc1=vbuc2 
  lda #1+'l'
  sta screen+2
  // [6] *(main::screen+$2a) = 'l' -- _deref_pbuc1=vbuc2 
  // Chained assignment with a modification of the result
  lda #'l'
  sta screen+$2a
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

