  // Commodore 64 PRG executable file
.file [name="npe-problem-0.prg", type="prg", segments="Program"]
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

    // [0] *SCREEN = *((char *)&bram) -- _deref_pbuc1=_deref_pbuc2 
  lda bram
  sta SCREEN
  // [1] *(SCREEN+1) = *(++(char *)&bram) -- _deref_pbuc1=_deref_pbuc2 
  lda bram+1
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  bram: .fill $64, 0

