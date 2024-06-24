  // Commodore 64 PRG executable file
.file [name="const-early-identification.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests that constants are identified early
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label A = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const B = 'b'
  .label addrA = A

    // variables

    // [5] *SCREEN = A -- _deref_pbuc1=vbuz1 
  lda.z A
  sta SCREEN
  // [6] *(SCREEN+1) = main::B -- _deref_pbuc1=vbuc2 
  lda #B
  sta SCREEN+1
  // [7] *(SCREEN+2) = *main::addrA -- _deref_pbuc1=_deref_pbuc2 
  lda.z addrA
  sta SCREEN+2
  // [8] call sub
  jsr sub
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // sub
// void sub()
sub: {

    // constants
  .const C = 'c'

    // variables

    // [10] *(SCREEN+3) = sub::C -- _deref_pbuc1=vbuc2 
  lda #C
  sta SCREEN+3
  // [11] sub::D#0 = A + 1 -- vbuxx=vbuz1_plus_1 
  // Not an early constant (expression)
  ldx.z A
  inx
  // [12] *(SCREEN+4) = sub::D#0 -- _deref_pbuc1=vbuxx 
  stx SCREEN+4
  // sub::@return
  // [13] return 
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
  // [1] A = 'a' -- vbuz1=vbuc1 
  lda #'a'
  sta.z A
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

