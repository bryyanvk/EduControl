
package com.tcc.back_end.Repository;

import com.tcc.back_end.Model.Aluno;
import com.tcc.back_end.Model.CartãoRFID;
import com.tcc.back_end.Model.Turma;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class AlunoRepository {

    private final JdbcTemplate jdbcTemplate;
    private final TurmaRepository turmaRepository;

    public AlunoRepository(
            JdbcTemplate jdbcTemplate,
            TurmaRepository turmaRepository
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.turmaRepository = turmaRepository;
    }

    // Verifica se a matrícula já está sendo utilizada
    public boolean matriculaEmUso(String matricula, Integer alunoIdIgnorado) {

        if (matricula == null || matricula.isBlank()) {
            return false;
        }

        String sql;

        Integer quantidade;

        if (alunoIdIgnorado == null) {

            sql = """
                SELECT COUNT(*)
                FROM aluno
                WHERE LOWER(TRIM(matricula)) = LOWER(TRIM(?))
                  AND excluido = false
                """;

            quantidade = jdbcTemplate.queryForObject(
                    sql,
                    Integer.class,
                    matricula
            );

        } else {

            sql = """
                SELECT COUNT(*)
                FROM aluno
                WHERE LOWER(TRIM(matricula)) = LOWER(TRIM(?))
                  AND excluido = false
                  AND id <> ?
                """;

            quantidade = jdbcTemplate.queryForObject(
                    sql,
                    Integer.class,
                    matricula,
                    alunoIdIgnorado
            );
        }

        return quantidade != null && quantidade > 0;
    }

    // Cadastra aluno
    public String CadastrarAluno(Aluno aluno) {

        String sql = """
                INSERT INTO aluno (
                    nome,
                    matricula,
                    data_nascimento,
                    cpf,
                    turma_id,
                    turno,
                    responsavel_nome,
                    parentesco,
                    responsavel_telefone,
                    responsavel_email,
                    endereco,
                    data_matricula,
                    excluido
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, false)
                RETURNING id
                """;

        Integer id = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                aluno.getNome(),
                aluno.getMatricula(),
                aluno.getDataNascimento() != null
                        ? Date.valueOf(aluno.getDataNascimento()) : null,
                aluno.getCpf(),
                aluno.getTurma().getId(),
                aluno.getTurno(),
                aluno.getResponsavelNome(),
                aluno.getParentesco(),
                aluno.getResponsavelTelefone(),
                aluno.getResponsavelEmail(),
                aluno.getEndereco(),
                aluno.getDataMatricula() != null
                        ? Date.valueOf(aluno.getDataMatricula()) : null
        );

        aluno.setId(id);

        salvarCartao(aluno.getId(), aluno.getCartao());

        return "Aluno cadastrado!!";
    }

    // Lista somente alunos ativos
    public List<Aluno> getListaDeAlunos() {

        String sql = """
                SELECT a.*, c.uid, c.ativo AS cartao_ativo
                FROM aluno a
                LEFT JOIN cartao_rfid c ON c.aluno_id = a.id
                WHERE a.excluido = false
                ORDER BY a.id
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> mapearAluno(rs));
    }

    // Busca aluno por ID
    public Aluno buscarAlunoPorId(int id) {

        String sql = """
                SELECT a.*, c.uid, c.ativo AS cartao_ativo
                FROM aluno a
                LEFT JOIN cartao_rfid c ON c.aluno_id = a.id
                WHERE a.id = ?
                  AND a.excluido = false
                """;

        List<Aluno> alunos = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapearAluno(rs),
                id
        );

        return alunos.isEmpty() ? null : alunos.get(0);
    }

    // Mapeia os dados do banco para o objeto Aluno
    private Aluno mapearAluno(java.sql.ResultSet rs)
            throws java.sql.SQLException {

        Aluno aluno = new Aluno();

        aluno.setId(rs.getInt("id"));
        aluno.setNome(rs.getString("nome"));
        aluno.setMatricula(rs.getString("matricula"));

        Date nascimento = rs.getDate("data_nascimento");
        if (nascimento != null) {
            aluno.setDataNascimento(nascimento.toLocalDate());
        }

        aluno.setCpf(rs.getString("cpf"));
        aluno.setTurno(rs.getString("turno"));
        aluno.setResponsavelNome(rs.getString("responsavel_nome"));
        aluno.setParentesco(rs.getString("parentesco"));
        aluno.setResponsavelTelefone(rs.getString("responsavel_telefone"));
        aluno.setResponsavelEmail(rs.getString("responsavel_email"));
        aluno.setEndereco(rs.getString("endereco"));

        Date matricula = rs.getDate("data_matricula");
        if (matricula != null) {
            aluno.setDataMatricula(matricula.toLocalDate());
        }

        aluno.setExcluido(rs.getBoolean("excluido"));

        Timestamp excluidoEm = rs.getTimestamp("excluido_em");
        if (excluidoEm != null) {
            aluno.setExcluidoEm(excluidoEm.toLocalDateTime());
        }

        int turmaId = rs.getInt("turma_id");
        if (!rs.wasNull()) {
            Turma turma = turmaRepository.BuscarTurma(turmaId);
            aluno.setTurma(turma);
        }

        String uid = rs.getString("uid");
        if (uid != null) {
            boolean ativo = rs.getBoolean("cartao_ativo");
            aluno.setCartao(new CartãoRFID(uid, ativo));
        }

        return aluno;
    }

    // Busca o aluno ativo que possui determinado cartão
    public Aluno buscarDonoDoCartao(String uid, Integer alunoIdIgnorado) {

        String sql;

        if (alunoIdIgnorado == null) {
            sql = """
                SELECT a.*, c.uid, c.ativo AS cartao_ativo
                FROM aluno a
                INNER JOIN cartao_rfid c ON c.aluno_id = a.id
                WHERE LOWER(TRIM(c.uid)) = LOWER(TRIM(?))
                  AND a.excluido = false
                LIMIT 1
                """;

            List<Aluno> resultado = jdbcTemplate.query(
                    sql,
                    (rs, rowNum) -> mapearAluno(rs),
                    uid
            );

            return resultado.isEmpty() ? null : resultado.get(0);
        }

        sql = """
            SELECT a.*, c.uid, c.ativo AS cartao_ativo
            FROM aluno a
            INNER JOIN cartao_rfid c ON c.aluno_id = a.id
            WHERE LOWER(TRIM(c.uid)) = LOWER(TRIM(?))
              AND a.excluido = false
              AND a.id <> ?
            LIMIT 1
            """;

        List<Aluno> resultado = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapearAluno(rs),
                uid,
                alunoIdIgnorado
        );

        return resultado.isEmpty() ? null : resultado.get(0);
    }

    // Verifica se o cartão já está em uso
    public boolean cartaoEmUso(String uid, Integer alunoIdIgnorado) {
        return buscarDonoDoCartao(uid, alunoIdIgnorado) != null;
    }

    // Salva, atualiza ou remove o cartão RFID
    private void salvarCartao(int alunoId, CartãoRFID cartao) {

        if (cartao == null || cartao.getUid() == null
                || cartao.getUid().isBlank()) {

            jdbcTemplate.update(
                    "DELETE FROM cartao_rfid WHERE aluno_id = ?",
                    alunoId
            );

            return;
        }

        Integer quantidade = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cartao_rfid WHERE aluno_id = ?",
                Integer.class,
                alunoId
        );

        if (quantidade != null && quantidade > 0) {

            jdbcTemplate.update(
                    """
                    UPDATE cartao_rfid
                    SET uid = ?, ativo = ?
                    WHERE aluno_id = ?
                    """,
                    cartao.getUid(),
                    cartao.isAtivo(),
                    alunoId
            );

        } else {

            jdbcTemplate.update(
                    """
                    INSERT INTO cartao_rfid (aluno_id, uid, ativo)
                    VALUES (?, ?, ?)
                    """,
                    alunoId,
                    cartao.getUid(),
                    cartao.isAtivo()
            );
        }
    }

    // Atualiza os dados do aluno
    public String updateAluno(int id, Aluno alunoUpdate) {

        String sql = """
                UPDATE aluno
                SET nome = ?,
                    matricula = ?,
                    data_nascimento = ?,
                    cpf = ?,
                    turma_id = ?,
                    turno = ?,
                    responsavel_nome = ?,
                    parentesco = ?,
                    responsavel_telefone = ?,
                    responsavel_email = ?,
                    endereco = ?,
                    data_matricula = ?
                WHERE id = ?
                  AND excluido = false
                """;

        int linhas = jdbcTemplate.update(
                sql,
                alunoUpdate.getNome(),
                alunoUpdate.getMatricula(),
                alunoUpdate.getDataNascimento() != null
                        ? Date.valueOf(alunoUpdate.getDataNascimento()) : null,
                alunoUpdate.getCpf(),
                alunoUpdate.getTurma().getId(),
                alunoUpdate.getTurno(),
                alunoUpdate.getResponsavelNome(),
                alunoUpdate.getParentesco(),
                alunoUpdate.getResponsavelTelefone(),
                alunoUpdate.getResponsavelEmail(),
                alunoUpdate.getEndereco(),
                alunoUpdate.getDataMatricula() != null
                        ? Date.valueOf(alunoUpdate.getDataMatricula()) : null,
                id
        );

        if (linhas == 0) {
            return "Aluno não encontrado!";
        }

        salvarCartao(id, alunoUpdate.getCartao());

        return "Dados do aluno atualizados com sucesso!";
    }

    // Exclusão lógica do aluno
    public String deleteAluno(int id) {

        String sql = """
                UPDATE aluno
                SET excluido = true,
                    excluido_em = ?
                WHERE id = ?
                  AND excluido = false
                """;

        int linhas = jdbcTemplate.update(
                sql,
                Timestamp.valueOf(LocalDateTime.now()),
                id
        );

        if (linhas > 0) {
            return "Aluno deletado com sucesso!";
        }

        return "Aluno não encontrado!";
    }

    // Identifica o nome do aluno pelo UID
    public String identificarAlunoPeloCartao(String uid) {

        String sql = """
                SELECT a.nome
                FROM aluno a
                INNER JOIN cartao_rfid c ON c.aluno_id = a.id
                WHERE LOWER(TRIM(c.uid)) = LOWER(TRIM(?))
                  AND a.excluido = false
                LIMIT 1
                """;

        List<String> nomes = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getString("nome"),
                uid
        );

        return nomes.isEmpty() ? "Aluno não encontrado" : nomes.get(0);
    }

    // Busca o aluno pelo UID do cartão
    public Aluno buscarAlunoPeloCartao(String uid) {

        String sql = """
                SELECT a.*, c.uid, c.ativo AS cartao_ativo
                FROM aluno a
                INNER JOIN cartao_rfid c ON c.aluno_id = a.id
                WHERE LOWER(TRIM(c.uid)) = LOWER(TRIM(?))
                  AND a.excluido = false
                LIMIT 1
                """;

        List<Aluno> alunos = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapearAluno(rs),
                uid
        );

        return alunos.isEmpty() ? null : alunos.get(0);
    }

    // Verifica se o cartão está ativo
    public boolean verificarCartaoAtivo(String uid) {

        String sql = """
                SELECT c.ativo
                FROM cartao_rfid c
                INNER JOIN aluno a ON a.id = c.aluno_id
                WHERE LOWER(TRIM(c.uid)) = LOWER(TRIM(?))
                  AND a.excluido = false
                LIMIT 1
                """;

        List<Boolean> resultados = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getBoolean("ativo"),
                uid
        );

        return !resultados.isEmpty() && resultados.get(0);
    }
}
