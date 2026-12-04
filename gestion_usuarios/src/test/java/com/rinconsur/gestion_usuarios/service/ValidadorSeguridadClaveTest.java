package com.rinconsur.gestion_usuarios.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Test Unitario de ValidadorSeguridadClave")
public class ValidadorSeguridadClaveTest {

    private ValidadorSeguridadClave validador;

    @BeforeEach
    void setUp() {
        validador = new ValidadorSeguridadClave();
    }

    @Test
    @DisplayName("Clave nula o corta es rechazada")
    void claveCorta_retornaError() {
        assertEquals("La contraseña debe tener al menos 8 caracteres.", validador.validar5Requisitos("Ab1!"));
        assertEquals("La contraseña debe tener al menos 8 caracteres.", validador.validar5Requisitos(null));
    }

    @Test
    @DisplayName("Sin mayúscula es rechazada")
    void sinMayuscula_retornaError() {
        assertEquals("Debe incluir al menos una letra mayúscula (A-Z).", validador.validar5Requisitos("clave123!"));
    }

    @Test
    @DisplayName("Sin minúscula es rechazada")
    void sinMinuscula_retornaError() {
        assertEquals("Debe incluir al menos una letra minúscula (a-z).", validador.validar5Requisitos("CLAVE123!"));
    }

    @Test
    @DisplayName("Sin número es rechazada")
    void sinNumero_retornaError() {
        assertEquals("Debe incluir al menos un número (0-9).", validador.validar5Requisitos("Clavecita!"));
    }

    @Test
    @DisplayName("Sin carácter especial es rechazada")
    void sinEspecial_retornaError() {
        assertEquals("Debe incluir al menos un carácter especial (!@#$%&*).", validador.validar5Requisitos("Clave1234"));
    }

    @Test
    @DisplayName("Clave que cumple los 5 requisitos no retorna error")
    void claveValida_retornaNull() {
        assertNull(validador.validar5Requisitos("Clave123!"));
    }

    @Test
    @DisplayName("La clave temporal generada cumple los requisitos")
    void claveTemporal_cumpleRequisitos() {
        String clave = validador.generarClaveTemporalSegura();

        assertEquals(9, clave.length());
        assertNull(validador.validar5Requisitos(clave));
    }
}
