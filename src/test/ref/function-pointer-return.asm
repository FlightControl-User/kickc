  // Commodore 64 PRG executable file
.file [name="function-pointer-return.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating and assigning pointers to non-args return with function value
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label f = 2
    // [9] phi from main to main::@1 [phi:main->main::@1]
  // [9] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
  // main::@2
__b2:
  // [10] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] main::$0 = main::i#1 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [12] if(main::$0==0) goto main::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // [14] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // [14] phi main::f#3 = &fn2 [phi:main::@2->main::@4#0] -- pprz1=pprc1 
  lda #<fn2
  sta.z f
  lda #>fn2
  sta.z f+1
  jmp __b4
  // [13] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
__b3:
  // [14] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // [14] phi main::f#3 = &fn1 [phi:main::@3->main::@4#0] -- pprz1=pprc1 
  lda #<fn1
  sta.z f
  lda #>fn1
  sta.z f+1
  // main::@4
__b4:
  // [15] *main::SCREEN = (char)main::f#3 -- _deref_pbuc1=_byte_pprz1 
  lda.z f
  sta SCREEN
  // [9] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [9] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // fn1
// __register(A) char fn1()
fn1: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0
  .label BORDER_COLOR = $d020

    // variables

    // [4] *fn1::BORDER_COLOR = ++ *fn1::BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // [5] fn1::return#0 = *fn1::BORDER_COLOR -- vbuaa=_deref_pbuc1 
  lda BORDER_COLOR
  // fn1::@return
  // [6] stackidx(char,fn1::OFFSET_STACK_RETURN_0) = fn1::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [7] return 
  rts
}

    // code segment
.segment Code
  // fn2
// __register(A) char fn2()
fn2: {

    // constants
  .const OFFSET_STACK_RETURN_0 = 0
  .label BG_COLOR = $d021

    // variables

    // [0] *fn2::BG_COLOR = ++ *fn2::BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // [1] fn2::return#0 = *fn2::BG_COLOR -- vbuaa=_deref_pbuc1 
  lda BG_COLOR
  // fn2::@return
  // [2] stackidx(char,fn2::OFFSET_STACK_RETURN_0) = fn2::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  // [3] return 
  rts
}

    // File Data Internal or Ignore

