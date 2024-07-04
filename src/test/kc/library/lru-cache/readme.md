Here is the revised README file with explanations of what each source does and important snippets included:

---

# LRU Cache Library Compilation Briefing

## Overview

This set of sources is designed to demonstrate the KickC library functionality by implementing a Least Recently Used (
LRU) cache using a hash table and a doubly linked list. The project consists of several C source files that work
together to create an efficient LRU cache mechanism, allowing for fast storage, retrieval, and deletion of elements. The
purpose is to demonstrate how the KickC compiler can handle different memory models and calling conventions, and to show
the resulting assembler and linker operations.

### File Descriptions

#### lru-cache-lib-typedef.h

This file specifies the constants and types for the LRU cache, including the cache size, keys, data, and linked list
indices. It sets up the basic structure and configuration for the LRU cache.

```c
#ifndef LRU_CACHE_SIZE
    #define LRU_CACHE_SIZE 128
#endif

#ifndef LRU_CACHE_MAX
    #define LRU_CACHE_MAX 96
#endif

#define LRU_CACHE_NOTHING 0xFFFF
#define LRU_CACHE_USED 0xFFFE
#define LRU_CACHE_INDEX_NULL 0xFF

typedef unsigned int lru_cache_key_t;
typedef unsigned int lru_cache_data_t;
typedef unsigned char lru_cache_index_t;

typedef struct lru_cache_table_s {
    lru_cache_key_t key[LRU_CACHE_SIZE];
    lru_cache_data_t data[LRU_CACHE_SIZE];
    lru_cache_index_t prev[LRU_CACHE_SIZE];
    lru_cache_index_t next[LRU_CACHE_SIZE];
    lru_cache_index_t link[LRU_CACHE_SIZE];
    lru_cache_index_t count;
    lru_cache_index_t first;
    lru_cache_index_t last;
    lru_cache_index_t size;
} lru_cache_table_t;
```

#### lru-cache-lib.c

This file contains the core implementation of the LRU cache functions, including logic for initializing, adding,
accessing, and evicting cache entries based on the least recently used policy. It includes key functions such as:

- **Initialization:** Initializes the cache structure and sets up initial values.
    ```c
    void lru_cache_init() {
        memset_fast(lru_cache.key, 0xFF, sizeof(lru_cache_key_t) * LRU_CACHE_SIZE);
        memset_fast(lru_cache.data, 0xFF, sizeof(lru_cache_data_t) * LRU_CACHE_SIZE);
        memset_fast(lru_cache.next, 0xFF, sizeof(lru_cache_index_t) * LRU_CACHE_SIZE);
        memset_fast(lru_cache.prev, 0xFF, sizeof(lru_cache_index_t) * LRU_CACHE_SIZE);
        memset_fast(lru_cache.link, 0xFF, sizeof(lru_cache_index_t) * LRU_CACHE_SIZE);
        lru_cache.first = 0xFF;
        lru_cache.last = 0xFF;
        lru_cache.count = 0;
        lru_cache.size = LRU_CACHE_SIZE;
    }
    ```

- **Hashing:** Computes the index in the cache for a given key.
    ```c
    lru_cache_index_t lru_cache_hash(lru_cache_key_t key) {
        return (lru_cache_index_t)(key % LRU_CACHE_SIZE);
    }
    ```

- **Insertion:** Adds a new entry to the cache, managing the doubly linked list.
    ```c
    lru_cache_index_t lru_cache_insert(lru_cache_key_t key, lru_cache_data_t data) {
        lru_cache_index_t index = lru_cache_hash(key);
        // Additional insertion logic...
        return index;
    }
    ```

- **Deletion:** Removes an entry from the cache.
    ```c
    lru_cache_data_t lru_cache_delete(lru_cache_key_t key) {
        lru_cache_index_t index = lru_cache_hash(key);
        // Additional deletion logic...
        return LRU_CACHE_NOTHING;
    }
    ```

#### lru-cache-library.c

This file contains the main program that demonstrates the use of the LRU cache library. It initializes the cache and
performs various operations such as insertion, deletion, and retrieval to demonstrate the functionality of the LRU
cache.

- **Main Function:** Initializes the cache and runs a loop to demonstrate cache operations.
    ```c
    void main() {
        SEI();
        lru_cache_init();
        clrscr();
        scroll(0);

        int cache[128];
        char ch = 0;
        do {
            if (lru_cache_is_max()) {
                lru_cache_key_t last = lru_cache_find_last();
                delete(last);
            } else {
                lru_cache_key_t key = rand() % 0x20;
                lru_cache_data_t data = get(key);
                if (data != LRU_CACHE_NOTHING) {
                    data += 1;
                    if (data < 20) {
                        set(key, data);
                    } else {
                        delete(key);
                    }
                } else {
                    insert(key, 0);
                }
            }
        } while (ch != 'x');

        CLI();
    }
    ```

- **Helper Functions:** Functions for inserting, setting, getting, and deleting cache entries.
    ```c
    void insert(lru_cache_key_t key, lru_cache_data_t data) {
        gotoxy(0, 0);
        printf("add: %04x:%04x  ", key, data);
        lru_cache_insert(key, data);
        display();
    }

    void delete(lru_cache_key_t key) {
        gotoxy(0, 0);
        printf("del: %04x      ", key);
        lru_cache_delete(key);
        display();
    }
    ```

### Specific Deployment Models

Consult the directories `mem_stackcall`, `mem_varcall`, `zp_stackcall`, and `zp_varcall`. Each directory's purpose is to
demonstrate how KickC can handle the different memory models and calling conventions, and to show the resulting
assembler optimizations:

1. **Main Memory using Var Call**
2. **Main Memory using Stack Call**
3. **Zero-Page Memory using Var Call**
4. **Zero-Page Memory using Stack Call**

Each directory contains a makefile ending with the extension `.m` and a `deploy_model.h` file. The makefile includes
compilation instructions and lists the path/files being compiled. The `deploy-model.h` file specifies the memory model
and calling convention using KickC compiler directives. For details on the compiler directives being used, consult the
KickC manual.

---

This README provides an overview of the files and their purposes, demonstrating the capabilities of the KickC compiler
through the implementation of an LRU cache.