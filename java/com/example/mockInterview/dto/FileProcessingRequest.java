package com.example.mockInterview.dto;

import java.io.Serializable;

public class FileProcessingRequest implements Serializable {
    private String originalFilename;
    private String s3Path;

    public FileProcessingRequest(String s3Path, String originalFilename) {
		super();
		this.s3Path = s3Path;
		this.originalFilename=originalFilename;
	}

	public String getS3Path() {
		return s3Path;
	}

	public void setS3Path(String s3Path) {
		this.s3Path = s3Path;
	}

	// A default constructor is required for Jackson deserialization
    public FileProcessingRequest() {
    }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
}