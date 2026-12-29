package lrucachepractice;

/*
        Requirements:
        1. Design a cache to store key-value pairs
        2. Add/update k-v pairs in the cache
        3. Retrieve the value using the key, making it most recently used
        4. Delete the value from cache
        5. Eviction - when the cache is full, evict the least recently used

        APIs
        1. put(key, value) -> void // for add/update
        2. get(key) -> returns value // for retrieval
        3. delete(key) -> void // for deletion
 */

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

public class LeastRecentlyUsedCache {

    private final Map<Integer, Node> cache;
    private final int capacity;
    // sentinal nodes for exception handling
    private final Node head, tail;

    public LeastRecentlyUsedCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                    "Capacity must be positive"
            );
        }

        this.cache = new HashMap<>();
        this.capacity = capacity;
        this.head = new Node(0, 0);
        this.tail = new Node(0, 0);

        // link the sentinal nodes
        head.next = tail;
        tail.prev = head;
    }

    public synchronized void put(int key, int value){
        // check if key is already present
        Node node = cache.get(key);

        if(node != null){
            // update value and move to front

            node.value = value;
            moveToFront(node);
            return;
        }
        // create item and add to cache
        node = new Node(key, value);
        cache.put(key, node);

        // add to front
        addToFront(node);

        // evict if capacity exceeds
        if(cache.size() > capacity){
            evict();
        }
    }

    public synchronized OptionalInt get(int key){

        Node node = cache.get(key);

        // throw error or return -1 if key is invalid
        if(node == null){
            return OptionalInt.empty();
        }

        moveToFront(node);
        return OptionalInt.of(node.value);
    }

    public synchronized void delete(int key){
        Node node = cache.remove(key);

        if(node != null){
            unlink(node);
        }
    }

    // helper for moving node to front
    private void moveToFront(Node node){
        // if node is already at the front, no need to move
        if (head.next == node) {
            return;
        }
        // unlink the node
        // add to front
        unlink(node);
        addToFront(node);
    }

    // helper to unlink node
    private void unlink(Node node){
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    // helper to add node to front
    private void addToFront(Node node){
        node.next = head.next;
        head.next.prev = node;
        node.prev = head;
        head.next = node;
    }

    // helper to remove node
    private void evict(){
        // get lru node
        Node lru = tail.prev;
        unlink(lru);
        cache.remove(lru.key);
    }

    private static class Node{
        final int key; // immutable key
        int value;
        Node prev, next;
        Node(int key, int value){
            this.key = key;
            this.value = value;
        }
    }
}
