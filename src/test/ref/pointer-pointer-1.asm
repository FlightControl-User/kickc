  // Commodore 64 PRG executable file
.file [name="pointer-pointer-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a simple pointer to a pointer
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
  .label ppb = pb

    // variables

  .label b = 2
  .label pb = 3
    // [0] main::b = 'a' -- vbuz1=vbuc1 
  lda #'a'
  sta.z b
  // [1] main::pb = &main::b -- pbuz1=pbuc1 
  lda #<b
  sta.z pb
  lda #>b
  sta.z pb+1
  // [2] *main::SCREEN = *(*main::ppb) -- _deref_pbuc1=_deref_(_deref_qbuc2) 
  ldy.z ppb
  sty.z $fe
  ldy.z ppb+1
  sty.z $ff
  ldy #0
  lda ($fe),y
  sta SCREEN
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

