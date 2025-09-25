package com.example.mockInterview.service;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Binding;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.mockInterview.model.CountVCModel;
import com.example.mockInterview.repository.CountVCRepo;

@Service
public class CountVCService {

	public final CountVCRepo countVCRepo;
	public final S3_Service s3_Service;
	public final FileParser fileParser;
	private final Logger logger = LoggerFactory.getLogger(CountVCService.class);

	@Value("${app.bulk-insert.batch-size}")
	private int batchSize;

	private final Binding replyBinding;

	private final DatabaseInserter databaseInserter;
	private final ExecutorService executorService;
	private final BlockingQueue<List<CountVCModel>> queue;
	private final AtomicLong recordsProcessed = new AtomicLong(0);

	public CountVCService(CountVCRepo countVCRepo, S3_Service s3_Service, FileParser fileParser,
			@Qualifier("CountVCBinder") Binding replyBinding, ExecutorService executorService,
			DatabaseInserter databaseInserter) {
		this.fileParser = fileParser;
		this.countVCRepo = countVCRepo;
		this.s3_Service = s3_Service;
		this.replyBinding = replyBinding;
		this.executorService = executorService;
		this.databaseInserter = databaseInserter;
		this.queue = new LinkedBlockingQueue<>(100);
		;

	}

	public List<CountVCModel> getCountList() {
		return countVCRepo.findTop20ByOrderByIdDesc();
	}

	public String saveUsingRepo(String originalString) {
		if (originalString == null) {
			System.err.println("Input is null!");
			return "Error: input string cannot be null!";
		}

		CountVCModel existingRow = new CountVCModel();

		existingRow.getId();
		existingRow.setOriginalString(originalString);
		existingRow.setConsonants(countConsonant(originalString));
		existingRow.setVowels(countVowel(originalString));
		existingRow.setFileName(null);
		existingRow.setS3PathString(null);
		existingRow.setStatus("PROCESSED");

		countVCRepo.save(existingRow);
		return "saved!";
	}

	public String updateCountList(long id, String originalString) {

		if (originalString == null) {
			System.err.println("Input is null!");
			return "Error: input string cannot be null!";
		}

		Optional<CountVCModel> existingId = countVCRepo.findById(id);

		if (existingId.isPresent()) {
			CountVCModel existingRow = existingId.get();

			existingRow.getId();
			existingRow.setOriginalString(originalString);
			existingRow.setConsonants(countConsonant(originalString));
			existingRow.setVowels(countVowel(originalString));
			existingRow.setFileName(null);
			existingRow.setS3PathString(null);
			existingRow.setStatus("PROCESSED");

			countVCRepo.save(existingRow);
			return "saved!";
		} else {
			return "Id not found!";
		}
	}

	public String deleteUsingRepo(long id) {
		if (countVCRepo.existsById(id)) {
			countVCRepo.deleteById(id);
			return "deleted!";
		} else {
			return "Id not found!";
		}
	}

	// upload file
	@Transactional
	public void readAndSaveFile(String originalFileName, byte[] fileContent, String s3Key) throws Exception {

		if (originalFileName == null || originalFileName.isEmpty()) {
			System.err.println("File name is not correct/empty.! Please check!");
		}

		System.out.println("Original Filename: " + originalFileName);

		if (fileContent != null) {
			InputStream inputStream = new ByteArrayInputStream(fileContent);

			try {
				if (originalFileName.toLowerCase().endsWith(".csv")) {

					Function<String, CountVCModel> csvStringProcessor = str -> {
						CountVCModel result = new CountVCModel();
						result.getId();
						result.setOriginalString(str);
						result.setConsonants(countConsonant(str));
						result.setVowels(countVowel(str));
						result.setS3PathString(s3Key);
						result.setStatus("PROCESSED");
						result.setFileName(originalFileName);

						return result;
					};

					List<CountVCModel> countFile = fileParser.parseStringCsv(inputStream, csvStringProcessor);
					for (CountVCModel cString : countFile) {
						countVCRepo.save(cString);
					}
					System.out.println("CSV File uploaded and saved successfully!");
				} else if (originalFileName.toLowerCase().endsWith(".txt")) {

					Function<String, CountVCModel> txtStringProcessor = str -> {

						CountVCModel result = new CountVCModel();
						result.getId();
						result.setOriginalString(str);
						result.setConsonants(countConsonant(str));
						result.setVowels(countVowel(str));
						result.setS3PathString(s3Key);
						result.setStatus("PROCESSED");
						result.setFileName(originalFileName);

						return result;
					};

					List<CountVCModel> countFile = fileParser.parseStringTxt(inputStream, txtStringProcessor);
					;
					for (CountVCModel cString : countFile) {
						countVCRepo.save(cString);
					}
					System.out.println("TXT File uploaded and saved successfully!");

				} else {
					Function<String, CountVCModel> xlsxStringProcessor = str -> {
						CountVCModel result = new CountVCModel();
						result.getId();
						result.setOriginalString(str);
						result.setConsonants(countConsonant(str));
						result.setVowels(countVowel(str));
						result.setS3PathString(s3Key);
						result.setStatus("PROCESSED");
						result.setFileName(originalFileName);

						return result;
					};

					List<CountVCModel> countFile = fileParser.parseStringXlsx(inputStream, xlsxStringProcessor);
					for (CountVCModel cString : countFile) {
						countVCRepo.save(cString);
					}
					System.out.println("Excel File uploaded and saved successfully!");

				}
			} catch (Exception e) {
				System.err.println("Failed to process! " + e.getMessage());
			}
		}
	}

	// bulk insert
	@Transactional
	public void startBulkInsert(InputStream inputStream, String s3Path, String fileName) {
		logger.info("Starting bulk insert from uploaded file...");
		long startTime = System.currentTimeMillis();

		ProgressBar progressBar = new ProgressBar(100);

		CompletableFuture<Void> producerFuture = CompletableFuture.runAsync(() -> {
			try (Stream<CountVCModel> resultStream = readResultsFromCsv(inputStream, s3Path, fileName)) {
				// Updated to use List<Result>
				final AtomicReference<List<CountVCModel>> currentBatch = new AtomicReference<>(
						new ArrayList<>(batchSize));

				resultStream.forEach(result -> {
					recordsProcessed.incrementAndGet();
					List<CountVCModel> batch = currentBatch.get();
					batch.add(result);

					if (batch.size() >= batchSize) {
						try {
							queue.put(batch);
							currentBatch.set(new ArrayList<>(batchSize));
						} catch (InterruptedException e) {
							Thread.currentThread().interrupt();
							logger.error("Producer thread interrupted.", e);
						}
					}
				});

				List<CountVCModel> finalBatch = currentBatch.get();
				if (!finalBatch.isEmpty()) {
					queue.put(finalBatch);
				}
				// Use the atomic counter directly for total records.
				progressBar.setTotal(recordsProcessed.get());

			} catch (Exception e) {
				logger.error("Error in producer thread", e);
			} finally {
				logger.info("Data producer finished.");
			}
		}, executorService);

		List<CompletableFuture<Void>> consumerFutures = new ArrayList<>();
		int poolSize = ((ThreadPoolExecutor) executorService).getCorePoolSize();
		for (int i = 0; i < poolSize; i++) {
			consumerFutures.add(CompletableFuture.runAsync(() -> consumeData(progressBar), executorService));
		}

		try {
			producerFuture.join();
			// Updated poison pill to use an empty list of the correct type
			for (int i = 0; i < poolSize; i++) {
				queue.put(new ArrayList<CountVCModel>());
			}
			CompletableFuture.allOf(consumerFutures.toArray(new CompletableFuture[0])).join();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			logger.error("Thread interrupted during bulk insert", e);
		}

		long endTime = System.currentTimeMillis();
		long duration = endTime - startTime;
		// Updated log message to reflect the new model and use the counter.
		logger.info("Bulk insert finished. Total records processed: {}.", recordsProcessed.get());
		logger.info("Total time taken: {} ms ({} seconds).", duration, duration / 1000.0);

		System.out.println("Final Time Taken: " + duration / 1000.0 + " seconds.");
	}

	private void consumeData(ProgressBar progressBar) {
		logger.info("Data consumer started.");
		try {
			while (true) {
				List<CountVCModel> batch = queue.take();
				if (batch.isEmpty()) {
					queue.put(batch); // Put it back for other consumers
					break;
				}
				databaseInserter.insertBatch(batch);
				progressBar.update(recordsProcessed.get());
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			logger.error("Consumer thread interrupted.", e);
		} catch (Exception e) {
			logger.error("Error in consumer thread", e);
		} finally {
			logger.info("Data consumer finished.");
		}
	}

	public Stream<CountVCModel> readResultsFromCsv(InputStream inputStream, String s3Path, String fileName) {
		BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

		// Using try-with-resources is a cleaner way to ensure the reader is closed.
		// However, since the method returns a Stream, the onClose() handler is
		// necessary.
		// The corrected approach below is more idiomatic for streams.

		return reader.lines()
				// Step 1: Filter out blank or empty lines before mapping.
				// This is a more efficient and cleaner approach than returning null from the
				// map.
				.filter(line -> line != null && !line.trim().isEmpty())
				// Step 2: Now that we're sure the line is not empty, perform the mapping.
				.map(line -> {
					String[] parts = line.split(",");
					// Step 3: Ensure the parts array is not empty to prevent an
					// IndexOutOfBoundsException.
					if (parts.length > 0 && !parts[0].isEmpty()) {
						String originalString = parts[0];
						int vowels = countVowel(originalString);
						int consonants = countConsonant(originalString);

						CountVCModel result = new CountVCModel();
						result.setOriginalString(originalString);
						result.setVowels(vowels);
						result.setConsonants(consonants);
						result.setStatus("PROCESSED");
						result.setS3PathString(s3Path);
						result.setFileName(fileName);

						return result;
					}
					// Since we filtered for non-empty lines, this part is less likely to be
					// reached,
					// but it's good practice to handle it defensively if needed.
					return null;
				})
				// The filter for null is still here to handle cases where parts[0] is empty,
				// but the initial filter helps a lot. A more robust solution might
				// use Optional here to avoid nulls entirely.
				.filter(record -> record != null)
				// The onClose handler is correct for resource management when returning a
				// stream.
				.onClose(() -> {
					try {
						reader.close();
					} catch (IOException e) {
						// In a real application, you would log this exception.
						System.err.println("Error closing reader: " + e.getMessage());
					}
				});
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

        Function<String, CountVCModel> stringProcessor = str -> {
            CountVCModel result = new CountVCModel();
            result.setOriginalString(str);
            result.setConsonants(countConsonant(str));
            result.setVowels(countVowel(str));
            result.setS3PathString(s3Key);
            result.setStatus("PROCESSED");
            result.setFileName(originalFileName);
            return result;
        };

        CompletableFuture<Void> producerFuture = CompletableFuture.runAsync(() -> {
            try {
                List<CountVCModel> models;
                if (originalFileName.toLowerCase().endsWith(".csv")) {
                    models = fileParser.parseStringCsv(inputStream, stringProcessor);
                } else if (originalFileName.toLowerCase().endsWith(".txt")) {
                    models = fileParser.parseStringTxt(inputStream, stringProcessor);
                } else if (originalFileName.toLowerCase().endsWith(".xlsx")) {
                    models = fileParser.parseStringXlsx(inputStream, stringProcessor);
                } else {
                    logger.error("Unsupported file type: {}", originalFileName);
                    return;
                }
                
                List<CountVCModel> currentBatch = new ArrayList<>(batchSize);
                for (CountVCModel model : models) {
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
                List<CountVCModel> batch = queue.take();
                if (batch.isEmpty()) {
                    break;
                }
                countVCRepo.saveAll(batch); // Use saveAll for efficient bulk insertion
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.error("Consumer thread interrupted.", e);
            }
        }
    }

	// business logic
//	public int countVowel(String input) {
//		String lowerCase = input.toLowerCase();
//		int vowel = 0;
//		int consonant = 0;
//		if (lowerCase == null) {
//			System.out.println("Enter an alphabetical string");
//		}
//
//		for (char ch : lowerCase.toCharArray()) {
//			if (ch >= 'a' && ch <= 'z') {
//				if (ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u') {
//					vowel++;
//				} else {
//					consonant++;
//				}
//			} else {
//				System.out.println("Enter a valid alphabet string!");
//				return 0;
//			}
//		}
//		System.out.println("vowel count: " + vowel);
//		return vowel;
//	}
//
//	public int countConsonant(String input) {
//		String lowerCase = input.toLowerCase();
//		int vowel = 0;
//		int consonant = 0;
//
//		if (lowerCase == null) {
//			System.out.println("Enter an alphabetical string");
//		}
//
//		for (char ch : lowerCase.toCharArray()) {
//			if (ch >= 'a' && ch <= 'z') {
//				if (ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u') {
//					vowel++;
//				} else {
//					consonant++;
//				}
//			} else {
//				System.out.println("Enter a valid alphabetical string!");
//				return 0;
//			}
//		}
//		System.out.println("consonant count: " + consonant);
//		return consonant;
//	}
	
	/**
     * Counts the number of vowels in a string.
     * Non-alphabetic characters are ignored.
     *
     * @param str The input string.
     * @return The count of vowels.
     */
    private int countVowel(String str) {
        return (int) str.chars()
                .filter(c -> Character.isLetter(c))
                .mapToObj(c -> (char) c)
                .filter(c -> "aeiouAEIOU".indexOf(c) >= 0)
                .count();
    }

    /**
     * Counts the number of consonants in a string.
     * Non-alphabetic characters are ignored.
     *
     * @param str The input string.
     * @return The count of consonants.
     */
    private int countConsonant(String str) {
        return (int) str.chars()
                .filter(c -> Character.isLetter(c))
                .mapToObj(c -> (char) c)
                .filter(c -> "aeiouAEIOU".indexOf(c) < 0)
                .count();
    }
}
