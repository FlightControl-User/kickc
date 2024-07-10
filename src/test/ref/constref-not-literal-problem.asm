  // Commodore 64 PRG executable file
.file [name="constref-not-literal-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(copy)
    // File Comments
// Demonstrates a problem where constant references are not literal
  // Global constants and variables

    // constants
  .label B = $8000

    // variables

    // code segment
.segment Code
  // copy
// Copy a byte if the destination is after the source
// void copy(void *destination, void *source)
copy: {

    // constants
  .label destination = B
  .label source = A
  .label src = source
  .label dst = destination

    // variables

    // [0] if((unsigned int)copy::destination#0<=(unsigned int)copy::source#0) goto copy::@return -- vwuc1_le_vwuc2_then_la1 
  lda #>destination
  cmp #>source
  bne !+
  lda #<destination
  cmp #<source
  beq __breturn
!:
  bcc __breturn
  // copy::@1
  // [1] *copy::dst#0 = *copy::src#0 -- _deref_pbuc1=_deref_pbuc2 
  lda src
  sta dst
  // copy::@return
__breturn:
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  A: .text "qwe"
  .byte 0

