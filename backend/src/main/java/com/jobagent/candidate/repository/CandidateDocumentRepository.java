package com.jobagent.candidate.repository;

import com.jobagent.candidate.entity.CandidateDocument;
import com.jobagent.candidate.entity.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidateDocumentRepository extends JpaRepository<CandidateDocument, Long> {
    List<CandidateDocument> findAllByCandidateId(Long candidateId);
    List<CandidateDocument> findAllByCandidateIdAndActiveTrue(Long candidateId);
    List<CandidateDocument> findAllByCandidateIdAndDocumentTypeAndActiveTrueOrderByUploadedAtDesc(
        Long candidateId, DocumentType documentType
    );
}
