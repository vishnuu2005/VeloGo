package com.velogo.repository;

import com.velogo.domain.TrustedContact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TrustedContactRepository extends JpaRepository<TrustedContact, String> {

    List<TrustedContact> findByUserId(String userId);

    List<TrustedContact> findByUserIdOrderByIsPrimaryDescNameAsc(String userId);

    Optional<TrustedContact> findByIdAndUserId(String id, String userId);

    long countByUserId(String userId);

    boolean existsByUserIdAndPhone(String userId, String phone);
}
