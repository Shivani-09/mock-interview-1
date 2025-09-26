package com.example.mockInterview.dto;

public class CheckCharDto {

	private long id;
	private char input;
	private String result;
	private String s3Path;
	
	public long getId() {
		return id;
	}
	public void setId(long id) {
		this.id = id;
	}
	public char getInput() {
		return input;
	}
	public void setInput(char input) {
		this.input = input;
	}
	public String getResult() {
		return result;
	}
	public void setResult(String result) {
		this.result = result;
	}
	public String getS3Path() {
		return s3Path;
	}
	public void setS3Path(String s3Path) {
		this.s3Path = s3Path;
	}
	public CheckCharDto(long id, char input, String result, String s3Path) {
		super();
		this.id = id;
		this.input = input;
		this.result = result;
		this.s3Path = s3Path;
	}
	
	
}
