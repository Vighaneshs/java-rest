package com.example.restlearn.Controller;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.example.restlearn.model.ConversionRecord;
import com.example.restlearn.repository.ConversionRecordRepository;
import com.example.restlearn.service.CSVWriter;
import com.example.restlearn.service.DataParser;

@RestController
public class ConversionController {
	
	private final DataParser dataParser;
	private final CSVWriter csvWriter;
	private final ConversionRecordRepository crRepository;
	
	public ConversionController(DataParser dataParser, CSVWriter csvWriter, ConversionRecordRepository crRepository) {
		this.dataParser = dataParser;
		this.csvWriter = csvWriter;
		this.crRepository = crRepository;
	}
	
	@PostMapping("/convert")
	ResponseEntity<byte[]> convert(@RequestParam(value = "file") MultipartFile file){
		
		if(file == null) {
			return ResponseEntity.badRequest().body(null);
		}
		List<String[]> parsedText = dataParser.parse(file);
		String convertedFile = csvWriter.csvString(parsedText);
		if(convertedFile == null) {
			ConversionRecord cr = new ConversionRecord(file.getName(), parsedText.size(), "FAILED");
			crRepository.save(cr);
			return ResponseEntity.internalServerError().body(null);
		}
		ContentDisposition cd = ContentDisposition.builder("attachment").filename("convertedCsv.csv", StandardCharsets.UTF_8).build();
		
		HttpHeaders headers = new HttpHeaders();
		headers.setContentDisposition(cd);
		headers.setContentType(MediaType.TEXT_PLAIN);
		
		ConversionRecord cr = new ConversionRecord(file.getName(), parsedText.size(), "SUCCESS");
		crRepository.save(cr);
		
		return ResponseEntity.ok().headers(headers).body(convertedFile.getBytes());
	}
	
	@GetMapping("/conversions/{id}")
	ResponseEntity<ConversionRecord> getId(@PathVariable("id") Long idOfUser){
		Optional<ConversionRecord> found = crRepository.findById(idOfUser);
		if(found.isPresent())
			return ResponseEntity.ok().body(found.get());
		return ResponseEntity.notFound().build();
	}
	
}
