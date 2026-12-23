  // Commodore 64 PRG executable file
.file [name="address-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test that address vars are turned into load/store and located at hardcoded addresses
// Hard-coded zero-page address - global variable
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label i = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // main::@1
__b1:
  // [6] if(i<7) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #7
  bcc __b2
  // main::@return
  // [7] return 
  rts
  // main::@2
__b2:
  // [8] SCREEN[i] = i -- pbuc1_derefidx_vbuz1=vbuz1 
  ldy.z i
  tya
  sta SCREEN,y
  // [9] i = ++ i -- vbuz1=_inc_vbuz1 
  inc.z i
  jmp __b1
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] i = 3 -- vbuz1=vbuc1 
  lda #3
  sta.z i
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

