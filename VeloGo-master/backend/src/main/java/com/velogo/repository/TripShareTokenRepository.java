package com.velogo.repository;

import com.velogo.domain.TripShareToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TripShareTokenRepository extends JpaRepository<TripShareToken, String> {

    Optional<TripShareToken> findByToken(String token);
}

