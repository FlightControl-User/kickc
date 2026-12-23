// PET BASIC program in the default unbanked RAM.
.file [name="%O", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0401]
.segmentdef Code [start=%P, max=$7fff]
.segmentdef Data [startAfter="Code", max=$7fff]
.segment Basic
:BasicUpstart(%E)
