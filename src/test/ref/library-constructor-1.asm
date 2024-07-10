  // Commodore 64 PRG executable file
.file [name="library-constructor-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Demonstrates Library Constructor Functionality
// #pragma constructor_for() declares named constructors for other symbols
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label my_value = 2
    // code segment
.segment Code
  // my_init
// void my_init()
my_init: {

    // constants

    // variables

    // [6] my_value = '*' -- vbuz1=vbuc1 
  lda #'*'
  sta.z my_value
  // my_init::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [9] call print
  jsr print
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // print
// void print()
print: {

    // constants

    // variables

    // [11] *SCREEN = my_value -- _deref_pbuc1=vbuz1 
  lda.z my_value
  sta SCREEN
  // print::@return
  // [12] return 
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
  // [1] my_value = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z my_value
  // [2] call my_init
  jsr my_init
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  // [8] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

