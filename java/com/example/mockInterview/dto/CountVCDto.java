package com.example.mockInterview.dto;

import java.io.Serializable;

public class CountVCDto implements Serializable {

    // Best practice to declare serialVersionUID for versioning
    private static final long serialVersionUID = 1L;

    private long id;
    private String input;
    private int vowelCount;
    private int consonantCount;
    private String s3Path;
    private String status;
    private String originalFilename;
    
    // Default constructor is required for serialization frameworks like Jackson
    public CountVCDto() {
    }

    // Constructor for when a new request is initiated, containing
    // only the S3 path and original filename.
    public CountVCDto(String s3Path, String originalFilename) {
        this.s3Path = s3Path;
        this.originalFilename = originalFilename;
    }

    // Full constructor for all fields
    public CountVCDto(long id, String input, int vowelCount, int consonantCount, String s3Path, String status, String originalFilename) {
        this.id = id;
        this.input = input;
        this.vowelCount = vowelCount;
        this.consonantCount = consonantCount;
        this.s3Path = s3Path;
        this.status = status;
        this.originalFilename = originalFilename;
    }

    // Getters and Setters (omitted for brevity, but they should be present)
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getInput() { return input; }
    public void setInput(String input) { this.input = input; }
    public int getVowelCount() { return vowelCount; }
    public void setVowelCount(int vowelCount) { this.vowelCount = vowelCount; }
    public int getConsonantCount() { return consonantCount; }
    public void setConsonantCount(int consonantCount) { this.consonantCount = consonantCount; }
    public String getS3Path() { return s3Path; }
    public void setS3Path(String s3Path) { this.s3Path = s3Path; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
}