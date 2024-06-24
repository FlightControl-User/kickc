  // Commodore 64 PRG executable file
.file [name="for-ever.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a for() loop that runs forever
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

    // main::@1
__b1:
  // [1] *SCREEN = ++ *SCREEN -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN
  jmp __b1
}

    // File Data Internal or Ignore

