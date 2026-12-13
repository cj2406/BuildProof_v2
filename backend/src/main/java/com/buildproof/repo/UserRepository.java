package com.buildproof.repo;

import com.buildproof.domain.AppUser;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, UUID> {
    Optional<AppUser> findByGoogleSub(String googleSub);
    List<AppUser> findAllByOrderByEmailAsc();
}
