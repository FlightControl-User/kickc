  // Commodore 64 PRG executable file
.file [name="word-pointer-math-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests word pointer math - subtracting two word pointers
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const wd = (w2-w1)/SIZEOF_UNSIGNED_INT
  .label SCREEN = $400
  .label w1 = $1000
  .label w2 = $1140

    // variables

    // [0] *main::SCREEN = main::wd#0 -- _deref_pwuc1=vwuc2 
  lda #<wd
  sta SCREEN
  lda #>wd
  sta SCREEN+1
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

