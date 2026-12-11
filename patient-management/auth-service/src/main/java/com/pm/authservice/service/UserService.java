package com.pm.authservice.service;

import com.pm.authservice.model.User;
import com.pm.authservice.repository.UserRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class UserService {

  private final UserRepository userRepository;

  public UserService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }
  
  // Thin wrapper around the repository; empty Optional when no user has this email.
  public Optional<User> findByEmail(String email) {
    return userRepository.findByEmail(email);
  }
}
