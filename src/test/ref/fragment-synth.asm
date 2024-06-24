  // Commodore 64 PRG executable file
.file [name="fragment-synth.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a sub-optimal fragment synthesis
// vbuaa=vbuxx_band_pbuz1_derefidx_vbuc1 < vbuaa=pbuz1_derefidx_vbuc1_band_vbuxx < vbuaa=pbuz1_derefidx_vbuaa_band_vbuxx < vbuaa=pbuz1_derefidx_vbuyy_band_vbuxx < vbuaa=pbuz1_derefidx_vbuyy_band_vbuaa < vbuaa=vbuaa_band_pbuz1_derefidx_vbuyy - clobber:A Y  cycles:11.5
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [0] *((char *) 1104+2) = $f0 -- _deref_pbuc1=vbuc2 
  lda #$f0
  sta $450+2
  // [1] *((char *) 1104+3) = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta $450+3
  // [2] call fct
  // [11] phi from main to fct [phi:main->fct]
  // [11] phi fct::z#2 = (char *) 1104 [phi:main->fct#0] -- pbuz1=pbuc1 
  lda #<$450
  sta.z fct.z
  lda #>$450
  sta.z fct.z+1
  // [11] phi fct::x#2 = $aa [phi:main->fct#1] -- vbuxx=vbuc1 
  ldx #$aa
  jsr fct
  // [3] fct::return#0 = fct::return#2
  // main::@1
  // [4] main::a1#0 = fct::return#0
  // [5] *main::screen = main::a1#0 -- _deref_pbuc1=vbuaa 
  sta screen
  // [6] call fct
  // [11] phi from main::@1 to fct [phi:main::@1->fct]
  // [11] phi fct::z#2 = ++(char *) 1104 [phi:main::@1->fct#0] -- pbuz1=pbuc1 
  lda #<$450+1
  sta.z fct.z
  lda #>$450+1
  sta.z fct.z+1
  // [11] phi fct::x#2 = $55 [phi:main::@1->fct#1] -- vbuxx=vbuc1 
  ldx #$55
  jsr fct
  // [7] fct::return#1 = fct::return#2
  // main::@2
  // [8] main::a2#0 = fct::return#1
  // [9] *(main::screen+1) = main::a2#0 -- _deref_pbuc1=vbuaa 
  sta screen+1
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // fct
// __register(A) char fct(__register(X) char x, __zp(2) char *z)
fct: {

    // constants

    // variables

  .label z = 2
    // [12] fct::return#2 = fct::x#2 & fct::z#2[2] -- vbuaa=vbuxx_band_pbuz1_derefidx_vbuc1 
  ldy #2
  txa
  and (z),y
  // fct::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

