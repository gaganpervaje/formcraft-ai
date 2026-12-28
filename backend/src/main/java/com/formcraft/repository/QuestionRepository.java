package com.formcraft.repository;

import com.formcraft.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    List<Question> findByFormIdOrderByOrderIndexAsc(Long formId);
}
