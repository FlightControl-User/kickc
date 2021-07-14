#include <stdio.h>
#include <string.h>
#include <cx16.h>
#include <cx16-heap.h>
#include <cx16-veralib.h>

struct HEAP_SEGMENT heap_segments[16];

/**
 * Get vram floor unsigned long defined for a segment.
 */
 dword heap_segment_vram_floor_ulong(struct HEAP_SEGMENT* Segment) {
	heap_bank bank = cx16_vram_unpack_bank(Segment->HeapFloor);
	dword ulong = ((dword)bank)*0x10000;
	heap_offset offset = cx16_vram_unpack_offset(Segment->HeapFloor);
	ulong = ulong + (word)offset;
	return ulong;
}

/**
* Get header pointer and bank in bram.
*/
heap_header_ptr heap_header_get(heap_handle handle) {

	/* bank */
	byte bank = cx16_bram_unpack_bank(handle);
	cx16_bram_bank_set(bank);
	// unsigned char bank = (heap_bank)(>handle) >> 2;
	// printf("heap_header_get bank:%p\n",bank);

	return (heap_header_ptr)cx16_bram_unpack_ptr(handle);
}

/**
* Get data handle.
*/
heap_handle heap_data_handle(heap_handle handle) {

	cx16_bank old_bank = cx16_bram_bank_get();
	// printf("handle = %x\n", handle);
	heap_handle data_handle = heap_header_get(handle)->data;
	cx16_bram_bank_set(old_bank);
	return data_handle;
}


/**
* Get data header pointer and bank or prepare vera registers.
*/
heap_bank heap_data_bank(heap_handle handle) {

	cx16_bank old_bank = cx16_bram_bank_get();
	// printf("handle = %x\n", handle);
	heap_handle data_handle = heap_header_get(handle)->data;
	heap_header_info header_info = heap_header_get(handle)->size;
	header_info &= heap_type_mask;
	cx16_bram_bank_set(old_bank);

	// Data blocks in bram or in vram are handled differently.
	// We only need to bank if the data is in bram, otherwise the programmer will handle it.
	//printf("heap_data_bank: header info = %x\n", header_info);
	if(header_info == heap_type_bram) {
		// return the bank of the data handle, which is expressed in bram format.
		return cx16_bram_unpack_bank(data_handle);
	} else {
		// return the bank of the data handle, which is expressed in vram format.
		return cx16_vram_unpack_bank(data_handle);
	}

}

/**
* Get data header pointer and bank or prepare vera registers.
*/
heap_ptr heap_data_ptr(heap_handle handle) {

	heap_handle data_handle = heap_header_get(handle)->data;
	heap_header_info header_info = heap_header_get(handle)->size;
	header_info &= heap_type_mask;

	// Data blocks in bram or in vram are handled differently.
	// We only need to bank if the data is in bram, otherwise the programmer will handle it.
	if(header_info == heap_type_bram) {
		// cx16_bram_bank_set((heap_bank)(>data_handle) >> 2);
		byte bank = cx16_bram_unpack_bank(data_handle);
		cx16_bram_bank_set(bank);
		return (heap_ptr)cx16_bram_unpack_ptr(data_handle);
	} else {
		return (heap_ptr)cx16_vram_unpack_offset(data_handle);
	}
}





/**
* Get size
*/
heap_header_size heap_header_size_get(heap_handle address) {
	char oldbank = cx16_bram_bank_get();
	heap_header_info header_info = heap_header_get(address)->size;
	header_info &= heap_size_mask;
	heap_header_size size = header_info;
	cx16_bram_bank_set(oldbank);
	size = size << 3;
	return size;
}

/**
* Insert header in List
*/
heap_handle heap_header_list_insert(heap_handle *list, heap_handle header) {

	// Missing ASM fragment Fragment not found _deref_pwuz1_neq_vwuc1_then_la1. Attempted variations _deref_pwuz1_neq_vwuc1_then_la1 _deref_pwuz1_neq_vduc1_then_la1 _deref_pwuz1_neq_vdsc1_then_la1
	// if (*list == 0xffff) {
	if (*list == 0xffff) {
		// empty list
		*list = header;
		// Missing ASM fragment Fragment not found pwuz1_derefidx_vbuc1=_deref_pwuz2. Attempted variations pwuz1_derefidx_vbuc1=_deref_pwuz2 pwuz1_derefidx_vbsc1=_deref_pwuz2 pwuz1_derefidx_vwuc1=_deref_pwuz2 pwuz1_derefidx_vwsc1=_deref_pwuz2 pwuz1_derefidx_vduc1=_deref_pwuz2 pwuz1_derefidx_vdsc1=_deref_pwuz20
		heap_header_get(*list)->prev = *list;
		heap_header_get(*list)->next = *list;
	}

	// Get last node
	heap_handle end = heap_header_get(*list)->prev;
	heap_handle beg = *list;

	// Add node to end of list
	heap_header_get(end)->next = header;
	heap_header_get(header)->prev = end;
	heap_header_get(beg)->prev = header;
	heap_header_get(header)->next = beg;

	return header;
}


/**
* Remove header from List
*/
heap_handle heap_header_list_remove(heap_handle *list, heap_handle header) {

	// error: Unknown fragment for statement [671] if(*heap_header_list_remove::list#10!=$ffff) goto heap_header_list_remove::@1
	// Missing ASM fragment Fragment not found _deref_pwuz1_neq_vwuc1_then_la1. Attempted variations _deref_pwuz1_neq_vwuc1_then_la1 _deref_pwuz1_neq_vduc1_then_la1 _deref_pwuz1_neq_vdsc1_then_la1
	// if (*list == 0xffff) {
	if (*list == 0xffff) {
		// empty list
		return *list;
	}

	heap_handle anchor = *list;
	heap_handle end = *list;

	if (*list == heap_header_get(*list)->next) {
		// the free make the list empty
		*list = 0xffff; // We initialize the start of the list to null.
		return header; // We return the original header handle.
	}

	// the free makes the first header if the list change!
	// error: Unknown fragment for statement [685] *heap_header_list_remove::list#10 = ((word*)heap_header_list_remove::$28)[OFFSET_STRUCT_BLOCK_NEXT]
	// Missing ASM fragment Fragment not found _deref_pwuz1=pwuz2_derefidx_vbuc1. Attempted variations _deref_pwuz1=pwuz2_derefidx_vbuc1 _deref_pwuz1=pwuz2_derefidx_vbsc1 _deref_pwuz1=pwuz2_derefidx_vwuc1 _deref_pwuz1=pwuz2_derefidx_vwsc1 _deref_pwuz1=pwuz2_derefidx_vduc1 _deref_pwuz1=pwuz2_derefidx_vdsc1
	if (header == *list) *list = heap_header_get(*list)->next;

	// bram_heap_ptr list2 = heap_header_get(list)->next;
	// if (header == list) *list_ptr = list2;

	do {
		if (anchor == header) {
			// error: Unknown fragment for statement [699] ((word*)heap_header_list_remove::$32)[OFFSET_STRUCT_BLOCK_NEXT] = ((word*)heap_header_list_remove::$31)[OFFSET_STRUCT_BLOCK_NEXT]
			// Missing ASM fragment Fragment not found pwuz1_derefidx_vbuc1=pwuz2_derefidx_vbuc1. Attempted variations pwuz1_derefidx_vbuc1=pwuz2_derefidx_vbuc1 pwuz1_derefidx_vbsc1=pwuz2_derefidx_vbsc1 pwuz1_derefidx_vwuc1=pwuz2_derefidx_vwuc1 pwuz1_derefidx_vwsc1=pwuz2_derefidx_vwsc1 pwuz1_derefidx_vduc1=pwuz2_derefidx_vduc1 pwuz1_derefidx_vdsc1=pwuz2_derefidx_vdsc1			
			heap_header_get(heap_header_get(anchor)->prev)->next = heap_header_get(anchor)->next;
			heap_header_get(heap_header_get(anchor)->next)->prev = heap_header_get(anchor)->prev;
			return anchor;
		}
		anchor = heap_header_get(anchor)->next;
	} while (anchor != end);

	return 0xffff;
}

void heap_print(char prefix, heap_handle list) {

	if (list == 0xffff) return;
	heap_handle header = list;
	heap_handle end = list;
	printf("%c:", prefix);
	do {
		printf("%04x[%u,%04x", header, heap_header_size_get(header), heap_header_get(header)->data );
		if(heap_header_get(header)->data) {
			printf("\"%s\"", (char*)heap_data_ptr(header));
		} else {
			printf("");
		}
		printf(",%04x,%04x] ", heap_header_get(header)->next, heap_header_get(header)->prev );
		header = heap_header_get(header)->next;
	} while (header != end);
	printf("\n");
}

// BFFF - BC00 : ........................................
// BC00 - 
//

void heap_print_bram(char prefix, heap_handle list) {

	if (list == 0xffff) return;
	heap_handle header = list;
	heap_handle end = list;

	do {
		heap_ptr ptr = heap_data_ptr(header);
		heap_size size = heap_header_size_get(header);
		size = size / 8;
		word wptr = (word)ptr;
		wptr = wptr - 0xA000;
		wptr = wptr / 8;
		for(heap_size p = 0; p<size; p++) {
			byte y = (byte)((wptr+p) / 64);
			byte x = (byte)((wptr+p) % 64);
			gotoxy(63-x,15-y);
			printf("%c", prefix);
		}
		header = heap_header_get(header)->next;
	} while (header != end);
}

/**
 * Returns total allocation size, aligned to 8 bytes;
 */
inline heap_header_size heap_alloc_size(heap_header_size size) {
	return ((size - 1) >> 3) + 1;
}



heap_handle heap_header_add(struct HEAP_SEGMENT* s, heap_header_size size) {

	// Decrease the current heap position handle with the size needed to be newly allocated.
	// printf("HeapPosition: $%x\n", (s->HeapPosition));
	heap_handle heap_position = s->HeapPosition;
	heap_position -= size;
	s->HeapPosition = heap_position;

	// The current header gets the current heap position handle.
	heap_handle header = s->HeaderPosition;

	// printf("HeaderPosition = %p, ", (s->HeaderPosition));

	// The data handle of the header gets appointed with the current heap position handle.
	heap_header_get(header)->data = s->HeapPosition;

	// printf("HeapPosition = %x, ", (s->HeapPosition));

	// We fill out the header info with the type of heap, and the size information of the heap data.
	heap_header_info header_info = s->HeapType; // We add the heaptype to validate at each header block move the type of heap we are dealing with.
	header_info |= size;
	heap_header_get(header)->size = header_info;

	// printf("HeaderInfo = %x \n ", header_info);

	// We adjust to the next header position.
	// Missing ASM fragment Fragment not found _deref_pwuc1=_deref_pwuc1_plus_1. Attempted variations _deref_pwuc1=_deref_pwuc1_plus_1
	// s->HeaderPosition += 1; // add 8 aligned bytes
	heap_handle HeaderPosition = s->HeaderPosition;
	HeaderPosition += 1; 
	s->HeaderPosition = HeaderPosition; // add 8 aligned bytes 

	// TODO: out of memory check.

	return header;
}

/**
 * Splits the header on two, returns the pointer to the smaller sub-header.
 */
heap_handle heap_header_split(struct HEAP_SEGMENT* s, heap_handle header, heap_header_size size) {

	heap_handle freeBlock = 0;



	if (s->idleList != 0xffff) {
		freeBlock = heap_header_list_remove(&s->idleList, heap_header_get(s->idleList)->prev);
	}
	else {
		freeBlock = heap_header_add(s, 0); // this should never happen
	}

	// Add the freeBlock to the freeList
	heap_header_get(freeBlock)->data = (heap_header_get(header)->data) + size;
	heap_header_get(freeBlock)->size = heap_header_get(header)->size - size;
	heap_header_list_insert(&s->freeList, freeBlock);

	// printf("\ndebug after header split\n");
	// heap_print('I', s->idleList);
	// heap_print('F', s->freeList);
	// heap_print('H', s->heapList);

	return header;
}

/**
 * Whether this header can be split.
 */
heap_header_size heap_header_can_split(heap_handle header, heap_header_size size) {
	// error: Unknown fragment for statement [859] heap_header_can_split::$5 = ((word*)heap_header_can_split::$4)[OFFSET_STRUCT_BLOCK_SIZE] - heap_header_can_split::size#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_minus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_minus_vwuz3
	// return (heap_header_size)(heap_header_get(header)->size - size) > 0;
	heap_header_size ret = ((heap_header_ptr)heap_header_get(header))->size;
	ret &= heap_size_mask;
	ret -= size;
	return ret;
}

/**
 * Allocates a header from the list, splitting if needed.
 */
heap_handle heap_header_list_allocate(struct HEAP_SEGMENT* s, heap_handle header, heap_header_size size) {
	// Split the larger header, reusing the free part.
	if (heap_header_can_split(header, size)) {
		header = heap_header_split(s, header, size);
	}

	// Insert adjusted and now used header in heapList;
	heap_header_list_remove(&s->freeList, header);
	heap_header_list_insert(&s->heapList, header);
	heap_header_get(header)->size = size;

	return header;
}




/**
 * First-fit algorithm.
 */
heap_handle heap_header_find_free(struct HEAP_SEGMENT* s, heap_header_size size) {

	if (s->freeList == 0xffff) {
		return 0xffff;
	}

	heap_handle header = s->freeList;
	heap_handle end = s->freeList;

	do {


		// O(n) search.
		heap_header_size block_size = heap_header_get(header)->size;
		block_size &= heap_size_mask;
		if (block_size < size) {
			header = heap_header_get(header)->next;
			continue;
		}

		// Found the header:
		return heap_header_list_allocate(s, header, size);
	} while (header != end);

	return 0xffff;
}





/**
 * Coalesces two adjacent blocks to the left.
 * The free header remains free, and the header to the left becomes unused.
 */
heap_handle heap_header_coalesce_left(struct HEAP_SEGMENT* s, heap_handle freeBlock, heap_handle header) {

	heap_handle size_freeblock = heap_header_get(freeBlock)->size;
	size_freeblock &= heap_size_mask;

	// Detach freeBlock from freeList and add to unusedList.
	heap_header_list_remove(&s->freeList, freeBlock);
	heap_header_list_insert(&s->idleList, freeBlock);
	heap_header_get(freeBlock)->size = 0;
	heap_header_get(freeBlock)->data = 0;

	// error: Unknown fragment for statement [612] heap_header_coalesce_left::$10 = ((word*)heap_header_coalesce_left::$25)[OFFSET_STRUCT_BLOCK_SIZE] + heap_header_coalesce_left::size_freeblock#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_plus_vwuz300
	// heap_header_get(header)->size = heap_header_get(header)->size + size_freeblock;
	heap_header_size size = heap_header_get(header)->size;
	size += size_freeblock;
	heap_header_get(header)->size = size;

	return header;
}

/**
 * Coalesces two adjacent blocks to the right.
 * The free header remains free, and the header to the right becomes unused.
 */
heap_handle heap_header_coalesce_right(struct HEAP_SEGMENT* s, heap_handle header, heap_handle freeBlock) {

	heap_handle size_freeblock = heap_header_get(freeBlock)->size;
	size_freeblock &= heap_size_mask;

	// Detach freeBlock from freeList and add to unusedList.
	heap_header_list_remove(&s->freeList, freeBlock);
	heap_header_list_insert(&s->idleList, freeBlock);
	heap_header_get(freeBlock)->size = 0;
	heap_header_get(freeBlock)->data = 0;


	// error: Unknown fragment for statement [662] heap_header_coalesce_right::$10 = ((word*)heap_header_coalesce_right::$28)[OFFSET_STRUCT_BLOCK_SIZE] + heap_header_coalesce_right::size_freeblock#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_plus_vwuz3
	// heap_header_get(header)->size = heap_header_get(header)->size + size_freeblock;

	heap_header_size size = heap_header_get(header)->size;
	size += size_freeblock;
	heap_header_get(header)->size = size;
	heap_header_get(header)->data -= size_freeblock;

	return header;
}

/**
 * Whether we should merge this header to the left.
 */
heap_handle heap_header_can_coalesce_left(struct HEAP_SEGMENT* s, heap_handle header) {

	// Search the freeList if there is an address equal to the header address + free Block + size in the same bank!
	heap_handle freeBlock = s->freeList;

	if (freeBlock == 0xffff) return 0xffff;

	heap_handle freeAnchor = s->freeList;

	do {
		heap_header_size size = heap_header_get(header)->size;
		size &= heap_size_mask;
		heap_handle heapAddress = heap_header_get(header)->data + size;
		heap_handle freeAddress = heap_header_get(freeBlock)->data;
		if (heapAddress == freeAddress) {
			return freeBlock;
		}
		freeBlock = heap_header_get(freeBlock)->next;
	} while (freeBlock != freeAnchor);

	return 0xffff;
}

/**
 * Whether we should merge this header to the right.
 */
heap_handle heap_header_can_coalesce_right(struct HEAP_SEGMENT* s, heap_handle header) {

	// Search the freeList if there is an free header to the right in the same bank!
	heap_handle freeBlock = s->freeList;

	if (freeBlock == 0xffff) return 0xffff;


	heap_handle freeAnchor = s->freeList;

	do {
		heap_handle heapAddress = heap_header_get(header)->data;
		heap_header_size size = heap_header_get(freeBlock)->size;
		size &= heap_size_mask;
		heap_handle freeAddress = heap_header_get(freeBlock)->data + size;
		if (freeAddress == heapAddress) {
			return freeBlock;
		}
		freeBlock = heap_header_get(freeBlock)->next;
	} while (freeBlock != freeAnchor);

	return 0xffff;
}


/**
 * Tries to find a header that fits.
 */
heap_handle heap_header_find(struct HEAP_SEGMENT* s, heap_header_size size) {
	return heap_header_find_free(s, size);
}


/**
 * defines a heap segment in cx16 bram with a begin and end bank in cx16 banked memory.
 */
heap_address heap_segment_bram(
	heap_segment Segment, 
	cx16_vram_packed HeapFloorBram,
	cx16_size_packed HeapSizeBram
	) {

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	s->HeapType = heap_type_bram;

	s->HeapFloor = HeapFloorBram;
	s->HeapCeil = HeapFloorBram+HeapSizeBram;
	s->HeaderFloor = HeapFloorBram;
	s->HeaderCeil = HeapFloorBram+HeapSizeBram; 

	s->HeapSize = HeapSizeBram;
	s->HeaderSize = HeapSizeBram;

	s->HeaderPosition = s->HeapFloor;
	s->HeapPosition = s->HeapCeil;

    s->freeList = 0xffff;
	s->idleList = 0xffff;
	s->heapList = 0xffff;

	return s->HeapCeil;
}


/**
 * defines a heap segment in cx16 vera vram banked memory starting from the ceiling address, returning the floor address.
 */
heap_address heap_segment_vram_ceil(
	heap_segment Segment, 
	cx16_vram_packed HeapCeilVram,
	cx16_size_packed HeapSizeVram,
	cx16_bram_packed HeaderFloorBram,
	cx16_size_packed HeaderSizeBram
	) {

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	s->HeapType = heap_type_vram;

	s->HeapFloor = HeapCeilVram-HeapSizeVram;
	s->HeapCeil = HeapCeilVram;
	s->HeaderFloor = HeaderFloorBram;
	s->HeaderCeil = HeaderFloorBram+HeaderSizeBram; 

	s->HeaderPosition = s->HeaderFloor; // CX16 BANKED RAM HANDLE
	s->HeapPosition = s->HeapCeil; // VERA VRAM HANDLE

    s->freeList = 0xffff;
	s->idleList = 0xffff;
	s->heapList = 0xffff;

	return s->HeapFloor;
}

/**
 * defines a heap segment in cx16 vera vram banked memory starting from the floor address, returning the ceiling address.
 */
heap_address heap_segment_vram_floor(
	heap_segment Segment, 
	cx16_vram_packed HeapFloorVram,
	cx16_size_packed HeapSizeVram,
	cx16_bram_packed HeaderFloorBram,
	cx16_size_packed HeaderSizeBram
	) {

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	s->HeapType = heap_type_vram;

	s->HeapFloor = HeapFloorVram;
	s->HeapCeil = HeapFloorVram+HeapSizeVram;
	s->HeaderFloor = HeaderFloorBram;
	s->HeaderCeil = HeaderFloorBram+HeaderSizeBram; 

	s->HeaderPosition = s->HeaderFloor; // CX16 BANKED RAM HANDLE
	s->HeapPosition = s->HeapCeil; // VERA VRAM HANDLE

    s->freeList = 0xffff;
	s->idleList = 0xffff;
	s->heapList = 0xffff;

	return s->HeapCeil;
}

/**
 * Allocates a header of memory of (at least) `size` bytes.
 */
heap_handle heap_alloc(heap_segment Segment, heap_size Size) {

	heap_bank bank_old = cx16_bram_bank_get();

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	// Adjust given size to 8 bytes boundary (shift right with 3 bits).
	Size = heap_alloc_size(Size);

	// Traverse the blocks list, searching for a header of
	// the appropriate size.

	{
		heap_handle header = heap_header_find(s, Size);
		if (header != 0xffff) {
			return (heap_handle)header;
		}
	}

	// No header found, request to map more memory.
	heap_handle header = heap_header_add(s, Size);

	heap_header_get(header)->next = 0xFFFF;

	heap_header_list_insert(&s->heapList, header);

	cx16_bram_bank_set(bank_old);

	return (heap_handle)header;
}

/**
 * Frees the previously allocated header.
 */
void heap_free(heap_segment Segment, heap_handle handle) {

	heap_bank bank_old = cx16_bram_bank_get();

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	heap_handle header = handle;
	{
		heap_handle freeBlock = heap_header_can_coalesce_left(s, header);
		if (freeBlock != 0xffff) {
			header = heap_header_coalesce_left(s, freeBlock, header);
			// printf("debug after coalesce left\n");
			// heap_print('I', idleList);
			// heap_print('F', freeList);
			// heap_print('H', heapList);
		}
	}


	{
		heap_handle freeBlock = heap_header_can_coalesce_right(s, header);
		if (freeBlock != 0xffff) {
			header = heap_header_coalesce_right(s, header, freeBlock);
			// printf("debug after coalesce right\n");
			// heap_print('I', idleList);
			// heap_print('F', freeList);
			// heap_print('H', heapList);
		}
	}

	// Remove header from heapList
	heap_header_list_remove(&s->heapList, header);

	// Attach Block to freeList
	heap_header_list_insert(&s->freeList, header);

	//printf("debug after free\n");
	//heap_print('I', idleList);
	//heap_print('F', freeList);
	//heap_print('H', heapList);

	cx16_bram_bank_set(bank_old);
}


void heap_dump(heap_segment Segment) {

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	heap_print('I', s->idleList);
	heap_print('F', s->freeList);
	heap_print('H', s->heapList);
}

void heap_dump_bram(heap_segment Segment) {

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	heap_print_bram('.', s->idleList);
	heap_print_bram('-', s->freeList);
	heap_print_bram('+', s->heapList);
}
