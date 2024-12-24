package com.pol.blog_service.service.blog;

import com.pol.blog_service.dto.blog.BlogPageResponseDTO;
import com.pol.blog_service.dto.blog.BlogRequestDTO;
import com.pol.blog_service.dto.blog.BlogResponseDTO;
import com.pol.blog_service.dto.blog.BlogSummaryDTO;
import com.pol.blog_service.entity.Blog;
import com.pol.blog_service.entity.BlogStatus;
import com.pol.blog_service.entity.Tags;
import com.pol.blog_service.exception.customExceptions.EntityNotFound;
import com.pol.blog_service.exception.customExceptions.UnauthorizedActionException;
import com.pol.blog_service.mapper.BlogMapper;
import com.pol.blog_service.repository.BlogRepository;
import com.pol.blog_service.repository.TagsRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;


@Service
public class BlogServiceImpl implements BlogService{

    private final BlogRepository blogRepository;
    private final TagsRepository tagsRepository;

    public BlogServiceImpl(BlogRepository blogRepository, TagsRepository tagsRepository) {
        this.blogRepository = blogRepository;
        this.tagsRepository = tagsRepository;
    }

    @Override
    public BlogResponseDTO createBlog(BlogRequestDTO blogRequestDTO,String userId, String username){
        Blog blog = BlogMapper.toEntity(blogRequestDTO);
        blog.setTags(new HashSet<>(tagsRepository.findAllById(blogRequestDTO.getTagIds())));
        blog.setPublishedAt(LocalDateTime.now());
        blog.setAuthor(username);
        blog.setAuthorId(UUID.fromString(userId));
        return BlogMapper.toResponseDTO(blogRepository.save(blog));
    }

    @Override
    public BlogResponseDTO updateBlog(BlogRequestDTO blogRequestDTO, UUID id, String userId) {
        // Fetch the blog by ID
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new EntityNotFound("Blog not found with id: " + id));

        // Ensure the user is authorized to update this blog
        if (!UUID.fromString(userId).equals(blog.getAuthorId())) {
            throw new UnauthorizedActionException("You are not authorized to update this blog.");
        }

        // Update the blog's properties
        blog.setTitle(blogRequestDTO.getTitle());
        blog.setContent(blogRequestDTO.getContent());
        blog.setStatus(blogRequestDTO.getStatus());

        // Disassociate the old tags before associating new ones
        blog.getTags().forEach(tag -> tag.getBlogs().remove(blog)); // Remove this blog from each tag
        blog.setTags(new HashSet<>(tagsRepository.findAllById(blogRequestDTO.getTagIds())));

        // If the blog's status is published, set the publish date
        if (blogRequestDTO.getStatus() == BlogStatus.PUBLISHED) {
            blog.setPublishedAt(LocalDateTime.now());
        }

        // Save and return the updated blog
        return BlogMapper.toResponseDTO(blogRepository.save(blog));
    }



    @Override
    public BlogResponseDTO getBlogById(UUID id){
        Blog blog = blogRepository.findById(id).orElseThrow(()->new EntityNotFound("Blog not found with id: "+id));
        System.out.println(blog);
        return BlogMapper.toResponseDTO(blog);
    }

    @Override
    public void deleteBlogById(UUID id,String userId){
        Blog blog = blogRepository.findById(id).orElseThrow(()->new EntityNotFound("Blog not found with id : "+id));
        if(!UUID.fromString(userId).equals(blog.getAuthorId())){
            throw new UnauthorizedActionException("You are not authorized to delete this blog.");
        }
        blogRepository.deleteById(id);
    }

    @Override
    public BlogPageResponseDTO getAllBlogs(int page, int size, String sortBy, String order, BlogStatus status) {
        String[] sortFields = sortBy.split(",");
        Sort sort = Sort.by(order.equalsIgnoreCase("asc")?Sort.Order.asc(sortFields[0]):Sort.Order.desc(sortFields[0]));
        for(int i=1;i<sortFields.length;i++){
            sort= Sort.by(order.equalsIgnoreCase("asc")?Sort.Order.asc(sortFields[i]):Sort.Order.desc(sortFields[i]));
        }
        Pageable pageable = PageRequest.of(page,size,sort);
        Page<BlogSummaryDTO> blogs;
        if (status != null) {
            blogs = blogRepository.findBlogsByStatus(status, pageable);
        } else {
            blogs = blogRepository.findBlogsByStatus(null, pageable);
        }
        return BlogPageResponseDTO.builder()
                .blogs(blogs.getContent())
                .currentPage(blogs.getNumber())
                .totalPages(blogs.getTotalPages())
                .totalElements(blogs.getTotalElements())
                .pageSize(blogs.getSize())
                .hasNext(blogs.hasNext())
                .hasPrevious(blogs.hasPrevious())
                .build();
    }

    @Override
    public BlogPageResponseDTO searchBlogsByKeyword(String keyword, int page, int size, String sortBy, String order) {
        String[] sortFields = sortBy.split(",");
        Sort sort = Sort.by(order.equalsIgnoreCase("asc")?Sort.Order.asc(sortFields[0]):Sort.Order.desc(sortFields[0]));
        for(int i=1;i<sortFields.length;i++){
            sort= Sort.by(order.equalsIgnoreCase("asc")?Sort.Order.asc(sortFields[i]):Sort.Order.desc(sortFields[i]));
        }
        Pageable pageable = PageRequest.of(page,size,sort);
        Page<BlogSummaryDTO> blogSummaryDTOs = blogRepository.searchByKeyword(keyword,pageable);
        return BlogPageResponseDTO.builder()
                .blogs(blogSummaryDTOs.getContent())
                .currentPage(blogSummaryDTOs.getNumber())
                .totalPages(blogSummaryDTOs.getTotalPages())
                .totalElements(blogSummaryDTOs.getTotalElements())
                .pageSize(blogSummaryDTOs.getSize())
                .hasNext(blogSummaryDTOs.hasNext())
                .hasPrevious(blogSummaryDTOs.hasPrevious())
                .build();
    }


}
