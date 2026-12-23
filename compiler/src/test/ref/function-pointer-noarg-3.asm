  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating and assigning pointers to non-args no-return functions - plus inline kickasm-based calling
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
    // [4] main::f = (void (*)()) 0 -- pprz1=pprc1 
  lda #<0
  sta.z f
  sta.z f+1
  // [5] phi from main to main::@1 [phi:main->main::@1]
  // [5] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  tax
  // main::@1
  // main::@2
__b2:
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] main::$0 = main::i#1 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [8] if(main::$0==0) goto main::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b3
  // main::@5
  // [9] main::f = &fn2 -- pprz1=pprc1 
  lda #<fn2
  sta.z f
  lda #>fn2
  sta.z f+1
  // main::@4
__b4:
  // kickasm( uses main::f uses ff) {{ jsr ff          }}
  jsr ff
        
  // [5] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [5] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b2
  // main::@3
__b3:
  // [11] main::f = &fn1 -- pprz1=pprc1 
  lda #<fn1
  sta.z f
  lda #>fn1
  sta.z f+1
  jmp __b4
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
.segment Data
// Inline KickAsm function
ff:
jmp (main.f)


