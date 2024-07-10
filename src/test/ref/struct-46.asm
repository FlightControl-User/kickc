  // Commodore 64 PRG executable file
.file [name="struct-46.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// https://gitlab.com/camelot/kickc/-/issues/587
// Creating variable instances of structs with array members fails to compile
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_OTHER = 2
  .label SIZEOF_STRUCT_NETCONFIG = $60
  .label OUT = $8000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *(&main::x) = memset(struct other, SIZEOF_STRUCT_OTHER) -- _deref_pssc1=_memset_vbuc2 
  ldy #SIZEOF_STRUCT_OTHER
  lda #0
!:
  dey
  sta x,y
  bne !-
  // [1] *(&main::a) = memcpy(*(&$0), struct netconfig, SIZEOF_STRUCT_NETCONFIG) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_NETCONFIG
!:
  lda __0-1,y
  sta a-1,y
  dey
  bne !-
  // [2] *OUT = *((char *)&main::a) -- _deref_pbuc1=_deref_pbuc2 
  lda a
  sta OUT
  // [3] *(&main::b) = memset(struct netconfig, SIZEOF_STRUCT_NETCONFIG) -- _deref_pssc1=_memset_vbuc2 
  ldy #SIZEOF_STRUCT_NETCONFIG
  lda #0
!:
  dey
  sta b,y
  bne !-
  // main::@return
  // [4] return 
  rts
.segment Data
  x: .fill SIZEOF_STRUCT_OTHER, 0
.segment Data
  a: .fill SIZEOF_STRUCT_NETCONFIG, 0
.segment Data
  b: .fill SIZEOF_STRUCT_NETCONFIG, 0
}

    // File Data Internal or Ignore
.segment Data
  __0: .text "123"
  .byte 0
  .fill $1c, 0
  .text "abc"
  .byte 0
  .fill $3c, 0

