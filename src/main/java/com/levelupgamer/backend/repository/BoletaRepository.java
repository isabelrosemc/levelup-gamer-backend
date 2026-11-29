
package com.levelupgamer.backend.repository;

import com.levelupgamer.backend.model.Boleta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BoletaRepository
        extends JpaRepository<Boleta, Long> {
    boolean existsByUsuario_Id(Long usuarioId);

    List<Boleta> findAllByOrderByFechaDesc();

    List<Boleta>
    findByUsuario_EmailIgnoreCaseOrderByFechaDesc(
            String correo
    );

}
