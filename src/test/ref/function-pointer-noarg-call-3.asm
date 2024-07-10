  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-3.prg", type="prg", segments="Program"]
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

  .label i = 4
  .label main__0 = 2
    // [5] phi from main to main::@1 [phi:main->main::@1]
  // [5] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
  // main::@2
__b2:
  // [6] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [7] getfn::b#0 = main::i#1 -- vbuaa=vbuz1 
  lda.z i
  // [8] call getfn
  jsr getfn
  // [9] getfn::return#0 = getfn::return#3
  // main::@3
  // [10] main::$0 = getfn::return#0
  // [11] callexecute *main::$0  -- call__deref_pprz1 
  jsr icall1
  // [5] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [5] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b2
icall1:
  jmp (main__0)
}

    // code segment
.segment Code
  // getfn
// declare getfn as function (char b) returning pointer to function (void) returning void
// __zp(2) void (*)() getfn(__register(A) char b)
getfn: {

    // constants

    // variables

  .label return = 2
    // [12] getfn::$0 = getfn::b#0 & 1 -- vbuaa=vbuaa_band_vbuc1 
  and #1
  // [13] if(getfn::$0==0) goto getfn::@1 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b1
  // [15] phi from getfn to getfn::@return [phi:getfn->getfn::@return]
  // [15] phi getfn::return#3 = &fn2 [phi:getfn->getfn::@return#0] -- pprz1=pprc1 
  lda #<fn2
  sta.z return
  lda #>fn2
  sta.z return+1
  rts
  // [14] phi from getfn to getfn::@1 [phi:getfn->getfn::@1]
  // getfn::@1
__b1:
  // [15] phi from getfn::@1 to getfn::@return [phi:getfn::@1->getfn::@return]
  // [15] phi getfn::return#3 = &fn1 [phi:getfn::@1->getfn::@return#0] -- pprz1=pprc1 
  lda #<fn1
  sta.z return
  lda #>fn1
  sta.z return+1
  // getfn::@return
  // [16] return 
  rts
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

