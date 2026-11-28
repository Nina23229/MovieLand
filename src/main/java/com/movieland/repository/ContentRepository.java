package com.movieland.repository;

import com.movieland.model.Content;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContentRepository extends JpaRepository<Content, Long> {

    List<Content> findByTitleContainingIgnoreCaseOrderByTitleAsc(String title);

    List<Content> findAllByOrderByTitleAsc();
}
