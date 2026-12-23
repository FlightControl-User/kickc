  // Commodore 64 PRG executable file
.file [name="ducks-loop211.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
/// @file
/// PEEK and POKE macros for those who want to write BASIC code in C
///
/// Based on https://github.com/cc65/cc65/blob/master/include/peekpoke.h
  // Global constants and variables

    // constants
  .label brick = $e6

    // variables

    // code segment
.segment Code
  // chrout
// void chrout(__zp(3) volatile char petscii)
chrout: {

    // constants

    // variables

  .label petscii = 2
    // asm { ldapetscii jsr$ffd2  }
  lda petscii
  jsr $ffd2
  // chrout::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label k = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::k#2 = 1 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #1
  sta.z k
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::k#2 = main::k#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = main::k#2 << 2 -- vbuaa=vbuz1_rol_2 
  lda.z k
  asl
  asl
  // [3] *((char *) 211) = main::$0 -- _deref_pbuc1=vbuaa 
  sta.z $d3
  // [4] chrout::petscii = brick -- vbuz1=vbuc1 
  lda #brick
  sta.z chrout.petscii
  // [5] call chrout
  jsr chrout
  // main::@2
  // [6] main::k#1 = ++ main::k#2 -- vbuz1=_inc_vbuz1 
  inc.z k
  // [7] if(main::k#1<5) goto main::@1 -- vbuz1_lt_vbuc1_then_la1 
  lda.z k
  cmp #5
  bcc __b1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

