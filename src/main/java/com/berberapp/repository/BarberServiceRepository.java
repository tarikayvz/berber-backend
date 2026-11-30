
package com.berberapp.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.berberapp.entity.BarberService;

import jakarta.persistence.LockModeType;

public interface BarberServiceRepository
        extends JpaRepository<BarberService, Long> {

    List<BarberService> findByBarberShopId(
            Long shopId);

    List<BarberService> findByBarberShopIdAndActiveTrue(
            Long shopId);

    Optional<BarberService> findByIdAndBarberShopId(
            Long id,
            Long shopId);

    Optional<BarberService> findByIdAndBarberShopOwnerId(
            Long id,
            Long ownerId);

    // Hizmet kaydini kilitle

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM BarberService s
        WHERE s.id = :serviceId
        """)
    Optional<BarberService> findByIdForUpdate(
            @Param("serviceId") Long serviceId);

    // Sahiplik kontrolu ile hizmeti kilitle

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM BarberService s
        WHERE s.id = :serviceId
        AND s.barberShop.owner.id = :ownerId
        """)
    Optional<BarberService> findOwnedServiceForUpdate(
            @Param("serviceId") Long serviceId,
            @Param("ownerId") Long ownerId);
}
