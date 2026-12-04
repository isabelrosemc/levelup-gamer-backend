package com.levelupgamer.backend.repository;

import com.levelupgamer.backend.model.RefreshToken;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    @Modifying
    @Query("""
        DELETE FROM RefreshToken t
        WHERE t.usuario.id = :usuarioId
        """)
    int eliminarPorUsuarioId(
            @Param("usuarioId") Long usuarioId
    );


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findByTokenHash(String tokenHash);
}
