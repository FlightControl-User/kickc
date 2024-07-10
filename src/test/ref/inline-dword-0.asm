  // Commodore 64 PRG executable file
.file [name="inline-dword-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests minimal inline dword
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const w = $1234*$10000+$5678
  .label screen = $400

    // variables

    // [0] *main::screen = main::w -- _deref_pduc1=vduc2 
  lda #<w
  sta screen
  lda #>w
  sta screen+1
  lda #<w>>$10
  sta screen+2
  lda #>w>>$10
  sta screen+3
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

