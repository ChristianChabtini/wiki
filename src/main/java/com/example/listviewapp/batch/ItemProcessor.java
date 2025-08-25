package com.example.listviewapp.batch;

import com.example.listviewapp.entity.Item;
import com.example.listviewapp.entity.ItemStatus;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

@Component
public class ItemProcessor implements ItemProcessor<Item, Item> {
    
    @Override
    public Item process(Item item) throws Exception {
        // Example batch processing logic
        // This could be any business logic like validation, transformation, etc.
        
        // Example: Mark old items as archived
        if (item.getCreatedDate().isBefore(java.time.LocalDateTime.now().minusDays(365))) {
            item.setStatus(ItemStatus.ARCHIVED);
        }
        
        // Example: Clean up description
        if (item.getDescription() != null) {
            item.setDescription(item.getDescription().trim());
        }
        
        System.out.println("Processing item: " + item.getName());
        
        return item;
    }
}