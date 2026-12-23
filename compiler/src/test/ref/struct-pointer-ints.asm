  // Commodore 64 PRG executable file
.file [name="struct-pointer-ints.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates missing fragment _deref_pwuc1=_deref_pwuc1_plus_vwuc2
// https://gitlab.com/camelot/kickc/-/issues/435 reported by G.B.
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_MYSTRUCT = 4

    // variables

    // code segment
.segment Code
  // update
// void update(struct myStruct *s, unsigned int size)
update: {

    // constants
  .const size = $3e8
  .label s = main.s

    // variables

    // [3] *((unsigned int *)update::s#0) = *((unsigned int *)update::s#0) + update::size#0 -- _deref_pwuc1=_deref_pwuc1_plus_vwuc2 
  lda.z s
  clc
  adc #<size
  sta.z s
  lda.z s+1
  adc #>size
  sta.z s+1
  // update::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // main
// int main()
main: {

    // constants

    // variables

  .label s = 2
    // [0] *(&main::s) = memset(struct myStruct, SIZEOF_STRUCT_MYSTRUCT) -- _deref_pssc1=_memset_vbuc2 
  ldy #SIZEOF_STRUCT_MYSTRUCT
  lda #0
!:
  dey
  sta s,y
  bne !-
  // [1] call update
  jsr update
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

