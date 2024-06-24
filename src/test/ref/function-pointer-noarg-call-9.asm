  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests calling into a function pointer which modifies global volatile
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants

    // variables

    // [5] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // fn1::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [8] callexecute fn1  -- call_vprc1 
  jsr fn1
  // main::@1
  // [9] SCREEN[idx] = 'a' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #'a'
  ldy.z idx
  sta SCREEN,y
  // [10] callexecute fn1  -- call_vprc1 
  jsr fn1
  // main::@2
  // [11] SCREEN[idx] = 'a' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #'a'
  ldy.z idx
  sta SCREEN,y
  // main::@return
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
  // [1] idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [7] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

