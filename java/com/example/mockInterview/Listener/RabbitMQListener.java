package com.example.mockInterview.Listener;

import java.io.IOException;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.example.mockInterview.RabbitMQConfig;
import com.example.mockInterview.dto.FileProcessingRequest;
import com.example.mockInterview.service.CheckCharService;
import com.example.mockInterview.service.S3_Service;

@Component
public class RabbitMQListener {

    private final CheckCharService checkCharService;
    private final S3_Service s3_Service;

    public RabbitMQListener(S3_Service s3_Service, CheckCharService checkCharService) {
        this.checkCharService = checkCharService;
        this.s3_Service = s3_Service;
    }
    
    // The method signature must now accept a FileProcessingRequest object
    @RabbitListener(queues = RabbitMQConfig.FILE_PROCESSING_REQUEST_QUEUE)
    
    public void receiveAndProcessFile(FileProcessingRequest request) throws Exception {
        
    	System.out.println("RabbitMQ Listener: Received message for file: " + request.getOriginalFilename());
     
    	// Retrieve the filename and S3 path from the request
        String originalFilename = request.getOriginalFilename();
        String s3Path = request.getS3Path();

        // 1. Log the processing attempt for clarity.
        System.out.println("Processing file located at S3 path: " + s3Path);

        // 2. Fetch the file content from S3.
        byte[] fileContent = s3_Service.getFileContent(s3Path);

        // 3. Add a null check to handle cases where the S3 file does not exist.
        if (fileContent == null) {
            System.err.println("Error: File content is null. Aborting processing for path: " + s3Path);
            return; // Stop processing and return early
        }

        // 4. Also check for a null or empty filename to prevent the IllegalArgumentException.
        if (originalFilename == null || originalFilename.isEmpty()) {
            System.err.println("Error: Original filename is null or empty. Aborting processing for path: " + s3Path);
            return; // Stop processing and return early
        }

        try {
            // 5. If content and filename are valid, proceed with processing.
            checkCharService.readAndSaveDataTypeFile(originalFilename, fileContent, s3Path);
            System.out.println("File processed successfully: " + originalFilename);
        } catch (IOException e) {
            System.err.println("Error processing file: " + originalFilename + " - " + e.getMessage());
            e.printStackTrace();
        }
    }
    
}