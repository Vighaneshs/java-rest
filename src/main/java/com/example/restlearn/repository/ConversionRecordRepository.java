package com.example.restlearn.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;

import com.example.restlearn.model.ConversionRecord;

@Repository
public interface ConversionRecordRepository extends JpaRepository<ConversionRecord, Long>{
	List<ConversionRecord> findByStatus(String status);
}
