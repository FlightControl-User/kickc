.file                               [name="%O", type="prg", segments="Program"]
.segmentdef Program                 [segments="Basic, Code, Data, CodeConIO, DataConIO"]
.segmentdef Basic                   [start=$0801]
.segmentdef Code                    [start=%P]
.segmentdef Data                    [startAfter="Code",max=$7800]
.segmentdef CodeConIO               [startAfter="Data"] 
.segmentdef DataConIO               [startAfter="CodeConIO"] 

.segment Basic
:BasicUpstart(%E)
.segment Code
.segment Data

