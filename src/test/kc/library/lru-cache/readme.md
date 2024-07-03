A demo program implementing and demonstrating an LRU (Least Recently Used) cache. 

### `lru-cache-lib.c`

This file contains the implementation of the LRU cache library. It includes:

Here's a detailed list and description of the functions found in `lru-cache-lib.c`, based on the content provided:

### Functions in `lru-cache-lib.c`

1. **`void lru_cache_init()`**
    - **Description**: Initializes the LRU cache. It sets up the key, data, next, prev, and link arrays, and initializes the `first`, `last`, `count`, and `size` attributes to their respective starting values.
    - **Usage**: Call this function to prepare the LRU cache for use.

2. **`lru_cache_index_t lru_cache_hash(lru_cache_key_t key)`**
    - **Description**: Computes a hash for a given key to determine its index in the cache. The hash function is typically a modulo operation with the cache size.
    - **Usage**: Used internally to map a key to a cache index.

3. **`void lru_cache_insert(lru_cache_key_t key, lru_cache_data_t data)`**
    - **Description**: Inserts a new key-data pair into the cache. If the cache is full, it will remove the least recently used item before inserting the new item.
    - **Usage**: Call this function to add a new item to the cache.

4. **`void lru_cache_delete(lru_cache_key_t key)`**
    - **Description**: Removes the key-data pair associated with the given key from the cache.
    - **Usage**: Call this function to delete an item from the cache based on its key.

5. **`lru_cache_data_t lru_cache_get(lru_cache_index_t index)`**
    - **Description**: Retrieves the data associated with the given index from the cache. It also updates the access order to reflect the recent use of the retrieved item.
    - **Usage**: Call this function to get the data for a specific key (after computing its index).

6. **`void lru_cache_set(lru_cache_index_t index, lru_cache_data_t data)`**
    - **Description**: Updates the data for the key at the given index. This function ensures the cache's access order is updated to reflect the recent use of the updated item.
    - **Usage**: Call this function to set or update the data for a specific key (after computing its index).

7. **`lru_cache_index_t lru_cache_find_last()`**
    - **Description**: Finds the index of the least recently used item in the cache.
    - **Usage**: Used internally to determine which item to remove when the cache is full.

8. **`int lru_cache_is_max()`**
    - **Description**: Checks if the cache has reached its maximum capacity.
    - **Usage**: Call this function to check if the cache is full before inserting a new item.

9. **`void lru_cache_display(int x, int y)`**
    - **Description**: Displays the current state of the cache. It is primarily used for debugging and visualization purposes.
    - **Usage**: Call this function to print the cache's contents to the screen.

### Additional Details

- **Data Structures**: The LRU cache uses arrays for keys, data, next pointers, and previous pointers. These arrays help in maintaining the order of access and implementing the LRU policy.
- **Macros and Definitions**: Various macros are defined, including `LRU_CACHE_MAX` and `LRU_CACHE_SIZE`, which set the maximum size of the cache and the actual size used, respectively.

### Summary

The functions in `lru-cache-lib.c` provide the core functionality for an LRU cache, including initialization, insertion, deletion, retrieval, updating, and displaying of cache items. They ensure that the least recently used items are efficiently managed and removed when the cache reaches its capacity.
### `lru-demo.c`

This file is the demo program that uses the LRU cache library to demonstrate its functionality. It contains:

- **Utility Functions**:
    - `wait_key()`: Waits for a key press (commented out in the code).
    - `display()`: Calls `lru_cache_display` to show the current state of the cache.

- **Cache Operations**:
    - `get(lru_cache_key_t key)`: Retrieves the data for the given key and displays the result.
    - `set(lru_cache_key_t key, lru_cache_data_t data)`: Updates the data for the given key and displays the result.
    - `insert(lru_cache_key_t key, lru_cache_data_t data)`: Inserts a new key-data pair into the cache and displays the result.
    - `delete(lru_cache_key_t key)`: Deletes the key-data pair from the cache and displays the result.

- **Main Function**: The `main()` function initializes the cache, clears the screen, and then enters a loop where it:
    - Checks if the cache is full using `lru_cache_is_max()`.
    - If the cache is full, it finds and deletes the least recently used key.
    - Otherwise, it generates a random key and retrieves its data.
    - If the data exists and is less than a certain threshold, it increments and updates the data.
    - If the data is not found, it inserts the key with initial data.
    - This loop continues until the character `'x'` is detected (commented out in the provided code).

### Summary

The demo program (`lru-demo.c`) demonstrates the usage of the LRU cache implemented in `lru-cache-lib.c`. It performs a series of cache operations, including inserting, updating, retrieving, and deleting key-data pairs while displaying the cache's state after each operation. The main loop simulates cache usage and management, showing how the LRU policy is enforced by removing the least recently used elements when the cache is full.
Enjoy!
