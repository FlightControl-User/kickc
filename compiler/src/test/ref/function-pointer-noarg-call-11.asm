  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-11.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests calling through pointers to non-args no-return functions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // myFunc
// void myFunc()
myFunc: {

    // constants
  .label BORDER_COLOR = $d020

    // variables

    // [7] *myFunc::BORDER_COLOR = ++ *myFunc::BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // myFunc::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // myFunc2
// void myFunc2()
myFunc2: {

    // constants
  .label BG_COLOR = $d021

    // variables

    // [5] *myFunc2::BG_COLOR = ++ *myFunc2::BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // myFunc2::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] callexecute myFunc  -- call_vprc1 
  jsr myFunc
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] callexecute myFunc2  -- call_vprc1 
  jsr myFunc2
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

