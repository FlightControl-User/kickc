  // Commodore 64 PRG executable file
.file [name="call-parameter-autocast.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test auto-casting of call-parameters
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
  .const w = $1234

    // variables

    // [1] call print
  // [7] phi from main to print [phi:main->print]
  // [7] phi print::w#3 = $1234 [phi:main->print#0] -- vwuz1=vwuc1 
  lda #<$1234
  sta.z print.w
  lda #>$1234
  sta.z print.w+1
  // [7] phi idx#13 = 0 [phi:main->print#1] -- vbuxx=vbuc1 
  ldx #0
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [7] phi from main::@1 to print [phi:main::@1->print]
  // [7] phi print::w#3 = main::w [phi:main::@1->print#0] -- vwuz1=vwuc1 
  lda #<w
  sta.z print.w
  lda #>w
  sta.z print.w+1
  // [7] phi idx#13 = idx#14 [phi:main::@1->print#1] -- register_copy 
  jsr print
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call print
  // [7] phi from main::@2 to print [phi:main::@2->print]
  // [7] phi print::w#3 = $12w=$34 [phi:main::@2->print#0] -- vwuz1=vwuc1 
  lda #<$12*$100+$34
  sta.z print.w
  lda #>$12*$100+$34
  sta.z print.w+1
  // [7] phi idx#13 = idx#14 [phi:main::@2->print#1] -- register_copy 
  jsr print
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) unsigned int w)
print: {

    // constants

    // variables

  .label w = 2
    // [8] print::$0 = idx#13 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [9] SCREEN[print::$0] = print::w#3 -- pwuc1_derefidx_vbuaa=vwuz1 
  tay
  lda.z w
  sta SCREEN,y
  lda.z w+1
  sta SCREEN+1,y
  // [10] idx#14 = ++ idx#13 -- vbuxx=_inc_vbuxx 
  inx
  // print::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

