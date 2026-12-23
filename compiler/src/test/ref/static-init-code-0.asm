  // Commodore 64 PRG executable file
.file [name="static-init-code-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests static initialization code
// Currently placed outside any function scope and pushed into @begin block.
// To be put into an initializer function.
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label c1 = 2
  .label c2 = 3
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [6] *SCREEN = c1 -- _deref_pbuc1=vbuz1 
  lda.z c1
  sta SCREEN
  // [7] *(SCREEN+1) = c2 -- _deref_pbuc1=vbuz1 
  lda.z c2
  sta SCREEN+1
  // main::@return
  // [8] return 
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
  // [1] c1 = 'o' -- vbuz1=vbuc1 
  lda #'o'
  sta.z c1
  // [2] c2 = 'k' -- vbuz1=vbuc1 
  lda #'k'
  sta.z c2
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

