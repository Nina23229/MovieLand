package com.movieland.service;

import com.movieland.model.Content;
import com.movieland.repository.ContentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ContentService {

    private final ContentRepository contentRepository;

    public ContentService(ContentRepository contentRepository) {
        this.contentRepository = contentRepository;
    }

    public List<Content> findAll(String search) {
        if (search == null || search.isBlank()) {
            return contentRepository.findAllByOrderByTitleAsc();
        }

        return contentRepository.findByTitleContainingIgnoreCaseOrderByTitleAsc(search.trim());
    }

    public Content findById(Long id) {
        return contentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Sadrzaj nije pronadjen."));
    }
}
