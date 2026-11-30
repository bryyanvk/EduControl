
package com.tcc.back_end.Repository;

import com.tcc.back_end.Model.Aluno;
import com.tcc.back_end.Model.Turma;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class TurmaRepository {

    private final JdbcTemplate jdbc;

    public TurmaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Turma> getListaDeTurma() {

        String sql = """
                SELECT id, nome, curso, turno
                FROM turma
                ORDER BY id
                """;

        List<Turma> turmas = jdbc.query(sql, (rs, rowNum) -> {

            Turma turma = new Turma();

            turma.setId(rs.getInt("id"));
            turma.setNome(rs.getString("nome"));
            turma.setCurso(rs.getString("curso"));
            turma.setTurno(rs.getString("turno"));

            return turma;
        });

        turmas.forEach(this::carregarAlunos);

        return turmas;
    }

    public String CadastrarTurma(Turma turma) {

        String sql = """
                INSERT INTO turma (nome, curso, turno)
                VALUES (?, ?, ?)
                RETURNING id
                """;

        Integer id = jdbc.queryForObject(
                sql,
                Integer.class,
                turma.getNome(),
                turma.getCurso(),
                turma.getTurno()
        );

        // O restante do sistema usa o id logo após o cadastro (notificações etc.).
        turma.setId(id);

        return "Turma cadastrada com sucesso!";
    }

    public Turma BuscarTurma(Integer id) {

        String sql = """
                SELECT id, nome, curso, turno
                FROM turma
                WHERE id = ?
                """;

        List<Turma> resultado = jdbc.query(sql, (rs, rowNum) -> {

            Turma turma = new Turma();

            turma.setId(rs.getInt("id"));
            turma.setNome(rs.getString("nome"));
            turma.setCurso(rs.getString("curso"));
            turma.setTurno(rs.getString("turno"));

            return turma;

        }, id);

        if (resultado.isEmpty()) {
            return null;
        }

        Turma turma = resultado.get(0);
        carregarAlunos(turma);

        return turma;
    }

    // A contagem de alunos da turma (TurmaMapper) vem de turma.getAlunos().
    // Carrega só id e nome dos alunos ativos, sem depender do AlunoRepository.
    private void carregarAlunos(Turma turma) {

        List<Aluno> alunos = jdbc.query(
                "SELECT id, nome FROM aluno WHERE turma_id = ? AND excluido = false ORDER BY id",
                (rs, rowNum) -> {
                    Aluno aluno = new Aluno();
                    aluno.setId(rs.getInt("id"));
                    aluno.setNome(rs.getString("nome"));
                    return aluno;
                },
                turma.getId()
        );

        turma.setAlunos(new java.util.ArrayList<>(alunos));
    }

    public String updateTurma(Integer id, Turma turmaUpdate) {

        String sql = """
                UPDATE turma
                SET nome = ?, curso = ?, turno = ?
                WHERE id = ?
                """;

        int linhas = jdbc.update(
                sql,
                turmaUpdate.getNome(),
                turmaUpdate.getCurso(),
                turmaUpdate.getTurno(),
                id
        );

        if (linhas == 0) {
            return "Turma não encontrada.";
        }

        return "Dados da turma atualizados!";
    }

    public String deleteTurma(Integer id) {

        String sql = "DELETE FROM turma WHERE id = ?";

        int linhas;

        try {
            linhas = jdbc.update(sql, id);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // FK com aluno (RESTRICT): turma ainda tem alunos vinculados.
            return "Não é possível deletar uma turma que possui alunos vinculados!";
        }

        if (linhas == 0) {
            return "Turma não encontrada";
        }

        return "Turma deletada com sucesso!";
    }
}
