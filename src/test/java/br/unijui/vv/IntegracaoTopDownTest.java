package br.unijui.vv;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import java.time.*;
import java.util.*;

class ValidadorStub implements Validador {

    boolean adulto = true;
    boolean horario = true;

    @Override
    public boolean ehAdulto(LocalDate d) {
        return adulto;
    }

    @Override
    public boolean estaNoHorarioClinica(LocalDateTime h) {
        return horario;
    }
}

class RepositorioEspia implements RepositorioConsultas {

    Consulta salva;
    Map<String, Consulta> mapa = new HashMap<>();

    @Override
    public void salvar(Consulta c) {
        this.salva = c;
        mapa.put(c.id(), c);
    }

    @Override
    public Optional<Consulta> buscarPorId(String id) {
        return Optional.ofNullable(mapa.get(id));
    }

    @Override
    public int contarPorPaciente(String idPaciente) {
        return (int) mapa.values().stream().filter(c -> c.paciente().id().equals(idPaciente)).count();
    }
}

public class IntegracaoTopDownTest {

    private RepositorioConsultasMemoria repositorio;

    @Test
    void deveAgendarConsulta_Servico() {
        ValidadorStub validador = new ValidadorStub();
        RepositorioEspia repo = new RepositorioEspia();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p = new Paciente("p1", "Alice", LocalDate.now().minusYears(25));
        LocalDateTime quando = LocalDateTime.of(2025, 9, 8, 9, 30);

        Consulta c = servico.agendar(p, quando, "Checkup");

        assertNotNull(repo.salva);
        assertEquals("p1-1", c.id());
        assertEquals("Alice", c.paciente().nome());
    }

    @Test
    void deveFalharSePacienteNaoForAdulto_Servico() {
        ValidadorStub validador = new ValidadorStub();
        validador.adulto = false;
        RepositorioEspia repo = new RepositorioEspia();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p = new Paciente("p1", "Alice", LocalDate.now().minusYears(16));
        LocalDateTime quando = LocalDateTime.of(2025, 9, 8, 10, 0);

        assertThrows(IllegalArgumentException.class, () -> servico.agendar(p, quando, "Exame"));
        assertNull(repo.salva);
    }

    @Test
    void deveFalharSeForaDoHorario_Servico() {
        ValidadorStub validador = new ValidadorStub();
        validador.horario = false;
        RepositorioEspia repo = new RepositorioEspia();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p = new Paciente("p3", "Carol", LocalDate.now().minusYears(30));
        LocalDateTime quando = LocalDateTime.of(2025, 9, 8, 23, 0);

        assertThrows(IllegalArgumentException.class, () -> servico.agendar(p, quando, "Emergência"));
        assertNull(repo.salva);
    }

    @Test
    void deveContarConsultasPorPaciente_Servico_Repo() {
        ValidadorStub validador = new ValidadorStub();
        RepositorioConsultas repo = new RepositorioConsultasMemoria();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p1 = new Paciente("p1", "Alice", LocalDate.now().minusYears(25));
        servico.agendar(p1, LocalDateTime.of(2025, 9, 8, 9, 0), "Consulta 1");
        servico.agendar(p1, LocalDateTime.of(2025, 9, 8, 10, 0), "Consulta 2");
        assertEquals(2, repo.contarPorPaciente("p1"));

        servico.agendar(p1, LocalDateTime.of(2025, 9, 8, 11, 0), "Consulta 3");
        Paciente p2 = new Paciente("p2", "Bob", LocalDate.now().minusYears(16));
        servico.agendar(p2, LocalDateTime.of(2025, 9, 9, 11, 0), "Consulta 1");
        assertEquals(3, repo.contarPorPaciente("p1"));
    }

    @Test
    void deveFalharSeForaDoHorario_Servico_Repo_Validador() {
        ValidadorSimples validador = new ValidadorSimples();
        RepositorioConsultas repo = new RepositorioConsultasMemoria();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p = new Paciente("p1", "Alice", LocalDate.now().minusYears(30));

        // segunda as 7h59 (antes da abertura)
        LocalDateTime antesDaAbertura = LocalDateTime.of(2025, 9, 8, 7, 59);
        assertThrows(
                IllegalArgumentException.class,
                () -> servico.agendar(p, antesDaAbertura, "Checkup")
        );
        assertTrue(repo.buscarPorId("p1-1").isEmpty());

        // segunda as 18h (depois do fechamento)
        LocalDateTime depoisDoFechamento = LocalDateTime.of(2025, 9, 8, 18, 0);
        assertThrows(
                IllegalArgumentException.class,
                () -> servico.agendar(p, depoisDoFechamento, "Consulta Tarde")
        );
        assertTrue(repo.buscarPorId("p1-2").isEmpty());

        // domingo as 10h
        LocalDateTime domingo = LocalDateTime.of(2025, 9, 7, 10, 0);
        assertThrows(
                IllegalArgumentException.class,
                () -> servico.agendar(p, domingo, "Consulta Domingo")
        );
        assertTrue(repo.buscarPorId("p1-3").isEmpty());
    }

}
