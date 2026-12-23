  // Commodore 64 PRG executable file
.file [name="main-param-0.prg", type="prg", segments="Program"]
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

    // variables

    // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

