package com.formcraft.repository;

import com.formcraft.entity.Submission;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    @EntityGraph(attributePaths = {"answers", "answers.question"})
    List<Submission> findByFormIdOrderBySubmittedAtDesc(Long formId);

    long countByFormId(Long formId);
}
