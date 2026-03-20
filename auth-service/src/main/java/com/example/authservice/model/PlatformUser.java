package com.example.authservice.model;

import java.util.List;

public record PlatformUser(String username, String password, List<String> roles) {
}
