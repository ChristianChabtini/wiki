package com.example.listviewapp.batch;

import com.example.listviewapp.entity.Item;
import com.example.listviewapp.repository.ItemRepository;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.data.RepositoryItemReader;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class BatchConfig {
    
    @Autowired
    private JobRepository jobRepository;
    
    @Autowired
    private PlatformTransactionManager transactionManager;
    
    @Autowired
    private ItemRepository itemRepository;
    
    @Autowired
    private ItemProcessor itemProcessor;
    
    @Bean
    public RepositoryItemReader<Item> itemReader() {
        RepositoryItemReader<Item> reader = new RepositoryItemReader<>();
        reader.setRepository(itemRepository);
        reader.setMethodName("findAll");
        reader.setPageSize(10);
        
        Map<String, Sort.Direction> sorts = new HashMap<>();
        sorts.put("id", Sort.Direction.ASC);
        reader.setSort(sorts);
        
        return reader;
    }
    
    @Bean
    public RepositoryItemWriter<Item> itemWriter() {
        RepositoryItemWriter<Item> writer = new RepositoryItemWriter<>();
        writer.setRepository(itemRepository);
        writer.setMethodName("save");
        return writer;
    }
    
    @Bean
    public Step processItemsStep() {
        return new StepBuilder("processItemsStep", jobRepository)
                .<Item, Item>chunk(10, transactionManager)
                .reader(itemReader())
                .processor(itemProcessor)
                .writer(itemWriter())
                .build();
    }
    
    @Bean
    public Job processItemsJob() {
        return new JobBuilder("processItemsJob", jobRepository)
                .start(processItemsStep())
                .build();
    }
}