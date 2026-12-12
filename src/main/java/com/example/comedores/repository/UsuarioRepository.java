package com.example.comedores.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import com.example.comedores.dto.EstadoSesion;
import com.example.comedores.model.EstadoUsuario;
import com.example.comedores.model.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByUsuario(String usuario);

    boolean existsByUsuario(String usuario);

    boolean existsByCorreo(String correo);

    boolean existsByCorreoAndIdNot(String correo, Long id);

    // join fetch evita una consulta extra por cada fila al mostrar el nombre del comedor
    @Query("select u from Usuario u left join fetch u.comedor order by u.creadoEn desc")
    List<Usuario> listarTodos();

    long countByEstado(EstadoUsuario estado);

    // Consulta liviana para validar la sesion en cada peticion (no carga la entidad completa)
    @Query("select new com.example.comedores.dto.EstadoSesion(u.estado, u.rol, c.id) "
            + "from Usuario u left join u.comedor c where u.id = :id")
    Optional<EstadoSesion> estadoSesion(@Param("id") Long id);
}
