package com.fullstack3.usercontrol.service;

import com.fullstack3.usercontrol.dto.LoginRequestDTO;
import com.fullstack3.usercontrol.dto.UsuarioRequestDTO;
import com.fullstack3.usercontrol.dto.UsuarioResponseDTO;
import com.fullstack3.usercontrol.exception.UsuarioAlreadyExistsException;
import com.fullstack3.usercontrol.exception.UsuarioNotFoundException;
import com.fullstack3.usercontrol.model.Usuario;
import com.fullstack3.usercontrol.model.UsuarioBorrado;
import com.fullstack3.usercontrol.repository.UsuarioBorradoRepository;
import com.fullstack3.usercontrol.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private UsuarioBorradoRepository usuarioBorradoRepository;

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    private Usuario usuarioEjemplo;
    private UsuarioRequestDTO requestEjemplo;

    @BeforeEach
    void setUp() {
        usuarioEjemplo = new Usuario(
                1L,
                1001,
                "Juan Perez",
                "juan@correo.com",
                "Password123!",
                "USUARIO",
                true,
                LocalDateTime.now(),
                LocalDateTime.now()
        );

        requestEjemplo = new UsuarioRequestDTO();
        requestEjemplo.setNombreUsuario("Juan Perez");
        requestEjemplo.setCorreoUsuario("juan@correo.com");
        requestEjemplo.setPasswordUsuario("Password123!");
        requestEjemplo.setRolUsuario("usuario");
        requestEjemplo.setFlagActivo(null);
    }

    @Test
    @DisplayName("getAllUsuarios debe retornar lista de UsuarioResponseDTO")
    void getAllUsuarios_retornaLista() {
        Usuario otroUsuario = new Usuario(
                2L, 1002, "Ana Gomez", "ana@correo.com",
                "Password123!", "ADMIN", true, LocalDateTime.now(), LocalDateTime.now()
        );
        when(usuarioRepository.findAll()).thenReturn(Arrays.asList(usuarioEjemplo, otroUsuario));

        List<UsuarioResponseDTO> resultado = usuarioService.getAllUsuarios();

        assertEquals(2, resultado.size());
        assertEquals("Juan Perez", resultado.get(0).getNombreUsuario());
        assertEquals("Ana Gomez", resultado.get(1).getNombreUsuario());
        verify(usuarioRepository, times(1)).findAll();
    }

    @Test
    @DisplayName("getUsuarioById debe retornar el DTO cuando el usuario existe")
    void getUsuarioById_cuandoExiste_retornaDTO() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioEjemplo));

        UsuarioResponseDTO resultado = usuarioService.getUsuarioById(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getIdUsuario());
        assertEquals(1001, resultado.getCodUsuario());
        assertEquals("juan@correo.com", resultado.getCorreoUsuario());
    }

    @Test
    @DisplayName("getUsuarioById debe lanzar UsuarioNotFoundException cuando no existe")
    void getUsuarioById_cuandoNoExiste_lanzaExcepcion() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UsuarioNotFoundException.class, () -> usuarioService.getUsuarioById(99L));
        verify(usuarioRepository, times(1)).findById(99L);
    }

    @Test
    @DisplayName("createUsuario debe guardar usuario con rol en mayúsculas y flagActivo por defecto en true")
    void createUsuario_cuandoCorreoNoExiste_guardaYRetornaDTO() {
        when(usuarioRepository.existsByCorreoUsuario("juan@correo.com")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario u = invocation.getArgument(0);
            u.setIdUsuario(1L);
            u.setCod_usuario(1001);
            u.setFecha_creacion(LocalDateTime.now());
            return u;
        });

        UsuarioResponseDTO resultado = usuarioService.createUsuario(requestEjemplo);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getIdUsuario());
        assertEquals("USUARIO", resultado.getRolUsuario());
        assertTrue(resultado.getFlagActivo());

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        assertEquals("USUARIO", captor.getValue().getRol_usuario());
        assertTrue(captor.getValue().getFlag_activo());
    }

    @Test
    @DisplayName("createUsuario debe lanzar UsuarioAlreadyExistsException si el correo ya está registrado")
    void createUsuario_cuandoCorreoExiste_lanzaExcepcion() {
        when(usuarioRepository.existsByCorreoUsuario("juan@correo.com")).thenReturn(true);

        assertThrows(UsuarioAlreadyExistsException.class, () -> usuarioService.createUsuario(requestEjemplo));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("updateUsuario debe actualizar los campos del usuario existente")
    void updateUsuario_cuandoExiste_actualizaYRetornaDTO() {
        UsuarioRequestDTO updateReq = new UsuarioRequestDTO();
        updateReq.setNombreUsuario("Juan Actualizado");
        updateReq.setCorreoUsuario("juan.nuevo@correo.com");
        updateReq.setPasswordUsuario("NewPass123!");
        updateReq.setRolUsuario("admin");
        updateReq.setFlagActivo(false);

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioEjemplo));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UsuarioResponseDTO resultado = usuarioService.updateUsuario(1L, updateReq);

        assertEquals("Juan Actualizado", resultado.getNombreUsuario());
        assertEquals("juan.nuevo@correo.com", resultado.getCorreoUsuario());
        assertEquals("ADMIN", resultado.getRolUsuario());
        assertFalse(resultado.getFlagActivo());
    }

    @Test
    @DisplayName("updateUsuario debe lanzar UsuarioNotFoundException cuando el ID no existe")
    void updateUsuario_cuandoNoExiste_lanzaExcepcion() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UsuarioNotFoundException.class, () -> usuarioService.updateUsuario(99L, requestEjemplo));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("deleteUsuario debe respaldar en UsuarioBorradoRepository y eliminar de UsuarioRepository")
    void deleteUsuario_cuandoExiste_respaldaYElimina() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioEjemplo));

        usuarioService.deleteUsuario(1L);

        ArgumentCaptor<UsuarioBorrado> borradoCaptor = ArgumentCaptor.forClass(UsuarioBorrado.class);
        verify(usuarioBorradoRepository, times(1)).save(borradoCaptor.capture());
        verify(usuarioRepository, times(1)).delete(usuarioEjemplo);

        UsuarioBorrado respaldado = borradoCaptor.getValue();
        assertEquals(1001, respaldado.getCod_usuario());
        assertEquals("juan@correo.com", respaldado.getCorreo_usuario());
        assertFalse(respaldado.getFlag_activo());
        assertNotNull(respaldado.getFecha_borrado());
    }

    @Test
    @DisplayName("deleteUsuario debe lanzar UsuarioNotFoundException cuando el ID no existe")
    void deleteUsuario_cuandoNoExiste_lanzaExcepcion() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UsuarioNotFoundException.class, () -> usuarioService.deleteUsuario(99L));
        verify(usuarioBorradoRepository, never()).save(any());
        verify(usuarioRepository, never()).delete(any());
    }

    @Test
    @DisplayName("authenticateUsuario debe retornar DTO cuando credenciales son válidas y usuario activo")
    void authenticateUsuario_credencialesValidasYActivo_retornaDTO() {
        LoginRequestDTO login = new LoginRequestDTO();
        login.setCorreoUsuario("juan@correo.com");
        login.setPasswordUsuario("Password123!");

        when(usuarioRepository.findByCorreoUsuario("juan@correo.com")).thenReturn(Optional.of(usuarioEjemplo));

        UsuarioResponseDTO resultado = usuarioService.authenticateUsuario(login);

        assertNotNull(resultado);
        assertEquals("juan@correo.com", resultado.getCorreoUsuario());
    }

    @Test
    @DisplayName("authenticateUsuario debe retornar null si la contraseña no coincide")
    void authenticateUsuario_passwordIncorrecta_retornaNull() {
        LoginRequestDTO login = new LoginRequestDTO();
        login.setCorreoUsuario("juan@correo.com");
        login.setPasswordUsuario("WrongPass123!");

        when(usuarioRepository.findByCorreoUsuario("juan@correo.com")).thenReturn(Optional.of(usuarioEjemplo));

        assertNull(usuarioService.authenticateUsuario(login));
    }

    @Test
    @DisplayName("authenticateUsuario debe retornar null si el usuario está inactivo")
    void authenticateUsuario_usuarioInactivo_retornaNull() {
        usuarioEjemplo.setFlag_activo(false);
        LoginRequestDTO login = new LoginRequestDTO();
        login.setCorreoUsuario("juan@correo.com");
        login.setPasswordUsuario("Password123!");

        when(usuarioRepository.findByCorreoUsuario("juan@correo.com")).thenReturn(Optional.of(usuarioEjemplo));

        assertNull(usuarioService.authenticateUsuario(login));
    }

    @Test
    @DisplayName("authenticateUsuario debe retornar null si el correo no existe")
    void authenticateUsuario_correoNoExiste_retornaNull() {
        LoginRequestDTO login = new LoginRequestDTO();
        login.setCorreoUsuario("noexiste@correo.com");
        login.setPasswordUsuario("Password123!");

        when(usuarioRepository.findByCorreoUsuario("noexiste@correo.com")).thenReturn(Optional.empty());

        assertNull(usuarioService.authenticateUsuario(login));
    }

    @Test
    @DisplayName("getUsuarioByCodUsuario debe retornar DTO cuando el código existe")
    void getUsuarioByCodUsuario_cuandoExiste_retornaDTO() {
        when(usuarioRepository.findByCodUsuario(1001)).thenReturn(Optional.of(usuarioEjemplo));

        UsuarioResponseDTO resultado = usuarioService.getUsuarioByCodUsuario(1001);

        assertNotNull(resultado);
        assertEquals(1001, resultado.getCodUsuario());
    }

    @Test
    @DisplayName("getUsuarioByCodUsuario debe lanzar RuntimeException cuando el código no existe")
    void getUsuarioByCodUsuario_cuandoNoExiste_lanzaExcepcion() {
        when(usuarioRepository.findByCodUsuario(9999)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> usuarioService.getUsuarioByCodUsuario(9999));
    }
}