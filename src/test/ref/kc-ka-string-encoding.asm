  // Commodore 64 PRG executable file
.file [name="kc-ka-string-encoding.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// int main()
main: {

    // constants

    // variables

    // [0] *(strTemp+2) = 'e'pm -- _deref_pbuc1=vbuc2 
.encoding "petscii_mixed"
  lda #'e'
  sta strTemp+2
  // [1] *(strTemp+3) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta strTemp+3
  // asm { ldy#0 loop: ldastrTemp,y beqdone jsr$FFD2 iny jmploop done:  }
  tay
loop:
  lda strTemp,y
  beq done
  jsr $ffd2
  iny
  jmp loop
done:
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  strTemp: .text "v=X"
  .byte 0

