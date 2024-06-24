  // Commodore 64 PRG executable file
.file [name="ptrptr-optimize-0.prg", type="prg", segments="Program"]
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
  // [1] *(*main::pscreen) = 'a' -- _deref_(_deref_qbuc1)=vbuc2 
  lda #'a'
  ldy.z pscreen
  sty.z $fe
  ldy.z pscreen+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // [2] *main::pscreen = ++ *main::pscreen -- _deref_qbuc1=_inc__deref_qbuc1 
  inc.z pscreen
  bne !+
  inc.z pscreen+1
!:
  // [3] *(*main::pscreen) = 'b' -- _deref_(_deref_qbuc1)=vbuc2 
  lda #'b'
  ldy.z pscreen
  sty.z $fe
  ldy.z pscreen+1
  sty.z $ff
  ldy #0
  sta ($fe),y
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

