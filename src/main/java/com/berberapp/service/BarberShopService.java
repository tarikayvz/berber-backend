
package com.berberapp.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.dto.BarberShopResponse;

import com.berberapp.repository.BarberShopRepository;

@Service
@Transactional(readOnly = true)
public class BarberShopService {

    private final BarberShopRepository
        barberShopRepository;

    public BarberShopService(
            BarberShopRepository barberShopRepository) {

        this.barberShopRepository = barberShopRepository;
    }

    // ==========================================
    // TUM ISLETMELERI GETIR
    // ==========================================

    public List<BarberShopResponse> getAllBarberShops() {

        return barberShopRepository.findAll()
            .stream()
            .map(BarberShopResponse::new)
            .toList();
    }
}
