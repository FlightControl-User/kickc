  // Commodore 64 PRG executable file
.file [name="inline-asm-refout-var.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates how inline assembler referencing variables is automatically converted to __ma
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 2
    // [0] main::i = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // asm { lda#'a' ldxi staSCREEN,x  }
  lda #'a'
  ldx i
  sta SCREEN,x
  // [2] main::i = ++ main::i -- vbuz1=_inc_vbuz1 
  inc.z i
  // [3] if(main::i!=$b) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z i
  bne __b1
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

