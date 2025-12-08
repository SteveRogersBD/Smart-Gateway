package com.example.CommentService.controller;

import com.example.CommentService.dto.CommentRequest;
import com.example.CommentService.dto.CommentResponse;
import com.example.CommentService.responses.ApiResponse;
import com.example.CommentService.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
public class CommentController {
    
    private final CommentService commentService;
    
    @PostMapping
    public ResponseEntity<ApiResponse<CommentResponse>> createComment(@RequestBody CommentRequest request) {
        CommentResponse response = commentService.createComment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.onSuccess("Comment created successfully", response));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CommentResponse>> getCommentById(@PathVariable Long id) {
        CommentResponse response = commentService.getCommentById(id);
        return ResponseEntity.ok(ApiResponse.onSuccess("Comment retrieved successfully", response));
    }
    
    @GetMapping
    public ResponseEntity<ApiResponse<List<CommentResponse>>> getAllComments() {
        List<CommentResponse> responses = commentService.getAllComments();
        return ResponseEntity.ok(ApiResponse.onSuccess("Comments retrieved successfully", responses));
    }
    
    @GetMapping("/post/{postId}")
    public ResponseEntity<ApiResponse<List<CommentResponse>>> getCommentsByPostId(@PathVariable Long postId) {
        List<CommentResponse> responses = commentService.getCommentsByPostId(postId);
        return ResponseEntity.ok(ApiResponse.onSuccess("Post comments retrieved successfully", responses));
    }
    
    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<List<CommentResponse>>> getCommentsByUserId(@PathVariable Long userId) {
        List<CommentResponse> responses = commentService.getCommentsByUserId(userId);
        return ResponseEntity.ok(ApiResponse.onSuccess("User comments retrieved successfully", responses));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CommentResponse>> updateComment(@PathVariable Long id, @RequestBody CommentRequest request) {
        CommentResponse response = commentService.updateComment(id, request);
        return ResponseEntity.ok(ApiResponse.onSuccess("Comment updated successfully", response));
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteComment(@PathVariable Long id) {
        commentService.deleteComment(id);
        return ResponseEntity.ok(ApiResponse.onSuccess("Comment deleted successfully", null));
    }
}
