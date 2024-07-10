  // Commodore 64 PRG executable file
.file [name="stmt-empty.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test an empty statement ';'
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
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#2 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
// Fill screen with '*'. Body is an empty statement.
  // main::@1
__b1:
  // [2] if(main::screen#2<$400+$3e8) goto main::@2 -- pbuz1_lt_vwuc1_then_la1 
  lda.z screen+1
  cmp #>$400+$3e8
  bcc __b2
  bne !+
  lda.z screen
  cmp #<$400+$3e8
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] *main::screen#2 = '*' -- _deref_pbuz1=vbuc1 
  lda #'*'
  ldy #0
  sta (screen),y
  // [5] main::screen#1 = ++ main::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::screen#2 = main::screen#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

