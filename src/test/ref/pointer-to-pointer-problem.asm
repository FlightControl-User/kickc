  // Commodore 64 PRG executable file
.file [name="pointer-to-pointer-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with pointer to pointer
  // Global constants and variables

    // constants
  .label p1 = 0
  .label p2 = 0

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *(*p1) = *(*p2) -- _deref_(_deref_qwuc1)=_deref_(_deref_qwuc2) 
  ldy.z p2
  sty.z $fe
  ldy.z p2+1
  sty.z $ff
  ldy #0
  lda ($fe),y
  ldy.z p1
  sty.z $fe
  ldy.z p1+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

