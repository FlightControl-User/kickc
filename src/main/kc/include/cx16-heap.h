
typedef unsigned short heap_handle;
typedef unsigned short heap_header_size;
typedef unsigned short heap_header_info;
typedef unsigned char heap_bank;
typedef unsigned long heap_address;
typedef void* heap_ptr;
typedef unsigned int heap_word;

const byte heap_type_bram = 0x00;
const byte heap_type_vram = 0x80;
const byte heap_type_mask = 0x80;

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
	unsigned char segment, 
	heap_bank HeapFloorBank, 
	heap_bank HeapCeilBank
	);

heap_segment heap_segment_vram(
	unsigned char segment, 
	heap_bank HeapCeilBank, 
	heap_ptr HeapCeilPtr, 
	dword HeapSize,
	heap_bank HeaderBank,
	heap_ptr HeaderCeilPtr,
	word HeaderSize
	);

heap_handle heap_alloc(
	heap_segment s,
	heap_header_size size
	);

heap_ptr heap_data_ptr(
	heap_handle handle
	);

heap_word heap_data_word(
	heap_handle handle
	);

heap_bank heap_data_bank(
	heap_handle handle
	);


