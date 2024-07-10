  // Commodore 64 PRG executable file
.file [name="pointer-pointer-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests pointer to pointer in a more complex setup
  // Global constants and variables

    // constants
  .label screen1 = $400
  .label screen2 = $400+$28

    // variables

  .label screen = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [6] call setscreen
  // [11] phi from main to setscreen [phi:main->setscreen]
  // [11] phi setscreen::val#2 = screen1 [phi:main->setscreen#0] -- pbuz1=pbuc1 
  lda #<screen1
  sta.z setscreen.val
  lda #>screen1
  sta.z setscreen.val+1
  jsr setscreen
  // main::@1
  // [7] *screen = 'a' -- _deref_pbuz1=vbuc1 
  lda #'a'
  ldy #0
  sta (screen),y
  // [8] call setscreen
  // [11] phi from main::@1 to setscreen [phi:main::@1->setscreen]
  // [11] phi setscreen::val#2 = screen2 [phi:main::@1->setscreen#0] -- pbuz1=pbuc1 
  lda #<screen2
  sta.z setscreen.val
  lda #>screen2
  sta.z setscreen.val+1
  jsr setscreen
  // main::@2
  // [9] *screen = 'a' -- _deref_pbuz1=vbuc1 
  lda #'a'
  ldy #0
  sta (screen),y
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // setscreen
// void setscreen(char **screen, __zp(2) char *val)
setscreen: {

    // constants

    // variables

  .label val = 4
    // [12] *(&screen) = setscreen::val#2 -- _deref_qbuc1=pbuz1 
  lda.z val
  sta.z @screen
  lda.z val+1
  sta.z @screen+1
  // setscreen::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [5] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

