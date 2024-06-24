  // Commodore 64 PRG executable file
.file [name="array-16bit-init.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates wrong padding for non-byte arrays.
// https://gitlab.com/camelot/kickc/-/issues/497
  // Global constants and variables

    // constants
  .label SIZEOF_POINTER = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::c#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::c#2<$1f*SIZEOF_POINTER/SIZEOF_POINTER) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$1f*SIZEOF_POINTER/SIZEOF_POINTER
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$3 = main::c#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [5] levelRowOff[main::$3] = (char *) 12345 -- qbuc1_derefidx_vbuaa=pbuc2 
  tay
  lda #<$3039
  sta levelRowOff,y
  lda #>$3039
  sta levelRowOff+1,y
  // [6] main::c#1 = ++ main::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::c#2 = main::c#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  levelRowOff: .word 1, 2, 3
  .fill 2*$1c, 0

