  // File Comments
  // Library
.namespace library_return {
  // Upstart
.cpu _65c02
  
#if __asm_import__
#else
.segmentdef Code                    [start=$80d]
.segmentdef Data                    [startAfter="CodeConIO"]
#endif
  // Global Constants & labels
  .const STACK_BASE = $103
.segment Code
  // return_2
// __zp(2) char return_2(__zp(2) char num)
return_2: {
    .const OFFSET_STACK_NUM = 0
    .const OFFSET_STACK_RETURN_0 = 0
    .label num = 2
    .label return = 2
    // [0] return_2::num#0 = stackidx(char,return_2::OFFSET_STACK_NUM) -- vbuz1=_stackidxbyte_vbuc1 
    tsx
    lda STACK_BASE+OFFSET_STACK_NUM,x
    sta.z num
    // return num+2;
    // [1] return_2::return#0 = return_2::num#0 + 2 -- vbuz1=vbuz1_plus_2 
    lda.z return
    clc
    adc #2
    sta.z return
    // return_2::@return
    // }
    // [2] stackidx(char,return_2::OFFSET_STACK_RETURN_0) = return_2::return#0 -- _stackidxbyte_vbuc1=vbuz1 
    tsx
    sta STACK_BASE+OFFSET_STACK_RETURN_0,x
    // [3] return 
    rts
}
  // return_1
// __zp(2) char return_1(__zp(2) char num)
return_1: {
    .label num = 2
    .label return = 2
    .label return_1__0 = 2
    // num+1
    // [4] return_1::$0 = return_1::num + 1 -- vbuz1=vbuz1_plus_1 
    inc.z return_1__0
    // return num+1;
    // [5] return_1::return = return_1::$0
    // return_1::@return
    // }
    // [6] return 
    rts
}
  // File Data
}
