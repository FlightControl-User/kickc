
typedef unsigned short heap_handle;
typedef unsigned short heap_header_size;
typedef unsigned short heap_header_info;
typedef unsigned int heap_size;
typedef byte heap_bank;
typedef unsigned long heap_address;
typedef byte* heap_ptr;
typedef unsigned int heap_word;

const byte heap_type_bram = 0x00;
const byte heap_type_vram = 0x80;
const byte heap_type_mask = 0x80;

const unsigned int heap_bram_bank_min = 0;
const unsigned int heap_bram_ptr_min = 0xA000;
const unsigned int heap_bram_bank_max = 64;
const unsigned int heap_bram_ptr_max = 0xC000;
const unsigned int heap_bram_ptr_mask = 0x1FFF;
const unsigned int heap_bram_ptr_base = 0xA000;

const unsigned int heap_vram_bank_min = 0;
const unsigned int heap_vram_ptr_min = 0x0000;
const unsigned int heap_vram_bank_max = 1;
const unsigned int heap_vram_ptr_max = 0xF800;
const unsigned int heap_vram_ptr_mask = 0xFFFF;
const unsigned int heap_vram_ptr_base = 0x0000;


const byte heap_size_mask = 0x7F;

struct HEAP_SEGMENT {

	byte HeapType;

	heap_address HeapFloor;
	heap_bank HeapFloorBank;
	heap_ptr HeapFloorPtr;
	heap_address HeapCeil;
	heap_bank HeapCeilBank;
	heap_ptr HeapCeilPtr;

	heap_handle freeList;
	heap_handle idleList;
	heap_handle heapList;
	heap_handle HeaderPosition;
	heap_handle HeapPosition;

	heap_bank HeaderFloorBank;
	heap_ptr HeaderFloorPtr;
	heap_bank HeaderCeilBank;
	heap_ptr HeaderCeilPtr;
};

typedef struct HEAP_SEGMENT heap_segment_type;
typedef struct HEAP_SEGMENT* heap_segment;

/**
 * Header Block layout.
 * Contains 16 bit condensed pointer to data header.
 * Contains size of data header.
 * Contains condensed pointers to next and previous header blocks.
 */
struct HEAP_HEADER {
	heap_handle data;
	heap_header_size size;
	heap_handle next;
	heap_handle prev;
};

typedef struct HEAP_HEADER heap_header;
typedef struct HEAP_HEADER* heap_header_ptr;

heap_segment heap_segment_bram(
	unsigned char Segment, 
	heap_bank HeapCeilBankBram,
	heap_ptr HeapCeilPtrBram,
	heap_bank HeapFloorBankBram,
	heap_ptr HeapFloorPtrBram 
	);

heap_segment heap_segment_vram(
	unsigned char Segment, 
	heap_bank HeapCeilBankVram, 
	heap_ptr HeapCeilPtrVram, 
	heap_bank HeapFloorBankVram,
	heap_ptr HeapFloorPtrVram,
	heap_bank HeaderFloorBankBram,
	heap_ptr HeaderFloorPtrBram,
	word HeaderCount
	);

heap_segment heap_segment_vram_linked(
	unsigned char Segment, 
	heap_segment HeapCeilSegment,
	heap_size HeapSegmentSize,
	heap_bank HeaderFloorBankBram,
	heap_ptr HeaderFloorPtrBram,
	word HeaderCount
	);

heap_handle heap_alloc(
	heap_segment s,
	heap_header_size size
	);

heap_ptr heap_data_ptr(
	heap_handle handle
	);


heap_bank heap_data_bank(
	heap_handle handle
	);

heap_handle heap_data_handle(
	heap_handle handle
	);

unsigned long heap_segment_vram_floor_ulong(heap_segment segment);
heap_bank heap_segment_vram_floor_bank(heap_segment segment);
heap_ptr heap_segment_vram_floor_ptr(heap_segment segment);

heap_handle heap_handle_bram_pack( heap_bank bank_bram, heap_ptr ptr_bram);
heap_bank heap_handle_bram_unpack_bank(heap_handle handle);
heap_ptr heap_handle_bram_unpack_ptr(heap_handle handle);

heap_handle heap_handle_vram_pack(heap_bank bank_vram, heap_ptr ptr_vram);
heap_bank heap_handle_vram_unpack_bank(heap_handle handle);
heap_ptr heap_handle_vram_unpack_ptr(heap_handle handle);


