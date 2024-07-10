  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating pointers to non-args no-return functions
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [4] *main::SCREEN = byte0 (unsigned int)&fn1 -- _deref_pbuc1=vbuc2 
  lda #<fn1
  sta SCREEN
  // [5] *(main::SCREEN+1) = byte1 (unsigned int)&fn1 -- _deref_pbuc1=vbuc2 
  lda #>fn1
  sta SCREEN+1
  // [6] *(main::SCREEN+2) = byte0 (unsigned int)&fn2 -- _deref_pbuc1=vbuc2 
  lda #<fn2
  sta SCREEN+2
  // [7] *(main::SCREEN+3) = byte1 (unsigned int)&fn2 -- _deref_pbuc1=vbuc2 
  lda #>fn2
  sta SCREEN+3
  // main::@return
  // [8] return 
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

