package com.example.mockInterview.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CountVCModel {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
private long id;
	
	private String originalString;
	private int vowels;
	private int consonants;
	private String Status;
	private String s3PathString;
	private String fileName;
}
