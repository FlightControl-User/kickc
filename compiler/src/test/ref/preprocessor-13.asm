  // Commodore 64 PRG executable file
.file [name="preprocessor-13.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the preprocessor
// No whitespace allowed between macro name and parenthesis when defining function-like macro
// http://www-tcad.stanford.edu/local/DOC/cpp_11.html
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// Define FOO to take an argument and expand into double the argument
// Define BAR to take no argument and always expand into (x) + 2 * (x).
// void main()
main: {

    // constants
  .const x = 7
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = 2*1 -- _deref_pbuc1=vbuc2 
  // Call without spaces
  lda #2*1
  sta SCREEN
  // [1] *(main::SCREEN+1) = 2*2 -- _deref_pbuc1=vbuc2 
  // Call with spaces
  lda #2*2
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = main::x+2*main::x -- _deref_pbuc1=vbuc2 
  // Call macro without parameters
  lda #x+2*x
  sta SCREEN+2
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

