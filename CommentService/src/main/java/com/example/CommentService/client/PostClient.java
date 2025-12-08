package com.example.CommentService.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "post-service", url = "${post.service.url:http://localhost:8083}")
public interface PostClient {
    
    @GetMapping("/posts/{id}")
    Object getPostById(@PathVariable("id") Long id);
}
