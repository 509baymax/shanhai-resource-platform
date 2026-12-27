package com.etoak.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping({"/register","/home","/home/**"})
    public String page(){ return "forward:/index.html"; }
}
