package com.example.listviewapp.service;

import com.example.listviewapp.dto.ItemDto;
import com.example.listviewapp.entity.Item;
import com.example.listviewapp.entity.ItemStatus;
import com.example.listviewapp.repository.ItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional
public class ItemService {
    
    private final ItemRepository itemRepository;
    
    @Autowired
    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }
    
    public Page<ItemDto> getAllItems(Pageable pageable) {
        return itemRepository.findAll(pageable).map(this::convertToDto);
    }
    
    public Optional<ItemDto> getItemById(Long id) {
        return itemRepository.findById(id).map(this::convertToDto);
    }
    
    public ItemDto createItem(ItemDto itemDto) {
        Item item = convertToEntity(itemDto);
        Item savedItem = itemRepository.save(item);
        return convertToDto(savedItem);
    }
    
    public Optional<ItemDto> updateItem(Long id, ItemDto itemDto) {
        return itemRepository.findById(id)
                .map(existingItem -> {
                    existingItem.setName(itemDto.getName());
                    existingItem.setDescription(itemDto.getDescription());
                    existingItem.setStatus(itemDto.getStatus());
                    return convertToDto(itemRepository.save(existingItem));
                });
    }
    
    public boolean deleteItem(Long id) {
        if (itemRepository.existsById(id)) {
            itemRepository.deleteById(id);
            return true;
        }
        return false;
    }
    
    public Page<ItemDto> searchItems(String name, String description, ItemStatus status,
                                   LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        return itemRepository.findByFilters(name, description, status, startDate, endDate, pageable)
                .map(this::convertToDto);
    }
    
    public Page<ItemDto> getItemsByStatus(ItemStatus status, Pageable pageable) {
        return itemRepository.findByStatus(status, pageable).map(this::convertToDto);
    }
    
    public long getItemCountByStatus(ItemStatus status) {
        return itemRepository.countByStatus(status);
    }
    
    private ItemDto convertToDto(Item item) {
        ItemDto dto = new ItemDto();
        dto.setId(item.getId());
        dto.setName(item.getName());
        dto.setDescription(item.getDescription());
        dto.setStatus(item.getStatus());
        dto.setCreatedDate(item.getCreatedDate());
        dto.setUpdatedDate(item.getUpdatedDate());
        return dto;
    }
    
    private Item convertToEntity(ItemDto dto) {
        Item item = new Item();
        item.setId(dto.getId());
        item.setName(dto.getName());
        item.setDescription(dto.getDescription());
        item.setStatus(dto.getStatus() != null ? dto.getStatus() : ItemStatus.ACTIVE);
        return item;
    }
}