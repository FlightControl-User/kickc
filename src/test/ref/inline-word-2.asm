  // Commodore 64 PRG executable file
.file [name="inline-word-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests minimal inline word
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const w = 1*$100+2
  .label screen = $400

    // variables

    // [0] *main::screen = main::w -- _deref_pwuc1=vwuc2 
  lda #<w
  sta screen
  lda #>w
  sta screen+1
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

