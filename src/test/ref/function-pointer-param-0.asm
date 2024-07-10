  // Commodore 64 PRG executable file
.file [name="function-pointer-param-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test function pointers with parameters
// Currently the parameter is not transferred properly
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  .label SCREEN = $400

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
    // [10] phi from main to main::@1 [phi:main->main::@1]
  // [10] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [11] if(main::i#2<$a0) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #$a0
  bcc __b2
  // main::@return
  // [12] return 
  rts
  // main::@2
__b2:
  // [13] main::$1 = main::i#2 & 1 -- vbuaa=vbuz1_band_vbuc1 
  lda #1
  and.z i
  // [14] if(main::$1!=0) goto main::@3 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b3
  // main::@7
  // [15] stackpush(char) = main::i#2 -- _stackpushbyte_=vbuz1 
  lda.z i
  pha
  // [16] callexecute fn3  -- call_vprc1 
  jsr fn3
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // main::@4
__b4:
  // [18] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [10] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [10] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [19] main::$5 = main::i#2 & 3 -- vbuaa=vbuz1_band_vbuc1 
  lda #3
  and.z i
  // [20] if(main::$5==1) goto main::@5 -- vbuaa_eq_vbuc1_then_la1 
  cmp #1
  beq __b5
  // [22] phi from main::@3 to main::@6 [phi:main::@3->main::@6]
  // [22] phi main::f#3 = &fn2 [phi:main::@3->main::@6#0] -- pprz1=pprc1 
  lda #<fn2
  sta.z f
  lda #>fn2
  sta.z f+1
  jmp __b6
  // [21] phi from main::@3 to main::@5 [phi:main::@3->main::@5]
  // main::@5
__b5:
  // [22] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // [22] phi main::f#3 = &fn1 [phi:main::@5->main::@6#0] -- pprz1=pprc1 
  lda #<fn1
  sta.z f
  lda #>fn1
  sta.z f+1
  // main::@6
__b6:
  // [23] stackpush(char) = main::i#2 -- _stackpushbyte_=vbuz1 
  lda.z i
  pha
  // [24] callexecute *main::f#3  -- call__deref_pprz1 
  jsr icall2
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  jmp __b4
icall2:
  jmp (f)
}

    // code segment
.segment Code
  // fn1
// void fn1(__register(A) char c)
fn1: {

    // constants
  .const OFFSET_STACK_C = 0

    // variables

    // [6] fn1::c#0 = stackidx(char,fn1::OFFSET_STACK_C) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_C,x
  // [7] SCREEN[fn1::c#0] = 'a' -- pbuc1_derefidx_vbuaa=vbuc2 
  tay
  lda #'a'
  sta SCREEN,y
  // fn1::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // fn2
// void fn2(__register(A) char d)
fn2: {

    // constants
  .const OFFSET_STACK_D = 0

    // variables

    // [3] fn2::d#0 = stackidx(char,fn2::OFFSET_STACK_D) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_D,x
  // [4] SCREEN[fn2::d#0] = 'b' -- pbuc1_derefidx_vbuaa=vbuc2 
  tay
  lda #'b'
  sta SCREEN,y
  // fn2::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // fn3
// void fn3(__register(A) char e)
fn3: {

    // constants
  .const OFFSET_STACK_E = 0

    // variables

    // [0] fn3::e#0 = stackidx(char,fn3::OFFSET_STACK_E) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_E,x
  // [1] SCREEN[fn3::e#0] = 'c' -- pbuc1_derefidx_vbuaa=vbuc2 
  tay
  lda #'c'
  sta SCREEN,y
  // fn3::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

