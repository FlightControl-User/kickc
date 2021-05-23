
typedef unsigned short heap_handle;
typedef unsigned short heap_header_address;
typedef unsigned short heap_header_size;
typedef unsigned short heap_header_info;
typedef unsigned char heap_bank;
typedef void* heap_ptr;

const byte heap_type_bram = 0x00;
const byte heap_type_vram = 0x80;
const byte heap_type_mask = 0x80;

const byte heap_size_mask = 0x7F;

struct HEAP_SEGMENT {

	byte HeapType;

	heap_bank HeapFloorBank;
	heap_ptr HeapFloorPtr;
	heap_bank HeapCeilBank;
	heap_ptr HeapCeilPtr;

	heap_header_address freeList;
	heap_header_address idleList;
	heap_header_address heapList;
	heap_header_address HeaderPosition;
	heap_header_address HeapPosition;

	heap_bank HeaderFloorBank;
	heap_ptr HeaderFloorPtr;
	heap_bank HeaderCeilBank;
	heap_ptr HeaderCeilPtr;
};

typedef struct HEAP_SEGMENT heap_segment_type;
typedef struct HEAP_SEGMENT* heap_segment;

heap_segment heap_segment_bram(
	unsigned char segment, 
	heap_bank HeapFloorBank, 
	heap_bank HeapCeilBank
	);

heap_segment heap_segment_vram(
	unsigned char segment, 
	heap_bank HeapFloorBank, 
	heap_ptr HeapFloorPtr, 
	heap_bank HeapCeilBank, 
	heap_ptr HeapCeilPtr,
	heap_bank HeaderBank,
	heap_ptr HeaderFloorPtr,
	heap_ptr HeaderCeilPtr
	);

heap_handle heap_alloc(heap_segment s, heap_header_size size);

heap_ptr heap_data_get(heap_header_address address);


