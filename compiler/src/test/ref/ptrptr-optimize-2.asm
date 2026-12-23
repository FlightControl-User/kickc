  // Commodore 64 PRG executable file
.file [name="ptrptr-optimize-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests (non-)optimization of constant pointers to pointers
// The two examples of &screen is not detected as identical leading to ASM that could be optimized more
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

  .label screen = 2
    // [0] main::screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] call sub
  // [5] phi from main to sub [phi:main->sub]
  // [5] phi sub::ch#2 = 'a' [phi:main->sub#0] -- vbuaa=vbuc1 
  lda #'a'
  jsr sub
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call sub
  // [5] phi from main::@1 to sub [phi:main::@1->sub]
  // [5] phi sub::ch#2 = 'b' [phi:main::@1->sub#0] -- vbuaa=vbuc1 
  lda #'b'
  jsr sub
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // sub
// void sub(__register(A) char ch, char **dst)
sub: {

    // constants

    // variables

    // [6] *(*(&main::screen)) = sub::ch#2 -- _deref_(_deref_qbuc1)=vbuaa 
  ldy.z main.screen
  sty.z $fe
  ldy.z main.screen+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [7] *(&main::screen) = ++ *(&main::screen) -- _deref_qbuc1=_inc__deref_qbuc1 
  inc.z main.screen
  bne !+
  inc.z main.screen+1
!:
  // sub::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

