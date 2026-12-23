  // Commodore 64 PRG executable file
.file [name="function-pointer-return-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Calling a function pointer with return value
// Reference the function without &, Call it without *
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  .label RASTER = $d012
  .label BORDER = $d020

    // variables

    // code segment
.segment Code
  // fn1
// __register(A) char fn1()
fn1: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

    // [8] fn1::return#0 = *RASTER -- vbuaa=_deref_pbuc1 
  lda RASTER
  // fn1::@return
  // [9] stackidx(char,fn1::OFFSET_STACK_RETURN_0) = fn1::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [10] return 
  rts
}

    // code segment
.segment Code
  // fn2
// char fn2()
fn2: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0
  .const return = 0

    // variables

    // fn2::@return
  // [6] stackidx(char,fn2::OFFSET_STACK_RETURN_0) = fn2::return#0 -- _stackidxbyte_vbuc1=vbuc2 
  lda #return
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [7] return 
  rts
}

    // code segment
.segment Code
  // set_border
// void set_border(__zp(2) char (*fn)())
set_border: {

    // constants

    // variables

  .label fn = 2
    // sideeffect stackpushpadding(1) -- _stackpushpadding_1 
  pha
  // [13] callexecute *set_border::fn#2  -- call__deref_pprz1 
  jsr icall1
  // [14] set_border::$0 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // set_border::@1
  // [15] *BORDER = set_border::$0 -- _deref_pbuc1=vbuaa 
  // Call pointer to a function without *
  sta BORDER
  // set_border::@return
  // [16] return 
  rts
icall1:
  jmp (fn)
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main main::@2 to main::@1 [phi:main/main::@2->main::@1]
  // main::@1
__b1:
  // [2] call set_border
// Create pointer to function without &
  // [11] phi from main::@1 to set_border [phi:main::@1->set_border]
  // [11] phi set_border::fn#2 = &fn1 [phi:main::@1->set_border#0] -- pprz1=pprc1 
  lda #<fn1
  sta.z set_border.fn
  lda #>fn1
  sta.z set_border.fn+1
  jsr set_border
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [4] call set_border
  // [11] phi from main::@2 to set_border [phi:main::@2->set_border]
  // [11] phi set_border::fn#2 = &fn2 [phi:main::@2->set_border#0] -- pprz1=pprc1 
  lda #<fn2
  sta.z set_border.fn
  lda #>fn2
  sta.z set_border.fn+1
  jsr set_border
  jmp __b1
}

    // File Data Internal or Ignore

