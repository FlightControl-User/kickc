  // Commodore 64 PRG executable file
.file [name="deref-to-derefidx-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests optimizing derefs of *(ptr+b) to ptr[b - even when a noop-cast is needed
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label screen_idx = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print
  // [5] phi from main to print [phi:main->print]
  // [5] phi screen_idx#11 = 0 [phi:main->print#0] -- vbuz1=vbuc1 
  lda #0
  sta.z screen_idx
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
  // [5] phi screen_idx#11 = screen_idx#12 [phi:main::@1->print#0] -- register_copy 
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
// void print(__zp(3) char *m)
print: {

    // constants

    // variables

  .label m = 3
    // [6] print::$1 = screen_idx#11 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z screen_idx
  asl
  // [7] SCREEN[print::$1] = ((unsigned int *)print::m#2)[2] -- pwuc1_derefidx_vbuaa=pwuz1_derefidx_vbuc2 
  ldy #2
  tax
  lda (m),y
  sta SCREEN,x
  iny
  lda (m),y
  sta SCREEN+1,x
  // [8] screen_idx#12 = ++ screen_idx#11 -- vbuz1=_inc_vbuz1 
  inc.z screen_idx
  // print::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg1: .byte 'a', 'b', 'c', 'd'
.segment Data
  msg2: .byte '1', '2', '3', '4'

