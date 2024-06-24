  // Commodore 64 PRG executable file
.file [name="test-comments-global.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests that global variables with initializer gets their comments
  // Global constants and variables

    // constants

    // variables

  .label screen = 2
    // code segment
.segment Code
  // main
// The program entry point
// void main()
main: {

    // constants

    // variables

    // [5] *screen = 'a' -- _deref_pbuz1=vbuc1 
  // Put 'a' in screen
  lda #'a'
  ldy #0
  sta (screen),y
  // [6] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [7] *screen = 'a' -- _deref_pbuz1=vbuc1 
  // Put another 'a' in screen
  lda #'a'
  ldy #0
  sta (screen),y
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
  // [1] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

