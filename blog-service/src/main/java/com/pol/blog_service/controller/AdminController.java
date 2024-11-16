package com.pol.blog_service.controller;

import com.pol.blog_service.dto.blog.BlogRequestDTO;
import com.pol.blog_service.dto.blog.BlogResponseDTO;
import com.pol.blog_service.dto.tags.TagRequestDTO;
import com.pol.blog_service.dto.tags.TagResponseDTO;
import com.pol.blog_service.service.blog.BlogService;
import com.pol.blog_service.service.tags.TagsService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final BlogService blogService;
    private final TagsService tagsService;

    public AdminController(BlogService blogService, TagsService tagsService) {
        this.blogService = blogService;
        this.tagsService = tagsService;
    }

    @PostMapping("/blogs")
    public ResponseEntity<BlogResponseDTO> createBlog(@RequestBody @Valid BlogRequestDTO blogRequestDTO){
        return ResponseEntity.ok(blogService.createBlog(blogRequestDTO));
    }

    @PutMapping("/blogs/{id}")
    public ResponseEntity<BlogResponseDTO> updateBlogById(@PathVariable UUID id, @RequestBody @Valid BlogRequestDTO blogRequestDTO){
        return ResponseEntity.ok(blogService.updateBlog(blogRequestDTO,id));
    }

    @DeleteMapping("/blogs/{id}")
    public void deleteBlogById(@PathVariable UUID id){
        blogService.deleteBlogById(id);
    }


    @PostMapping("/tags")
    public ResponseEntity<TagResponseDTO> createTag(@RequestBody @Valid TagRequestDTO tagRequestDTO){
        System.out.println(tagRequestDTO);
        return ResponseEntity.ok(tagsService.createTag(tagRequestDTO));
    }

    @DeleteMapping("/tags/{id}")
    public void deleteTagById(@PathVariable UUID id){
        tagsService.deleteTagById(id);
    }
}
