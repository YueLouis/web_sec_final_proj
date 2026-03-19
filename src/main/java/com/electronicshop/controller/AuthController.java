package com.electronicshop.controller;

import com.electronicshop.entity.User;
import com.electronicshop.service.CartService;
import com.electronicshop.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpSession;

@Controller
public class AuthController {

    private final UserService userService;
    private final CartService cartService;

    public AuthController(UserService userService, CartService cartService) {
        this.userService = userService;
        this.cartService = cartService;
    }

    @GetMapping("/login")
    public String loginPage(Model model, HttpSession session) {
        model.addAttribute("cartCount", cartService.itemCount(session));
        model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username,
                        @RequestParam String password,
                        HttpSession session,
                        Model model) {
        return userService.login(username, password)
                .map(user -> {
                    session.setAttribute("LOGIN_USER", user);
                    return "redirect:/";
                })
                .orElseGet(() -> {
                    model.addAttribute("error", "Sai ten dang nhap hoac mat khau");
                    model.addAttribute("cartCount", cartService.itemCount(session));
                    model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
                    return "login";
                });
    }

    @GetMapping("/register")
    public String registerPage(Model model, HttpSession session) {
        model.addAttribute("cartCount", cartService.itemCount(session));
        model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           Model model,
                           HttpSession session) {
        if (userService.usernameExists(username)) {
            model.addAttribute("error", "Username da ton tai");
            model.addAttribute("cartCount", cartService.itemCount(session));
            model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
            return "register";
        }

        User created = userService.register(username, password);
        session.setAttribute("LOGIN_USER", created);
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}
