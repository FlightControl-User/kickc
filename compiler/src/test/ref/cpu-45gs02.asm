  .cpu _45gs02// Commodore 64 PRG executable file
.file [name="cpu-45gs02.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the 45GS02 CPU
// A program that uses 45GS02 instructions
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label addend = 2
  .label i = 6
  .label sum = 7
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::addend#2 = $1e240 [phi:main->main::@1#0] -- vduz1=vduc1 
  lda #<$1e240
  sta.z addend
  lda #>$1e240
  sta.z addend+1
  lda #<$1e240>>$10
  sta.z addend+2
  lda #>$1e240>>$10
  sta.z addend+3
  // [1] phi main::sum#2 = 0 [phi:main->main::@1#1] -- vduz1=vduc1 
  lda #<0
  sta.z sum
  sta.z sum+1
  lda #<0>>$10
  sta.z sum+2
  lda #>0>>$10
  sta.z sum+3
  // [1] phi main::i#2 = 0 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  ldz #0
  stz.z i
  // main::@1
__b1:
  // [2] if(main::i#2<$64) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #$64
  bcc __b2
  // main::@3
  // [3] *SCREEN = main::sum#2 -- _deref_pduc1=vduz1 
  ldq.z sum
  stq SCREEN
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::sum#1 = main::sum#2 + main::addend#2 -- vduz1=vduz1_plus_vduz2 
  clc
  ldq.z sum
  adcq.z addend
  stq.z sum
  // [6] main::addend#1 = main::addend#2 + main::i#2 -- vduz1=vduz1_plus_vbuz2 
  // will utilize ADQ/STQ
  lda.z i
  clc
  adc.z addend
  sta.z addend
  lda.z addend+1
  adc #0
  sta.z addend+1
  lda.z addend+2
  adc #0
  sta.z addend+2
  lda.z addend+3
  adc #0
  sta.z addend+3
  // [7] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::addend#2 = main::addend#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::sum#2 = main::sum#1 [phi:main::@2->main::@1#1] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#2] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

