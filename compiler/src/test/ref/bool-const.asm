  // Commodore 64 PRG executable file
.file [name="bool-const.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A Minimal test of boolean constants.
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

    // [1] call bool_const_if
  // [7] phi from main to bool_const_if [phi:main->bool_const_if]
  jsr bool_const_if
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call bool_const_vars
  // [10] phi from main::@1 to bool_const_vars [phi:main::@1->bool_const_vars]
  jsr bool_const_vars
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call bool_const_inline
  // [13] phi from main::@2 to bool_const_inline [phi:main::@2->bool_const_inline]
  jsr bool_const_inline
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // bool_const_if
// A constant boolean inside an if()
// void bool_const_if()
bool_const_if: {

    // constants

    // variables

    // bool_const_if::@1
  // [8] *SCREEN = 't' -- _deref_pbuc1=vbuc2 
  lda #'t'
  sta SCREEN
  // bool_const_if::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // bool_const_vars
// A bunch of constant boolean vars (used in an if)
// void bool_const_vars()
bool_const_vars: {

    // constants

    // variables

    // bool_const_vars::@1
  // [11] *(SCREEN+1) = 'f' -- _deref_pbuc1=vbuc2 
  lda #'f'
  sta SCREEN+1
  // bool_const_vars::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // bool_const_inline
// A constant boolean inside an if()
// void bool_const_inline()
bool_const_inline: {

    // constants

    // variables

    // bool_const_inline::@1
  // [14] *(SCREEN+2) = 't' -- _deref_pbuc1=vbuc2 
  lda #'t'
  sta SCREEN+2
  // bool_const_inline::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

