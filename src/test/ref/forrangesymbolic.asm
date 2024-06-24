  // Commodore 64 PRG executable file
.file [name="forrangesymbolic.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Range-based for does not recognize symbolic constants.
// The following should work but gives a not-constant exception
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label BITMAP = $2000

    // variables

  .label b = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::b#2 = main::BITMAP+$1fff [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<BITMAP+$1fff
  sta.z b
  lda #>BITMAP+$1fff
  sta.z b+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] *main::b#2 = $5a -- _deref_pbuz1=vbuc1 
  lda #$5a
  ldy #0
  sta (b),y
  // [3] main::b#1 = -- main::b#2 -- pbuz1=_dec_pbuz1 
  lda.z b
  bne !+
  dec.z b+1
!:
  dec.z b
  // [4] if(main::b#1!=main::BITMAP-1) goto main::@1 -- pbuz1_neq_pbuc1_then_la1 
  lda.z b+1
  cmp #>BITMAP-1
  bne __b1
  lda.z b
  cmp #<BITMAP-1
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

