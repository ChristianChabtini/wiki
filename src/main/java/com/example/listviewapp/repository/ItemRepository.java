package com.example.listviewapp.repository;

import com.example.listviewapp.entity.Item;
import com.example.listviewapp.entity.ItemStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
    
    Page<Item> findByStatus(ItemStatus status, Pageable pageable);
    
    Page<Item> findByNameContainingIgnoreCase(String name, Pageable pageable);
    
    Page<Item> findByDescriptionContainingIgnoreCase(String description, Pageable pageable);
    
    @Query("SELECT i FROM Item i WHERE " +
           "(:name IS NULL OR LOWER(i.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:description IS NULL OR LOWER(i.description) LIKE LOWER(CONCAT('%', :description, '%'))) AND " +
           "(:status IS NULL OR i.status = :status) AND " +
           "(:startDate IS NULL OR i.createdDate >= :startDate) AND " +
           "(:endDate IS NULL OR i.createdDate <= :endDate)")
    Page<Item> findByFilters(@Param("name") String name,
                            @Param("description") String description,
                            @Param("status") ItemStatus status,
                            @Param("startDate") LocalDateTime startDate,
                            @Param("endDate") LocalDateTime endDate,
                            Pageable pageable);
    
    long countByStatus(ItemStatus status);
}