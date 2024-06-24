  // Commodore 64 PRG executable file
.file [name="encoding-atascii.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests ATASCII encoding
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

    // [0] *SCREEN = *(TEXT+$d) -- _deref_pbuc1=_deref_pbuc2 
  lda TEXT+$d
  sta SCREEN
  // [1] *(SCREEN+1) = ' 'at -- _deref_pbuc1=vbuc2 
.encoding "ascii"
  lda #'\$9b'
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  TEXT: .text @"hello, world!\$9b"
  .byte 0

