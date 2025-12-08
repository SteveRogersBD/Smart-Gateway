package com.example.User.controllers;

import com.example.User.entities.*;
import com.example.User.response.ApiResponse;
import com.example.User.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/user")
public class UserController {
    
    @Autowired
    private UserService userService;
    
    @PostMapping
    public ApiResponse<User> createUser(@RequestBody User user) {
        return ApiResponse.onSuccess("Created successfully!!!",
                userService.createUser(user));
    }

    @GetMapping
    public ApiResponse<List<User>> getAllUsers() {
        return ApiResponse.onSuccess("Users retrieved successfully",
                userService.getAllUsers());
    }

    @GetMapping("/{id}")
    public ApiResponse<User> getUserById(@PathVariable Long id) {
        return ApiResponse.onSuccess("User retrieved successfully",
                userService.getUserById(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<User> updateUser(@PathVariable Long id, @RequestBody User user) {
        return ApiResponse.onSuccess("User updated successfully",
                userService.updateUser(id, user));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ApiResponse.onSuccess("User deleted successfully", null);
    }


    @PostMapping("/register")
    public ApiResponse<User> registerUser(@RequestBody RegisterRequest registerRequest)
    {
        
        return ApiResponse.onSuccess("Registration Successful",
                userService.register(registerRequest));
    }

    @GetMapping("/verify")
    public ApiResponse<User> verifyUser(@RequestParam String email,
                                           @RequestParam String password)
    {
        User user = userService.verifyUser(email,password);
        return ApiResponse.onSuccess("Verification Successful", user);
    }


    @GetMapping("/username/{username}")
    public ApiResponse<User> findByUsername(@PathVariable String username) {
        return ApiResponse.onSuccess("User found successfully",
                userService.findByUsername(username));
    }

}
