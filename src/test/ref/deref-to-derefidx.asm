  // Commodore 64 PRG executable file
.file [name="deref-to-derefidx.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests optimizing derefs of *(ptr+b) to ptr[b]
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print
  // [5] phi from main to print [phi:main->print]
  // [5] phi idx#11 = 0 [phi:main->print#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi print::m#2 = msg1 [phi:main->print#1] -- pbuz1=pbuc1 
  lda #<msg1
  sta.z print.m
  lda #>msg1
  sta.z print.m+1
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [5] phi from main::@1 to print [phi:main::@1->print]
  // [5] phi idx#11 = idx#12 [phi:main::@1->print#0] -- register_copy 
  // [5] phi print::m#2 = msg2 [phi:main::@1->print#1] -- pbuz1=pbuc1 
  lda #<msg2
  sta.z print.m
  lda #>msg2
  sta.z print.m+1
  jsr print
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char *m)
print: {

    // constants

    // variables

  .label m = 2
    // [6] SCREEN[idx#11] = print::m#2[2] -- pbuc1_derefidx_vbuxx=pbuz1_derefidx_vbuc2 
  ldy #2
  lda (m),y
  sta SCREEN,x
  // [7] idx#12 = ++ idx#11 -- vbuxx=_inc_vbuxx 
  inx
  // print::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg1: .byte 'a', 'b', 'c', 'd'
.segment Data
  msg2: .byte '1', '2', '3', '4'

