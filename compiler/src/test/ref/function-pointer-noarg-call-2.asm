  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating, assigning and calling pointers to non-args no-return functions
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

  .label f = 2
  .label i = 4
    // [5] phi from main to main::@1 [phi:main->main::@1]
  // [5] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
  // main::@2
__b2:
  // [6] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [7] main::$0 = main::i#1 & 1 -- vbuaa=vbuz1_band_vbuc1 
  lda #1
  and.z i
  // [8] if(main::$0==0) goto main::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // [10] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // [10] phi main::f#3 = &fn2 [phi:main::@2->main::@4#0] -- pprz1=pprc1 
  lda #<fn2
  sta.z f
  lda #>fn2
  sta.z f+1
  jmp __b4
  // [9] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
__b3:
  // [10] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // [10] phi main::f#3 = &fn1 [phi:main::@3->main::@4#0] -- pprz1=pprc1 
  lda #<fn1
  sta.z f
  lda #>fn1
  sta.z f+1
  // main::@4
__b4:
  // [11] callexecute *main::f#3  -- call__deref_pprz1 
  jsr icall1
  // [5] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [5] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b2
icall1:
  jmp (f)
}

    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants
  .label BORDER_COLOR = $d020

    // variables

    // [2] *fn1::BORDER_COLOR = ++ *fn1::BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // fn1::@return
  // [3] return 
  rts
}

    // code segment
.segment Code
  // fn2
// void fn2()
fn2: {

    // constants
  .label BG_COLOR = $d021

    // variables

    // [0] *fn2::BG_COLOR = ++ *fn2::BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // fn2::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

