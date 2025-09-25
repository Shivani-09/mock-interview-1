package com.example.mockInterview.controller;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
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

import com.example.mockInterview.Configuration.CountVcRabbitMQConfig;
import com.example.mockInterview.dto.CountVCDto;
import com.example.mockInterview.model.CountVCModel;
import com.example.mockInterview.service.CountVCService;
import com.example.mockInterview.service.S3_Service;

@RestController
@RequestMapping("/countVC")
public class CountVCController {

	private final RabbitTemplate rabbitTemplate;

	private final S3_Service s3_Service;

	private final CountVCService countVCService;

	private final Logger logger = LoggerFactory.getLogger(CountVCService.class);

	public CountVCController(CountVCService countVCService, S3_Service s3_Service, RabbitTemplate rabbitTemplate) {
		this.countVCService = countVCService;
		this.s3_Service = s3_Service;
		this.rabbitTemplate = rabbitTemplate;
	}

	@GetMapping("/get")
	public ResponseEntity<List<CountVCModel>> getCountVC() {
		List<CountVCModel> result = countVCService.getCountList();
		
		return ResponseEntity.ok(result);
	}

	@PostMapping("/save")
	public ResponseEntity<String> saveCountVc(@RequestBody CountVCDto request) {

		String result = countVCService.saveUsingRepo(request.getInput());
		return ResponseEntity.ok(result);

	}

	@PutMapping("/update")
	public ResponseEntity<String> updateCountVc(@RequestBody CountVCDto request) {

		String result = countVCService.updateCountList(request.getId(), request.getInput());
		return ResponseEntity.ok(result);

	}

	@DeleteMapping("/delete")
	public ResponseEntity<String> deleteCountVC(@RequestBody CountVCDto request) {

		String result = countVCService.deleteUsingRepo(request.getId());
		return ResponseEntity.ok(result);
	}

	@PostMapping("/upload")
	public ResponseEntity<String> uploadFileCountVC(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			return ResponseEntity.badRequest().body("Please select a file to upload!");
		}

		try {
			String s3Path = s3_Service.uploadFile(file);

			CountVCDto request = new CountVCDto(s3Path, file.getOriginalFilename());

			rabbitTemplate.convertAndSend(CountVcRabbitMQConfig.COUNTVC_EXCHANGE,
					CountVcRabbitMQConfig.COUNTVC_ROUTING_KEY, request);

			return ResponseEntity.ok("Uploaded file successfully! " + request.getOriginalFilename());
		} catch (Exception e) {
			return ResponseEntity.ok("File upload failed!");
		}
	}

	@PostMapping("/bulkinsert")
	public ResponseEntity<String> uploadBulkFile(@RequestParam("file") MultipartFile file) {
		if (file.isEmpty()) {
			return ResponseEntity.badRequest().body("Please select a file to upload!");
		}
		try {
			// Asynchronously process the file
			CompletableFuture.runAsync(() -> {
				try {
					countVCService.startBulkInsert(file.getInputStream(), s3_Service.uploadFile(file), file.getName());
				} catch (Exception e) {
					logger.error("Failed to process uploaded file", e);
				}
			});

			return ResponseEntity.ok("File upload started. Processing in the background.");
		} catch (Exception e) {
			logger.error("File upload failed", e);
			return ResponseEntity.status(500).body("File upload failed: " + e.getMessage());
		}
	}
	
	 @PostMapping("/bulkinsert2")
	    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
	        // Basic validation for an empty file.
	        if (file.isEmpty()) {
	            return new ResponseEntity<>("Please select a file to upload.", HttpStatus.BAD_REQUEST);
	        }

	        try {
	            // Retrieve file metadata
	            String originalFileName = file.getOriginalFilename();
	            byte[] fileContent = file.getBytes();

	            // A unique S3 key is often generated here before uploading to a service like AWS S3.
	            // For this example, we'll just generate a UUID as a placeholder.
	            String s3Key = "uploads/" + UUID.randomUUID().toString() + "-" + originalFileName;

	            // Call the service to process the file content
	            countVCService.readAndSaveDataTypeFile(originalFileName, fileContent, s3Key);

	            return new ResponseEntity<>("File uploaded and processing started successfully! The S3 key is: " + s3Key, HttpStatus.OK);
	        } catch (Exception e) {
	            logger.error("An error occurred during file upload or processing.", e);
	            return new ResponseEntity<>("An error occurred during file upload or processing: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
	        }
	    }
}
