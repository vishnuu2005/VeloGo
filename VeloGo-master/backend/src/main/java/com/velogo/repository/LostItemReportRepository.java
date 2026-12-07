package com.velogo.repository;

import com.velogo.domain.LostItemReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LostItemReportRepository extends JpaRepository<LostItemReport, String> {

    List<LostItemReport> findByUserIdOrderByCreatedAtDesc(String userId);
}

