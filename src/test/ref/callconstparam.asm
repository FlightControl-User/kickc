  // Commodore 64 PRG executable file
.file [name="callconstparam.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Multiple calls with different (constant?) parameters should yield different values at runtime
// Currently the same constant parameter is passed on every call.
// Reason: Multiple versioned parameter constants x0#0, x0#1 are only output as a single constant in the ASM .const x0 = 0
  // Global constants and variables

    // constants

    // variables

  .label screen = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call line
  // [5] phi from main to line [phi:main->line]
  // [5] phi screen#18 = (char *) 1024 [phi:main->line#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [5] phi line::x1#3 = 2 [phi:main->line#1] -- vbuz1=vbuc1 
  lda #2
  sta.z line.x1
  // [5] phi line::x#0 = 1 [phi:main->line#2] -- vbuxx=vbuc1 
  ldx #1
  jsr line
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call line
  // [5] phi from main::@1 to line [phi:main::@1->line]
  // [5] phi screen#18 = screen#11 [phi:main::@1->line#0] -- register_copy 
  // [5] phi line::x1#3 = 5 [phi:main::@1->line#1] -- vbuz1=vbuc1 
  lda #5
  sta.z line.x1
  // [5] phi line::x#0 = 3 [phi:main::@1->line#2] -- vbuxx=vbuc1 
  ldx #3
  jsr line
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // line
// void line(char x0, __zp(4) char x1)
line: {

    // constants

    // variables

  .label x1 = 4
    // [6] phi from line line::@2 to line::@1 [phi:line/line::@2->line::@1]
  // [6] phi screen#11 = screen#18 [phi:line/line::@2->line::@1#0] -- register_copy 
  // [6] phi line::x#2 = line::x#0 [phi:line/line::@2->line::@1#1] -- register_copy 
  // line::@1
__b1:
  // [7] if(line::x#2<line::x1#3) goto line::@2 -- vbuxx_lt_vbuz1_then_la1 
  cpx.z x1
  bcc __b2
  // line::@return
  // [8] return 
  rts
  // line::@2
__b2:
  // [9] *screen#11 = line::x#2 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (screen),y
  // [10] screen#3 = ++ screen#11 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [11] line::x#1 = ++ line::x#2 -- vbuxx=_inc_vbuxx 
  inx
  jmp __b1
}

    // File Data Internal or Ignore

