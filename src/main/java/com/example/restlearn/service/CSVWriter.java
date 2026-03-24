package com.example.restlearn.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;


@Service
public class CSVWriter {
	public String csvString(List<String[]> lofS) {
		if(lofS == null) return null;
		
		String fstring = lofS.stream()
				.map(st -> String.join(",", st))
				.collect(Collectors.joining("\n"));
		return fstring;
	}
}
