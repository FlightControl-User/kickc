  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-12.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests calling through pointers to non-args no-return functions
  // Global constants and variables

    // constants
  .label SIZEOF_POINTER = 2

    // variables

    // code segment
.segment Code
  // myFunc
// void myFunc()
myFunc: {

    // constants
  .label BORDER_COLOR = $d020

    // variables

    // [9] *myFunc::BORDER_COLOR = ++ *myFunc::BORDER_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BORDER_COLOR
  // myFunc::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // myFunc2
// void myFunc2()
myFunc2: {

    // constants
  .label BG_COLOR = $d021

    // variables

    // [7] *myFunc2::BG_COLOR = ++ *myFunc2::BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // myFunc2::@return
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

  .label fn = 2
  .label fn_1 = 4
    // [0] *addrtable = &myFunc -- _deref_qprc1=pprc2 
  lda #<myFunc
  sta addrtable
  lda #>myFunc
  sta addrtable+1
  // [1] *(addrtable+1*SIZEOF_POINTER) = &myFunc2 -- _deref_qprc1=pprc2 
  lda #<myFunc2
  sta addrtable+1*SIZEOF_POINTER
  lda #>myFunc2
  sta addrtable+1*SIZEOF_POINTER+1
  // [2] main::fn#0 = *addrtable -- pprz1=_deref_qprc1 
  lda addrtable
  sta.z fn
  lda addrtable+1
  sta.z fn+1
  // [3] callexecute *main::fn#0  -- call__deref_pprz1 
  jsr icall1
  // main::@1
  // [4] main::fn#1 = *(addrtable+1*SIZEOF_POINTER) -- pprz1=_deref_qprc1 
  lda addrtable+1*SIZEOF_POINTER
  sta.z fn_1
  lda addrtable+1*SIZEOF_POINTER+1
  sta.z fn_1+1
  // [5] callexecute *main::fn#1  -- call__deref_pprz1 
  jsr icall2
  // main::@return
  // [6] return 
  rts
icall1:
  jmp (fn)
icall2:
  jmp (fn_1)
}

    // File Data Internal or Ignore
.segment Data
  addrtable: .fill 2*$100, 0

