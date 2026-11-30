package com.berberapp.controller;

import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.repository.*;
import com.berberapp.exception.ResourceNotFoundException;

@RestController
@RequestMapping("/api/customer/shops/{shopId}")
@Transactional(readOnly = true)
public class CustomerShopCatalogController {
    private final BarberShopRepository shops;
    private final BarberServiceRepository services;
    private final EmployeeRepository employees;
    public CustomerShopCatalogController(BarberShopRepository shops, BarberServiceRepository services, EmployeeRepository employees) {
        this.shops = shops; this.services = services; this.employees = employees;
    }
    public record ServiceItem(Long id, String name, String description, java.math.BigDecimal price, Integer durationMinutes) {}
    public record EmployeeItem(Long id, String name, String specialization, String description) {}
    private void check(Long id) {
        if (!shops.existsById(id)) throw new ResourceNotFoundException("SHOP_NOT_FOUND", "Isletme bulunamadi");
    }
    @GetMapping("/services")
    public List<ServiceItem> services(@PathVariable("shopId") Long shopId) {
        check(shopId);
        return services.findByBarberShopIdAndActiveTrue(shopId).stream().map(s -> new ServiceItem(s.getId(), s.getName(), s.getDescription(), s.getPrice(), s.getDurationMinutes())).toList();
    }
    @GetMapping("/employees")
    public List<EmployeeItem> employees(@PathVariable("shopId") Long shopId) {
        check(shopId);
        return employees.findByBarberShopIdAndActiveTrue(shopId).stream().map(e -> new EmployeeItem(e.getId(), e.getName(), e.getSpecialization(), e.getDescription())).toList();
    }
}
