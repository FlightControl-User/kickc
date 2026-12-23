  // Commodore 64 PRG executable file
.file [name="makelong4-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test MAKELONG4() with constants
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

    // [0] *main::SCREEN = 1*$1000000+2*$10000+3*$100+4 -- _deref_pduc1=vduc2 
  lda #<1*$1000000+2*$10000+3*$100+4
  sta SCREEN
  lda #>1*$1000000+2*$10000+3*$100+4
  sta SCREEN+1
  lda #<1*$1000000+2*$10000+3*$100+4>>$10
  sta SCREEN+2
  lda #>1*$1000000+2*$10000+3*$100+4>>$10
  sta SCREEN+3
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

