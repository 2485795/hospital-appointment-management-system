package com.cts.hams.medical.repository;

import com.cts.hams.medical.model.MedicalDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MedicalDocumentRepository extends JpaRepository<MedicalDocument, Integer> {

    List<MedicalDocument> findByMedicalHistory_HistoryId(Integer historyId);
}