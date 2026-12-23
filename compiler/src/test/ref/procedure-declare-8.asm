  // Commodore 64 PRG executable file
.file [name="procedure-declare-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Pointer to procedure
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // proc1
// void proc1()
proc1: {

    // constants

    // variables

    // [7] *SCREEN = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta SCREEN
  // proc1::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // proc2
// void proc2()
proc2: {

    // constants

    // variables

    // [5] *(SCREEN+1) = 'b' -- _deref_pbuc1=vbuc2 
  lda #'b'
  sta SCREEN+1
  // proc2::@return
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

    // [1] callexecute proc1  -- call_vprc1 
  jsr proc1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] callexecute proc2  -- call_vprc1 
  jsr proc2
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

