  // File Comments
/* compile with C64 */
  // Library
.namespace lib {
  // Upstart
.cpu _65c02
  
#if __asm_import__
#else
.segmentdef Code                    [start=$80d]
.segmentdef Data                    [startAfter="Code"]
#endif
  // Global Constants & labels
.segment Code
  // plus
// __zp(2) char plus(__zp(2) char a, __zp(2) char b)
plus: {
    .label a = 2
    .label b = 2
    .label return = 2
    .label plus__0 = 2
    // a+b
    // [0] plus::$0 = plus::a + plus::b -- vbuz1=vbuz1_plus_vbuz1 
    lda.z plus__0
    asl
    sta.z plus__0
    // return a+b;
    // [1] plus::return = plus::$0
    // plus::@return
    // }
    // [2] return 
    rts
}
  // File Data
}
