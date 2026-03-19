package com.electronicshop.controller;

import com.electronicshop.entity.Order;
import com.electronicshop.entity.OrderItem;
import com.electronicshop.entity.Product;
import com.electronicshop.entity.Upload;
import com.electronicshop.entity.User;
import com.electronicshop.repository.UploadRepository;
import com.electronicshop.service.OrderService;
import com.electronicshop.service.ProductService;
import com.electronicshop.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
public class AdminController {

    private final UserService userService;
    private final ProductService productService;
    private final OrderService orderService;
    private final UploadRepository uploadRepository;

    @Value("${file.upload-dir:uploads}")
    private String uploadDir;

    public AdminController(UserService userService,
                           ProductService productService,
                           OrderService orderService,
                           UploadRepository uploadRepository) {
        this.userService = userService;
        this.productService = productService;
        this.orderService = orderService;
        this.uploadRepository = uploadRepository;
    }

    @GetMapping("/admin")
    public String adminRoot() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model, HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        Map<String, Object> data = orderService.dashboardData();
        model.addAttribute("totalUsers", userService.countUsers());
        model.addAttribute("totalOrders", orderService.countOrders());
        model.addAttribute("totalProducts", productService.countProducts());
        model.addAttribute("totalRevenue", orderService.totalRevenue());
        model.addAttribute("chartLabels", data.get("chartLabels"));
        model.addAttribute("chartValues", data.get("chartValues"));
        model.addAttribute("topProducts", data.get("topProducts"));
        model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
        return "admin/dashboard";
    }

    @GetMapping("/admin/users")
    public String users(@RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "") String keyword,
                        Model model,
                        HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        Pageable pageable = PageRequest.of(page, 8);
        Page<User> users = userService.getUsers(keyword, pageable);
        model.addAttribute("users", users);
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
        return "admin/users";
    }

    @PostMapping("/admin/users/save")
    public String saveUser(@RequestParam(required = false) Long id,
                           @RequestParam String username,
                           @RequestParam String password,
                           @RequestParam String role,
                           HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        User user = id == null ? new User() : userService.findById(id).orElse(new User());
        user.setUsername(username);
        user.setPassword(password);
        user.setRole(role);
        userService.save(user);
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/delete/{id}")
    public String deleteUser(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        userService.delete(id);
        return "redirect:/admin/users";
    }

    @GetMapping("/admin/products")
    public String products(Model model, HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        model.addAttribute("products", productService.findAll());
        model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
        return "admin/products";
    }

    @PostMapping("/admin/products/save")
    public String saveProduct(@RequestParam(required = false) Long id,
                              @RequestParam String name,
                              @RequestParam String description,
                              @RequestParam BigDecimal price,
                              @RequestParam(required = false) MultipartFile imageFile,
                              HttpSession session) throws IOException {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        Product product = id == null ? new Product() : productService.findById(id).orElse(new Product());
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);

        User currentUser = (User) session.getAttribute("LOGIN_USER");
        if (imageFile != null && !imageFile.isEmpty()) {
            String filename = UUID.randomUUID() + "_" + imageFile.getOriginalFilename();
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);
            Path filePath = uploadPath.resolve(filename);
            Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            product.setImage(filename);

            Upload upload = new Upload();
            upload.setFilename(filename);
            upload.setPath(filePath.toString());
            upload.setUploadedBy(currentUser.getId());
            uploadRepository.save(upload);
        }

        productService.save(product);
        return "redirect:/admin/products";
    }

    @PostMapping("/admin/products/delete/{id}")
    public String deleteProduct(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        productService.delete(id);
        return "redirect:/admin/products";
    }

    @GetMapping("/admin/orders")
    public String orders(Model model, HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        model.addAttribute("orders", orderService.allOrders());
        model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
        return "admin/orders";
    }

    @GetMapping("/admin/orders/{id}")
    public String orderDetail(@PathVariable Long id, Model model, HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        Order order = orderService.getById(id).orElse(null);
        if (order == null) {
            return "redirect:/admin/orders";
        }

        List<OrderItem> items = orderService.getItemsByOrderId(id);
        Map<Long, Product> productMap = orderService.getProductMap(items);
        model.addAttribute("order", order);
        model.addAttribute("items", items);
        model.addAttribute("productMap", productMap);
        model.addAttribute("currentUser", session.getAttribute("LOGIN_USER"));
        return "admin/order-detail";
    }

    @PostMapping("/admin/orders/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam String status,
                               HttpSession session) {
        if (!isAdmin(session)) {
            return "redirect:/login";
        }

        orderService.getById(id).ifPresent(order -> {
            order.setStatus(status);
            orderService.save(order);
        });
        return "redirect:/admin/orders/" + id;
    }

    private boolean isAdmin(HttpSession session) {
        User user = (User) session.getAttribute("LOGIN_USER");
        return user != null && "ADMIN".equalsIgnoreCase(user.getRole());
    }
}
