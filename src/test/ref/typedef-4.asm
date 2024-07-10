  // Commodore 64 PRG executable file
.file [name="typedef-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Typedef const/volatile type
  // Global constants and variables

    // constants
  .label c = 'c'
  .label SCREEN = $400

    // variables

  .label v = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [5] *SCREEN = c -- _deref_pbuc1=vbuc2 
  lda #c
  sta SCREEN
  // [6] *(SCREEN+1) = v -- _deref_pbuc1=vbuz1 
  lda.z v
  sta SCREEN+1
  // main::@return
  // [7] return 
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
  // [1] v = 'v' -- vbuz1=vbuc1 
  lda #'v'
  sta.z v
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

