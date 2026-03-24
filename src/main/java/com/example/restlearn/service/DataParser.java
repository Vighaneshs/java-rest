package com.example.restlearn.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DataParser {

	public List<String[]> parse(MultipartFile mfile){
		try(BufferedReader bf = new BufferedReader(new InputStreamReader(mfile.getInputStream()))){
			List<String[]> la = new ArrayList<String[]>();
			String line;
			while((line = bf.readLine()) != null) {
				la.add(line.split("\\|"));
			}
			for(var a : la) {
				for(var c : a)
				System.out.println(c);
			}
			return la;
		} catch(Exception e) {
			System.out.println("Error Parsing the file!");
			e.printStackTrace();
		}
		return null;
	}
}
