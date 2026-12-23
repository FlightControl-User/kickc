  // Commodore 64 PRG executable file
.file [name="inline-string-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test casting the address of an inline string to a dword.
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
  .label dw = msg

    // variables

    // [1] call output
  jsr output
  // main::@return
  // [2] return 
  rts
.segment Data
  msg: .text "camelot"
  .byte 0
}

    // code segment
.segment Code
  // output
// void output(unsigned long dw)
output: {

    // constants

    // variables

    // [3] *screen = main::dw -- _deref_pduc1=vduc2 
  lda #<main.dw
  sta screen
  lda #>main.dw
  sta screen+1
  lda #<main.dw>>$10
  sta screen+2
  lda #>main.dw>>$10
  sta screen+3
  // output::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

