
#if __asm_import__
#else
.segmentdef Code                    [start=%P]
.segmentdef CodeConIO               [startAfter="Code"]
.segmentdef Data                    [startAfter="CodeConIO"]
.segmentdef DataConIO               [startAfter="Data"]
#endif