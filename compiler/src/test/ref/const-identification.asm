  // Commodore 64 PRG executable file
.file [name="const-identification.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label plots = $1000
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] plots[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta plots,x
  // [3] SCREEN[main::i#2] = 0 -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #0
  sta SCREEN,x
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$28) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b1
  // [6] phi from main::@1 main::@2 to main::@2 [phi:main::@1/main::@2->main::@2]
  // main::@2
__b2:
  // [7] call line
  // [8] phi from main::@2 to line [phi:main::@2->line]
  jsr line
  jmp __b2
}

    // code segment
.segment Code
  // line
// void line(char x0, char x1)
line: {

    // constants
  .const x0 = 0
  .const x1 = $a

    // variables

    // [9] phi from line to line::@1 [phi:line->line::@1]
  // [9] phi line::x#2 = line::x0#0 [phi:line->line::@1#0] -- vbuxx=vbuc1 
  ldx #x0
  // line::@1
__b1:
  // [10] if(line::x#2<line::x1#0+1) goto line::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #x1+1
  bcc __b2
  // line::@return
  // [11] return 
  rts
  // line::@2
__b2:
  // [12] plot::x#1 = line::x#2
  // [13] call plot
  jsr plot
  // line::@3
  // [14] line::x#1 = ++ line::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] phi from line::@3 to line::@1 [phi:line::@3->line::@1]
  // [9] phi line::x#2 = line::x#1 [phi:line::@3->line::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // plot
// void plot(__register(X) char x)
plot: {

    // constants

    // variables

    // [15] plot::idx#0 = plots[plot::x#1] -- vbuyy=pbuc1_derefidx_vbuxx 
  ldy plots,x
  // [16] plot::$0 = SCREEN[plot::idx#0] + 1 -- vbuaa=pbuc1_derefidx_vbuyy_plus_1 
  lda SCREEN,y
  clc
  adc #1
  // [17] SCREEN[plot::idx#0] = plot::$0 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta SCREEN,y
  // plot::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

