package com.example.listviewapp.controller;

import com.example.listviewapp.dto.ItemDto;
import com.example.listviewapp.entity.ItemStatus;
import com.example.listviewapp.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/items")
@CrossOrigin(origins = "*", maxAge = 3600)
public class ItemController {
    
    private final ItemService itemService;
    
    @Autowired
    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }
    
    @GetMapping
    public ResponseEntity<Map<String, Object>> getAllItems(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        
        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? 
            Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));
        
        Page<ItemDto> itemPage = itemService.getAllItems(pageable);
        
        Map<String, Object> response = new HashMap<>();
        response.put("items", itemPage.getContent());
        response.put("currentPage", itemPage.getNumber());
        response.put("totalItems", itemPage.getTotalElements());
        response.put("totalPages", itemPage.getTotalPages());
        response.put("pageSize", itemPage.getSize());
        response.put("hasNext", itemPage.hasNext());
        response.put("hasPrevious", itemPage.hasPrevious());
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ItemDto> getItemById(@PathVariable Long id) {
        return itemService.getItemById(id)
                .map(item -> ResponseEntity.ok(item))
                .orElse(ResponseEntity.notFound().build());
    }
    
    @PostMapping
    public ResponseEntity<ItemDto> createItem(@Valid @RequestBody ItemDto itemDto) {
        ItemDto createdItem = itemService.createItem(itemDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdItem);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<ItemDto> updateItem(@PathVariable Long id, @Valid @RequestBody ItemDto itemDto) {
        return itemService.updateItem(id, itemDto)
                .map(item -> ResponseEntity.ok(item))
                .orElse(ResponseEntity.notFound().build());
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItem(@PathVariable Long id) {
        if (itemService.deleteItem(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }
    
    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchItems(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        
        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? 
            Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));
        
        Page<ItemDto> itemPage = itemService.searchItems(name, description, status, startDate, endDate, pageable);
        
        Map<String, Object> response = new HashMap<>();
        response.put("items", itemPage.getContent());
        response.put("currentPage", itemPage.getNumber());
        response.put("totalItems", itemPage.getTotalElements());
        response.put("totalPages", itemPage.getTotalPages());
        response.put("pageSize", itemPage.getSize());
        response.put("hasNext", itemPage.hasNext());
        response.put("hasPrevious", itemPage.hasPrevious());
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/status/{status}")
    public ResponseEntity<Map<String, Object>> getItemsByStatus(
            @PathVariable ItemStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {
        
        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? 
            Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));
        
        Page<ItemDto> itemPage = itemService.getItemsByStatus(status, pageable);
        
        Map<String, Object> response = new HashMap<>();
        response.put("items", itemPage.getContent());
        response.put("currentPage", itemPage.getNumber());
        response.put("totalItems", itemPage.getTotalElements());
        response.put("totalPages", itemPage.getTotalPages());
        response.put("pageSize", itemPage.getSize());
        response.put("hasNext", itemPage.hasNext());
        response.put("hasPrevious", itemPage.hasPrevious());
        
        return ResponseEntity.ok(response);
    }
    
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getItemStats() {
        Map<String, Long> stats = new HashMap<>();
        for (ItemStatus status : ItemStatus.values()) {
            stats.put(status.name().toLowerCase(), itemService.getItemCountByStatus(status));
        }
        return ResponseEntity.ok(stats);
    }
}