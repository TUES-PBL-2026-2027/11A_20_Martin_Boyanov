package com.stratlab.app.repository;

import com.stratlab.app.entity.UserEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    /** Без значение от главни и малки букви. Ползва индекса {@code uq_users_email_lower}. */
    @Query("select u from UserEntity u where lower(u.email) = lower(:email)")
    Optional<UserEntity> findByEmail(String email);
}
