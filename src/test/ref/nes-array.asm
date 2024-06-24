  // Commodore 64 PRG executable file
.file [name="nes-array.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a bit of array code from the NES forum
// https://forums.nesdev.com/viewtopic.php?f=2&t=18735
  // Global constants and variables

    // constants
  .label SIZEOF_INT = 2

    // variables

    // code segment
.segment Code
  // foo
// __zp(2) int foo(__register(X) char x, __zp(2) int *y)
foo: {

    // constants

    // variables

  .label y = 2
  .label return = 2
    // [12] foo::$1 = foo::x#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [13] foo::return#0 = wow[foo::$1] + *foo::y#2 -- vwsz1=pwsc1_derefidx_vbuaa_plus__deref_pwsz1 
  tax
  ldy #0
  clc
  lda wow,x
  adc (return),y
  pha
  iny
  lda wow+1,x
  adc (return),y
  sta.z return+1
  pla
  sta.z return
  // foo::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label main__1 = 2
  .label y1 = 4
  .label y2 = 6
  .label main__0 = 2
    // [0] main::y1 = $1234 -- vwsz1=vwsc1 
  lda #<$1234
  sta.z y1
  lda #>$1234
  sta.z y1+1
  // [1] main::y2 = $1234 -- vwsz1=vwsc1 
  lda #<$1234
  sta.z y2
  lda #>$1234
  sta.z y2+1
  // [2] call foo
  // [11] phi from main to foo [phi:main->foo]
  // [11] phi foo::y#2 = &main::y1 [phi:main->foo#0] -- pwsz1=pwsc1 
  lda #<y1
  sta.z foo.y
  lda #>y1
  sta.z foo.y+1
  // [11] phi foo::x#2 = 1 [phi:main->foo#1] -- vbuxx=vbuc1 
  ldx #1
  jsr foo
  // [3] foo::return#2 = foo::return#0
  // main::@1
  // [4] main::$0 = foo::return#2
  // [5] *main::SCREEN#0 = main::$0 -- _deref_pwsc1=vwsz1 
  lda.z main__0
  sta SCREEN
  lda.z main__0+1
  sta SCREEN+1
  // [6] call foo
  // [11] phi from main::@1 to foo [phi:main::@1->foo]
  // [11] phi foo::y#2 = &main::y2 [phi:main::@1->foo#0] -- pwsz1=pwsc1 
  lda #<y2
  sta.z foo.y
  lda #>y2
  sta.z foo.y+1
  // [11] phi foo::x#2 = 2 [phi:main::@1->foo#1] -- vbuxx=vbuc1 
  ldx #2
  jsr foo
  // [7] foo::return#3 = foo::return#0
  // main::@2
  // [8] main::$1 = foo::return#3
  // [9] *(main::SCREEN#0+SIZEOF_INT) = main::$1 -- _deref_pwsc1=vwsz1 
  lda.z main__1
  sta SCREEN+SIZEOF_INT
  lda.z main__1+1
  sta SCREEN+SIZEOF_INT+1
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  wow: .word $cafe, $babe, $1234, $5678

