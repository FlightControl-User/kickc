  // File Comments
// Post-increment expression causes  java.lang.ClassCastException: class dk.camelot64.kickc.model.values.ConstantBinary cannot be cast to class dk.camelot64.kickc.model.values.LValue
// Should result in a proper error
  // Upstart
.cpu _65c02
  // Commodore 64 PRG executable file
.file [name="post-increment-problem-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
  // Global Constants & labels
.segment Code
  // main
main: {
    // main::@return
    // }
    // [1] return 
    rts
}
  // File Data
