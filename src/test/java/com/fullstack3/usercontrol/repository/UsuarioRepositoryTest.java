package com.fullstack3.usercontrol.repository;

import com.fullstack3.usercontrol.model.Usuario;
import com.fullstack3.usercontrol.model.UsuarioBorrado;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:repodb;MODE=Oracle;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private UsuarioBorradoRepository usuarioBorradoRepository;

    @Autowired
    private EntityManager entityManager;

    private Usuario usuarioBase;

    @BeforeEach
    void setUp() {

        entityManager.createNativeQuery("CREATE SEQUENCE IF NOT EXISTS seq_cod_usuario START WITH 1000 INCREMENT BY 1").executeUpdate();
        entityManager.createNativeQuery("ALTER TABLE usuarios ALTER COLUMN cod_usuario SET DEFAULT NEXT VALUE FOR seq_cod_usuario").executeUpdate();

        usuarioRepository.deleteAll();
        usuarioBorradoRepository.deleteAll();

        usuarioBase = new Usuario();
        usuarioBase.setNombre_usuario("Carlos Ruiz");
        usuarioBase.setCorreoUsuario("carlos@correo.com");
        usuarioBase.setPassword_usuario("Password123!");
        usuarioBase.setRol_usuario(null); 
        usuarioBase.setFlag_activo(null); 
    }

    @Test
    @DisplayName("save debe persistir usuario y aplicar valores por defecto de @PrePersist y cod_usuario")
    void save_aplicaPrePersist() {
        Usuario guardado = usuarioRepository.saveAndFlush(usuarioBase);

        assertNotNull(guardado.getIdUsuario());
        assertNotNull(guardado.getCod_usuario());
        assertEquals("USUARIO", guardado.getRol_usuario());
        assertTrue(guardado.getFlag_activo());
        assertNotNull(guardado.getFecha_creacion());
        assertNotNull(guardado.getFecha_modificacion());
    }

    @Test
    @DisplayName("existsByCorreoUsuario debe retornar true si el correo existe y false si no")
    void existsByCorreoUsuario_validaExistencia() {
        usuarioRepository.saveAndFlush(usuarioBase);

        assertTrue(usuarioRepository.existsByCorreoUsuario("carlos@correo.com"));
        assertFalse(usuarioRepository.existsByCorreoUsuario("otro@correo.com"));
    }

    @Test
    @DisplayName("findByCorreoUsuario debe encontrar el usuario por su correo")
    void findByCorreoUsuario_retornaUsuario() {
        usuarioRepository.saveAndFlush(usuarioBase);

        Optional<Usuario> encontrado = usuarioRepository.findByCorreoUsuario("carlos@correo.com");

        assertTrue(encontrado.isPresent());
        assertEquals("Carlos Ruiz", encontrado.get().getNombre_usuario());
    }

    @Test
    @DisplayName("findByCodUsuario debe encontrar el usuario por cod_usuario generado")
    void findByCodUsuario_retornaUsuario() {
        Usuario guardado = usuarioRepository.saveAndFlush(usuarioBase);
        Integer codGenerado = guardado.getCod_usuario();
        entityManager.clear();

        Optional<Usuario> encontrado = usuarioRepository.findByCodUsuario(codGenerado);

        assertTrue(encontrado.isPresent());
        assertEquals("carlos@correo.com", encontrado.get().getCorreoUsuario());
    }

    @Test
    @DisplayName("UsuarioBorradoRepository debe guardar y recuperar registros de auditoría")
    void usuarioBorrado_guardaCorrectamente() {
        UsuarioBorrado borrado = new UsuarioBorrado();
        borrado.setCod_usuario(5001);
        borrado.setNombre_usuario("Carlos Ruiz");
        borrado.setCorreo_usuario("carlos@correo.com");
        borrado.setPassword_usuario("Password123!");
        borrado.setRol_usuario("USUARIO");
        borrado.setFlag_activo(false);
        borrado.setFecha_borrado(LocalDateTime.now());

        UsuarioBorrado guardado = usuarioBorradoRepository.saveAndFlush(borrado);

        assertNotNull(guardado.getId_usuario());
        assertEquals(1, usuarioBorradoRepository.count());
        assertEquals("carlos@correo.com", usuarioBorradoRepository.findAll().get(0).getCorreo_usuario());
    }
}