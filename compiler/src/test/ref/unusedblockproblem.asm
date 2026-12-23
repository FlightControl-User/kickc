  // Commodore 64 PRG executable file
.file [name="unusedblockproblem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Problem with eliminating unused blocks/vars after the infinite loop (symbol line#2 not removed from symbol table)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // main::@1
__b1:
  // [1] *main::SCREEN = ++ *main::SCREEN -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN
  jmp __b1
}

    // File Data Internal or Ignore

