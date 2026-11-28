package com.movieland.controller;

import com.movieland.model.Content;
import com.movieland.service.ContentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class ContentController {

    private final ContentService contentService;

    public ContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/")
    public String home(@RequestParam(required = false) String search, Model model) {
        List<Content> contents = contentService.findAll(search);
        model.addAttribute("contents", contents);
        model.addAttribute("search", search);
        return "index";
    }

    @GetMapping("/content/{id}")
    public String details(@PathVariable Long id, Model model) {
        Content content = contentService.findById(id);
        model.addAttribute("content", content);
        return "content-details";
    }
}
