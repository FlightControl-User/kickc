  // Commodore 64 PRG executable file
.file [name="cstyle-decl-function-intrinsic.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaration of intrinsic without body
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// Definition of main()
// void main()
main: {

    // constants

    // variables

    // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

