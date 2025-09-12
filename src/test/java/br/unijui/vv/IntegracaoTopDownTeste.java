package br.unijui.vv;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.*;
import java.time.*;
import java.util.*;

class ValidadorStub implements Validador {
    boolean adulto = true;
    boolean horario = true;
    @Override public boolean ehAdulto(LocalDate d){ return adulto; }
    @Override public boolean estaNoHorarioClinica(LocalDateTime h){ return horario; }
}
class RepositorioEspia implements RepositorioConsultas {
    Consulta salva;
    Map<String, Consulta> mapa = new HashMap<>();
    @Override public void salvar(Consulta c){ this.salva = c; mapa.put(c.id(), c); }
    @Override public Optional<Consulta> buscarPorId(String id){ return Optional.ofNullable(mapa.get(id)); }
    @Override public int contarPorPaciente(String idPaciente){ return (int) mapa.values().stream().filter(c->c.paciente().id().equals(idPaciente)).count(); }
}

public class IntegracaoTopDownTeste {
    @Test
    void deveAgendarConsultaComStubs() {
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
    void deveFalharSePacienteNaoForAdulto() {
        ValidadorStub validador = new ValidadorStub();
        validador.adulto = false;
        RepositorioEspia repo = new RepositorioEspia();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p = new Paciente("p2", "Bob", LocalDate.now().minusYears(16));
        LocalDateTime quando = LocalDateTime.of(2025, 9, 8, 10, 0);

        assertThrows(IllegalArgumentException.class, () -> servico.agendar(p, quando, "Exame"));
        assertNull(repo.salva);
    }
        @Test
    void deveFalharSeForaDoHorarioClinica() {
        ValidadorStub validador = new ValidadorStub();
        validador.horario = false;
        RepositorioEspia repo = new RepositorioEspia();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p = new Paciente("p3", "Zezinho", LocalDate.now().minusYears(30));
        LocalDateTime quando = LocalDateTime.of(2025, 9, 8, 23, 0);

        assertThrows(IllegalArgumentException.class, () -> servico.agendar(p, quando, "Consulta Noturna"));
        assertNull(repo.salva);
    }

    @Test
    void devePermitirAgendarMaisDeUmaConsultaParaMesmoPaciente() {
        ValidadorStub validador = new ValidadorStub();
        RepositorioEspia repo = new RepositorioEspia();
        ServicoPaciente servico = new ServicoPaciente(validador, repo);

        Paciente p = new Paciente("p4", "Zeze", LocalDate.now().minusYears(40));
        LocalDateTime quando1 = LocalDateTime.of(2025, 9, 9, 10, 0);
        LocalDateTime quando2 = LocalDateTime.of(2025, 9, 10, 11, 0);

        Consulta c1 = servico.agendar(p, quando1, "Checkup");
        Consulta c2 = servico.agendar(p, quando2, "Retorno");

        assertEquals("p4-1", c1.id());
        assertEquals("p4-2", c2.id());
        assertEquals(2, repo.contarPorPaciente("p4"));
    }

}
