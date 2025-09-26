package com.example.mockInterview.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.mockInterview.model.CheckCharModel;

public interface CheckCharRepository extends JpaRepository<CheckCharModel, Long>{

	List<CheckCharModel> findTop20ByOrderByIdDesc();
}
