package com.example.mockInterview.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "CharCheckVowelConsonant")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckCharModel {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;
	
	private char input;
	private String result;
	@Column(length = 512)
    private String s3Path;
	private String Status;
	
}
