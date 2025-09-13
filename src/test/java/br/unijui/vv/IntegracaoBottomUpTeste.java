package br.unijui.vv;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import java.time.*;

public class IntegracaoBottomUpTeste {

    @Test
    void deveValidarClusterIndependente() {
        ValidadorSimples v = new ValidadorSimples();
        RepositorioConsultasMemoria r = new RepositorioConsultasMemoria();

        assertTrue(v.ehAdulto(LocalDate.now().minusYears(30)));
        assertFalse(v.estaNoHorarioClinica(LocalDateTime.of(2025, 9, 7, 12, 0)));
        assertEquals(0, r.contarPorPaciente("x"));
    }

    @Test
    void deveMontarServicoDepoisClusterValidado() {
        ValidadorSimples v = new ValidadorSimples();
        RepositorioConsultasMemoria r = new RepositorioConsultasMemoria();
        ServicoPaciente servico = new ServicoPaciente(v, r);

        Paciente p = new Paciente("p3", "Carol", LocalDate.now().minusYears(40));
        LocalDateTime quando = LocalDateTime.of(2025, 9, 8, 15, 0);

        Consulta c = servico.agendar(p, quando, "Consulta");

        assertEquals(1, r.contarPorPaciente("p3"));
        assertTrue(r.buscarPorId(c.id()).isPresent());
    }

    @Test
    void deveValidarRegrasDeHorarioComComponentesReais() {
        ValidadorSimples validador = new ValidadorSimples();
        RepositorioConsultasMemoria repo = new RepositorioConsultasMemoria();

        LocalDateTime segundaFeira = LocalDateTime.of(2025, 9, 8, 10, 0);
        LocalDateTime sabado = LocalDateTime.of(2025, 9, 13, 10, 0);
        LocalDateTime domingo = LocalDateTime.of(2025, 9, 14, 10, 0);
        LocalDateTime segundaFeiraForaDasHoras = LocalDateTime.of(2025, 9, 8, 18, 30);

        assertTrue(validador.estaNoHorarioClinica(segundaFeira));
        assertFalse(validador.estaNoHorarioClinica(sabado));
        assertFalse(validador.estaNoHorarioClinica(domingo));
        assertFalse(validador.estaNoHorarioClinica(segundaFeiraForaDasHoras));

        ServicoPaciente servico = new ServicoPaciente(validador, repo);
        Paciente paciente = new Paciente("p5", "Eduardo", LocalDate.now().minusYears(35));

        Consulta consultaValida = servico.agendar(paciente, segundaFeira, "Consulta válida");
        assertNotNull(consultaValida);
        assertEquals(1, repo.contarPorPaciente("p5"));

        assertThrows(IllegalArgumentException.class, () -> servico.agendar(paciente, sabado, "Tentativa sábado"));

        assertEquals(1, repo.contarPorPaciente("p5"));
    }

    @Test
    void deveGerenciarMultiplasConsultasComPersistenciaReal() {
        ValidadorSimples validador = new ValidadorSimples();
        RepositorioConsultasMemoria repo = new RepositorioConsultasMemoria();

        var idPac1 = "pac1";
        var idPac2 = "pac2";
        
        assertEquals(0, repo.contarPorPaciente(idPac1));
        assertEquals(0, repo.contarPorPaciente(idPac2));
        assertTrue(repo.buscarPorId("inexistente").isEmpty());

        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente paciente1 = new Paciente(idPac1, "Fernanda", LocalDate.now().minusYears(25));
        Paciente paciente2 = new Paciente(idPac2, "Gabriel", LocalDate.now().minusYears(45));

        LocalDateTime terca9 = LocalDateTime.of(2025, 9, 9, 9, 0);
        LocalDateTime terca1430 = LocalDateTime.of(2025, 9, 9, 14, 30);
        LocalDateTime quarta11 = LocalDateTime.of(2025, 9, 10, 11, 0);
        LocalDateTime quarta16 = LocalDateTime.of(2025, 9, 10, 16, 0);

        Consulta c1 = servico.agendar(paciente1, terca9, "Primeira consulta P1");
        Consulta c2 = servico.agendar(paciente2, terca1430, "Primeira consulta P2");
        Consulta c3 = servico.agendar(paciente1, quarta11, "Segunda consulta P1");
        Consulta c4 = servico.agendar(paciente2, quarta16, "Segunda consulta P2");

        assertEquals(2, repo.contarPorPaciente(idPac1));
        assertEquals(2, repo.contarPorPaciente(idPac2));

        assertTrue(repo.buscarPorId(c1.id()).isPresent());
        assertTrue(repo.buscarPorId(c2.id()).isPresent());
        assertTrue(repo.buscarPorId(c3.id()).isPresent());
        assertTrue(repo.buscarPorId(c4.id()).isPresent());

        assertEquals("pac1-1", c1.id());
        assertEquals("pac2-1", c2.id());
        assertEquals("pac1-2", c3.id());
        assertEquals("pac2-2", c4.id());

        Consulta recuperada = repo.buscarPorId("pac1-2").get();
        assertEquals("Gabriel", c2.paciente().nome());
        assertEquals("Segunda consulta P1", recuperada.motivo());
        assertEquals(quarta11, recuperada.dataHora());
    }
}
