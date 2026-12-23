  // Commodore 64 PRG executable file
.file [name="register-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test declaring a variable as at a hard-coded register
// hard-coded register parameter
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label idx = 3
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [5] print::ch = 'c' -- vbuz1=vbuc1 
  lda #'c'
  sta.z print.ch
  // [6] call print
  jsr print
  // main::@1
  // [7] print::ch = 'm' -- vbuz1=vbuc1 
  lda #'m'
  sta.z print.ch
  // [8] call print
  jsr print
  // main::@2
  // [9] print::ch = 'l' -- vbuz1=vbuc1 
  lda #'l'
  sta.z print.ch
  // [10] call print
  jsr print
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) volatile char ch)
print: {

    // constants

    // variables

  .label ch = 2
    // kickasm( uses print::ch) {{  }}
  // Force usage of ch
  
  // asm { ldxidx staSCREEN,x incidx  }
  ldx idx
  sta SCREEN,x
  inc idx
  // print::@return
  // [14] return 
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
  // [1] idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

