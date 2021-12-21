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
heap_index_ptr heap_index_get(heap_handle handle) {

	/* bank */
	byte bank = cx16_bram_unpack_bank(handle);
	cx16_bram_bank_set(bank);
	// unsigned char bank = (heap_bank)(>handle) >> 2;
	// printf("heap_header_get bank:%p\n",bank);

	return (heap_index_ptr)cx16_bram_unpack_ptr(handle);
}

/**
* Get data handle.
*/
heap_handle heap_data_get(heap_handle indexHeap) {

	cx16_bank old_bank = cx16_bram_bank_get();
	// printf("handle = %x\n", handle);
	heap_handle data_handle = heap_index_get(indexHeap)->data;
	cx16_bram_bank_set(old_bank);
	return data_handle;
}


/**
* Get data header pointer and bank or prepare vera registers.
*/
heap_bank heap_data_bank(heap_handle handle) {

	cx16_bank old_bank = cx16_bram_bank_get();
	// printf("handle = %x\n", handle);
	heap_handle data_handle = heap_index_get(handle)->data;
	heap_header_info header_info = heap_index_get(handle)->size;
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

	heap_handle data_handle = heap_index_get(handle)->data;
	heap_header_info header_info = heap_index_get(handle)->size;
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
* Set the next handle in the index block to the next header block.
*/
void heap_next_set(heap_handle handle, heap_handle next) {

		heap_index_ptr header_ptr = heap_index_get(handle);
		header_ptr->next = next;
}

/**
* Set the prev handle in the index block to the next header block.
*/
void heap_prev_set(heap_handle handle, heap_handle prev) {

		heap_index_ptr header_ptr = heap_index_get(handle);
		header_ptr->prev = prev;
}


/**
* Get the next handle in the index block.
*/
heap_handle heap_next_get(heap_handle handle) {

		return heap_index_get(handle)->next;
}

/**
* Get the prev handle in the index block.
*/
heap_handle heap_prev_get(heap_handle handle) {

		return heap_index_get(handle)->prev;
}


/**
* Get size
*/
heap_size heap_size_get(heap_handle indexHeap) {
	char oldbank = cx16_bram_bank_get();
	heap_header_info header_info = heap_index_get(indexHeap)->size;
	header_info &= heap_size_mask;
	heap_header_size size = header_info;
	cx16_bram_bank_set(oldbank);
	size = size << 3;
	return size;
}

/**
 * Search index for occurrance.
 */
heap_handle heap_index_find(heap_handle list, heap_handle index) {

	heap_handle anchor = list;
	heap_handle end = list;

	do {
		// O(n) search.
		heap_handle data = heap_index_get(anchor)->data; 
		if (index != data) {
			anchor = heap_index_get(anchor)->next;
			continue;
		}

		// Found the occurrance:
		return anchor;
	} while (anchor != end);

	return 0;
}

/**
* Insert index in list at sorted position.
*/
heap_handle heap_list_insert(heap_handle *list, heap_handle index) {

	// Missing ASM fragment Fragment not found _deref_pwuz1_neq_vwuc1_then_la1. Attempted variations _deref_pwuz1_neq_vwuc1_then_la1 _deref_pwuz1_neq_vduc1_then_la1 _deref_pwuz1_neq_vdsc1_then_la1
	// if (*list == 0xffff) {
	if (!(*list)) {
		// empty list
		*list = index;
		heap_index_get(*list)->prev = *list;
		heap_index_get(*list)->next = *list;
	}



	heap_handle last = heap_index_get(*list)->prev;
	heap_handle first = *list;

	// Add index to list at last position.
	heap_index_get(index)->prev = last;
	heap_index_get(last)->next = index;
	heap_index_get(index)->next = first;
	heap_index_get(first)->prev = index;

	heap_handle dataList = heap_index_get(*list)->data;
	heap_handle dataIndex = heap_index_get(index)->data;
	if(dataIndex>dataList) {
		*list = index;
	}

	return index;
}

/**
* Insert index in list at sorted position.
*/
heap_handle heap_list_insert_at(heap_handle *list, heap_handle index, heap_handle at) {

	// Missing ASM fragment Fragment not found _deref_pwuz1_neq_vwuc1_then_la1. Attempted variations _deref_pwuz1_neq_vwuc1_then_la1 _deref_pwuz1_neq_vduc1_then_la1 _deref_pwuz1_neq_vdsc1_then_la1
	// if (*list == 0xffff) {
	if (!(*list)) {
		// empty list
		*list = index;
		heap_index_get(*list)->prev = index;
		heap_index_get(*list)->next = index;
	}



	heap_handle prev = heap_index_get(at)->prev;
	heap_handle curr = at;

	// Add index to list at last position.
	heap_index_get(index)->prev = prev;
	heap_index_get(prev)->next = index;
	heap_index_get(index)->next = curr;
	heap_index_get(curr)->prev = index;

	heap_handle dataList = heap_index_get(*list)->data;
	heap_handle dataIndex = heap_index_get(index)->data;
	if(dataIndex>dataList) {
		*list = index;
	}

	return index;
}


/**
* Remove header from List
*/
heap_handle heap_list_remove(heap_handle *list, heap_handle index) {

	if (!*list) {
		// empty list
		return -1;
	}

	// The free makes the list empty!
	if (*list == heap_index_get(*list)->next) {
		*list = 0; // We initialize the start of the list to null.
		return 0; 
	}

	// The free changes the first header of the list!
	if (index == *list) { 
		*list = heap_index_get(*list)->next;
	}

	heap_index_get(heap_index_get(index)->prev)->next = heap_index_get(index)->next;
	heap_index_get(heap_index_get(index)->next)->prev = heap_index_get(index)->prev;
	return 0;

}

void heap_print(char prefix, heap_handle list) {

	if (!list) return;
	heap_handle anchor_index = list;
	heap_handle end_index = list;
	do {
		printf("%c:", prefix);
		printf("%04x[%04x,%04u", anchor_index, heap_index_get(anchor_index)->data, heap_size_get(anchor_index) );
		printf(",%04x,%04x", heap_index_get(anchor_index)->next, heap_index_get(anchor_index)->prev );
		// if(heap_index_get(anchor_index)->data) {
		// 	printf(",\"%s\"", (char*)heap_data_ptr(anchor_index));
		// } else {
		// 	printf(",-");
		// }
		printf("]\n");
		anchor_index = heap_index_get(anchor_index)->next;
	} while (anchor_index != end_index);
}

// BFFF - BC00 : ........................................
// BC00 - 
//

void heap_print_bram(char prefix, heap_handle list) {

	if (!list) return;
	heap_handle header = list;
	heap_handle end = list;

	do {
		heap_ptr ptr = heap_data_ptr(header);
		heap_size size = heap_size_get(header);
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
		header = heap_index_get(header)->next;
	} while (header != end);
}

/**
 * Returns total allocation size, aligned to 8 bytes;
 */
inline heap_header_size heap_alloc_size(heap_header_size size) {
	return ((size - 1) >> 3) + 1;
}


heap_handle heap_index_add(struct HEAP_SEGMENT* s) {

	// TODO: Search idle list.

	heap_handle index = s->idleList;

	if(index) {
		heap_list_remove(&s->idleList, index);
	} else {

		// The current header gets the current heap position handle.
		index = s->HeaderPosition;

		// We adjust to the next header position.
		// Missing ASM fragment Fragment not found _deref_pwuc1=_deref_pwuc1_plus_1. Attempted variations _deref_pwuc1=_deref_pwuc1_plus_1
		// s->HeaderPosition += 1; // add 8 aligned bytes
		heap_handle HeaderPosition = s->HeaderPosition;
		HeaderPosition += 1; 
		s->HeaderPosition = HeaderPosition; // add 8 aligned bytes 
	}

	// TODO: out of memory check.

	return index;
}


heap_handle heap_header_add(struct HEAP_SEGMENT* s, heap_header_size size) {


	// Add a new index.
	heap_handle index = heap_index_add(s);

	// Decrease the current heap position handle with the size needed to be newly allocated.
	heap_handle heap_position = s->HeapPosition;
	heap_position -= size;
	s->HeapPosition = heap_position;

	// The data handle of the header gets appointed with the current heap position handle.
	heap_index_get(index)->data = s->HeapPosition;

	// We fill out the header info with the type of heap, and the size information of the heap data.
	heap_header_info header_info = s->HeapType; // We add the heaptype to validate at each header block move the type of heap we are dealing with.
	header_info |= size;
	heap_index_get(index)->size = header_info;

	return index;
}

/**
 * Splits the header on two, returns the pointer to the smaller sub-header.
 */
heap_handle heap_header_split(struct HEAP_SEGMENT* s, heap_handle freeHeap, heap_header_size size) {

	heap_handle heapIndex = heap_index_add(s);
	heap_handle freeIndex = heap_index_add(s);

	// printf("Split: freeHeap = %x\n", freeHeap);
	// Add the freeBlock to the freeList
	heap_handle dataIndex = heap_index_get(freeHeap)->data;
	heap_size sizeIndex = heap_index_get(freeHeap)->size;
	heap_index_get(heapIndex)->data = dataIndex;
	heap_index_get(heapIndex)->size = size;
	heap_list_insert_at(&s->heapList, heapIndex, heap_index_get(freeHeap)->next);

	heap_index_get(freeHeap)->data = dataIndex + size;
	heap_index_get(freeHeap)->size = sizeIndex - size;

	heap_index_get(freeIndex)->data = freeHeap;
	heap_index_get(freeIndex)->size = heap_index_get(freeHeap)->size;
	heap_list_insert(&s->freeList, freeIndex);

	return heapIndex;
}

/**
 * Whether this header can be split.
 */
heap_header_size heap_header_can_split(heap_handle freeHeap, heap_header_size size) {
	// error: Unknown fragment for statement [859] heap_header_can_split::$5 = ((word*)heap_header_can_split::$4)[OFFSET_STRUCT_BLOCK_SIZE] - heap_header_can_split::size#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_minus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_minus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_minus_vwuz3
	// return (heap_header_size)(heap_header_get(header)->size - size) > 0;
	heap_header_size ret = ((heap_index_ptr)heap_index_get(freeHeap))->size;
	ret &= heap_size_mask;
	ret -= size;
	return ret;
}

/**
 * Allocates a header from the list, splitting if needed.
 */
heap_handle heap_header_list_allocate(struct HEAP_SEGMENT* s, heap_handle freeHeap, heap_header_size size) {


	// Split the larger header, reusing the free part.
	if (heap_header_can_split(freeHeap, size)) {
		freeHeap = heap_header_split(s, freeHeap, size);
	}


	heap_index_get(freeHeap)->size = size;

	return freeHeap;
}




/**
 * First-fit algorithm.
 */
heap_handle heap_header_find_free(struct HEAP_SEGMENT* s, heap_header_size size) {

	if (!s->freeList) {
		return 0;
	}

	heap_handle freeIndex = s->freeList;
	heap_handle end = s->freeList;

	do {

		// O(n) search.
		heap_header_size block_size = heap_index_get(freeIndex)->size;
		block_size &= heap_size_mask;
		if (block_size < size) {
			freeIndex = heap_index_get(freeIndex)->next;
			continue;
		}

		// Found the header:
		// printf("Found FreeIndex = %x, size = %x, block_size = %x\n", freeIndex, size, block_size);
		heap_handle freeHeap = heap_index_get(freeIndex)->data;

		// Clean Free Index
		heap_list_remove(&s->freeList, freeIndex);
		heap_list_insert(&s->idleList, freeIndex);
		heap_index_get(freeIndex)->data = 0;
		heap_index_get(freeIndex)->size = 0;

		return heap_header_list_allocate(s, freeHeap, size);
	} while (freeIndex != end);

	return 0;
}





/**
 * Coalesces two adjacent blocks to the left.
 * The free header remains free, and the header to the left becomes unused.
 */
heap_handle heap_header_coalesce_low(struct HEAP_SEGMENT* s, heap_handle freeIndex, heap_handle index) {

	heap_handle freeData = heap_index_get(freeIndex)->data;

	heap_handle size_freeblock = heap_index_get(freeData)->size;
	size_freeblock &= heap_size_mask;
	heap_handle data = heap_index_get(freeData)->data;
	heap_handle lowdata = heap_index_get(index)->data;
	// Detach freeBlock from freeList and add to idleList.
	heap_list_remove(&s->freeList, freeIndex);
	heap_list_insert(&s->idleList, freeIndex);
	heap_list_remove(&s->heapList, freeData);
	heap_list_insert(&s->idleList, freeData);

	heap_index_get(freeIndex)->size = 0;
	heap_index_get(freeIndex)->data = 0;
	heap_index_get(freeData)->size = 0;
	heap_index_get(freeData)->data = 0;

	// error: Unknown fragment for statement [612] heap_header_coalesce_left::$10 = ((word*)heap_header_coalesce_left::$25)[OFFSET_STRUCT_BLOCK_SIZE] + heap_header_coalesce_left::size_freeblock#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_plus_vwuz300
	// heap_header_get(header)->size = heap_header_get(header)->size + size_freeblock;
	heap_header_size size = heap_index_get(index)->size;
	size += size_freeblock;
	heap_index_get(index)->size = size;
	heap_index_get(index)->data = data;

	// printf("coalesce low: lowdata = %x, data = %x, freeIndex = %x, index = %x\n", lowdata, data, freeIndex, index);

	return freeData;
}

/**
 * Coalesces two adjacent blocks to the right.
 * The free header remains free, and the header to the right becomes unused.
 */
heap_handle heap_header_coalesce_high(struct HEAP_SEGMENT* s, heap_handle index, heap_handle freeIndex) {

	heap_handle freeData = heap_index_get(freeIndex)->data;

	heap_handle size_freeblock = heap_index_get(freeData)->size;
	size_freeblock &= heap_size_mask;

	heap_handle data = heap_index_get(freeData)->data;
	heap_handle lowdata = heap_index_get(index)->data;

	// Detach freeBlock from freeList and add to unusedList.
	heap_list_remove(&s->heapList, freeData);
	heap_list_insert(&s->idleList, freeData);
	heap_list_remove(&s->freeList, freeIndex);
	heap_list_insert(&s->idleList, freeIndex);

	heap_index_get(freeIndex)->size = 0;
	heap_index_get(freeIndex)->data = 0;
	heap_index_get(freeData)->size = 0;
	heap_index_get(freeData)->data = 0;


	// error: Unknown fragment for statement [662] heap_header_coalesce_right::$10 = ((word*)heap_header_coalesce_right::$28)[OFFSET_STRUCT_BLOCK_SIZE] + heap_header_coalesce_right::size_freeblock#0
	// Missing ASM fragment Fragment not found vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3. Attempted variations vwuz1=pwuz2_derefidx_vbuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vbsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwuc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vwsc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vduc1_plus_vwuz3 vwuz1=pwuz2_derefidx_vdsc1_plus_vwuz3
	// heap_header_get(header)->size = heap_header_get(header)->size + size_freeblock;

	heap_header_size size = heap_index_get(index)->size;
	size += size_freeblock;
	heap_index_get(index)->size = size;

	// printf("coalesce high: lowdata = %x, data = %x, freeIndex = %x, index = %x\n", lowdata, data, freeIndex, index);

	return index;
}

/**
 * Whether we should merge this header to the left.
 */
heap_handle heap_header_can_coalesce_low(struct HEAP_SEGMENT* s, heap_handle index) {

	heap_handle next = heap_index_get(index)->next;
	heap_handle free = heap_index_find(s->freeList, next);


	if(free ) {
		heap_handle data = heap_index_get(next)->data;
		heap_handle size = heap_index_get(next)->size;
		if(heap_index_get(index)->data == data+size) {
			return free;
		}
	}

	return 0;
}

/**
 * Whether we should merge this header to the right.
 */
heap_handle heap_header_can_coalesce_high(struct HEAP_SEGMENT* s, heap_handle index) {

	heap_handle prev = heap_index_get(index)->prev;
	heap_handle free = heap_index_find(s->freeList, prev);

	if(free) {
		heap_handle data = heap_index_get(index)->data;
		heap_handle size = heap_index_get(index)->size;
		if(heap_index_get(prev)->data == data+size) {
			return free;
		}
	}

	return 0;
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

    s->freeList = 0;
	s->idleList = 0;
	s->heapList = 0;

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

    s->freeList = 0;
	s->idleList = 0;
	s->heapList = 0;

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

    s->freeList = 0;
	s->idleList = 0;
	s->heapList = 0;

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
		if (header) {
			return (heap_handle)header;
		}
	}

	// No header found, request to map more memory.
	heap_handle header = heap_header_add(s, Size);
	
	heap_list_insert(&s->heapList, header);

	cx16_bram_bank_set(bank_old);

	return (heap_handle)header;
}

/**
 * Frees the previously allocated header.
 */
heap_handle heap_free(heap_segment Segment, heap_handle index) {

	heap_bank bank_old = cx16_bram_bank_get();

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	{
		heap_handle freeIndex = heap_header_can_coalesce_low(s, index);
		// printf("Can coalesce %x low %x\n", freeIndex, index);
		if (freeIndex) {
			heap_header_coalesce_low(s, freeIndex, index);
			// printf("debug after coalesce %x low %x\n", freeIndex, index);
			// heap_print('I', s->idleList);
			// heap_print('F', s->freeList);
			// heap_print('H', s->heapList);
		}
	}


	{
		heap_handle freeIndex = heap_header_can_coalesce_high(s, index);
		if (freeIndex) {
			heap_header_coalesce_high(s, index, freeIndex);
			// printf("debug after coalesce %x high %x\n", index, freeIndex);
			// heap_print('I', s->idleList);
			// heap_print('F', s->freeList);
			// heap_print('H', s->heapList);
		}
	}

	heap_handle free_index = heap_index_add(s);

	// Attach Block to freeList
	heap_list_insert(&s->freeList, free_index);

	heap_index_get(free_index)->data = index;
	heap_index_get(free_index)->size = heap_index_get(index)->size;

	*(char*)heap_data_ptr(heap_index_get(index)->data) = 0;

	//printf("debug after free\n");
	//heap_print('I', idleList);
	//heap_print('F', freeList);
	//heap_print('H', heapList);

	cx16_bram_bank_set(bank_old);

	return free_index;
}


void heap_dump(heap_segment Segment) {

	struct HEAP_SEGMENT* s = &heap_segments[Segment];

	printf("\nHeap Dump: List:%x Free:%x Idle:%x\n", s->heapList, s->freeList, s->idleList);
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

