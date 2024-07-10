  // Commodore 64 PRG executable file
.file [name="liverange-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test propagation of live ranges back over PHI-calls
// The idx-variable is alive between the two calls to out() - but not before the first call.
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

    // [1] call out
  // [5] phi from main to out [phi:main->out]
  // [5] phi idx#11 = 0 [phi:main->out#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi out::c#2 = 'c' [phi:main->out#1] -- vbuaa=vbuc1 
  lda #'c'
  jsr out
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call out
  // [5] phi from main::@1 to out [phi:main::@1->out]
  // [5] phi idx#11 = idx#12 [phi:main::@1->out#0] -- register_copy 
  // [5] phi out::c#2 = 'm' [phi:main::@1->out#1] -- vbuaa=vbuc1 
  lda #'m'
  jsr out
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(A) char c)
out: {

    // constants

    // variables

    // [6] SCREEN[idx#11] = out::c#2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [7] idx#12 = ++ idx#11 -- vbuxx=_inc_vbuxx 
  inx
  // out::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore

