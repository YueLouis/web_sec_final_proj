package com.electronicshop.controller;

import com.electronicshop.entity.User;
import com.electronicshop.service.CartService;
import com.electronicshop.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpSession;

@Controller
public class HomeController {

    private final ProductService productService;
    private final CartService cartService;

    public HomeController(ProductService productService, CartService cartService) {
        this.productService = productService;
        this.cartService = cartService;
    }

    @GetMapping({"/", "/products"})
    public String home(@RequestParam(value = "keyword", required = false) String keyword,
                       Model model,
                       HttpSession session) {
        model.addAttribute("products", productService.searchByName(keyword));
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        addSessionModel(model, session);
        return "index";
    }

    private void addSessionModel(Model model, HttpSession session) {
        User currentUser = (User) session.getAttribute("LOGIN_USER");
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("cartCount", cartService.itemCount(session));
    }
}
