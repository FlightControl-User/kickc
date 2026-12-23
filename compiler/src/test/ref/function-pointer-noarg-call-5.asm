  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests calling into arrays of pointers to non-args no-return functions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // fn1
// void fn1()
fn1: {

    // constants
  .label BORDER_COLOR = $d020

    // variables

    // [9] *fn1::BORDER_COLOR = ++ *fn1::BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // fn1::@return
  // [10] return 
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

    // [7] *fn2::BG_COLOR = ++ *fn2::BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // fn2::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label f = 2
  .label i = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
  // main::@2
__b2:
  // [2] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [3] main::$0 = main::i#1 & 1 -- vbuaa=vbuz1_band_vbuc1 
  lda #1
  and.z i
  // [4] main::$2 = main::$0 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // [5] main::f#0 = fns[main::$2] -- pprz1=qprc1_derefidx_vbuaa 
  tay
  lda fns,y
  sta.z f
  lda fns+1,y
  sta.z f+1
  // [6] callexecute *main::f#0  -- call__deref_pprz1 
  jsr icall1
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b2
icall1:
  jmp (f)
}

    // File Data Internal or Ignore
.segment Data
  // declare fns as array 2 of pointer to function (void) returning void
  fns: .word fn1, fn2

