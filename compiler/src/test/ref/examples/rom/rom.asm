  // ROM linking file
.file [name="rom.bin", type="bin", segments="Rom"]
.segmentdef Rom [segments="RomCode, RomData"]
.segmentdef RomCode [start=$f000]
.segmentdef RomData [startAfter="RomCode"]
.segmentdef TestRom
    // File Comments
// Demonstrates how to code a ROM
// The rom.ld linker file declares segments for RomCode and RomData. 
// It also declares a TestRom segment used for testing the ROM calls.This ensures that the compiler does not optimize them away.
  // Global constants and variables

    // constants
  .label STACK_BASE = $103

    // variables

    // code segment
.segment RomCode
  // call1
// A stack based ROM function that will transfer all parameters and return values through the stack.
// __register(A) char call1(__zp(2) char param1, __register(A) char param2)
call1: {

    // constants
  .const OFFSET_STACK_PARAM1 = 1
  .const OFFSET_STACK_PARAM2 = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label param1 = 0
    // [29] call1::param1#0 = stackidx(char,call1::OFFSET_STACK_PARAM1) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PARAM1,x
  sta.z param1
  // [30] call1::param2#0 = stackidx(char,call1::OFFSET_STACK_PARAM2) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_PARAM2,x
  // [31] call1::return#0 = call1::param1#0 + call1::param2#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z param1
  // call1::@return
  // [32] stackidx(char,call1::OFFSET_STACK_RETURN_1) = call1::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [33] return 
  rts
}

    // code segment
.segment RomCode
  // call2
// A memory based ROM function that will transfer all parameters and return values through zeropage.
// __zp(2) char call2(__register(X) char param1, __register(A) char param2)
call2: {

    // constants

    // variables

  .label return = 0
    // [35] call2::$0 = call2::param1#2 + call2::param2#2 -- vbuaa=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  // [36] call2::return = call2::$0 -- vbuz1=vbuaa 
  sta.z return
  // call2::@return
  // [37] return 
  rts
}

    // code segment
.segment RomCode
  // call3
// A "normal" optimized ROM function that will transfer parameters and return value through registers or zeropage.
// __register(A) char call3(__register(X) char param1, __register(A) char param2)
call3: {

    // constants

    // variables

    // [39] call3::return#0 = call3::param1#2 + call3::param2#2 -- vbuaa=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  // call3::@return
  // [40] return 
  rts
}

    // code segment
.segment TestRom
  // main
// void main()
main: {

    // constants
  .label ptr = $fe

    // variables

    // [0] stackpush(char) = 1 -- _stackpushbyte_=vbuc1 
  lda #1
  pha
  // [1] stackpush(char) = 2 -- _stackpushbyte_=vbuc1 
  lda #2
  pha
  // [2] callexecute call1  -- call_vprc1 
  jsr call1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [4] main::$0 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // [5] *main::ptr = main::$0 -- _deref_pbuc1=vbuaa 
  sta.z ptr
  // [6] stackpush(char) = 3 -- _stackpushbyte_=vbuc1 
  lda #3
  pha
  // [7] stackpush(char) = 4 -- _stackpushbyte_=vbuc1 
  lda #4
  pha
  // [8] callexecute call1  -- call_vprc1 
  jsr call1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [10] main::$1 = stackpull(char) -- vbuaa=_stackpullbyte_ 
  pla
  // [11] *main::ptr = main::$1 -- _deref_pbuc1=vbuaa 
  sta.z ptr
  // [12] call call2
  // [34] phi from main to call2 [phi:main->call2]
  // [34] phi call2::param2#2 = 2 [phi:main->call2#0] -- vbuaa=vbuc1 
  lda #2
  // [34] phi call2::param1#2 = 1 [phi:main->call2#1] -- vbuxx=vbuc1 
  ldx #1
  jsr call2
  // [13] call2::return = call2::return
  // main::@1
  // [14] main::$2 = call2::return -- vbuaa=vbuz1 
  lda.z call2.return
  // [15] *main::ptr = main::$2 -- _deref_pbuc1=vbuaa 
  sta.z ptr
  // [16] call call2
  // [34] phi from main::@1 to call2 [phi:main::@1->call2]
  // [34] phi call2::param2#2 = 4 [phi:main::@1->call2#0] -- vbuaa=vbuc1 
  lda #4
  // [34] phi call2::param1#2 = 3 [phi:main::@1->call2#1] -- vbuxx=vbuc1 
  ldx #3
  jsr call2
  // [17] call2::return = call2::return
  // main::@2
  // [18] main::$3 = call2::return -- vbuaa=vbuz1 
  lda.z call2.return
  // [19] *main::ptr = main::$3 -- _deref_pbuc1=vbuaa 
  sta.z ptr
  // [20] call call3
  // [38] phi from main::@2 to call3 [phi:main::@2->call3]
  // [38] phi call3::param2#2 = 2 [phi:main::@2->call3#0] -- vbuaa=vbuc1 
  lda #2
  // [38] phi call3::param1#2 = 1 [phi:main::@2->call3#1] -- vbuxx=vbuc1 
  ldx #1
  jsr call3
  // [21] call3::return#2 = call3::return#0
  // main::@3
  // [22] main::$4 = call3::return#2
  // [23] *main::ptr = main::$4 -- _deref_pbuc1=vbuaa 
  sta.z ptr
  // [24] call call3
  // [38] phi from main::@3 to call3 [phi:main::@3->call3]
  // [38] phi call3::param2#2 = 4 [phi:main::@3->call3#0] -- vbuaa=vbuc1 
  lda #4
  // [38] phi call3::param1#2 = 3 [phi:main::@3->call3#1] -- vbuxx=vbuc1 
  ldx #3
  jsr call3
  // [25] call3::return#3 = call3::return#0
  // main::@4
  // [26] main::$5 = call3::return#3
  // [27] *main::ptr = main::$5 -- _deref_pbuc1=vbuaa 
  sta.z ptr
  // main::@return
  // [28] return 
  rts
}

    // File Data Internal or Ignore

