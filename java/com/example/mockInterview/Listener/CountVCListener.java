package com.example.mockInterview.Listener;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.example.mockInterview.Configuration.CountVcRabbitMQConfig;
import com.example.mockInterview.dto.CountVCDto;
import com.example.mockInterview.service.CountVCService;
import com.example.mockInterview.service.S3_Service;

@Component
public class CountVCListener {
	
	private final CountVCService countVCService;
	private final S3_Service s3_Service;
	
	public CountVCListener(CountVCService countVCService, S3_Service s3_Service, DirectExchange fileProcessingExchange) {
		this.countVCService = countVCService;
		this.s3_Service = s3_Service;
	}
	
	@RabbitListener(queues = CountVcRabbitMQConfig.COUNTVC_QUEUE)
	public void receiveFromQueue(CountVCDto request) {
		
		System.out.println("Original file name: " + request.getOriginalFilename());
		
		String originalFileName = request.getOriginalFilename();
		String s3Path = request.getS3Path();
		
		System.out.println("File located at s3Path : "+ s3Path);
		
		byte[] fileContent = s3_Service.getFileContent(s3Path);
		
		if(fileContent == null) {
			System.err.println("Please upload a valid file.!");
		}
		
		if(originalFileName == null) {
			System.err.println("Please upload file.!");
		}
		
		try {
		countVCService.readAndSaveFile(originalFileName, fileContent, s3Path);
		System.out.println("File processed and saved to db! " + originalFileName);
		} catch (Exception e) {
			System.err.println("Error processing file: " + originalFileName + e.getMessage());
		}
	}
	
	
	
}
