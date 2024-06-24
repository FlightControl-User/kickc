  // Commodore 64 PRG executable file
.file [name="struct-ptr-25.prg", type="prg", segments="Program"]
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

    // main::@1
  // [1] *SCREEN = *(--(char *) 4112) -- _deref_pbuc1=_deref_pbuc2 
  lda $1010-1
  sta SCREEN
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

