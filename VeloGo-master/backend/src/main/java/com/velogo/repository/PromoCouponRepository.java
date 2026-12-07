package com.velogo.repository;

import com.velogo.domain.PromoCoupon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PromoCouponRepository extends JpaRepository<PromoCoupon, String> {

    Optional<PromoCoupon> findByCodeIgnoreCase(String code);
}

