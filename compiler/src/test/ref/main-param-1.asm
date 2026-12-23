  // Commodore 64 PRG executable file
.file [name="main-param-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test main() with parameters
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// int main(int argc, char **argv)
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN
  // [1] *(main::SCREEN+1) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

