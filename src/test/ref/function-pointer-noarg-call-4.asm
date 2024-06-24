  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating, assigning returning and calling pointers to non-args no-return functions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 2
    // [3] phi from main to main::@1 [phi:main->main::@1]
  // [3] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
  // main::@2
__b2:
  // [4] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [5] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [6] callexecute fn1  -- call_vprc1 
  jsr fn1
  // [3] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [3] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants
  .label BORDER_COLOR = $d020

    // variables

    // [0] *fn1::BORDER_COLOR = ++ *fn1::BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // fn1::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

