  // Commodore 64 PRG executable file
.file [name="union-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior - union with array member
  // Global constants and variables

    // constants
  .label SIZEOF_UNION_IPV4 = 4
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((unsigned long *)&ipv4) = $12345678 -- _deref_pduc1=vduc2 
  lda #<$12345678
  sta ipv4
  lda #>$12345678
  sta ipv4+1
  lda #<$12345678>>$10
  sta ipv4+2
  lda #>$12345678>>$10
  sta ipv4+3
  // [1] *SCREEN = *((char *)&ipv4+3) -- _deref_pbuc1=_deref_pbuc2 
  sta SCREEN
  // [2] *(SCREEN+1) = *((char *)&ipv4+2) -- _deref_pbuc1=_deref_pbuc2 
  lda ipv4+2
  sta SCREEN+1
  // [3] *(SCREEN+2) = *((char *)&ipv4+1) -- _deref_pbuc1=_deref_pbuc2 
  lda ipv4+1
  sta SCREEN+2
  // [4] *(SCREEN+3) = *((char *)&ipv4) -- _deref_pbuc1=_deref_pbuc2 
  lda ipv4
  sta SCREEN+3
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  ipv4: .fill SIZEOF_UNION_IPV4, 0

