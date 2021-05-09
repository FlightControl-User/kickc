
typedef unsigned short heap_handle;
typedef unsigned short heap_header_address;
typedef unsigned short heap_size;
typedef unsigned char heap_bank;
typedef void* heap_ptr;

struct HEAP_SEGMENT {

	bool used;
	heap_bank bottomBank;
	heap_bank topBank;
	heap_header_address freeList;
	heap_header_address idleList;
	heap_header_address heapList;
	heap_header_address headerTop;
	heap_header_address heapTop;

};

typedef struct HEAP_SEGMENT heap_segment;
typedef struct HEAP_SEGMENT* heap_segment_ptr;

heap_segment_ptr heap_segment_bram(unsigned char segment, heap_bank bottomBank, heap_bank topBank);
