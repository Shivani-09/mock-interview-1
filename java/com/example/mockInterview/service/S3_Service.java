package com.example.mockInterview.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

@Service
public class S3_Service {

    private final S3Client s3Client; // Change from AmazonS3 to S3Client
    private final S3Presigner s3Presigner; // New client for generating pre-signed URLs
//
    @Value("${aws.s3.bucket-name}")
    private String bucketName;
//
//    // The constructor now expects the new S3Client and S3Presigner
//    // Spring Boot's auto-configuration will provide these for you.
    public S3_Service(S3Client s3Client, S3Presigner s3Presigner) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
    }

    public String uploadFile(MultipartFile file) throws IOException {
    	String originalFilename = file.getOriginalFilename();
		String s3Key = System.currentTimeMillis() + "_" + originalFilename.replace(" ", "_");
		
		try {
            // Create the S3 put object request
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            // Use RequestBody.fromInputStream() to upload the content of the MultipartFile
            // This is the key change to handle the in-memory file stream correctly.
            PutObjectResponse response = s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            System.out.println("File uploaded successfully to S3 with key: " + s3Key);

            return s3Key;
        } catch (IOException e) {
            System.err.println("Error uploading file to S3: " + e.getMessage());
            throw e; // Re-throw the exception to be handled by the controller
        }
	}
    
    /**
     * Retrieves the file content from the S3 bucket as a byte array.
     *
     * @param s3Path The S3 key (path) of the file to retrieve.
     * @return A byte array containing the file's content, or null if the file is not found.
     */
    public byte[] getFileContent(String s3Path) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Path)
                    .build();

            // Use the getObjectAsBytes method to download the file directly into a byte array
            ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(getObjectRequest);
            
            // Return the byte array from the object's content
            return objectBytes.asByteArray();
        } catch (NoSuchKeyException e) {
            System.err.println("Failed to read file from S3: The specified key does not exist. (Key: " + s3Path + ")");
            // Log the error and return null to be handled by the caller
            return null;
        } catch (S3Exception e) {
            System.err.println("Failed to read file from S3: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    public String readCharsFromS3(String s3Path) {
        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Path)
                .build();
        
        try {
            ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(getObjectRequest);
            return objectBytes.asUtf8String();
        } catch (Exception e) {
            // Handle exceptions appropriately, e.g., logging
            System.err.println("Failed to read file from S3: " + e.getMessage());
            return null; // or throw a custom exception
        }
    }
    
    private File convertBytesToFile(byte[] fileBytes, String originalFilename) throws IOException {
        
        File convertedFile = new File(originalFilename);
        
        try (FileOutputStream fos = new FileOutputStream(convertedFile)) {
            fos.write(fileBytes);
        }
        return convertedFile;
    }
}