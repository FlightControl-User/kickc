  // Commodore 64 PRG executable file
.file [name="nomodify-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test that a volatile nomodify-variable works as expected
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label i = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [5] *SCREEN = i -- _deref_pbuc1=vbuz1 
  lda.z i
  sta SCREEN
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] i = 7 -- vbuz1=vbuc1 
  lda #7
  sta.z i
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

