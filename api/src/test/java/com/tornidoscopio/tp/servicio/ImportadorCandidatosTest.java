package com.tornidoscopio.tp.servicio;

import com.tornidoscopio.tp.dao.ICandidatoDAO;
import com.tornidoscopio.tp.dominio.Candidato;
import com.tornidoscopio.tp.dominio.Genero;
import com.tornidoscopio.tp.dominio.TipoDocumento;
import com.tornidoscopio.tp.dto.ResultadoImportacionDTO;
import com.tornidoscopio.tp.excepciones.ReglaNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImportadorCandidatosTest {

    private static final String CABECERA =
            "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha de nacimiento;Género;Nacionalidad;Email;Escolaridad;Eliminado";

    @Mock
    private ICandidatoDAO candidatoDAO;

    @InjectMocks
    private ImportadorCandidatos importadorCandidatos;

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("CU06 - Importa CSV UTF-8 con altas, actualizaciones, bajas lógicas e inexistentes")
    void importarCandidatos_mixto_retornaContadoresCorrectos() throws IOException {
        Path csv = tempDir.resolve("candidatos.csv");
        String contenido = "\uFEFF" + CABECERA + "\n"
                + "2001;PÉREZ;CARLOS;40111222;DNI;1995-04-10;H;ARGENTINA;carlos@test.com;UNIVERSITARIO;False\n"
                + "1001;GÓMEZ;JUAN CARLOS;38100101;DNI;1994-03-15;H;ARGENTINA;juan.nuevo@test.com;POSGRADO;False\n"
                + "1002;RODRÍGUEZ;MARÍA;39200202;DNI;1996-07-22;M;ARGENTINA;maria@test.com;UNIVERSITARIO;True\n"
                + "9999;INEXISTENTE;ANA;30000000;LE;1990-01-01;M;ARGENTINA;ana@test.com;SECUNDARIO;True\n"
                + "\n";
        Files.writeString(csv, contenido, StandardCharsets.UTF_8);

        Candidato existenteActualizar = Candidato.builder()
                .nroCandidato(1001L)
                .apellido("GÓMEZ")
                .nombre("JUAN")
                .eliminado(false)
                .build();
        Candidato existenteEliminar = Candidato.builder()
                .nroCandidato(1002L)
                .apellido("RODRÍGUEZ")
                .nombre("MARÍA")
                .eliminado(false)
                .build();

        when(candidatoDAO.buscarPorNroCandidato(2001L)).thenReturn(null);
        when(candidatoDAO.buscarPorNroCandidato(1001L)).thenReturn(existenteActualizar);
        when(candidatoDAO.buscarPorNroCandidato(1002L)).thenReturn(existenteEliminar);
        when(candidatoDAO.buscarPorNroCandidato(9999L)).thenReturn(null);

        ResultadoImportacionDTO resultado = importadorCandidatos.importarCandidatos(csv.toFile());

        assertEquals(1, resultado.getCandidatosCreados());
        assertEquals(1, resultado.getCandidatosActualizados());
        assertEquals(1, resultado.getCandidatosEliminados());

        ArgumentCaptor<Candidato> creadoCaptor = ArgumentCaptor.forClass(Candidato.class);
        verify(candidatoDAO).crear(creadoCaptor.capture());
        Candidato creado = creadoCaptor.getValue();
        assertEquals(2001L, creado.getNroCandidato());
        assertEquals("PÉREZ", creado.getApellido());
        assertEquals(TipoDocumento.DNI, creado.getTipoDocumento());
        assertEquals(LocalDate.of(1995, 4, 10), creado.getFechaNacimiento());
        assertEquals(Genero.H, creado.getGenero());
        assertFalse(creado.getEliminado());

        verify(candidatoDAO).modificar(existenteActualizar);
        assertEquals("JUAN CARLOS", existenteActualizar.getNombre());
        assertEquals("juan.nuevo@test.com", existenteActualizar.getEmail());

        verify(candidatoDAO).eliminar(1002L);
        verify(candidatoDAO, never()).eliminar(9999L);
    }

    @Test
    @DisplayName("CU06 - CSV solo con cabecera retorna contadores en cero")
    void importarCandidatos_soloCabecera_retornaCero() throws IOException {
        Path csv = tempDir.resolve("vacio_datos.csv");
        Files.writeString(csv, CABECERA + "\n", StandardCharsets.UTF_8);

        ResultadoImportacionDTO resultado = importadorCandidatos.importarCandidatos(csv.toFile());

        assertEquals(0, resultado.getCandidatosCreados());
        assertEquals(0, resultado.getCandidatosActualizados());
        assertEquals(0, resultado.getCandidatosEliminados());
        verifyNoInteractions(candidatoDAO);
    }

    @Test
    @DisplayName("CU06 - Archivo nulo, inexistente o con formato inválido lanza ReglaNegocioException")
    void importarCandidatos_erroresValidacion() throws IOException {
        assertThrows(ReglaNegocioException.class, () -> importadorCandidatos.importarCandidatos(null));
        assertThrows(ReglaNegocioException.class,
                () -> importadorCandidatos.importarCandidatos(new File(tempDir.toFile(), "no_existe.csv")));

        Path columnasInvalidas = tempDir.resolve("malas_columnas.csv");
        Files.writeString(columnasInvalidas, CABECERA + "\n2001;PÉREZ;CARLOS\n", StandardCharsets.UTF_8);
        assertThrows(ReglaNegocioException.class,
                () -> importadorCandidatos.importarCandidatos(columnasInvalidas.toFile()));

        Path fechaInvalida = tempDir.resolve("fecha_mala.csv");
        Files.writeString(fechaInvalida,
                CABECERA + "\n2001;PÉREZ;CARLOS;40111222;DNI;10/04/1995;H;ARGENTINA;carlos@test.com;UNI;False\n",
                StandardCharsets.UTF_8);
        assertThrows(ReglaNegocioException.class,
                () -> importadorCandidatos.importarCandidatos(fechaInvalida.toFile()));

        Path eliminadoInvalido = tempDir.resolve("eliminado_malo.csv");
        Files.writeString(eliminadoInvalido,
                CABECERA + "\n2001;PÉREZ;CARLOS;40111222;DNI;1995-04-10;H;ARGENTINA;carlos@test.com;UNI;NO\n",
                StandardCharsets.UTF_8);
        assertThrows(ReglaNegocioException.class,
                () -> importadorCandidatos.importarCandidatos(eliminadoInvalido.toFile()));
    }
}
