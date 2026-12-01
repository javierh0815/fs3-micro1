package com.fullstack3.usercontrol.controller;

import com.fullstack3.usercontrol.dto.LoginRequestDTO;
import com.fullstack3.usercontrol.dto.UsuarioRequestDTO;
import com.fullstack3.usercontrol.dto.UsuarioResponseDTO;
import com.fullstack3.usercontrol.exception.GlobalExceptionHandler;
import com.fullstack3.usercontrol.exception.UsuarioAlreadyExistsException;
import com.fullstack3.usercontrol.exception.UsuarioNotFoundException;
import com.fullstack3.usercontrol.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UsuarioController.class)
@Import(GlobalExceptionHandler.class)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @Autowired
    private ObjectMapper objectMapper;

    private UsuarioResponseDTO responseEjemplo;
    private UsuarioRequestDTO requestValido;

    @BeforeEach
    void setUp() {
        responseEjemplo = new UsuarioResponseDTO(
                1L,
                1001,
                "Juan Perez",
                "juan@correo.com",
                "USUARIO",
                true,
                LocalDateTime.now()
        );

        requestValido = new UsuarioRequestDTO();
        requestValido.setNombreUsuario("Juan Perez");
        requestValido.setCorreoUsuario("juan@correo.com");
        requestValido.setPasswordUsuario("Password123!");
        requestValido.setRolUsuario("USUARIO");
        requestValido.setFlagActivo(true);
    }

    @Test
    @DisplayName("GET /usuarios debe retornar 200 OK y la lista de usuarios")
    void getAllUsuarios_retorna200() throws Exception {
        UsuarioResponseDTO otro = new UsuarioResponseDTO(
                2L, 1002, "Ana Gomez", "ana@correo.com", "ADMIN", true, LocalDateTime.now()
        );
        when(usuarioService.getAllUsuarios()).thenReturn(Arrays.asList(responseEjemplo, otro));

        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(2))
                .andExpect(jsonPath("$[0].nombreUsuario").value("Juan Perez"))
                .andExpect(jsonPath("$[1].correoUsuario").value("ana@correo.com"));
    }

    @Test
    @DisplayName("GET /usuarios/{id} debe retornar 200 OK cuando el usuario existe")
    void getUsuarioById_cuandoExiste_retorna200() throws Exception {
        when(usuarioService.getUsuarioById(1L)).thenReturn(responseEjemplo);

        mockMvc.perform(get("/usuarios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(1L))
                .andExpect(jsonPath("$.codUsuario").value(1001))
                .andExpect(jsonPath("$.correoUsuario").value("juan@correo.com"));
    }

    @Test
    @DisplayName("GET /usuarios/{id} debe retornar 400 Bad Request cuando lanza UsuarioNotFoundException")
    void getUsuarioById_cuandoNoExiste_retorna400() throws Exception {
        when(usuarioService.getUsuarioById(99L)).thenThrow(new UsuarioNotFoundException(99L));

        mockMvc.perform(get("/usuarios/99"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error en la solicitud del Usuario"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    @DisplayName("POST /usuarios debe retornar 201 Created cuando los datos son válidos")
    void createUsuario_datosValidos_retorna201() throws Exception {
        when(usuarioService.createUsuario(any(UsuarioRequestDTO.class))).thenReturn(responseEjemplo);

        mockMvc.perform(post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idUsuario").value(1L))
                .andExpect(jsonPath("$.correoUsuario").value("juan@correo.com"));
    }

    @Test
    @DisplayName("POST /usuarios debe retornar 400 Bad Request cuando fallan las validaciones @Valid")
    void createUsuario_datosInvalidos_retorna400Validacion() throws Exception {
        UsuarioRequestDTO requestInvalido = new UsuarioRequestDTO();
        requestInvalido.setNombreUsuario("Jo"); // Menos de 3 caracteres
        requestInvalido.setCorreoUsuario("correo-invalido");
        requestInvalido.setPasswordUsuario("123"); // No cumple patrón ni largo
        requestInvalido.setRolUsuario("");

        mockMvc.perform(post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestInvalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validación fallida: Verifique los datos del Usuario"))
                .andExpect(jsonPath("$.errors.nombreUsuario").exists())
                .andExpect(jsonPath("$.errors.correoUsuario").exists())
                .andExpect(jsonPath("$.errors.passwordUsuario").exists())
                .andExpect(jsonPath("$.errors.rolUsuario").exists());
    }

    @Test
    @DisplayName("POST /usuarios debe retornar 400 Bad Request cuando el correo ya existe")
    void createUsuario_correoDuplicado_retorna400() throws Exception {
        when(usuarioService.createUsuario(any(UsuarioRequestDTO.class)))
                .thenThrow(new UsuarioAlreadyExistsException("juan@correo.com"));

        mockMvc.perform(post("/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Error en la solicitud del Usuario"));
    }

    @Test
    @DisplayName("PUT /usuarios/{id} debe retornar 200 OK cuando actualiza correctamente")
    void updateUsuario_datosValidos_retorna200() throws Exception {
        when(usuarioService.updateUsuario(eq(1L), any(UsuarioRequestDTO.class))).thenReturn(responseEjemplo);

        mockMvc.perform(put("/usuarios/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreUsuario").value("Juan Perez"));
    }

    @Test
    @DisplayName("DELETE /usuarios/{id} debe retornar 204 No Content cuando elimina correctamente")
    void deleteUsuario_cuandoExiste_retorna204() throws Exception {
        doNothing().when(usuarioService).deleteUsuario(1L);

        mockMvc.perform(delete("/usuarios/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("DELETE /usuarios/{id} debe retornar 400 Bad Request cuando el usuario no existe")
    void deleteUsuario_cuandoNoExiste_retorna400() throws Exception {
        doThrow(new UsuarioNotFoundException(99L)).when(usuarioService).deleteUsuario(99L);

        mockMvc.perform(delete("/usuarios/99"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /usuarios/login debe retornar 200 OK con mensaje y usuario cuando credenciales son válidas")
    void loginUsuario_credencialesValidas_retorna200() throws Exception {
        LoginRequestDTO login = new LoginRequestDTO();
        login.setCorreoUsuario("juan@correo.com");
        login.setPasswordUsuario("Password123!");

        when(usuarioService.authenticateUsuario(any(LoginRequestDTO.class))).thenReturn(responseEjemplo);

        mockMvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Login exitoso"))
                .andExpect(jsonPath("$.usuario.correoUsuario").value("juan@correo.com"));
    }

    @Test
    @DisplayName("POST /usuarios/login debe retornar 401 Unauthorized cuando credenciales son inválidas")
    void loginUsuario_credencialesInvalidas_retorna401() throws Exception {
        LoginRequestDTO login = new LoginRequestDTO();
        login.setCorreoUsuario("juan@correo.com");
        login.setPasswordUsuario("ClaveIncorrecta1!");

        when(usuarioService.authenticateUsuario(any(LoginRequestDTO.class))).thenReturn(null);

        mockMvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Credenciales inválidas"));
    }

    @Test
    @DisplayName("GET /usuarios/codigo/{codUsuario} debe retornar 200 OK cuando el código existe")
    void getUsuarioByCodUsuario_cuandoExiste_retorna200() throws Exception {
        when(usuarioService.getUsuarioByCodUsuario(1001)).thenReturn(responseEjemplo);

        mockMvc.perform(get("/usuarios/codigo/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codUsuario").value(1001));
    }
}