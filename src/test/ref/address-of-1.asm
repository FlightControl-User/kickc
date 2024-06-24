  // Commodore 64 PRG executable file
.file [name="address-of-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test address-of - pass the pointer as parameter
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label b2 = 4
  .label b3 = 5
  .label b1 = 6
    // [0] main::b1 = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z b1
  // [1] main::b2 = 0 -- vbuz1=vbuc1 
  sta.z b2
  // [2] main::b3 = 0 -- vbuz1=vbuc1 
  sta.z b3
  // [3] call setByte
  // [12] phi from main to setByte [phi:main->setByte]
  // [12] phi setByte::ptr#3 = &main::b1 [phi:main->setByte#0] -- pbuz1=pbuc1 
  lda #<b1
  sta.z setByte.ptr
  lda #>b1
  sta.z setByte.ptr+1
  // [12] phi setByte::b#3 = 'c' [phi:main->setByte#1] -- vbuxx=vbuc1 
  ldx #'c'
  jsr setByte
  // [4] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [5] call setByte
  // [12] phi from main::@1 to setByte [phi:main::@1->setByte]
  // [12] phi setByte::ptr#3 = &main::b2 [phi:main::@1->setByte#0] -- pbuz1=pbuc1 
  lda #<b2
  sta.z setByte.ptr
  lda #>b2
  sta.z setByte.ptr+1
  // [12] phi setByte::b#3 = 'm' [phi:main::@1->setByte#1] -- vbuxx=vbuc1 
  ldx #'m'
  jsr setByte
  // [6] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [7] call setByte
  // [12] phi from main::@2 to setByte [phi:main::@2->setByte]
  // [12] phi setByte::ptr#3 = &main::b3 [phi:main::@2->setByte#0] -- pbuz1=pbuc1 
  lda #<b3
  sta.z setByte.ptr
  lda #>b3
  sta.z setByte.ptr+1
  // [12] phi setByte::b#3 = 'l' [phi:main::@2->setByte#1] -- vbuxx=vbuc1 
  ldx #'l'
  jsr setByte
  // main::@3
  // [8] *main::SCREEN = main::b1 -- _deref_pbuc1=vbuz1 
  lda.z b1
  sta SCREEN
  // [9] *(main::SCREEN+1) = main::b2 -- _deref_pbuc1=vbuz1 
  lda.z b2
  sta SCREEN+1
  // [10] *(main::SCREEN+2) = main::b3 -- _deref_pbuc1=vbuz1 
  lda.z b3
  sta SCREEN+2
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // setByte
// void setByte(__zp(2) char *ptr, __register(X) char b)
setByte: {

    // constants

    // variables

  .label ptr = 2
    // [13] *setByte::ptr#3 = setByte::b#3 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (ptr),y
  // setByte::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

