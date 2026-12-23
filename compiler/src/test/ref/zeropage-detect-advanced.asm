  // Commodore 64 PRG executable file
.file [name="zeropage-detect-advanced.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem where absolute addressing is used for zeropage-access
// This is caused by the compiler believing the pointer is into memory" (not knowing the upper part is 0x00 )
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label c = t

    // variables

  .label t = 2
    // [0] main::t = 0 -- vduz1=vduc1 
  lda #<0
  sta.z t
  sta.z t+1
  lda #<0>>$10
  sta.z t+2
  lda #>0>>$10
  sta.z t+3
  // [1] *((char *) 1024) = *main::c -- _deref_pbuc1=_deref_pbuc2 
  lda.z c
  sta $400
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

