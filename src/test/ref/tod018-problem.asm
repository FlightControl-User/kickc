  // Commodore 64 PRG executable file
.file [name="tod018-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a problem with tod018 not calculating types correctly
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const d018val = >screen&$3fff
  .label D018 = $d018
  .label screen = $400

    // variables

    // [0] *main::D018 = main::d018val -- _deref_pbuc1=vbuc2 
  lda #d018val
  sta D018
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

