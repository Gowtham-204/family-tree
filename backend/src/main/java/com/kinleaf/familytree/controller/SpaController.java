package com.kinleaf.familytree.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    @GetMapping({
        "/",
        "/login",
        "/register",
        "/forgot-password",
        "/reset-password",
        "/dashboard",
        "/trees/{id}",
        "/invite/{token}",
        "/403",
        "/404",
        "/500"
    })
    public String forwardSpa() {
        return "forward:/index.html";
    }
}
