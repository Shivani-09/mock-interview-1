package com.example.mockInterview.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Binding;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.mockInterview.dto.CheckCharDto;
import com.example.mockInterview.model.CheckCharModel;
import com.example.mockInterview.model.CountVCModel;
import com.example.mockInterview.repository.CheckCharRepository;
import com.example.mockInterview.repository.CountVCRepo;

import jakarta.transaction.Transactional;
import software.amazon.awssdk.services.s3.S3Client;

@Service
@Transactional
public class CheckCharService {

	public final CheckCharRepository checkCharRepository;
	public final FileParser fileParser;
	private final Logger logger = LoggerFactory.getLogger(CountVCService.class);

	@Value("${app.bulk-insert.batch-size}")
	private int batchSize;

	private final Binding replyBinding;

	private final DatabaseInserter databaseInserter;
	private final ExecutorService executorService;
	private final BlockingQueue<List<CheckCharModel>> queue;
	private final AtomicLong recordsProcessed = new AtomicLong(0);

	public CheckCharService(CheckCharRepository checkCharRepository, FileParser fileParser, S3_Service s3_Service,
			@Qualifier("CountVCBinder") Binding replyBinding, ExecutorService executorService,
			DatabaseInserter databaseInserter) {
		this.checkCharRepository = checkCharRepository;
		this.fileParser = fileParser;
		this.s3_Service = s3_Service;
		this.replyBinding = replyBinding;
		this.executorService = executorService;
		this.databaseInserter = databaseInserter;
		this.queue = new LinkedBlockingQueue<>(100);
	}

	public List<CheckCharModel> getChar() {
		return checkCharRepository.findTop20ByOrderByIdDesc();
	}

	public CheckCharDto checkCharDto;

	public String saveCharUsingRepo(char ch, String s3Path, String status) {
	    CheckCharModel c = new CheckCharModel();
	    c.setInput(ch);
	    c.setResult(checkChar(ch));
	    c.setS3Path(s3Path); 
	    c.setStatus(status); 

	    checkCharRepository.save(c);
	    return "Saved successfully!";
	}

	public String updateCharUSingRepo(long id, char ch) {
		Optional<CheckCharModel> existingId = checkCharRepository.findById(id);

		if (existingId.isPresent()) {
			CheckCharModel result = new CheckCharModel();
			result.setId(id);
			result.setInput(ch);
			result.setResult(checkChar(ch));

			checkCharRepository.save(result);
		} else {
			return "id not present!";
		}

		return "updated successfully!";
	}

	public String deleteUsingRepo(long id) {
		checkCharRepository.deleteById(id);
		return "deleted successfully!";
	}

	// business logic
	public String checkChar(char ch) {
		char lowerCh = Character.toLowerCase(ch);
		if (lowerCh >= 'a' && lowerCh <= 'z') {
			if (lowerCh == 'a' || lowerCh == 'e' || lowerCh == 'i' || lowerCh == 'o' || lowerCh == 'u') {
				return "VOWEL";
			} else {
				return "CONSONANT";
			}
		}
		return "Enter an alphabetical character!";
	}

	// s3filepath
	@Autowired
	public S3_Service s3_Service;
	
    @Autowired
    private S3Client s3Client;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Transactional
    public void saveCharsFromFile(String originalFilename, byte[] fileContent, String s3Path) throws IOException {

        System.out.println("Original filename: " + originalFilename);

        // 1. Convert the byte array to an InputStream to work with the fileProcessor
//        InputStream inputStream = new ByteArrayInputStream(fileContent);

        Function<Character, CheckCharModel> characterProcessor = ch -> {
            CheckCharModel result = new CheckCharModel();
            result.setInput(ch);
            result.setResult(checkChar(ch));
            result.setS3Path(s3Path);
            result.setStatus("PROCESSED");
            return result;
        };

        // 2. The FileProcessor's method now takes an InputStream and filename instead of MultipartFile
        if (fileContent != null) {
			InputStream inputStream = new ByteArrayInputStream(fileContent);

			try {
				if (originalFilename.toLowerCase().endsWith(".csv")) {

					Function<Character, CheckCharModel> charProcessor = ch -> {
			            CheckCharModel result = new CheckCharModel();
			            result.setInput(ch);
			            result.setResult(checkChar(ch));
			            result.setS3Path(s3Path);
			            result.setStatus("PROCESSED");
			            return result;
			        };

					List<CheckCharModel> countFile = fileParser.parseCsvCharacter(inputStream, charProcessor);
					for (CheckCharModel cString : countFile) {
						checkCharRepository.save(cString);
					}
					System.out.println("CSV File uploaded and saved successfully!");
				} else if (originalFilename.toLowerCase().endsWith(".txt")) {

					Function<Character, CheckCharModel> charProcessor = ch -> {
			            CheckCharModel result = new CheckCharModel();
			            result.setInput(ch);
			            result.setResult(checkChar(ch));
			            result.setS3Path(s3Path);
			            result.setStatus("PROCESSED");
			            return result;
			        };

					List<CheckCharModel> countFile = fileParser.parseCsvCharacter(inputStream, charProcessor);
					
					for (CheckCharModel cString : countFile) {
						checkCharRepository.save(cString);
					}
					System.out.println("TXT File uploaded and saved successfully!");

				} else {
					Function<Character, CheckCharModel> charProcessor = ch -> {
			            CheckCharModel result = new CheckCharModel();
			            result.setInput(ch);
			            result.setResult(checkChar(ch));
			            result.setS3Path(s3Path);
			            result.setStatus("PROCESSED");
			            return result;
			        };

					List<CheckCharModel> countFile = fileParser.parseCsvCharacter(inputStream, charProcessor);
					for (CheckCharModel cString : countFile) {
						checkCharRepository.save(cString);
					}
					System.out.println("Excel File uploaded and saved successfully!");

				}
			} catch (Exception e) {
				System.err.println("Failed to process! " + e.getMessage());
			}
		}
        System.out.println("Successfully processed and saved characters.");
    }
    
    @Transactional
    public void readAndSaveDataTypeFile(String originalFileName, byte[] fileContent, String s3Key) throws Exception {
        if (originalFileName == null || originalFileName.isEmpty()) {
            logger.error("File name is not correct/empty.! Please check!");
            return;
        }

        logger.info("Original Filename: {}", originalFileName);
        logger.info("Starting bulk insert for file: {}", originalFileName);

        if (fileContent == null || fileContent.length == 0) {
            logger.error("File content is empty.");
            return;
        }

        long startTime = System.currentTimeMillis();
        InputStream inputStream = new ByteArrayInputStream(fileContent);

        Function<Character, CheckCharModel> characterProcessor = ch -> {
            CheckCharModel result = new CheckCharModel();
            result.setInput(ch);
            result.setResult(checkChar(ch));
            result.setS3Path(s3Key);
            result.setStatus("PROCESSED");
            return result;
        };


        CompletableFuture<Void> producerFuture = CompletableFuture.runAsync(() -> {
            try {
                List<CheckCharModel> models;
                if (originalFileName.toLowerCase().endsWith(".csv")) {
                    models = fileParser.parseCsvCharacter(inputStream, characterProcessor);
                } else if (originalFileName.toLowerCase().endsWith(".txt")) {
                    models = fileParser.parseTxtCharacters(inputStream, characterProcessor);
                } else if (originalFileName.toLowerCase().endsWith(".xlsx")) {
                    models = fileParser.parseXlsxCharacters(inputStream, characterProcessor);
                } else {
                    logger.error("Unsupported file type: {}", originalFileName);
                    return;
                }
                
                List<CheckCharModel> currentBatch = new ArrayList<>(batchSize);
                for (CheckCharModel model : models) {
                    currentBatch.add(model);
                    recordsProcessed.incrementAndGet();
                    if (currentBatch.size() >= batchSize) {
                        queue.put(new ArrayList<>(currentBatch));
                        currentBatch.clear();
                    }
                }
                if (!currentBatch.isEmpty()) {
                    queue.put(currentBatch);
                }
            } catch (Exception e) {
                logger.error("Error in producer thread", e);
            } finally {
                logger.info("Data producer finished.");
            }
        }, executorService);

        List<CompletableFuture<Void>> consumerFutures = new ArrayList<>();
        int poolSize = ((ThreadPoolExecutor) executorService).getCorePoolSize();
        for (int i = 0; i < poolSize; i++) {
            consumerFutures.add(CompletableFuture.runAsync(this::consumeData, executorService));
        }

        try {
            producerFuture.join();
            for (int i = 0; i < poolSize; i++) {
                queue.put(new ArrayList<>());
            }
            CompletableFuture.allOf(consumerFutures.toArray(new CompletableFuture[0])).join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.error("Thread interrupted during bulk insert", e);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        logger.info("Bulk insert finished. Total records processed: {}.", recordsProcessed.get());
        logger.info("Total time taken: {} ms ({} seconds).", duration, duration / 1000.0);
    }
    
    private void consumeData() {
        while (true) {
            try {
                List<CheckCharModel> batch = queue.take();
                if (batch.isEmpty()) {
                    break;
                }
                checkCharRepository.saveAll(batch); // Use saveAll for efficient bulk insertion
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.error("Consumer thread interrupted.", e);
            }
        }
    }
	
	
}
