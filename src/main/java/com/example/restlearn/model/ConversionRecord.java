package com.example.restlearn.model;



import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class ConversionRecord {
	@Id
	@GeneratedValue
	private Long uniqueId;
	
	@Column(nullable = false)
	private String fileName;
	
	@Column
	private String timeStamp;
	
	@Column
	private int numberOfRows;
	
	@Column
	private String status;
	
	public ConversionRecord(String fileName, int numberOfRows, String status) {
		this.fileName = fileName;
		this.numberOfRows = numberOfRows;
		this.status = status;
	}
	
}
