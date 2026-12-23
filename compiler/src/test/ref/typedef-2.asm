  // Commodore 64 PRG executable file
.file [name="typedef-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label ptr = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [5] *SCREEN = byte0 (unsigned int)&ptr+$32 -- _deref_pbuc1=vbuc2 
  lda #<ptr+$32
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
  // [1] ptr = (char *) 4096 -- pbuz1=pbuc1 
  lda #<$1000
  sta.z ptr
  lda #>$1000
  sta.z ptr+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

