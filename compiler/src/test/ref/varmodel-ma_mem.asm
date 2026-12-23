  // Commodore 64 PRG executable file
.file [name="varmodel-ma_mem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test memory model multiple-assignment/main memory for all variables (here  local variables)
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

    // [0] main::screen = (char *) 1024 -- pbum1=pbuc1 
  // A local pointer 
  lda #<$400
  sta screen
  lda #>$400
  sta screen+1
  // [1] main::i = 0 -- vbum1=vbuc1 
  lda #0
  sta i
// A local counter
  // main::@1
__b1:
  // [2] *main::screen = 'a' -- _deref_pbum1=vbuc1 
  lda #'a'
  ldy screen
  sty.z $fe
  ldy screen+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [3] main::screen = ++ main::screen -- pbum1=_inc_pbum1 
  inc screen
  bne !+
  inc screen+1
!:
  // [4] main::i = ++ main::i -- vbum1=_inc_vbum1 
  inc i
  // [5] if(main::i!=6) goto main::@1 -- vbum1_neq_vbuc1_then_la1 
  lda #6
  cmp i
  bne __b1
  // main::@return
  // [6] return 
  rts
.segment Data
  screen: .word 0
.segment Data
  i: .byte 0
}

    // File Data Internal or Ignore

