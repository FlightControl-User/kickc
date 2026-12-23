  // Commodore 64 PRG executable file
.file [name="pointer-void-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test simple void pointer - void pointer function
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
  .label vb = b
  .label vw = w
  .label vd = d

    // variables

  .label b = 4
  .label d = 5
  .label w = 9
    // [0] main::d = $12345678 -- vduz1=vduc1 
  lda #<$12345678
  sta.z d
  lda #>$12345678
  sta.z d+1
  lda #<$12345678>>$10
  sta.z d+2
  lda #>$12345678>>$10
  sta.z d+3
  // [1] main::w = $1234 -- vwuz1=vwuc1 
  lda #<$1234
  sta.z w
  lda #>$1234
  sta.z w+1
  // [2] main::b = $12 -- vbuz1=vbuc1 
  lda #$12
  sta.z b
  // [3] call print
  // [9] phi from main to print [phi:main->print]
  // [9] phi idx#13 = 0 [phi:main->print#0] -- vbuxx=vbuc1 
  ldx #0
  // [9] phi print::ptr#3 = main::vb [phi:main->print#1] -- pvoz1=pvoc1 
  lda #<vb
  sta.z print.ptr
  lda #>vb
  sta.z print.ptr+1
  jsr print
  // [4] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [5] call print
  // [9] phi from main::@1 to print [phi:main::@1->print]
  // [9] phi idx#13 = idx#14 [phi:main::@1->print#0] -- register_copy 
  // [9] phi print::ptr#3 = main::vw [phi:main::@1->print#1] -- pvoz1=pvoc1 
  lda #<vw
  sta.z print.ptr
  lda #>vw
  sta.z print.ptr+1
  jsr print
  // [6] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [7] call print
  // [9] phi from main::@2 to print [phi:main::@2->print]
  // [9] phi idx#13 = idx#14 [phi:main::@2->print#0] -- register_copy 
  // [9] phi print::ptr#3 = main::vd [phi:main::@2->print#1] -- pvoz1=pvoc1 
  lda #<vd
  sta.z print.ptr
  lda #>vd
  sta.z print.ptr+1
  jsr print
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(9) void *ptr)
print: {

    // constants

    // variables

  .label ptr = 2
    // [10] SCREEN[idx#13] = *((char *)print::ptr#3) -- pbuc1_derefidx_vbuxx=_deref_pbuz1 
  ldy #0
  lda (ptr),y
  sta SCREEN,x
  // [11] idx#14 = ++ idx#13 -- vbuxx=_inc_vbuxx 
  inx
  // print::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

