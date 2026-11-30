
package com.berberapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.berberapp.entity.BarberShop;

public interface BarberShopRepository
        extends JpaRepository<BarberShop, Long> {

    List<BarberShop> findByOwnerId(Long ownerId);

    Optional<BarberShop> findByIdAndOwnerId(
            Long id, Long ownerId);
}
