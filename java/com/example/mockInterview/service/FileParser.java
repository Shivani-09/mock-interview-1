package com.example.mockInterview.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.BiFunction;
import java.util.function.Function;

@Component
public class FileParser {

	// Make the main method generic by taking a `Function` for the business logic
	public <T> List<T> parseFile(byte[] fileBytes, String originalFilename, Function<Integer, T> processor) {
		String contentType = determineContentType(originalFilename);

		if (contentType == null) {
			throw new IllegalArgumentException("File type could not be determined.");
		}

		if (contentType.equals("text/csv")) {
			return parseNumbersFromCsv(new ByteArrayInputStream(fileBytes), processor);
		} else if (contentType.equals("text/plain")) {
			return parseNumbersFromTxt(new ByteArrayInputStream(fileBytes), processor);
		} else if (contentType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) {
			return parseNumbersFromXlsx(new ByteArrayInputStream(fileBytes), processor);
		} else {
			throw new IllegalArgumentException("Unsupported file type: " + originalFilename);
		}
	}

	// A single, generic method for CSV parsing
	private <T> List<T> parseNumbersFromCsv(InputStream is, Function<Integer, T> processor) {
		List<T> resultList = new ArrayList<>();
		try (BufferedReader fileReader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
				CSVParser csvParser = new CSVParser(fileReader,
						CSVFormat.DEFAULT.builder().setHeader("input").build())) {

			for (org.apache.commons.csv.CSVRecord csvRecord : csvParser) {
				try {
					int input = Integer.parseInt(csvRecord.get("input"));
					resultList.add(processor.apply(input));
				} catch (NumberFormatException e) {
					System.err.println("Skipping non-numeric value in CSV: " + csvRecord.get("input"));
				}
			}
		} catch (IOException e) {
			throw new RuntimeException("Failed to parse CSV file: " + e.getMessage(), e);
		}
		return resultList;
	}

	// A single, generic method for TXT parsing
	private <T> List<T> parseNumbersFromTxt(InputStream is, Function<Integer, T> processor) {
		List<T> resultList = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
			String line;
			while ((line = reader.readLine()) != null) {
				try {
					int input = Integer.parseInt(line.trim());
					resultList.add(processor.apply(input));
				} catch (NumberFormatException e) {
					System.err.println("Skipping non-numeric value in TXT: " + line);
				}
			}
		} catch (IOException e) {
			throw new RuntimeException("Failed to read TXT file", e);
		}
		return resultList;
	}

	// A single, generic method for XLSX parsing
	private <T> List<T> parseNumbersFromXlsx(InputStream is, Function<Integer, T> processor) {
		List<T> resultList = new ArrayList<>();
		DataFormatter formatter = new DataFormatter();

		try (XSSFWorkbook workbook = new XSSFWorkbook(is)) {
			XSSFSheet sheet = workbook.getSheetAt(0);

			for (Row row : sheet) {
				Cell cell = row.getCell(0);
				if (cell == null)
					continue;

				String cellValue = formatter.formatCellValue(cell);

				try {
					int input = Integer.parseInt(cellValue.trim());
					resultList.add(processor.apply(input));
				} catch (NumberFormatException e) {
					System.err.println("Skipping non-numeric cell value: " + cellValue);
					continue;
				}
			}
		} catch (IOException e) {
			throw new RuntimeException("Failed to parse XLSX file: " + e.getMessage(), e);
		}
		return resultList;
	}

	private String determineContentType(String filename) {
		if (filename.endsWith(".csv"))
			return "text/csv";
		if (filename.endsWith(".txt"))
			return "text/plain";
		if (filename.endsWith(".xlsx"))
			return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
		return null;
	}

	// A generic parser that takes a BiFunction
	public <T> List<T> parseFileWithTwoNumbers(byte[] fileBytes, String fileName,
			BiFunction<Integer, Integer, T> processor) throws IOException {
		List<T> resultList = new ArrayList<>();

		try (BufferedReader reader = new BufferedReader(new InputStreamReader(new ByteArrayInputStream(fileBytes)))) {
			String line;
			while ((line = reader.readLine()) != null) {
				String[] parts = line.trim().split(","); // Split line by comma
				if (parts.length == 2) {
					try {
						int num1 = Integer.parseInt(parts[0].trim());
						int num2 = Integer.parseInt(parts[1].trim());
						resultList.add(processor.apply(num1, num2));
					} catch (NumberFormatException e) {
						System.err.println("Skipping invalid numeric line in TXT: " + line);
					}
				} else {
					System.err.println("Skipping malformed line in TXT: " + line);
				}
			}
		}
		return resultList;
	}

	private static final Logger logger = LoggerFactory.getLogger(FileParser.class);

	// TxtFileProcessor

	public <T> List<T> parseStringTxt(InputStream stream, Function<String, T> processor) throws IOException {
		List<T> results = new ArrayList<>();

		// Use a Scanner to easily iterate over tokens separated by whitespace
		try (Scanner scanner = new Scanner(stream, StandardCharsets.UTF_8)) {
			while (scanner.hasNext()) {
				String token = scanner.next(); // A token is any non-whitespace sequence of characters
				String trimmed = token.trim();

				if (!trimmed.isEmpty()) {
					T processedResult = processor.apply(trimmed);
					results.add(processedResult);
				}
			}
		}
		return results;
	}
	// Csv File Processor

	public <T> List<T> parseStringCsv(InputStream stream, Function<String, T> stringProcessor) throws IOException {
		List<T> results = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
			// Explicitly mark and reset to handle potential BOM or other invisible
			// characters at the start
			reader.mark(1);
			int firstChar = reader.read();
			if (firstChar != -1 && (firstChar != '\ufeff' && firstChar != '\uFEFF')) {
				reader.reset();
			}
			String line;
			while ((line = reader.readLine()) != null) {
				String[] elements = line.split(",");
				for (String elementsString : elements) {
					String trimmed = elementsString.trim();
					// New, more robust check: simply ensure the trimmed string is not empty
					if (!trimmed.isEmpty()) {
						T processedResult = stringProcessor.apply(trimmed);
						results.add(processedResult);
					}
				}
			}
			logger.info("parseStringsFromCsv returning a list of size: {}", results.size());
			return results;
		}
	}

	// XLSX method

	public <T> List<T> parseStringXlsx(InputStream stream, Function<String, T> processor) throws IOException {
		List<T> results = new ArrayList<>();

		// Use a try-with-resources block for the workbook
		try (Workbook workbook = new XSSFWorkbook(stream)) {
			// Get the first sheet
			Sheet sheet = workbook.getSheetAt(0);

			// Iterate over all rows in the sheet
			for (Row row : sheet) {
				// Iterate over all cells in the row
				for (Cell cell : row) {
					// Convert cell content to a string, handling different cell types
					String cellContent = getCellValueAsString(cell);

					if (!cellContent.trim().isEmpty()) {
						T processedResult = processor.apply(cellContent.trim());
						results.add(processedResult);
					}
				}
			}
		}
		return results;
	}

	// Helper method to get cell content as a String, regardless of cell type
	private String getCellValueAsString(Cell cell) {
		if (cell == null) {
			return "";
		}
		switch (cell.getCellType()) {
		case STRING:
			return cell.getStringCellValue();
		case NUMERIC:
			return String.valueOf(cell.getNumericCellValue());
		case BOOLEAN:
			return String.valueOf(cell.getBooleanCellValue());
		case FORMULA:
			// For formulas, return the cached result
			return String.valueOf(cell.getNumericCellValue());
		case BLANK:
			return "";
		default:
			return cell.toString();
		}
	}
	
	// Csv File Processor

	public <T> List<T> parseCsvCharacter(InputStream stream, Function<Character, T> characterProcessor) throws IOException {
        List<T> results = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            int ch;
            while ((ch = reader.read()) != -1) {
                char character = (char) ch;
                // Exclude any whitespace characters.
                if (!Character.isWhitespace(character) && character != '\ufeff') {
                    T processedResult = characterProcessor.apply(character);
                    results.add(processedResult);
                }
            }
        }
        logger.info("parseCharacterStream returning a list of size: {}", results.size());
        return results;
    }
	
	//txt character file processor
	
	public <T> List<T> parseTxtCharacters(InputStream stream, Function<Character, T> characterProcessor) throws IOException {
        List<T> results = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            int ch;
            while ((ch = reader.read()) != -1) {
                char character = (char) ch;
                // Exclude any whitespace characters or the Byte Order Mark (BOM)
                if (!Character.isWhitespace(character) && character != '\ufeff') {
                    T processedResult = characterProcessor.apply(character);
                    results.add(processedResult);
                }
            }
        }
        logger.info("parseStreamCharacters (TXT/CSV) returned a list of size: {}", results.size());
        return results;
    }
	
	//xlsx character file processor
	
	public <T> List<T> parseXlsxCharacters(InputStream stream, Function<Character, T> characterProcessor) throws IOException {
        List<T> results = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(stream)) {
            for (Sheet sheet : workbook) {
                for (Row row : sheet) {
                    for (Cell cell : row) {
                        String cellContent = getCellValueAsString(cell);

                        // Process the string content character by character
                        if (!cellContent.isEmpty()) {
                            for (char ch : cellContent.toCharArray()) {
                                // Exclude any whitespace characters
                                if (!Character.isWhitespace(ch)) {
                                    T processedResult = characterProcessor.apply(ch);
                                    results.add(processedResult);
                                }
                            }
                        }
                    }
                }
            }
        }
        logger.info("parseXlsxCharacters returned a list of size: {}", results.size());
        return results;
    }
}
