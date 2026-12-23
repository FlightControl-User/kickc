  // Commodore 64 PRG executable file
.file [name="inline-pointer-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating a literal pointer from two bytes
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call puta
  // [5] phi from main to puta [phi:main->puta]
  // [5] phi puta::pl#2 = 0 [phi:main->puta#0] -- vbuaa=vbuc1 
  lda #0
  // [5] phi puta::ph#2 = 4 [phi:main->puta#1] -- vbuxx=vbuc1 
  ldx #4
  jsr puta
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call puta
  // [5] phi from main::@1 to puta [phi:main::@1->puta]
  // [5] phi puta::pl#2 = $18 [phi:main::@1->puta#0] -- vbuaa=vbuc1 
  lda #$18
  // [5] phi puta::ph#2 = 5 [phi:main::@1->puta#1] -- vbuxx=vbuc1 
  ldx #5
  jsr puta
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // puta
// void puta(__register(X) char ph, __register(A) char pl)
puta: {

    // constants

    // variables

  .label screen = 2
    // [6] puta::screen#0 = puta::ph#2 w= puta::pl#2 -- vwuz1=vbuxx_word_vbuaa 
  stx.z screen+1
  sta.z screen
  // [7] *((char *)puta::screen#0) = 'a' -- _deref_pbuz1=vbuc1 
  lda #'a'
  ldy #0
  sta (screen),y
  // puta::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

