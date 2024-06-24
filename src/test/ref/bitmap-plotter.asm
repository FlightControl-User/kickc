  // Commodore 64 PRG executable file
.file [name="bitmap-plotter.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label BMM = $20
  .label DEN = $10
  .label RSEL = 8
  .label plots_cnt = 8
  .label BITMAP = $2000
  .label D011 = $d011
  .label RASTER = $d012
  .label D018 = $d018
  .label BG_COLOR = $d020
  .label FGCOL = $d021
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *BG_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta BG_COLOR
  // [1] *FGCOL = 0 -- _deref_pbuc1=vbuc2 
  sta FGCOL
  // [2] *D011 = BMM|DEN|RSEL|3 -- _deref_pbuc1=vbuc2 
  lda #BMM|DEN|RSEL|3
  sta D011
  // [3] *D018 = (char)(unsigned int)SCREEN/$40|(unsigned int)BITMAP/$400 -- _deref_pbuc1=vbuc2 
  lda #SCREEN/$40|BITMAP/$400
  sta D018
  // [4] call init_screen
  // [11] phi from main to init_screen [phi:main->init_screen]
  jsr init_screen
  // [5] phi from main to main::@3 [phi:main->main::@3]
  // main::@3
  // [6] call init_plot_tables
  // [21] phi from main::@3 to init_plot_tables [phi:main::@3->init_plot_tables]
  jsr init_plot_tables
  // main::@1
__b1:
  // [7] if(*RASTER!=$ff) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b1
  // main::@2
  // [8] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  // [9] call plots
  // [46] phi from main::@2 to plots [phi:main::@2->plots]
  jsr plots
  // main::@4
  // [10] *BG_COLOR = -- *BG_COLOR -- _deref_pbuc1=_dec__deref_pbuc1 
  dec BG_COLOR
  jmp __b1
}

    // code segment
.segment Code
  // plots
// void plots()
plots: {

    // constants

    // variables

    // [47] phi from plots to plots::@1 [phi:plots->plots::@1]
  // [47] phi plots::i#2 = 0 [phi:plots->plots::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // plots::@1
__b1:
  // [48] if(plots::i#2<plots_cnt) goto plots::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #plots_cnt
  bcc __b2
  // plots::@return
  // [49] return 
  rts
  // plots::@2
__b2:
  // [50] plot::x#0 = plots_x[plots::i#2] -- vbuz1=pbuc1_derefidx_vbuxx 
  lda plots_x,x
  sta.z plot.x
  // [51] plot::y#0 = plots_y[plots::i#2] -- vbuz1=pbuc1_derefidx_vbuxx 
  lda plots_y,x
  sta.z plot.y
  // [52] call plot
  jsr plot
  // plots::@3
  // [53] plots::i#1 = ++ plots::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [47] phi from plots::@3 to plots::@1 [phi:plots::@3->plots::@1]
  // [47] phi plots::i#2 = plots::i#1 [phi:plots::@3->plots::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // plot
// void plot(__zp(7) char x, __zp(6) char y)
plot: {

    // constants

    // variables

  .label plotter = 2
  .label x = 4
  .label y = 5
  .label plotter_y = 6
  .label plotter_x = 2
    // [54] plot::$6 = plot_xhi[plot::x#0] -- vbuaa=pbuc1_derefidx_vbuz1 
  ldy.z x
  lda plot_xhi,y
  // [55] plot::plotter_x#1 = (char *) 0 byte1= plot::$6 -- pbuz1=pbuc1_setbyte1_vbuaa 
  sta.z plotter_x+1
  lda #<0
  sta.z plotter_x
  // [56] plot::$7 = plot_xlo[plot::x#0] -- vbuaa=pbuc1_derefidx_vbuz1 
  lda plot_xlo,y
  // [57] plot::plotter_x#2 = plot::plotter_x#1 byte0= plot::$7 -- pbuz1=pbuz1_setbyte0_vbuaa 
  sta.z plotter_x
  // [58] plot::$8 = plot_yhi[plot::y#0] -- vbuaa=pbuc1_derefidx_vbuz1 
  ldy.z y
  lda plot_yhi,y
  // [59] plot::plotter_y#1 = 0 byte1= plot::$8 -- vwuz1=vwuc1_setbyte1_vbuaa 
  sta.z plotter_y+1
  lda #<0
  sta.z plotter_y
  // [60] plot::$9 = plot_ylo[plot::y#0] -- vbuaa=pbuc1_derefidx_vbuz1 
  lda plot_ylo,y
  // [61] plot::plotter_y#2 = plot::plotter_y#1 byte0= plot::$9 -- vwuz1=vwuz1_setbyte0_vbuaa 
  sta.z plotter_y
  // [62] plot::plotter#0 = plot::plotter_x#2 + plot::plotter_y#2 -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z plotter
  adc.z plotter_y
  sta.z plotter
  lda.z plotter+1
  adc.z plotter_y+1
  sta.z plotter+1
  // [63] plot::$5 = *plot::plotter#0 | plot_bit[plot::x#0] -- vbuaa=_deref_pbuz1_bor_pbuc1_derefidx_vbuz2 
  ldy #0
  lda (plotter),y
  ldy.z x
  ora plot_bit,y
  // [64] *plot::plotter#0 = plot::$5 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (plotter),y
  // plot::@return
  // [65] return 
  rts
}

    // code segment
.segment Code
  // init_plot_tables
// void init_plot_tables()
init_plot_tables: {

    // constants

    // variables

  .label yoffs = 6
  .label init_plot_tables__9 = 4
    // [22] phi from init_plot_tables to init_plot_tables::@1 [phi:init_plot_tables->init_plot_tables::@1]
  // [22] phi init_plot_tables::bits#3 = $80 [phi:init_plot_tables->init_plot_tables::@1#0] -- vbuyy=vbuc1 
  ldy #$80
  // [22] phi init_plot_tables::x#2 = 0 [phi:init_plot_tables->init_plot_tables::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [22] phi from init_plot_tables::@2 to init_plot_tables::@1 [phi:init_plot_tables::@2->init_plot_tables::@1]
  // [22] phi init_plot_tables::bits#3 = init_plot_tables::bits#4 [phi:init_plot_tables::@2->init_plot_tables::@1#0] -- register_copy 
  // [22] phi init_plot_tables::x#2 = init_plot_tables::x#1 [phi:init_plot_tables::@2->init_plot_tables::@1#1] -- register_copy 
  // init_plot_tables::@1
__b1:
  // [23] init_plot_tables::$0 = init_plot_tables::x#2 & $f8 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #$f8
  // [24] plot_xlo[init_plot_tables::x#2] = init_plot_tables::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta plot_xlo,x
  // [25] plot_xhi[init_plot_tables::x#2] = byte1 BITMAP -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #>BITMAP
  sta plot_xhi,x
  // [26] plot_bit[init_plot_tables::x#2] = init_plot_tables::bits#3 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta plot_bit,x
  // [27] init_plot_tables::bits#1 = init_plot_tables::bits#3 >> 1 -- vbuyy=vbuyy_ror_1 
  tya
  lsr
  tay
  // [28] if(init_plot_tables::bits#1!=0) goto init_plot_tables::@6 -- vbuyy_neq_0_then_la1 
  cpy #0
  bne __b2
  // [30] phi from init_plot_tables::@1 to init_plot_tables::@2 [phi:init_plot_tables::@1->init_plot_tables::@2]
  // [30] phi init_plot_tables::bits#4 = $80 [phi:init_plot_tables::@1->init_plot_tables::@2#0] -- vbuyy=vbuc1 
  ldy #$80
  // [29] phi from init_plot_tables::@1 to init_plot_tables::@6 [phi:init_plot_tables::@1->init_plot_tables::@6]
  // init_plot_tables::@6
  // [30] phi from init_plot_tables::@6 to init_plot_tables::@2 [phi:init_plot_tables::@6->init_plot_tables::@2]
  // [30] phi init_plot_tables::bits#4 = init_plot_tables::bits#1 [phi:init_plot_tables::@6->init_plot_tables::@2#0] -- register_copy 
  // init_plot_tables::@2
__b2:
  // [31] init_plot_tables::x#1 = ++ init_plot_tables::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [32] if(init_plot_tables::x#1!=0) goto init_plot_tables::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [33] phi from init_plot_tables::@2 to init_plot_tables::@3 [phi:init_plot_tables::@2->init_plot_tables::@3]
  // [33] phi init_plot_tables::yoffs#2 = (char *) 0 [phi:init_plot_tables::@2->init_plot_tables::@3#0] -- pbuz1=pbuc1 
  lda #<0
  sta.z yoffs
  sta.z yoffs+1
  // [33] phi init_plot_tables::y#2 = 0 [phi:init_plot_tables::@2->init_plot_tables::@3#1] -- vbuxx=vbuc1 
  tax
  // [33] phi from init_plot_tables::@4 to init_plot_tables::@3 [phi:init_plot_tables::@4->init_plot_tables::@3]
  // [33] phi init_plot_tables::yoffs#2 = init_plot_tables::yoffs#4 [phi:init_plot_tables::@4->init_plot_tables::@3#0] -- register_copy 
  // [33] phi init_plot_tables::y#2 = init_plot_tables::y#1 [phi:init_plot_tables::@4->init_plot_tables::@3#1] -- register_copy 
  // init_plot_tables::@3
__b3:
  // [34] init_plot_tables::$9 = init_plot_tables::y#2 & 7 -- vbuz1=vbuxx_band_vbuc1 
  lda #7
  sax.z init_plot_tables__9
  // [35] init_plot_tables::$6 = byte0  init_plot_tables::yoffs#2 -- vbuaa=_byte0_pbuz1 
  lda.z yoffs
  // [36] init_plot_tables::$7 = init_plot_tables::$9 | init_plot_tables::$6 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z init_plot_tables__9
  // [37] plot_ylo[init_plot_tables::y#2] = init_plot_tables::$7 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta plot_ylo,x
  // [38] init_plot_tables::$8 = byte1  init_plot_tables::yoffs#2 -- vbuaa=_byte1_pbuz1 
  lda.z yoffs+1
  // [39] plot_yhi[init_plot_tables::y#2] = init_plot_tables::$8 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta plot_yhi,x
  // [40] if(init_plot_tables::$9!=7) goto init_plot_tables::@4 -- vbuz1_neq_vbuc1_then_la1 
  lda #7
  cmp.z init_plot_tables__9
  bne __b4
  // init_plot_tables::@5
  // [41] init_plot_tables::yoffs#1 = init_plot_tables::yoffs#2 + (unsigned int)$28*8 -- pbuz1=pbuz1_plus_vwuc1 
  lda.z yoffs
  clc
  adc #<$28*8
  sta.z yoffs
  lda.z yoffs+1
  adc #>$28*8
  sta.z yoffs+1
  // [42] phi from init_plot_tables::@3 init_plot_tables::@5 to init_plot_tables::@4 [phi:init_plot_tables::@3/init_plot_tables::@5->init_plot_tables::@4]
  // [42] phi init_plot_tables::yoffs#4 = init_plot_tables::yoffs#2 [phi:init_plot_tables::@3/init_plot_tables::@5->init_plot_tables::@4#0] -- register_copy 
  // init_plot_tables::@4
__b4:
  // [43] init_plot_tables::y#1 = ++ init_plot_tables::y#2 -- vbuxx=_inc_vbuxx 
  inx
  // [44] if(init_plot_tables::y#1!=0) goto init_plot_tables::@3 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b3
  // init_plot_tables::@return
  // [45] return 
  rts
}

    // code segment
.segment Code
  // init_screen
// void init_screen()
init_screen: {

    // constants

    // variables

  .label b = 6
  .label c = 2
    // [12] phi from init_screen to init_screen::@1 [phi:init_screen->init_screen::@1]
  // [12] phi init_screen::b#2 = BITMAP [phi:init_screen->init_screen::@1#0] -- pbuz1=pbuc1 
  lda #<BITMAP
  sta.z b
  lda #>BITMAP
  sta.z b+1
  // init_screen::@1
__b1:
  // [13] if(init_screen::b#2!=BITMAP+$2000) goto init_screen::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z b+1
  cmp #>BITMAP+$2000
  bne __b2
  lda.z b
  cmp #<BITMAP+$2000
  bne __b2
  // [14] phi from init_screen::@1 to init_screen::@3 [phi:init_screen::@1->init_screen::@3]
  // [14] phi init_screen::c#2 = SCREEN [phi:init_screen::@1->init_screen::@3#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z c
  lda #>SCREEN
  sta.z c+1
  // init_screen::@3
__b3:
  // [15] if(init_screen::c#2!=SCREEN+$400) goto init_screen::@4 -- pbuz1_neq_pbuc1_then_la1 
  lda.z c+1
  cmp #>SCREEN+$400
  bne __b4
  lda.z c
  cmp #<SCREEN+$400
  bne __b4
  // init_screen::@return
  // [16] return 
  rts
  // init_screen::@4
__b4:
  // [17] *init_screen::c#2 = $14 -- _deref_pbuz1=vbuc1 
  lda #$14
  ldy #0
  sta (c),y
  // [18] init_screen::c#1 = ++ init_screen::c#2 -- pbuz1=_inc_pbuz1 
  inc.z c
  bne !+
  inc.z c+1
!:
  // [14] phi from init_screen::@4 to init_screen::@3 [phi:init_screen::@4->init_screen::@3]
  // [14] phi init_screen::c#2 = init_screen::c#1 [phi:init_screen::@4->init_screen::@3#0] -- register_copy 
  jmp __b3
  // init_screen::@2
__b2:
  // [19] *init_screen::b#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (b),y
  // [20] init_screen::b#1 = ++ init_screen::b#2 -- pbuz1=_inc_pbuz1 
  inc.z b
  bne !+
  inc.z b+1
!:
  // [12] phi from init_screen::@2 to init_screen::@1 [phi:init_screen::@2->init_screen::@1]
  // [12] phi init_screen::b#2 = init_screen::b#1 [phi:init_screen::@2->init_screen::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  plots_x: .byte $3c, $50, $6e, $50, $3c, $28, $a, $28
.segment Data
  plots_y: .byte $a, $28, $3c, $50, $6e, $50, $3c, $28
.segment Data
  plot_xlo: .fill $100, 0
.segment Data
  plot_xhi: .fill $100, 0
.segment Data
  plot_ylo: .fill $100, 0
.segment Data
  plot_yhi: .fill $100, 0
.segment Data
  plot_bit: .fill $100, 0

