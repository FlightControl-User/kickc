  // Commodore 64 PRG executable file
.file [name="library-constructor-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Demonstrates Library Constructor Functionality
// Multiple #pragma constructor_for() constructors
  // Global constants and variables

    // constants

    // variables

  .label SCREEN = 2
  .label sym = 4
    // code segment
.segment Code
  // init_1
// void init_1()
init_1: {

    // constants

    // variables

    // [11] sym = '*' -- vbuz1=vbuc1 
  lda #'*'
  sta.z sym
  // init_1::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // init_2
// void init_2()
init_2: {

    // constants

    // variables

    // [9] SCREEN = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z SCREEN
  lda #>$400
  sta.z SCREEN+1
  // init_2::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [14] call print
  jsr print
  // main::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // print
// void print()
print: {

    // constants

    // variables

    // [16] *SCREEN = sym -- _deref_pbuz1=vbuz2 
  lda.z sym
  ldy #0
  sta (SCREEN),y
  // print::@return
  // [17] return 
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
  // [1] sym = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z sym
  // [2] SCREEN = (char *) 0 -- pbuz1=pbuc1 
  sta.z SCREEN
  sta.z SCREEN+1
  // [3] call init_1
  jsr init_1
  // [4] phi from __start::__init1 to __start::@2 [phi:__start::__init1->__start::@2]
  // __start::@2
  // [5] call init_2
  jsr init_2
  // [6] phi from __start::@2 to __start::@1 [phi:__start::@2->__start::@1]
  // __start::@1
  // [7] call main
  // [13] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

