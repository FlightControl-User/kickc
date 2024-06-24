  // Commodore 64 PRG executable file
.file [name="init-volatiles.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Illustrates a problem where volatiles with initializers are initialized outside the main()-routine
  // Global constants and variables

    // constants

    // variables

  .label x = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::@1
__b1:
  // [6] x = ++ x -- vbuz1=_inc_vbuz1 
  inc.z x
  // [7] if(x<$32) goto main::@1 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #$32
  bcc __b1
  // main::@2
  // [8] x = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // main::@return
  // [9] return 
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
  // [1] x = $c -- vbuz1=vbuc1 
  lda #$c
  sta.z x
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [5] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

