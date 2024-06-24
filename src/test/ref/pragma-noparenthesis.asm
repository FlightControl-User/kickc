  // Commodore VIC 20 unexpanded executable PRG file
.file [name="pragma-noparenthesis.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$1001]
.segmentdef Code [start=$100d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test #pragma without parenthesis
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

    // [8] *(SCREEN+1) = 'b' -- _deref_pbuc1=vbuc2 
  lda #'b'
  sta SCREEN+1
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // init
// void init()
init: {

    // constants

    // variables

    // [6] *SCREEN = 'a' -- _deref_pbuc1=vbuc2 
  lda #'a'
  sta SCREEN
  // init::@return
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

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] call init
  jsr init
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

