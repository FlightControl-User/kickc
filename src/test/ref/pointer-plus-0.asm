  // Commodore 64 PRG executable file
.file [name="pointer-plus-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests pointer plus 0 elimination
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

  .label main__2 = 2
  .label main__0 = 2
    // [1] call first
  // [10] phi from main to first [phi:main->first]
  // [10] phi first::return#2 = msg1 [phi:main->first#0] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z first.return
  lda #>msg1
  sta.z first.return+1
  jsr first
  // [2] first::return#0 = first::return#2
  // main::@1
  // [3] main::$0 = first::return#0
  // [4] *main::SCREEN = *main::$0 -- _deref_pbuc1=_deref_pbuz1 
  ldy #0
  lda (main__0),y
  sta SCREEN
  // [5] call first
  // [10] phi from main::@1 to first [phi:main::@1->first]
  // [10] phi first::return#2 = msg2 [phi:main::@1->first#0] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z first.return
  lda #>msg2
  sta.z first.return+1
  jsr first
  // [6] first::return#1 = first::return#2
  // main::@2
  // [7] main::$2 = first::return#1
  // [8] *(main::SCREEN+1) = *main::$2 -- _deref_pbuc1=_deref_pbuz1 
  ldy #0
  lda (main__2),y
  sta SCREEN+1
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // first
// __zp(2) char * first(char *msg)
first: {

    // constants

    // variables

  .label return = 2
    // first::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg1: .text "hello world!"
  .byte 0
.segment Data
  msg2: .text "goodbye sky?"
  .byte 0

