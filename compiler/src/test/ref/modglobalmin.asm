  // Commodore 64 PRG executable file
.file [name="modglobalmin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

    // [1] call inccnt
  // [8] phi from main to inccnt [phi:main->inccnt]
  // [8] phi cnt#13 = 0 [phi:main->inccnt#0] -- vbuxx=vbuc1 
  ldx #0
  jsr inccnt
  // main::@1
  // [2] *SCREEN = cnt#14 -- _deref_pbuc1=vbuxx 
  stx SCREEN
  // [3] cnt#1 = ++ cnt#14 -- vbuxx=_inc_vbuxx 
  inx
  // [4] call inccnt
  // [8] phi from main::@1 to inccnt [phi:main::@1->inccnt]
  // [8] phi cnt#13 = cnt#1 [phi:main::@1->inccnt#0] -- register_copy 
  jsr inccnt
  // main::@2
  // [5] cnt#12 = ++ cnt#14 -- vbuxx=_inc_vbuxx 
  inx
  // [6] *(SCREEN+1) = cnt#12 -- _deref_pbuc1=vbuxx 
  stx SCREEN+1
  // main::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // inccnt
// void inccnt()
inccnt: {

    // constants

    // variables

    // [9] cnt#14 = ++ cnt#13 -- vbuxx=_inc_vbuxx 
  inx
  // inccnt::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

