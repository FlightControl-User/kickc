  // Commodore 64 PRG executable file
.file [name="plot-lib.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Plots a dot character on the screen on a Commodore 64.
// Uses plot_lib library to draw the characters.
// Consult the readme.md for details.
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // get_random_seed
// void get_random_seed()
get_random_seed: {

    // constants

    // variables

    // [20] lfsr#0 = *((char *) 53266) -- vbum1=_deref_pbuc1 
  // Read the low and high bytes of CIA timer A
  lda $d012
  sta lfsr
  // get_random_seed::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // get_random
// __register(A) char get_random()
get_random: {

    // constants

    // variables

    // [105] get_random::$0 = lfsr#15 >> 2 -- vbuaa=vbum1_ror_2 
  lda lfsr
  lsr
  lsr
  // [106] get_random::$1 = lfsr#15 ^ get_random::$0 -- vbuxx=vbum1_bxor_vbuaa 
  eor lfsr
  tax
  // [107] get_random::$2 = lfsr#15 >> 3 -- vbuaa=vbum1_ror_3 
  lda lfsr
  lsr
  lsr
  lsr
  // [108] get_random::$3 = get_random::$1 ^ get_random::$2 -- vbuxx=vbuxx_bxor_vbuaa 
  stx.z $ff
  eor.z $ff
  tax
  // [109] get_random::$4 = lfsr#15 >> 4 -- vbuaa=vbum1_ror_4 
  lda lfsr
  lsr
  lsr
  lsr
  lsr
  // [110] get_random::$5 = get_random::$3 ^ get_random::$4 -- vbuaa=vbuxx_bxor_vbuaa 
  stx.z $ff
  eor.z $ff
  // [111] bit#0 = get_random::$5 & 1 -- vbuxx=vbuaa_band_vbuc1 
  ldx #1
  axs #0
  // [112] get_random::$7 = lfsr#15 >> 1 -- vbuyy=vbum1_ror_1 
  lda lfsr
  lsr
  tay
  // [113] get_random::$8 = bit#0 << 7 -- vbuaa=vbuxx_rol_7 
  txa
  asl
  asl
  asl
  asl
  asl
  asl
  asl
  // [114] lfsr#16 = get_random::$7 | get_random::$8 -- vbum1=vbuyy_bor_vbuaa 
  sty.z $ff
  ora.z $ff
  sta lfsr
  // [115] get_random::return#0 = lfsr#16 -- vbuaa=vbum1 
  // get_random::@return
  // [116] return 
  rts
}

    // code segment
.segment Code
  // delay
// void delay(unsigned int cycles)
delay: {

    // constants
  .const cycles = $3e8

    // variables

    // [118] phi from delay to delay::@1 [phi:delay->delay::@1]
  // [118] phi delay::i#3 = 0 [phi:delay->delay::@1#0] -- vwum1=vbuc1 
  lda #<0
  sta i
  sta i+1
  // delay::@1
__b1:
  // [119] if(delay::i#3<delay::cycles#0) goto delay::@2 -- vwum1_lt_vwuc1_then_la1 
  lda i+1
  cmp #>cycles
  bcc __b2
  bne !+
  lda i
  cmp #<cycles
  bcc __b2
!:
  // delay::@return
  // [120] return 
  rts
  // delay::@2
__b2:
  // [121] delay::i#2 = ++ delay::i#3 -- vwum1=_inc_vwum1 
  inc i
  bne !+
  inc i+1
!:
  // [118] phi from delay::@2 to delay::@1 [phi:delay::@2->delay::@1]
  // [118] phi delay::i#3 = delay::i#2 [phi:delay::@2->delay::@1#0] -- register_copy 
  jmp __b1
.segment Data
  i: .word 0
}

    // code segment
.segment Code
  // snake_game
// void snake_game()
snake_game: {

    // constants

    // variables

  .label snake_game__39 = $19
  .label snake_game__40 = $1b
  .label snake_game__41 = $1d
  .label snake_game__42 = $1f
  .label snake_game__43 = $21
  .label snake_game__44 = $23
    // [22] *snake_game::snake_x = $28/2 -- _deref_pbuc1=vbuc2 
  // Initial position of the snake
  lda #$28/2
  sta snake_x
  // [23] *snake_game::snake_y = $19/2 -- _deref_pbuc1=vbuc2 
  lda #$19/2
  sta snake_y
  // [24] cbm_plot::c = $51 -- vbum1=vbuc1 
  lda #$51
  sta plot_lib.cbm_plot.c
  // [25] cbm_plot::x = $28/2 -- vbum1=vbuc1 
  lda #$28/2
  sta plot_lib.cbm_plot.x
  // [26] cbm_plot::y = $19/2 -- vbum1=vbuc1 
  lda #$19/2
  sta plot_lib.cbm_plot.y
  // [27] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [28] phi from snake_game to snake_game::@1 [phi:snake_game->snake_game::@1]
  // [28] phi snake_game::y#10 = $19/2 [phi:snake_game->snake_game::@1#0] -- vbum1=vbuc1 
  lda #$19/2
  sta y
  // [28] phi snake_game::x#10 = $28/2 [phi:snake_game->snake_game::@1#1] -- vbum1=vbuc1 
  lda #$28/2
  sta x
  // [28] phi snake_game::new_direction#4 = 0 [phi:snake_game->snake_game::@1#2] -- vbum1=vbuc1 
  lda #0
  sta new_direction
  // [28] phi snake_game::direction#10 = 0 [phi:snake_game->snake_game::@1#3] -- vbum1=vbuc1 
  sta direction
  // [28] phi length#18 = 1 [phi:snake_game->snake_game::@1#4] -- vbum1=vbuc1 
  lda #1
  sta length
  // [28] phi step#15 = step#12 [phi:snake_game->snake_game::@1#5] -- register_copy 
  // [28] phi lfsr#26 = lfsr#0 [phi:snake_game->snake_game::@1#6] -- register_copy 
  // snake_game::@1
  // [29] phi from snake_game::@1 to snake_game::@2 [phi:snake_game::@1->snake_game::@2]
  // snake_game::@2
__b2:
  // [30] call get_random
  // [104] phi from snake_game::@2 to get_random [phi:snake_game::@2->get_random]
  // [104] phi lfsr#15 = lfsr#26 [phi:snake_game::@2->get_random#0] -- register_copy 
  jsr get_random
  // [31] get_random::return#2 = get_random::return#0
  // snake_game::@26
  // [32] snake_game::$1 = get_random::return#2
  // [33] snake_game::$2 = snake_game::$1 & $20-1 -- vbuaa=vbuaa_band_vbuc1 
  and #$20-1
  // [34] if(snake_game::$2>=$f+1) goto snake_game::@3 -- vbuaa_ge_vbuc1_then_la1 
  cmp #$f+1
  bcs __b3
  // snake_game::@28
  // [35] if(step#15>=3+1) goto snake_game::@21 -- vbum1_ge_vbuc1_then_la1 
  lda step
  cmp #3+1
  bcc !__b21+
  jmp __b21
!__b21:
  // [36] phi from snake_game::@28 to snake_game::@3 [phi:snake_game::@28->snake_game::@3]
  // [36] phi from snake_game::@26 to snake_game::@3 [phi:snake_game::@26->snake_game::@3]
  // [36] phi step#1 = step#15 [phi:snake_game::@26->snake_game::@3#0] -- register_copy 
  // [36] phi lfsr#39 = lfsr#16 [phi:snake_game::@26->snake_game::@3#1] -- register_copy 
  // [36] phi snake_game::new_direction#17 = snake_game::new_direction#4 [phi:snake_game::@26->snake_game::@3#2] -- register_copy 
  // snake_game::@3
__b3:
  // [37] snake_game::$12 = snake_game::direction#10 + 2 -- vbuaa=vbum1_plus_2 
  lda direction
  clc
  adc #2
  // [38] snake_game::$13 = snake_game::$12 & 3 -- vbuaa=vbuaa_band_vbuc1 
  and #3
  // [39] if(snake_game::$13==snake_game::new_direction#17) goto snake_game::@4 -- vbuaa_eq_vbum1_then_la1 
  cmp new_direction
  beq __b4
  // snake_game::@22
  // [40] snake_game::direction#35 = snake_game::new_direction#17 -- vbum1=vbum2 
  lda new_direction
  sta direction
  // [41] phi from snake_game::@22 snake_game::@3 to snake_game::@4 [phi:snake_game::@22/snake_game::@3->snake_game::@4]
  // [41] phi snake_game::direction#22 = snake_game::direction#35 [phi:snake_game::@22/snake_game::@3->snake_game::@4#0] -- register_copy 
  // snake_game::@4
__b4:
  // [42] if(snake_game::direction#22==0) goto snake_game::@5 -- vbum1_eq_0_then_la1 
  lda direction
  bne !__b5+
  jmp __b5
!__b5:
  // snake_game::@23
  // [43] if(snake_game::direction#22==1) goto snake_game::@6 -- vbum1_eq_vbuc1_then_la1 
  // Move right
  lda #1
  cmp direction
  bne !__b6+
  jmp __b6
!__b6:
  // snake_game::@24
  // [44] if(snake_game::direction#22==2) goto snake_game::@7 -- vbum1_eq_vbuc1_then_la1 
  // Move down
  lda #2
  cmp direction
  bne !__b7+
  jmp __b7
!__b7:
  // snake_game::@25
  // [45] if(snake_game::direction#22==3) goto snake_game::@8 -- vbum1_eq_vbuc1_then_la1 
  // Move left
  lda #3
  cmp direction
  bne !__b8+
  jmp __b8
!__b8:
  // [46] phi from snake_game::@10 snake_game::@11 snake_game::@25 snake_game::@31 snake_game::@32 to snake_game::@9 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9]
  // [46] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9#0] -- register_copy 
  // [46] phi snake_game::x#18 = snake_game::x#4 [phi:snake_game::@10/snake_game::@11/snake_game::@25/snake_game::@31/snake_game::@32->snake_game::@9#1] -- register_copy 
  jmp __b9
  // [46] phi from snake_game::@7 to snake_game::@9 [phi:snake_game::@7->snake_game::@9]
__b10:
  // [46] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@7->snake_game::@9#0] -- register_copy 
  // [46] phi snake_game::x#18 = $28-1 [phi:snake_game::@7->snake_game::@9#1] -- vbum1=vbuc1 
  lda #$28-1
  sta x
  jmp __b9
  // [46] phi from snake_game::@8 to snake_game::@9 [phi:snake_game::@8->snake_game::@9]
__b11:
  // [46] phi snake_game::y#17 = $19-1 [phi:snake_game::@8->snake_game::@9#0] -- vbum1=vbuc1 
  lda #$19-1
  sta y
  // [46] phi snake_game::x#18 = snake_game::x#10 [phi:snake_game::@8->snake_game::@9#1] -- register_copy 
  // snake_game::@9
__b9:
  // [47] phi from snake_game::@9 to snake_game::@12 [phi:snake_game::@9->snake_game::@12]
  // [47] phi snake_game::i#2 = 0 [phi:snake_game::@9->snake_game::@12#0] -- vwum1=vwuc1 
  lda #<0
  sta i
  sta i+1
// Check for collision with itself
  // snake_game::@12
__b12:
  // [48] if(snake_game::i#2<length#18) goto snake_game::@13 -- vwum1_lt_vbum2_then_la1 
  lda i+1
  bne !+
  lda i
  cmp length
  bcs !__b13+
  jmp __b13
!__b13:
!:
  // snake_game::@14
  // [49] snake_game::i1#0 = (unsigned int)length#18 -- vwum1=_word_vbum2 
  lda length
  sta i1
  lda #0
  sta i1+1
  // [50] phi from snake_game::@14 snake_game::@17 to snake_game::@16 [phi:snake_game::@14/snake_game::@17->snake_game::@16]
__b14:
  // [50] phi snake_game::i1#2 = snake_game::i1#0 [phi:snake_game::@14/snake_game::@17->snake_game::@16#0] -- register_copy 
// Move the snake
  // snake_game::@16
  // [51] if(snake_game::i1#2>0) goto snake_game::@17 -- vwum1_gt_0_then_la1 
  lda i1+1
  bne __b17
  lda i1
  bne __b17
!:
  // snake_game::@18
  // [52] *snake_game::snake_x = snake_game::x#18 -- _deref_pbuc1=vbum1 
  lda x
  sta snake_x
  // [53] *snake_game::snake_y = snake_game::y#17 -- _deref_pbuc1=vbum1 
  lda y
  sta snake_y
  // [54] cbm_plot::c = $51 -- vbum1=vbuc1 
  // Plot the new head and clear the tail
  lda #$51
  sta plot_lib.cbm_plot.c
  // [55] cbm_plot::x = snake_game::x#18 -- vbum1=vbum2 
  lda x
  sta plot_lib.cbm_plot.x
  // [56] cbm_plot::y = snake_game::y#17 -- vbum1=vbum2 
  lda y
  sta plot_lib.cbm_plot.y
  // [57] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [58] cbm_plot::c = $20 -- vbum1=vbuc1 
  lda #$20
  sta plot_lib.cbm_plot.c
  // [59] cbm_plot::x = snake_game::snake_x[length#18] -- vbum1=pbuc1_derefidx_vbum2 
  ldy length
  lda snake_x,y
  sta plot_lib.cbm_plot.x
  // [60] cbm_plot::y = snake_game::snake_y[length#18] -- vbum1=pbuc1_derefidx_vbum2 
  lda snake_y,y
  sta plot_lib.cbm_plot.y
  // [61] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [62] step#2 = ++ step#1 -- vbum1=_inc_vbum1 
  inc step
  // [63] snake_game::$33 = step#2 & 4-1 -- vbuxx=vbum1_band_vbuc1 
  lda #4-1
  and step
  tax
  // [64] if(length#18>=$64) goto snake_game::@20 -- vbum1_ge_vbuc1_then_la1 
  lda length
  cmp #$64
  bcs __b20
  // snake_game::@30
  // [65] if(snake_game::$33!=0) goto snake_game::@20 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b20
  // snake_game::@19
  // [66] length#1 = ++ length#18 -- vbum1=_inc_vbum1 
  inc length
  // [67] phi from snake_game::@18 snake_game::@19 to snake_game::@20 [phi:snake_game::@18/snake_game::@19->snake_game::@20]
  // [67] phi length#26 = length#18 [phi:snake_game::@18/snake_game::@19->snake_game::@20#0] -- register_copy 
  // [67] phi from snake_game::@30 to snake_game::@20 [phi:snake_game::@30->snake_game::@20]
  // snake_game::@20
__b20:
  // [68] call delay
  // [117] phi from snake_game::@20 to delay [phi:snake_game::@20->delay]
  jsr delay
  // [28] phi from snake_game::@20 to snake_game::@1 [phi:snake_game::@20->snake_game::@1]
  // [28] phi snake_game::y#10 = snake_game::y#17 [phi:snake_game::@20->snake_game::@1#0] -- register_copy 
  // [28] phi snake_game::x#10 = snake_game::x#18 [phi:snake_game::@20->snake_game::@1#1] -- register_copy 
  // [28] phi snake_game::new_direction#4 = snake_game::new_direction#17 [phi:snake_game::@20->snake_game::@1#2] -- register_copy 
  // [28] phi snake_game::direction#10 = snake_game::direction#22 [phi:snake_game::@20->snake_game::@1#3] -- register_copy 
  // [28] phi length#18 = length#26 [phi:snake_game::@20->snake_game::@1#4] -- register_copy 
  // [28] phi step#15 = step#2 [phi:snake_game::@20->snake_game::@1#5] -- register_copy 
  // [28] phi lfsr#26 = lfsr#39 [phi:snake_game::@20->snake_game::@1#6] -- register_copy 
  jmp __b2
  // snake_game::@17
__b17:
  // [69] snake_game::$29 = snake_game::i1#2 - 1 -- vwum1=vwum2_minus_1 
  lda i1
  sec
  sbc #1
  sta snake_game__29
  lda i1+1
  sbc #0
  sta snake_game__29+1
  // [70] snake_game::$41 = snake_game::snake_x + snake_game::$29 -- pbuz1=pbuc1_plus_vwum2 
  lda snake_game__29
  clc
  adc #<snake_x
  sta.z snake_game__41
  lda snake_game__29+1
  adc #>snake_x
  sta.z snake_game__41+1
  // [71] snake_game::$42 = snake_game::snake_x + snake_game::i1#2 -- pbuz1=pbuc1_plus_vwum2 
  lda i1
  clc
  adc #<snake_x
  sta.z snake_game__42
  lda i1+1
  adc #>snake_x
  sta.z snake_game__42+1
  // [72] *snake_game::$42 = *snake_game::$41 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (snake_game__41),y
  sta (snake_game__42),y
  // [73] snake_game::$43 = snake_game::snake_y + snake_game::$29 -- pbuz1=pbuc1_plus_vwum2 
  lda snake_game__29
  clc
  adc #<snake_y
  sta.z snake_game__43
  lda snake_game__29+1
  adc #>snake_y
  sta.z snake_game__43+1
  // [74] snake_game::$44 = snake_game::snake_y + snake_game::i1#2 -- pbuz1=pbuc1_plus_vwum2 
  lda i1
  clc
  adc #<snake_y
  sta.z snake_game__44
  lda i1+1
  adc #>snake_y
  sta.z snake_game__44+1
  // [75] *snake_game::$44 = *snake_game::$43 -- _deref_pbuz1=_deref_pbuz2 
  lda (snake_game__43),y
  sta (snake_game__44),y
  // [76] snake_game::i1#1 = -- snake_game::i1#2 -- vwum1=_dec_vwum1 
  lda i1
  bne !+
  dec i1+1
!:
  dec i1
  jmp __b14
  // snake_game::@13
__b13:
  // [77] snake_game::$39 = snake_game::snake_x + snake_game::i#2 -- pbuz1=pbuc1_plus_vwum2 
  lda i
  clc
  adc #<snake_x
  sta.z snake_game__39
  lda i+1
  adc #>snake_x
  sta.z snake_game__39+1
  // [78] snake_game::$40 = snake_game::snake_y + snake_game::i#2 -- pbuz1=pbuc1_plus_vwum2 
  lda i
  clc
  adc #<snake_y
  sta.z snake_game__40
  lda i+1
  adc #>snake_y
  sta.z snake_game__40+1
  // [79] if(*snake_game::$39!=snake_game::x#18) goto snake_game::@15 -- _deref_pbuz1_neq_vbum2_then_la1 
  ldy #0
  lda (snake_game__39),y
  cmp x
  bne __b15
  // snake_game::@29
  // [80] if(*snake_game::$40==snake_game::y#17) goto snake_game::@return -- _deref_pbuz1_eq_vbum2_then_la1 
  lda y
  cmp (snake_game__40),y
  beq __breturn
  // snake_game::@15
__b15:
  // [81] snake_game::i#1 = ++ snake_game::i#2 -- vwum1=_inc_vwum1 
  inc i
  bne !+
  inc i+1
!:
  // [47] phi from snake_game::@15 to snake_game::@12 [phi:snake_game::@15->snake_game::@12]
  // [47] phi snake_game::i#2 = snake_game::i#1 [phi:snake_game::@15->snake_game::@12#0] -- register_copy 
  jmp __b12
  // snake_game::@return
__breturn:
  // [82] return 
  rts
  // snake_game::@8
__b8:
  // [83] if(snake_game::y#10==0) goto snake_game::@9 -- vbum1_eq_0_then_la1 
  lda y
  bne !__b11+
  jmp __b11
!__b11:
  // snake_game::@11
  // [84] snake_game::y#4 = -- snake_game::y#10 -- vbum1=_dec_vbum1 
  dec y
  jmp __b9
  // snake_game::@7
__b7:
  // [85] if(snake_game::x#10==0) goto snake_game::@9 -- vbum1_eq_0_then_la1 
  lda x
  bne !__b10+
  jmp __b10
!__b10:
  // snake_game::@10
  // [86] snake_game::x#4 = -- snake_game::x#10 -- vbum1=_dec_vbum1 
  dec x
  jmp __b9
  // snake_game::@6
__b6:
  // [87] snake_game::y#1 = ++ snake_game::y#10 -- vbum1=_inc_vbum1 
  inc y
  // [88] if(snake_game::y#1<$19) goto snake_game::@32 -- vbum1_lt_vbuc1_then_la1 
  lda y
  cmp #$19
  bcs !__b9+
  jmp __b9
!__b9:
  // [46] phi from snake_game::@6 to snake_game::@9 [phi:snake_game::@6->snake_game::@9]
  // [46] phi snake_game::y#17 = 0 [phi:snake_game::@6->snake_game::@9#0] -- vbum1=vbuc1 
  lda #0
  sta y
  // [46] phi snake_game::x#18 = snake_game::x#10 [phi:snake_game::@6->snake_game::@9#1] -- register_copy 
  jmp __b9
  // [89] phi from snake_game::@6 to snake_game::@32 [phi:snake_game::@6->snake_game::@32]
  // snake_game::@32
  // snake_game::@5
__b5:
  // [90] snake_game::x#1 = ++ snake_game::x#10 -- vbum1=_inc_vbum1 
  inc x
  // [91] if(snake_game::x#1<$28) goto snake_game::@31 -- vbum1_lt_vbuc1_then_la1 
  lda x
  cmp #$28
  bcs !__b9+
  jmp __b9
!__b9:
  // [46] phi from snake_game::@5 to snake_game::@9 [phi:snake_game::@5->snake_game::@9]
  // [46] phi snake_game::y#17 = snake_game::y#10 [phi:snake_game::@5->snake_game::@9#0] -- register_copy 
  // [46] phi snake_game::x#18 = 0 [phi:snake_game::@5->snake_game::@9#1] -- vbum1=vbuc1 
  lda #0
  sta x
  jmp __b9
  // [92] phi from snake_game::@5 to snake_game::@31 [phi:snake_game::@5->snake_game::@31]
  // snake_game::@31
  // [93] phi from snake_game::@28 to snake_game::@21 [phi:snake_game::@28->snake_game::@21]
  // snake_game::@21
__b21:
  // [94] call get_random
  // [104] phi from snake_game::@21 to get_random [phi:snake_game::@21->get_random]
  // [104] phi lfsr#15 = lfsr#16 [phi:snake_game::@21->get_random#0] -- register_copy 
  jsr get_random
  // [95] get_random::return#3 = get_random::return#0
  // snake_game::@27
  // [96] snake_game::$7 = get_random::return#3
  // [97] snake_game::new_direction#1 = snake_game::$7 & 3 -- vbum1=vbuaa_band_vbuc1 
  and #3
  sta new_direction
  // [98] snake_game::$9 = snake_game::new_direction#1 + $30 -- vbuxx=vbum1_plus_vbuc1 
  lax new_direction
  axs #-[$30]
  // [99] cbm_plot::c = snake_game::$9 -- vbum1=vbuxx 
  stx plot_lib.cbm_plot.c
  // [100] cbm_plot::x = 0 -- vbum1=vbuc1 
  lda #0
  sta plot_lib.cbm_plot.x
  // [101] cbm_plot::y = 0 -- vbum1=vbuc1 
  sta plot_lib.cbm_plot.y
  // [102] callexecute cbm_plot  -- call_var_near 
  jsr plot_lib.cbm_plot
  // [103] call get_random_seed
  jsr get_random_seed
  // [36] phi from snake_game::@27 to snake_game::@3 [phi:snake_game::@27->snake_game::@3]
  // [36] phi step#1 = 0 [phi:snake_game::@27->snake_game::@3#0] -- vbum1=vbuc1 
  lda #0
  sta step
  // [36] phi lfsr#39 = lfsr#0 [phi:snake_game::@27->snake_game::@3#1] -- register_copy 
  // [36] phi snake_game::new_direction#17 = snake_game::new_direction#1 [phi:snake_game::@27->snake_game::@3#2] -- register_copy 
  jmp __b3
.segment Data
  snake_x: .fill $64, 0
.segment Data
  snake_y: .fill $64, 0
.segment Data
  snake_game__29: .word 0
.segment Data
  // 0=right, 1=down, 2=left, 3=up
  new_direction: .byte 0
.segment Data
  x: .byte 0
.segment Data
  y: .byte 0
.segment Data
  i1: .word 0
.segment Data
  i: .word 0
.segment Data
  direction: .byte 0
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [14] phi from main to main::@1 [phi:main->main::@1]
  // [14] phi step#12 = 0 [phi:main->main::@1#0] -- vbum1=vbuc1 
  lda #0
  sta step
  // main::@1
  // [15] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [16] call get_random_seed
  jsr get_random_seed
  // [17] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [18] callexecute cbm_clear  -- call_var_near 
  jsr plot_lib.cbm_clear
  // [19] call snake_game
  jsr snake_game
  // [14] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [14] phi step#12 = step#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call __plot_lib_start
  // [11] phi from __start::@1 to __plot_lib_start [phi:__start::@1->__plot_lib_start]
  jsr plot_lib.__plot_lib_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call main
  // [13] phi from __start::@2 to main [phi:__start::@2->main]
  jsr main
  // __start::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  lfsr: .byte 0
.segment Data
  step: .byte 0
.segment Data
  length: .byte 0

.namespace plot_lib {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // cbm_clear
// Define the base address for the screen
// Function to clear the screen by filling it with spaces (0x20)
// void plot_lib.cbm_clear()
cbm_clear: {

    // constants

    // variables

  .label screen_addr = $17
    // [94] phi from cbm_clear to cbm_clear::@1 [phi:cbm_clear->cbm_clear::@1]
  // [94] phi cbm_clear::screen_addr#4 = (char *) 1024 [phi:cbm_clear->cbm_clear::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen_addr
  lda #>$400
  sta.z screen_addr+1
  // [94] phi cbm_clear::y#3 = 0 [phi:cbm_clear->cbm_clear::@1#1] -- vbum1=vbuc1 
  lda #0
  sta y
  // cbm_clear::@1
__b1:
  // [95] if(cbm_clear::y#3<$19) goto cbm_clear::@2 -- vbum1_lt_vbuc1_then_la1 
  lda y
  cmp #$19
  bcc __b4
  // cbm_clear::@return
  // [96] return 
  rts
  // [97] phi from cbm_clear::@1 to cbm_clear::@2 [phi:cbm_clear::@1->cbm_clear::@2]
__b4:
  // [97] phi cbm_clear::screen_addr#2 = cbm_clear::screen_addr#4 [phi:cbm_clear::@1->cbm_clear::@2#0] -- register_copy 
  // [97] phi cbm_clear::x#3 = 0 [phi:cbm_clear::@1->cbm_clear::@2#1] -- vbuxx=vbuc1 
  ldx #0
  // cbm_clear::@2
__b2:
  // [98] if(cbm_clear::x#3<$28) goto cbm_clear::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28
  bcc __b3
  // cbm_clear::@4
  // [99] cbm_clear::y#2 = ++ cbm_clear::y#3 -- vbum1=_inc_vbum1 
  inc y
  // [94] phi from cbm_clear::@4 to cbm_clear::@1 [phi:cbm_clear::@4->cbm_clear::@1]
  // [94] phi cbm_clear::screen_addr#4 = cbm_clear::screen_addr#2 [phi:cbm_clear::@4->cbm_clear::@1#0] -- register_copy 
  // [94] phi cbm_clear::y#3 = cbm_clear::y#2 [phi:cbm_clear::@4->cbm_clear::@1#1] -- register_copy 
  jmp __b1
  // cbm_clear::@3
__b3:
  // [100] *cbm_clear::screen_addr#2 = $20 -- _deref_pbuz1=vbuc1 
  lda #$20
  ldy #0
  sta (screen_addr),y
  // [101] cbm_clear::screen_addr#1 = ++ cbm_clear::screen_addr#2 -- pbuz1=_inc_pbuz1 
  inc.z screen_addr
  bne !+
  inc.z screen_addr+1
!:
  // [102] cbm_clear::x#2 = ++ cbm_clear::x#3 -- vbuxx=_inc_vbuxx 
  inx
  // [97] phi from cbm_clear::@3 to cbm_clear::@2 [phi:cbm_clear::@3->cbm_clear::@2]
  // [97] phi cbm_clear::screen_addr#2 = cbm_clear::screen_addr#1 [phi:cbm_clear::@3->cbm_clear::@2#0] -- register_copy 
  // [97] phi cbm_clear::x#3 = cbm_clear::x#2 [phi:cbm_clear::@3->cbm_clear::@2#1] -- register_copy 
  jmp __b2
.segment Data
  y: .byte 0
}

    // code segment
.segment Code
  // cbm_plot
// Function to plot a character on the screen at (x, y)
// void plot_lib.cbm_plot(__mem() char c, __mem() char x, __mem() char y)
cbm_plot: {

    // constants

    // variables

  .label screen_addr = $17
    // [82] if(cbm_plot::x>=$28) goto cbm_plot::@return -- vbum1_ge_vbuc1_then_la1 
  lda x
  cmp #$28
  bcs __breturn
  // cbm_plot::@2
  // [83] if(cbm_plot::y>=$19) goto cbm_plot::@return -- vbum1_ge_vbuc1_then_la1 
  lda y
  cmp #$19
  bcs __breturn
  // cbm_plot::@1
  // [84] cbm_plot::$7 = (unsigned int)cbm_plot::y -- vwum1=_word_vbum2 
  sta cbm_plot__7
  lda #0
  sta cbm_plot__7+1
  // [85] cbm_plot::$9 = cbm_plot::$7 << 2 -- vwum1=vwum2_rol_2 
  lda cbm_plot__7
  asl
  sta cbm_plot__9
  lda cbm_plot__7+1
  rol
  sta cbm_plot__9+1
  asl cbm_plot__9
  rol cbm_plot__9+1
  // [86] cbm_plot::$10 = cbm_plot::$9 + cbm_plot::$7 -- vwum1=vwum2_plus_vwum1 
  clc
  lda cbm_plot__10
  adc cbm_plot__9
  sta cbm_plot__10
  lda cbm_plot__10+1
  adc cbm_plot__9+1
  sta cbm_plot__10+1
  // [87] cbm_plot::$4 = cbm_plot::$10 << 3 -- vwum1=vwum1_rol_3 
  asl cbm_plot__4
  rol cbm_plot__4+1
  asl cbm_plot__4
  rol cbm_plot__4+1
  asl cbm_plot__4
  rol cbm_plot__4+1
  // [88] cbm_plot::$5 = $400 + cbm_plot::$4 -- vwum1=vwuc1_plus_vwum1 
  lda cbm_plot__5
  clc
  adc #<$400
  sta cbm_plot__5
  lda cbm_plot__5+1
  adc #>$400
  sta cbm_plot__5+1
  // [89] cbm_plot::$8 = (unsigned int)cbm_plot::x -- vwum1=_word_vbum2 
  lda x
  sta cbm_plot__8
  lda #0
  sta cbm_plot__8+1
  // [90] cbm_plot::screen_addr#0 = cbm_plot::$5 + cbm_plot::$8 -- vwuz1=vwum2_plus_vwum3 
  lda cbm_plot__5
  clc
  adc cbm_plot__8
  sta.z screen_addr
  lda cbm_plot__5+1
  adc cbm_plot__8+1
  sta.z screen_addr+1
  // [91] *((char *)cbm_plot::screen_addr#0) = cbm_plot::c -- _deref_pbuz1=vbum2 
  // Plot the character
  lda c
  ldy #0
  sta (screen_addr),y
  // cbm_plot::@return
__breturn:
  // [92] return 
  rts
.segment Data
  c: .byte 0
.segment Data
  x: .byte 0
.segment Data
  y: .byte 0
.segment Data
  .label cbm_plot__4 = cbm_plot__7
.segment Data
  .label cbm_plot__5 = cbm_plot__7
.segment Data
  cbm_plot__7: .word 0
.segment Data
  cbm_plot__8: .word 0
.segment Data
  cbm_plot__9: .word 0
.segment Data
  .label cbm_plot__10 = cbm_plot__7
}

    // code segment
.segment Code
  // __plot_lib_start
// void plot_lib.__plot_lib_start()
__plot_lib_start: {

    // constants

    // variables

    // __plot_lib_start::@return
  // [1] return 
  rts
}

    // Exported Global Data

} // namespace
