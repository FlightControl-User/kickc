  // Commodore 64 PRG executable file
.file [name="overlap-allocation-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Two levels of functions to test that register allocation handles live ranges and call-ranges optimally to allocate the fewest possible ZP-variables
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] line::l#0 = main::i#2 -- vbuxx=vbuyy 
  tya
  tax
  // [3] call line
  // [12] phi from main::@1 to line [phi:main::@1->line]
  // [12] phi line::l#2 = line::l#0 [phi:main::@1->line#0] -- register_copy 
  jsr line
  // main::@3
  // [4] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] if(main::i#1!=9) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #9
  bne __b1
  // [6] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [6] phi main::j#2 = $a [phi:main::@3->main::@2#0] -- vbuyy=vbuc1 
  ldy #$a
  // [6] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [6] phi main::j#2 = main::j#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [7] line::l#1 = main::j#2 -- vbuxx=vbuyy 
  tya
  tax
  // [8] call line
  // [12] phi from main::@2 to line [phi:main::@2->line]
  // [12] phi line::l#2 = line::l#1 [phi:main::@2->line#0] -- register_copy 
  jsr line
  // main::@4
  // [9] main::j#1 = ++ main::j#2 -- vbuyy=_inc_vbuyy 
  iny
  // [10] if(main::j#1!=$13) goto main::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$13
  bne __b2
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // line
// void line(__register(X) char l)
line: {

    // constants

    // variables

    // [13] plot::x#0 = line::l#2
  // [14] call plot
  // [18] phi from line to plot [phi:line->plot]
  // [18] phi plot::x#2 = plot::x#0 [phi:line->plot#0] -- register_copy 
  jsr plot
  // line::@1
  // [15] plot::x#1 = line::l#2 + $14 -- vbuxx=vbuxx_plus_vbuc1 
  txa
  axs #-[$14]
  // [16] call plot
  // [18] phi from line::@1 to plot [phi:line::@1->plot]
  // [18] phi plot::x#2 = plot::x#1 [phi:line::@1->plot#0] -- register_copy 
  jsr plot
  // line::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // plot
// void plot(__register(X) char x)
plot: {

    // constants

    // variables

    // [19] SCREEN[plot::x#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta SCREEN,x
  // plot::@return
  // [20] return 
  rts
}

    // File Data Internal or Ignore

