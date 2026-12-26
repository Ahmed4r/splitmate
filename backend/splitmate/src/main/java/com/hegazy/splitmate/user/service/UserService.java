package com.hegazy.splitmate.user.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import com.hegazy.splitmate.user.entity.User;
import com.hegazy.splitmate.user.repo.UserRepo;

import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserRepo userRepo;

    public UserService(UserRepo userRepo) {
        this.userRepo = userRepo;
    }

    @Transactional
    public User createUser(String name, String email, String passwordHash) {
        if (userRepo.existsByEmail(email)) {
            throw new RuntimeException("Email already exists");
        }
        User user = new User(name, email, passwordHash);
        return userRepo.save(user);
    }

    public void deleteUser(String email) {
        User user = userRepo.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));
        if (user != null) {
            userRepo.delete(user);
        }
    }

    @Transactional
    public User updateUser(UUID id, String newName) {

        User user = userRepo.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        user.setName(newName.strip());

        return user;
    }

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepo.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));
    }

    public List<User> getAllUsers() {
        return userRepo.findAll();
    }

    public User login(String email, String password) {
        User user = userRepo.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));
        if (!user.getPasswordHash().equals(password)) {
            throw new RuntimeException("Invalid password");
        }
        return user;
    }

}
