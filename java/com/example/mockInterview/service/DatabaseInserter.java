package com.example.mockInterview.service;

import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.mockInterview.model.CountVCModel;
import com.example.mockInterview.repository.CountVCRepo;

import java.lang.System.Logger;
import java.sql.PreparedStatement;
import java.util.List;

@Service
public class DatabaseInserter {

//    private final JdbcTemplate jdbcTemplate;
//
//    public DatabaseInserter(JdbcTemplate jdbcTemplate) {
//        this.jdbcTemplate = jdbcTemplate;
//    }
//
//    @Transactional
//    public int[][] insertBatch(List<CountVCModel> results) {
//        String sql = "INSERT INTO countvcmodel (original_string, vowels, consonants, status, s3path_string, file_name) VALUES (?, ?, ?, ?, ?, ?)";
//        return jdbcTemplate.batchUpdate(sql, results, results.size(),
//            (PreparedStatement ps, CountVCModel result) -> {
//                ps.setString(1, result.getOriginalString());
//                ps.setInt(2, result.getVowels());
//                ps.setInt(3, result.getConsonants());
//                ps.setString(4, result.getStatus());
//                ps.setString(5, result.getS3PathString());
//                ps.setString(6, result.getFileName());
//            });
//    }
	
	private CountVCRepo countVCRepo;
	
	public DatabaseInserter(CountVCRepo countVCRepo) {
      this.countVCRepo = countVCRepo;
  }

	private final org.slf4j.Logger logger = LoggerFactory.getLogger(DatabaseInserter.class);
    
    @Transactional
    public void insertBatch(List<CountVCModel> batch) {
        try {
            long startTime = System.currentTimeMillis();
            countVCRepo.saveAll(batch);
            long endTime = System.currentTimeMillis();
            logger.info("Saved a batch of {} records in {} ms.", batch.size(), endTime - startTime);
        } catch (Exception e) {
            logger.error("Failed to insert batch. Transaction will be rolled back.", e);
        }
    }
}