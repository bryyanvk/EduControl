
package com.tcc.back_end.Repository;

import com.tcc.back_end.Model.Sala;
import com.tcc.back_end.Model.Enum.StatusSala;
import com.tcc.back_end.Model.Turma;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class SalaRepository {

    private final JdbcTemplate jdbc;
    private final TurmaRepository turmaRepository;

    public SalaRepository(
            JdbcTemplate jdbc,
            TurmaRepository turmaRepository
    ) {
        this.jdbc = jdbc;
        this.turmaRepository = turmaRepository;
    }


    public String CadrastarSala(Sala sala) {

        String sql = """
            INSERT INTO sala (numero, capacidade, andar, status)
            VALUES (?, ?, ?, ?)
            """;

        jdbc.update(
                sql,
                sala.getNumero(),
                sala.getCapacidade(),
                sala.getAndar(),
                sala.getStatus() != null ? sala.getStatus().name() : null
        );

        String sqlVincularTurma = """
            UPDATE turma
            SET sala_numero = ?
            WHERE id = ?
            """;

        for (Turma turma : sala.getTurmas()) {

            jdbc.update(
                    sqlVincularTurma,
                    sala.getNumero(),
                    turma.getId()
            );
        }

        return "Sala cadastrada";
    }


    public List<Sala> getListaDeSala() {

        String sql = """
                SELECT numero, capacidade, andar, status
                FROM sala
                ORDER BY numero
                """;

        List<Sala> salas = jdbc.query(sql, (rs, rowNum) -> {

            Sala sala = new Sala();

            sala.setNumero(rs.getInt("numero"));
            sala.setCapacidade(rs.getInt("capacidade"));
            sala.setAndar(rs.getString("andar"));

            String status = rs.getString("status");

            if (status != null) {
                sala.setStatus(StatusSala.valueOf(status));
            }

            return sala;
        });

        for (Sala sala : salas) {
            sala.setTurmas(buscarTurmasDaSala(sala.getNumero()));
        }

        return salas;
    }

    public Sala BuscarSala(Integer numero) {

        String sql = """
                SELECT numero, capacidade, andar, status
                FROM sala
                WHERE numero = ?
                """;

        List<Sala> resultado = jdbc.query(sql, (rs, rowNum) -> {

            Sala sala = new Sala();

            sala.setNumero(rs.getInt("numero"));
            sala.setCapacidade(rs.getInt("capacidade"));
            sala.setAndar(rs.getString("andar"));

            String status = rs.getString("status");

            if (status != null) {
                sala.setStatus(StatusSala.valueOf(status));
            }

            return sala;

        }, numero);

        if (resultado.isEmpty()) {
            return null;
        }

        Sala sala = resultado.get(0);

        sala.setTurmas(buscarTurmasDaSala(numero));

        return sala;
    }

    private List<Turma> buscarTurmasDaSala(Integer numeroSala) {

        String sql = """
                SELECT id
                FROM turma
                WHERE sala_numero = ?
                ORDER BY id
                """;

        List<Integer> ids = jdbc.query(
                sql,
                (rs, rowNum) -> rs.getInt("id"),
                numeroSala
        );

        return ids.stream()
                .map(turmaRepository::BuscarTurma)
                .filter(turma -> turma != null)
                .toList();
    }


    public String updateSala(Integer numero, Sala salaUpdate) {

        String sql = """
            UPDATE sala
            SET capacidade = ?, andar = ?, status = ?
            WHERE numero = ?
            """;

        int linhas = jdbc.update(
                sql,
                salaUpdate.getCapacidade(),
                salaUpdate.getAndar(),
                salaUpdate.getStatus() != null ? salaUpdate.getStatus().name() : null,
                numero
        );

        if (linhas == 0) {
            return "Sala não encontrada.";
        }

        // Remove os vínculos anteriores dessa sala.
        String sqlRemoverVinculos = """
            UPDATE turma
            SET sala_numero = NULL
            WHERE sala_numero = ?
            """;

        jdbc.update(sqlRemoverVinculos, numero);

        // Registra os novos vínculos.
        String sqlVincularTurma = """
            UPDATE turma
            SET sala_numero = ?
            WHERE id = ?
            """;

        for (Turma turma : salaUpdate.getTurmas()) {

            jdbc.update(
                    sqlVincularTurma,
                    numero,
                    turma.getId()
            );
        }

        return "Sala atualizada com sucesso!";
    }



    public String deleteSala(Integer numero) {

        // Verifica se existem turmas vinculadas à sala.
        String sqlVerificar = """
            SELECT COUNT(*)
            FROM turma
            WHERE sala_numero = ?
            """;

        Integer quantidade = jdbc.queryForObject(
                sqlVerificar,
                Integer.class,
                numero
        );

        if (quantidade != null && quantidade > 0) {
            return "Não é possível deletar uma sala que possui turmas vinculadas!";
        }

        String sql = "DELETE FROM sala WHERE numero = ?";

        int linhas = jdbc.update(sql, numero);

        if (linhas == 0) {
            return "Sala não encontrada.";
        }

        return "Sala deletada com sucesso!";
    }

}
