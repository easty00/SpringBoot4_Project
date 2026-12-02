
package com.inspirecamp7.myspringbootproject4.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDateTime;

@Controller
public class UserController {
    @GetMapping("/thymeleaf")
    public String leaf(Model model) {
        model.addAttribute("name", "스프링");
        model.addAttribute("today", LocalDateTime.now());
        return "leaf";
    }
}