  // Commodore 64 PRG executable file
.file [name="volatile-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test that volatile const vars are turned into load/store
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label ch = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [6] phi from main to main::@1 [phi:main->main::@1]
  // [6] phi main::i#2 = 3 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #3
  // main::@1
__b1:
  // [7] if(main::i#2<7) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #7
  bcc __b2
  // main::@return
  // [8] return 
  rts
  // main::@2
__b2:
  // [9] SCREEN[main::i#2] = ch -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z ch
  sta SCREEN,x
  // [10] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [6] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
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
  // [1] ch = 3 -- vbuz1=vbuc1 
  lda #3
  sta.z ch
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

