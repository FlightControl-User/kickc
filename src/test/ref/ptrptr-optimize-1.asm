  // Commodore 64 PRG executable file
.file [name="ptrptr-optimize-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests optimization of constant pointers to pointers
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label pscreen = screen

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

    // [6] *(*main::pscreen) = sub::ch#2 -- _deref_(_deref_qbuc1)=vbuaa 
  ldy.z main.pscreen
  sty.z $fe
  ldy.z main.pscreen+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [7] *main::pscreen = ++ *main::pscreen -- _deref_qbuc1=_inc__deref_qbuc1 
  inc.z main.pscreen
  bne !+
  inc.z main.pscreen+1
!:
  // sub::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

