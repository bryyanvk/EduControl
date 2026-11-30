
package com.tcc.back_end.Repository;

import com.tcc.back_end.Model.Aluno;
import com.tcc.back_end.Model.Enum.OrigemRegistro;
import com.tcc.back_end.Model.Enum.StatusPresenca;
import com.tcc.back_end.Model.Enum.TipoMarcacao;
import com.tcc.back_end.Model.RegistroPresença;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registros de presença na tabela "presenca" (PostgreSQL).
 * Regra do banco: um registro por aluno e dia (uk_presenca_aluno_data).
 */
@Repository
public class PresencaRepository {

    private static final String SELECT_BASE = """
            SELECT p.id, p.data, p.horario, p.status, p.tipo, p.origem,
                   p.aluno_id, a.nome AS aluno_nome,
                   a.matricula AS aluno_matricula, a.excluido AS aluno_excluido
            FROM presenca p
            INNER JOIN aluno a ON a.id = p.aluno_id
            """;

    private final JdbcTemplate jdbc;
    private final AlunoRepository alunoRepository;

    public PresencaRepository(JdbcTemplate jdbc, AlunoRepository alunoRepository) {
        this.jdbc = jdbc;
        this.alunoRepository = alunoRepository;
    }

    // Grava o registro e devolve nele o id gerado pelo banco.
    public String RegistrarPresenca(RegistroPresença registro) {

        List<Integer> ids = jdbc.query(
                """
                INSERT INTO presenca (data, horario, status, tipo, origem, aluno_id)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (aluno_id, data) DO NOTHING
                RETURNING id
                """,
                (rs, i) -> rs.getInt("id"),
                Date.valueOf(registro.getData()),
                registro.getHorario() != null ? Time.valueOf(registro.getHorario()) : null,
                registro.getStatus().name(),
                registro.getTipo().name(),
                registro.getOrigem().name(),
                registro.getAluno().getId()
        );

        if (ids.isEmpty()) {
            return "Presença já registrada para este aluno nesta data.";
        }

        registro.setId(ids.get(0));

        return "Registro salvo com sucesso!!";
    }

    // Atualiza status, horário, tipo e origem de um registro já existente
    // (usado na presença manual, que antes só alterava o objeto em memória).
    public void atualizar(RegistroPresença registro) {

        jdbc.update(
                """
                UPDATE presenca
                SET horario = ?, status = ?, tipo = ?, origem = ?
                WHERE id = ?
                """,
                registro.getHorario() != null ? Time.valueOf(registro.getHorario()) : null,
                registro.getStatus().name(),
                registro.getTipo().name(),
                registro.getOrigem().name(),
                registro.getId()
        );
    }

    // Registros dos alunos ativos. Os de alunos excluídos continuam guardados
    // (histórico), mas não aparecem na presença, nos indicadores nem nos alertas.
    public List<RegistroPresença> getListaRegistro() {
        return listar(" WHERE a.excluido = FALSE ORDER BY p.data, p.id", true);
    }

    // Histórico completo, inclusive de alunos excluídos.
    public List<RegistroPresença> getHistoricoCompleto() {
        return listar(" ORDER BY p.data, p.id", true);
    }

    public RegistroPresença buscarPorAlunoEData(Integer alunoId, LocalDate data) {

        List<RegistroPresença> resultado = jdbc.query(
                SELECT_BASE + " WHERE p.aluno_id = ? AND p.data = ?",
                (rs, i) -> mapear(rs, null),
                alunoId,
                Date.valueOf(data)
        );

        if (resultado.isEmpty()) {
            return null;
        }

        RegistroPresença registro = resultado.get(0);

        // Troca o aluno "leve" pelo completo, quando ele ainda está ativo.
        Aluno completo = alunoRepository.buscarAlunoPorId(alunoId);

        if (completo != null) {
            registro.setAluno(completo);
        }

        return registro;
    }

    private List<RegistroPresença> listar(String complemento, boolean comAlunosCompletos) {

        // Uma única consulta de alunos ativos, reaproveitada em todos os registros.
        Map<Integer, Aluno> ativos = new HashMap<>();

        if (comAlunosCompletos) {
            for (Aluno aluno : alunoRepository.getListaDeAlunos()) {
                ativos.put(aluno.getId(), aluno);
            }
        }

        return jdbc.query(
                SELECT_BASE + complemento,
                (rs, i) -> mapear(rs, ativos)
        );
    }

    private RegistroPresença mapear(java.sql.ResultSet rs, Map<Integer, Aluno> ativos)
            throws java.sql.SQLException {

        int alunoId = rs.getInt("aluno_id");

        Aluno aluno = ativos != null ? ativos.get(alunoId) : null;

        if (aluno == null) {
            // Aluno excluído (ou busca simples): só os dados básicos.
            aluno = new Aluno();
            aluno.setId(alunoId);
            aluno.setNome(rs.getString("aluno_nome"));
            aluno.setMatricula(rs.getString("aluno_matricula"));
            aluno.setExcluido(rs.getBoolean("aluno_excluido"));
        }

        Time horario = rs.getTime("horario");

        return new RegistroPresença(
                rs.getInt("id"),
                rs.getDate("data").toLocalDate(),
                horario != null ? horario.toLocalTime() : null,
                StatusPresenca.valueOf(rs.getString("status")),
                TipoMarcacao.valueOf(rs.getString("tipo")),
                OrigemRegistro.valueOf(rs.getString("origem")),
                aluno
        );
    }
}
