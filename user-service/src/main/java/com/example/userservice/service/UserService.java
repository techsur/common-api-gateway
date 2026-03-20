package com.example.userservice.service;

import com.example.userservice.exception.NotFoundException;
import com.example.userservice.model.CreateUserRequest;
import com.example.userservice.model.User;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final Map<Long, User> users = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(100);

    @PostConstruct
    void loadSeedData() {
        users.put(1L, new User(1L, "Alex Carter", "alex.carter@example.com"));
        users.put(2L, new User(2L, "Sam Rivera", "sam.rivera@example.com"));
    }

    public List<User> findAll() {
        return users.values().stream()
                .sorted(Comparator.comparing(User::id))
                .toList();
    }

    public User findById(Long id) {
        User user = users.get(id);
        if (user == null) {
            throw new NotFoundException("User with id %d was not found.".formatted(id));
        }
        return user;
    }

    public User create(CreateUserRequest request) {
        long id = idSequence.incrementAndGet();
        User user = new User(id, request.name(), request.email());
        users.put(id, user);
        return user;
    }
}
