package com.example.mockInterview.controller;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.mockInterview.RabbitMQConfig;
import com.example.mockInterview.dto.CheckCharDto;
import com.example.mockInterview.dto.FileProcessingRequest;
import com.example.mockInterview.model.CheckCharModel;
import com.example.mockInterview.service.CheckCharService;
import com.example.mockInterview.service.CountVCService;
import com.example.mockInterview.service.S3_Service;

@RestController
@RequestMapping("/checkchar")
public class CheckCharController {

	@Autowired
	public CheckCharService checkCharService;
	private final Logger logger = LoggerFactory.getLogger(CountVCService.class);

	@GetMapping("/get")
	public List<CheckCharModel> getCheckCharUSingRepo() {
		return checkCharService.getChar();
	}

	@PostMapping("/save")
	public ResponseEntity<String> saveUsingRepo(@RequestBody CheckCharDto request) {
		String result = checkCharService.saveCharUsingRepo(request.getInput(), request.getS3Path(),
				request.getResult());
		return ResponseEntity.ok(result);
	}

	@PutMapping("/update")
	public ResponseEntity<String> updateUsingRepo(@RequestBody CheckCharDto request) {
		String result = checkCharService.updateCharUSingRepo(request.getId(), request.getInput());
		return ResponseEntity.ok(result);
	}

	@DeleteMapping("/delete")
	public ResponseEntity<String> deleteUsingRepo(@RequestBody CheckCharDto request) {
		String result = checkCharService.deleteUsingRepo(request.getId());
		return ResponseEntity.ok(result);
	}

	@Autowired
	private S3_Service s3_Service;

	// RabbitMQ
	private final RabbitTemplate rabbitTemplate;

	public CheckCharController(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	@PostMapping("/upload")
	public ResponseEntity<String> processFile(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			return ResponseEntity.badRequest().body("Please select a file to upload.");
		}

		try {
			// 1. Upload the file to S3
			String s3Path = s3_Service.uploadFile(file);

			// 2. Create the DTO and send it to the queue
			// The DTO now includes the original filename, which the listener needs.
			FileProcessingRequest request = new FileProcessingRequest(s3Path, file.getOriginalFilename());

			// 3. Send the entire DTO object as the message payload.
			rabbitTemplate.convertAndSend(RabbitMQConfig.FILE_PROCESSING_EXCHANGE,
					RabbitMQConfig.FILE_PROCESSING_ROUTING_KEY, request);

			return ResponseEntity.ok("File uploaded and message sent to processing queue.");
		} catch (IOException e) {
			return ResponseEntity.status(500).body("File upload failed: " + e.getMessage());
		}
	}

//	@PostMapping("/bulkinsert")
//    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
//        // Basic validation for an empty file.
//        if (file.isEmpty()) {
//            return new ResponseEntity<>("Please select a file to upload.", HttpStatus.BAD_REQUEST);
//        }
//
//        try {
//            // Retrieve file metadata
//            String originalFileName = file.getOriginalFilename();
//            byte[] fileContent = file.getBytes();
//
//            // A unique S3 key is often generated here before uploading to a service like AWS S3.
//            // For this example, we'll just generate a UUID as a placeholder.
//            String s3Key = originalFileName;
//
//            // Call the service to process the file content
//            checkCharService.readAndSaveDataTypeFile(originalFileName, fileContent, s3Key);
//
//            return new ResponseEntity<>("File uploaded and processing started successfully! The S3 key is: " + s3Key, HttpStatus.OK);
//        } catch (Exception e) {
//            logger.error("An error occurred during file upload or processing.", e);
//            return new ResponseEntity<>("An error occurred during file upload or processing: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
//        }
//    }

	@PostMapping("/bulkinsert")
	public ResponseEntity<String> processBulkFile(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			return ResponseEntity.badRequest().body("Please select a file to upload.");
		}

		try {
			// 1. Upload the file to S3
			String s3Path = s3_Service.uploadFile(file);

			// 2. Create the DTO and send it to the queue
			// The DTO now includes the original filename, which the listener needs.
			FileProcessingRequest request = new FileProcessingRequest(s3Path, file.getOriginalFilename());

			// 3. Send the entire DTO object as the message payload.
			rabbitTemplate.convertAndSend(RabbitMQConfig.FILE_PROCESSING_EXCHANGE,
					RabbitMQConfig.FILE_PROCESSING_ROUTING_KEY, request);

			return ResponseEntity.ok("File uploaded and message sent to processing queue.");
		} catch (IOException e) {
			return ResponseEntity.status(500).body("File upload failed: " + e.getMessage());
		}
	}

}
