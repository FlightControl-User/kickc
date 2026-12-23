  // Commodore 64 PRG executable file
.file [name="inline-asm-uses-problem-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates problem with inline ASM usages - and early-detect constants
// zp2 should be forced to live at address $fc - but is identified to be constant by Pass1EarlyConstantIdentification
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
  .label zp2 = $fc

    // [0] main::zp2 = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z zp2
  lda #>$400
  sta.z zp2+1
  // [1] main::zp2[1] = '*' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'*'
  ldy #1
  sta (zp2),y
  // asm { lda#$28 stazp2  }
  lda #$28
  sta zp2
  // [3] main::zp2[2] = '*' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'*'
  ldy #2
  sta (zp2),y
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

