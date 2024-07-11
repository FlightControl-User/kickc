  // Commodore 64 PRG executable file
.file [name="declared-memory-var-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declaring a variable as "memory", meaning it will be stored in memory and accessed through an implicit pointer (using load/store)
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
  .const reg_zp_flex = '.'
  .const reg_mem_flex = '.'
  .const default_default = '.'
  .const reg_default = '.'
  .const default_zp_flex = '.'
  .const default_mem_flex = '.'

    // variables
  .label default_mem_abs = $1001
  .label reg_mem_abs = $1000

  .label default_zp_abs = $11
  .label reg_zp_abs = $10
    // [0] main::reg_zp_abs#0 = '.' -- vbuz1=vbuc1 
  lda #'.'
  sta.z reg_zp_abs
  // [1] main::reg_mem_abs#0 = '.' -- vbum1=vbuc1 
  sta reg_mem_abs
  // [2] main::default_zp_abs = '.' -- vbuz1=vbuc1 
  sta.z default_zp_abs
  // [3] main::default_mem_abs = '.' -- vbum1=vbuc1 
  sta default_mem_abs
  // [4] call out
  // [24] phi from main to out [phi:main->out]
  // [24] phi i#27 = 0 [phi:main->out#0] -- vbuyy=vbuc1 
  ldy #0
  // [24] phi out::c#10 = main::reg_zp_flex [phi:main->out#1] -- vbuxx=vbuc1 
  ldx #reg_zp_flex
  jsr out
  // main::@1
  // [5] out::c#1 = main::reg_zp_abs#0 -- vbuxx=vbuz1 
  ldx.z reg_zp_abs
  // [6] call out
  // [24] phi from main::@1 to out [phi:main::@1->out]
  // [24] phi i#27 = i#11 [phi:main::@1->out#0] -- register_copy 
  // [24] phi out::c#10 = out::c#1 [phi:main::@1->out#1] -- register_copy 
  jsr out
  // [7] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [8] call out
  // [24] phi from main::@2 to out [phi:main::@2->out]
  // [24] phi i#27 = i#11 [phi:main::@2->out#0] -- register_copy 
  // [24] phi out::c#10 = main::reg_mem_flex [phi:main::@2->out#1] -- vbuxx=vbuc1 
  ldx #reg_mem_flex
  jsr out
  // main::@3
  // [9] out::c#3 = main::reg_mem_abs#0 -- vbuxx=vbum1 
  ldx reg_mem_abs
  // [10] call out
  // [24] phi from main::@3 to out [phi:main::@3->out]
  // [24] phi i#27 = i#11 [phi:main::@3->out#0] -- register_copy 
  // [24] phi out::c#10 = out::c#3 [phi:main::@3->out#1] -- register_copy 
  jsr out
  // [11] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [12] call out
  // [24] phi from main::@4 to out [phi:main::@4->out]
  // [24] phi i#27 = i#11 [phi:main::@4->out#0] -- register_copy 
  // [24] phi out::c#10 = main::default_default [phi:main::@4->out#1] -- vbuxx=vbuc1 
  ldx #default_default
  jsr out
  // [13] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [14] call out
  // [24] phi from main::@5 to out [phi:main::@5->out]
  // [24] phi i#27 = i#11 [phi:main::@5->out#0] -- register_copy 
  // [24] phi out::c#10 = main::reg_default [phi:main::@5->out#1] -- vbuxx=vbuc1 
  ldx #reg_default
  jsr out
  // [15] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // main::@6
  // [16] call out
  // [24] phi from main::@6 to out [phi:main::@6->out]
  // [24] phi i#27 = i#11 [phi:main::@6->out#0] -- register_copy 
  // [24] phi out::c#10 = main::default_zp_flex [phi:main::@6->out#1] -- vbuxx=vbuc1 
  ldx #default_zp_flex
  jsr out
  // main::@7
  // [17] out::c#7 = main::default_zp_abs -- vbuxx=vbuz1 
  ldx.z default_zp_abs
  // [18] call out
  // [24] phi from main::@7 to out [phi:main::@7->out]
  // [24] phi i#27 = i#11 [phi:main::@7->out#0] -- register_copy 
  // [24] phi out::c#10 = out::c#7 [phi:main::@7->out#1] -- register_copy 
  jsr out
  // [19] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [20] call out
  // [24] phi from main::@8 to out [phi:main::@8->out]
  // [24] phi i#27 = i#11 [phi:main::@8->out#0] -- register_copy 
  // [24] phi out::c#10 = main::default_mem_flex [phi:main::@8->out#1] -- vbuxx=vbuc1 
  ldx #default_mem_flex
  jsr out
  // main::@9
  // [21] out::c#9 = main::default_mem_abs -- vbuxx=vbum1 
  ldx default_mem_abs
  // [22] call out
  // [24] phi from main::@9 to out [phi:main::@9->out]
  // [24] phi i#27 = i#11 [phi:main::@9->out#0] -- register_copy 
  // [24] phi out::c#10 = out::c#9 [phi:main::@9->out#1] -- register_copy 
  jsr out
  // main::@return
  // [23] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(X) char c)
out: {

    // constants

    // variables

    // [25] SCREEN[i#27] = out::c#10 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta SCREEN,y
  // [26] i#11 = ++ i#27 -- vbuyy=_inc_vbuyy 
  iny
  // out::@return
  // [27] return 
  rts
}

    // File Data Internal or Ignore

