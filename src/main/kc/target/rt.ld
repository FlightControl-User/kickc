// RT entry stub calls the program directly without a BASIC upstart.
.file [name="%O", type="prg", segments="Program"]
.segmentdef Program [segments="Entry, Code, Data"]
.segmentdef Entry [start=$0801]
.segmentdef Code [startAfter="Entry"]
.segmentdef Data [startAfter="Code"]
.segmentdef Result [startAfter="Data"]
.segment Entry
  jsr %E
  brk
.segment Code
