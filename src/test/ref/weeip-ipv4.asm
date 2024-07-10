  // Commodore 64 PRG executable file
.file [name="weeip-ipv4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SIZEOF_UNION_HEADER = $28
  .label OFFSET_STRUCT_ARP_HDR_ORIG_HW = 8
  .label OFFSET_STRUCT_ARP_HDR_DEST_IP = $18
  .label OFFSET_STRUCT_IP_HDR_SOURCE = $c
  .label OFFSET_STRUCT_IP_T = $14
  .label OFFSET_STRUCT_TCP_HDR_CHECKSUM = $10
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)(struct EUI48 *)(struct ARP_HDR *)&header+OFFSET_STRUCT_ARP_HDR_ORIG_HW+5) = $ff -- _deref_pbuc1=vbuc2 
  lda #$ff
  sta header+OFFSET_STRUCT_ARP_HDR_ORIG_HW+5
  // [1] *((char *)(union IPV4 *)(struct ARP_HDR *)&header+OFFSET_STRUCT_ARP_HDR_DEST_IP+3) = $ff -- _deref_pbuc1=vbuc2 
  sta header+OFFSET_STRUCT_ARP_HDR_DEST_IP+3
  // [2] *SCREEN = memcpy(*(&header), union HEADER, SIZEOF_UNION_HEADER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_UNION_HEADER
!:
  lda header-1,y
  sta SCREEN-1,y
  dey
  bne !-
  // [3] *((unsigned long *)(union IPV4 *)(struct IP_HDR *)(struct IP *)&header+OFFSET_STRUCT_IP_HDR_SOURCE) = $dddddddd -- _deref_pduc1=vduc2 
  lda #<$dddddddd
  sta header+OFFSET_STRUCT_IP_HDR_SOURCE
  lda #>$dddddddd
  sta header+OFFSET_STRUCT_IP_HDR_SOURCE+1
  lda #<$dddddddd>>$10
  sta header+OFFSET_STRUCT_IP_HDR_SOURCE+2
  lda #>$dddddddd>>$10
  sta header+OFFSET_STRUCT_IP_HDR_SOURCE+3
  // [4] *((unsigned int *)(struct TCP_HDR *)(union T *)(struct IP *)&header+OFFSET_STRUCT_IP_T+OFFSET_STRUCT_TCP_HDR_CHECKSUM) = $eeee -- _deref_pwuc1=vwuc2 
  lda #<$eeee
  sta header+OFFSET_STRUCT_IP_T+OFFSET_STRUCT_TCP_HDR_CHECKSUM
  lda #>$eeee
  sta header+OFFSET_STRUCT_IP_T+OFFSET_STRUCT_TCP_HDR_CHECKSUM+1
  // [5] *(SCREEN+1*SIZEOF_UNION_HEADER) = memcpy(*(&header), union HEADER, SIZEOF_UNION_HEADER) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_UNION_HEADER
!:
  lda header-1,y
  sta SCREEN+1*SIZEOF_UNION_HEADER-1,y
  dey
  bne !-
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  header: .fill SIZEOF_UNION_HEADER, 0

