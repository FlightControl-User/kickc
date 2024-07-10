  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating, assigning and calling pointers to non-args no-return functions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants
  .label BORDER_COLOR = $d020

    // variables

    // [3] *fn1::BORDER_COLOR = ++ *fn1::BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // fn1::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] callexecute fn1  -- call_vprc1 
  jsr fn1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

