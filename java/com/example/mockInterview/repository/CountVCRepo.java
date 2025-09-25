package com.example.mockInterview.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.mockInterview.model.CountVCModel;

@Repository
public interface CountVCRepo extends JpaRepository<CountVCModel, Long>{
	
	List<CountVCModel> findTop20ByOrderByIdDesc();
	
}
