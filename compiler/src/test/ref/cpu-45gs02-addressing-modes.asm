  .cpu _45gs02// Commodore 64 PRG executable file
.file [name="cpu-45gs02-addressing-modes.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the different ASM addressing modes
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

    // asm { inx lda#$12 phw#$1234 lda$12 lda$12,x ldx$12,y lda($12,x) lda($12),y ora($12),z lda($12,sp),y lda$1234 lda$1234,x lda$1234,y beqlbl1 lbeqfar bbr0$12,lbl2 lbl1: jmp($1234) lbl2: jmp($1234,x) lbl3: ldq($12),z lda(($12)),z ldq(($12)),z stq(($12))  }
  inx
  lda #$12
  phw #$1234
  lda.z $12
  lda.z $12,x
  ldx.z $12,y
  lda ($12,x)
  lda ($12),y
  ora ($12),z
  lda ($12,sp),y
  lda $1234
  lda $1234,x
  lda $1234,y
  beq lbl1
  lbeq far
  bbr0 $12,lbl2
lbl1:
  jmp ($1234)
lbl2:
  jmp ($1234,x)
lbl3:
  ldq ($12),z
  lda (($12)),z
  ldq (($12)),z
  stq (($12))
  // main::@return
  // [1] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
.pc = $2000 "far"
  far: .byte $60

