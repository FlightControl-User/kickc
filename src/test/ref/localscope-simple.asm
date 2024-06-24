  // Commodore 64 PRG executable file
.file [name="localscope-simple.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests anonymous scopes inside functions
  // Global constants and variables

    // constants
  .label BG_COLOR = $d021

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const i = 0
  .const i1 = 1

    // variables

    // [0] *BG_COLOR = main::i -- _deref_pbuc1=vbuc2 
  lda #i
  sta BG_COLOR
  // [1] *BG_COLOR = main::i1 -- _deref_pbuc1=vbuc2 
  lda #i1
  sta BG_COLOR
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

