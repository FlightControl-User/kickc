  // Commodore 64 PRG executable file
.file [name="pointer-swap.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

  .label newbuffer = 2
  .label newbuffer_1 = 4
  .label oldbuffer = 6
  .label screen = 8
  .label tempbuffer = $a
  .label tempbuffer_1 = $c
    // code segment
.segment Code
  // print
// void print()
print: {

    // constants

    // variables

    // [12] print::$3 = (char)tempbuffer#9 -- vbuaa=_byte_pbuz1 
  lda.z tempbuffer_1
  // [13] print::$0 = print::$3 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [14] *screen#12 = hextab[print::$0] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda hextab,y
  ldy #0
  sta (screen),y
  // [15] print::$4 = (char)newbuffer#9 -- vbuaa=_byte_pbuz1 
  lda.z newbuffer_1
  // [16] print::$1 = print::$4 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [17] screen#12[2] = hextab[print::$1] -- pbuz1_derefidx_vbuc1=pbuc2_derefidx_vbuaa 
  tay
  lda hextab,y
  ldy #2
  sta (screen),y
  // [18] print::$5 = (char)oldbuffer#9 -- vbuaa=_byte_pbuz1 
  lda.z oldbuffer
  // [19] print::$2 = print::$5 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [20] screen#12[4] = hextab[print::$2] -- pbuz1_derefidx_vbuc1=pbuc2_derefidx_vbuaa 
  tay
  lda hextab,y
  ldy #4
  sta (screen),y
  // [21] screen#0 = screen#12 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // print::@return
  // [22] return 
  rts
}

    // code segment
.segment Code
  // swap
// void swap()
swap: {

    // constants

    // variables

    // [24] tempbuffer#21 = tempbuffer#0 -- pbuz1=pbuz2 
  lda.z tempbuffer
  sta.z tempbuffer_1
  lda.z tempbuffer+1
  sta.z tempbuffer_1+1
  // [25] newbuffer#22 = newbuffer#0 -- pbuz1=pbuz2 
  lda.z newbuffer
  sta.z newbuffer_1
  lda.z newbuffer+1
  sta.z newbuffer_1+1
  // [26] oldbuffer#22 = tempbuffer#0 -- pbuz1=pbuz2 
  lda.z tempbuffer
  sta.z oldbuffer
  lda.z tempbuffer+1
  sta.z oldbuffer+1
  // [27] call print
  // [11] phi from swap to print [phi:swap->print]
  // [11] phi oldbuffer#9 = oldbuffer#22 [phi:swap->print#0] -- register_copy 
  // [11] phi newbuffer#9 = newbuffer#22 [phi:swap->print#1] -- register_copy 
  // [11] phi screen#12 = screen#0 [phi:swap->print#2] -- register_copy 
  // [11] phi tempbuffer#9 = tempbuffer#21 [phi:swap->print#3] -- register_copy 
  jsr print
  // swap::@return
  // [28] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print
  // [11] phi from main to print [phi:main->print]
  // [11] phi oldbuffer#9 = buffer2 [phi:main->print#0] -- pbuz1=pbuc1 
  lda #<buffer2
  sta.z oldbuffer
  lda #>buffer2
  sta.z oldbuffer+1
  // [11] phi newbuffer#9 = buffer1 [phi:main->print#1] -- pbuz1=pbuc1 
  lda #<buffer1
  sta.z newbuffer_1
  lda #>buffer1
  sta.z newbuffer_1+1
  // [11] phi screen#12 = (char *) 1024 [phi:main->print#2] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [11] phi tempbuffer#9 = (char *) 0 [phi:main->print#3] -- pbuz1=pbuc1 
  lda #<0
  sta.z tempbuffer_1
  sta.z tempbuffer_1+1
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call swap
  // [23] phi from main::@1 to swap [phi:main::@1->swap]
  // [23] phi newbuffer#0 = buffer2 [phi:main::@1->swap#0] -- pbuz1=pbuc1 
  lda #<buffer2
  sta.z newbuffer
  lda #>buffer2
  sta.z newbuffer+1
  // [23] phi tempbuffer#0 = buffer1 [phi:main::@1->swap#1] -- pbuz1=pbuc1 
  lda #<buffer1
  sta.z tempbuffer
  lda #>buffer1
  sta.z tempbuffer+1
  jsr swap
  // main::@2
  // [4] tempbuffer#22 = newbuffer#0 -- pbuz1=pbuz2 
  lda.z newbuffer
  sta.z tempbuffer
  lda.z newbuffer+1
  sta.z tempbuffer+1
  // [5] newbuffer#23 = tempbuffer#0 -- pbuz1=pbuz2 
  lda.z tempbuffer
  sta.z newbuffer
  lda.z tempbuffer+1
  sta.z newbuffer+1
  // [6] call swap
  // [23] phi from main::@2 to swap [phi:main::@2->swap]
  // [23] phi newbuffer#0 = newbuffer#23 [phi:main::@2->swap#0] -- register_copy 
  // [23] phi tempbuffer#0 = tempbuffer#22 [phi:main::@2->swap#1] -- register_copy 
  jsr swap
  // main::@3
  // [7] tempbuffer#23 = newbuffer#0 -- pbuz1=pbuz2 
  lda.z newbuffer
  sta.z tempbuffer
  lda.z newbuffer+1
  sta.z tempbuffer+1
  // [8] newbuffer#24 = tempbuffer#0 -- pbuz1=pbuz2 
  lda.z tempbuffer
  sta.z newbuffer
  lda.z tempbuffer+1
  sta.z newbuffer+1
  // [9] call swap
  // [23] phi from main::@3 to swap [phi:main::@3->swap]
  // [23] phi newbuffer#0 = newbuffer#24 [phi:main::@3->swap#0] -- register_copy 
  // [23] phi tempbuffer#0 = tempbuffer#23 [phi:main::@3->swap#1] -- register_copy 
  jsr swap
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  buffer1: .fill $a, 0
.segment Data
  buffer2: .fill $a, 0
.segment Data
  hextab: .text "0123456789abcdef"

