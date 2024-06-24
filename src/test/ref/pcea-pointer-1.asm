  // Commodore 64 PRG executable file
.file [name="pcea-pointer-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// These pointers lives on zeropage
// KickAss should be able to add .z to the STAs
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  .label _s1 = $ee
  .label _s2 = $ef

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *_s1 = 7 -- _deref_pbuc1=vbuc2 
  lda #7
  sta.z _s1
  // [1] *_s2 = $32c -- _deref_pwuc1=vwuc2 
  lda #<$32c
  sta.z _s2
  lda #>$32c
  sta.z _s2+1
  // [2] *(_s2-1*SIZEOF_UNSIGNED_INT) = $32c -- _deref_pwuc1=vwuc2 
  lda #<$32c
  sta.z _s2-1*SIZEOF_UNSIGNED_INT
  lda #>$32c
  sta.z _s2-1*SIZEOF_UNSIGNED_INT+1
  // [3] phi from main to main::@1 [phi:main->main::@1]
  // [3] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [4] if(main::i#2<4) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #4
  bcc __b2
  // main::@return
  // [5] return 
  rts
  // main::@2
__b2:
  // [6] _s1[main::i#2] = $c -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #$c
  sta.z _s1,x
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [3] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [3] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

