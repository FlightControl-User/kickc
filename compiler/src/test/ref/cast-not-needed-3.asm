  // Commodore 64 PRG executable file
.file [name="cast-not-needed-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a cast that is not needed
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label DSP = $400

    // variables

  .label getScreen1_return = 2
  .label spritePtr1_main__0 = 2
    // main::getScreen1
  // [1] main::getScreen1_return#0 = *screens -- pbuz1=_deref_qbuc1 
  lda screens
  sta.z getScreen1_return
  lda screens+1
  sta.z getScreen1_return+1
  // main::spritePtr1
  // [2] main::spritePtr1_$0 = main::getScreen1_return#0 + $378 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z spritePtr1_main__0
  clc
  adc #<$378
  sta.z spritePtr1_main__0
  lda.z spritePtr1_main__0+1
  adc #>$378
  sta.z spritePtr1_main__0+1
  // [3] main::spritePtr1_return#0 = *main::spritePtr1_$0 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (spritePtr1_main__0),y
  // main::@1
  // [4] *main::DSP = main::spritePtr1_return#0 -- _deref_pbuc1=vbuaa 
  sta DSP
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  screens: .word $400, $1400

