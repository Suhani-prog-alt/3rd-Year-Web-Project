package com.exam.fullstackexam.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("appName", "Fullstack Exam App");
        model.addAttribute("status", "Ready");
        return "index";
    }
}
