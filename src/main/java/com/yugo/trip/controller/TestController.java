package com.yugo.trip.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trips/test")
public class TestController {
    @GetMapping
    public String hello(HttpServletRequest req) {
        return "Hello: " + req.getAttribute("userId");
    }
}
