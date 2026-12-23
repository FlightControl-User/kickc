  // Commodore 64 PRG executable file
.file [name="struct-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - passing struct value parameter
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
  .label p1_y = 4

    // variables

    // [1] call print
  // [5] phi from main to print [phi:main->print]
  // [5] phi idx#12 = 0 [phi:main->print#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi print::p_x#2 = 1 [phi:main->print#1] -- vbuaa=vbuc1 
  lda #1
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [5] phi from main::@1 to print [phi:main::@1->print]
  // [5] phi idx#12 = idx#13 [phi:main::@1->print#0] -- register_copy 
  // [5] phi print::p_x#2 = 2 [phi:main::@1->print#1] -- vbuaa=vbuc1 
  lda #2
  jsr print
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__register(A) char p_x, char p_y)
print: {

    // constants

    // variables

    // [6] SCREEN[idx#12] = print::p_x#2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [7] idx#3 = ++ idx#12 -- vbuxx=_inc_vbuxx 
  inx
  // [8] SCREEN[idx#3] = main::p1_y#1 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #main.p1_y
  sta SCREEN,x
  // [9] idx#13 = ++ idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // print::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

