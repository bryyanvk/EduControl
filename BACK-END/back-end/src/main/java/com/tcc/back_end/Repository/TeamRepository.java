
package com.tcc.back_end.Repository;

import com.tcc.back_end.Model.Team;
import com.tcc.back_end.Model.Enum.TipoAcesso;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class TeamRepository {

    private final JdbcTemplate jdbc;

    public TeamRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Team> teamRowMapper = (rs, rowNum) -> mapearTeam(rs);

    private Team mapearTeam(ResultSet rs) throws SQLException {

        Team team = new Team();

        team.setId(rs.getInt("id"));
        team.setMatricula(rs.getString("matricula"));
        team.setNome(rs.getString("nome"));

        team.setDataNascimento(rs.getDate("data_nascimento") != null
                ? rs.getDate("data_nascimento").toLocalDate() : null);

        team.setCpf(rs.getString("cpf"));
        team.setStatus(rs.getString("status"));
        team.setTipoVinculo(rs.getString("tipo_vinculo"));
        team.setCargo(rs.getString("cargo"));
        team.setSetor(rs.getString("setor"));

        team.setDataAdmissao(rs.getDate("data_admissao") != null
                ? rs.getDate("data_admissao").toLocalDate() : null);

        team.setJornadaSemanal(rs.getInt("jornada_semanal"));
        team.setTelefone(rs.getString("telefone"));
        team.setEmail(rs.getString("email"));
        team.setEndereco(rs.getString("endereco"));
        team.setSenha(rs.getString("senha"));

        String tipoAcesso = rs.getString("tipo_acesso");
        team.setTipoAcesso(tipoAcesso != null
                ? TipoAcesso.valueOf(tipoAcesso) : null);

        team.setAcessoAtivo(rs.getBoolean("acesso_ativo"));
        team.setFotoPerfil(rs.getString("foto_perfil"));

        team.setFimContrato(rs.getDate("fim_contrato") != null
                ? rs.getDate("fim_contrato").toLocalDate() : null);

        team.setUltimoAcesso(rs.getTimestamp("ultimo_acesso") != null
                ? rs.getTimestamp("ultimo_acesso").toLocalDateTime() : null);

        team.setDataCriacaoConta(rs.getTimestamp("data_criacao_conta") != null
                ? rs.getTimestamp("data_criacao_conta").toLocalDateTime() : null);

        team.setDataAlteracaoSenha(rs.getTimestamp("data_alteracao_senha") != null
                ? rs.getTimestamp("data_alteracao_senha").toLocalDateTime() : null);



        return team;
    }

    // CADASTRAR

    public String cadastrarTeam(Team team) {

        String sql = """
                INSERT INTO team (
                    matricula, nome, data_nascimento, cpf, status,
                    tipo_vinculo, cargo, setor, data_admissao,
                    jornada_semanal, telefone, email, endereco,
                    senha, tipo_acesso, acesso_ativo, foto_perfil,
                    fim_contrato, ultimo_acesso, data_criacao_conta,
                    data_alteracao_senha
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """;

        Integer id = jdbc.queryForObject(sql, Integer.class,
                team.getMatricula(),
                team.getNome(),
                team.getDataNascimento(),
                team.getCpf(),
                team.getStatus(),
                team.getTipoVinculo(),
                team.getCargo(),
                team.getSetor(),
                team.getDataAdmissao(),
                team.getJornadaSemanal(),
                team.getTelefone(),
                team.getEmail(),
                team.getEndereco(),
                team.getSenha(),
                team.getTipoAcesso() != null
                        ? team.getTipoAcesso().name() : null,
                team.isAcessoAtivo(),
                team.getFotoPerfil(),
                team.getFimContrato(),
                team.getUltimoAcesso(),
                team.getDataCriacaoConta(),
                team.getDataAlteracaoSenha()
        );

        team.setId(id);

        return "Profissional cadastrado com sucesso!";
    }

    // LISTAR

    public List<Team> getListaTeam() {
        String sql = "SELECT * FROM team ORDER BY id";
        return jdbc.query(sql, teamRowMapper);
    }

    // BUSCAR POR ID

    public Team buscarTeamPorId(Integer id) {

        if (id == null) {
            return null;
        }

        String sql = "SELECT * FROM team WHERE id = ?";

        List<Team> resultado = jdbc.query(sql, teamRowMapper, id);

        return resultado.isEmpty() ? null : resultado.get(0);
    }

    // BUSCAR POR MATRÍCULA

    public Team buscarTeamPorMatricula(String matricula) {

        if (matricula == null) {
            return null;
        }

        String sql = "SELECT * FROM team WHERE matricula = ?";

        List<Team> resultado = jdbc.query(sql, teamRowMapper, matricula);

        return resultado.isEmpty() ? null : resultado.get(0);
    }

    // BUSCAR POR CPF

    public Team buscarTeamPorCpf(String cpf) {

        if (cpf == null) {
            return null;
        }

        String sql = "SELECT * FROM team WHERE cpf = ?";

        List<Team> resultado = jdbc.query(sql, teamRowMapper, cpf);

        return resultado.isEmpty() ? null : resultado.get(0);
    }

    // BUSCAR POR EMAIL

    public Team buscarTeamPorEmail(String email) {

        if (email == null) {
            return null;
        }

        String sql = "SELECT * FROM team WHERE LOWER(email) = LOWER(?)";

        List<Team> resultado = jdbc.query(sql, teamRowMapper, email);

        return resultado.isEmpty() ? null : resultado.get(0);
    }

    // ATUALIZAR

    public String updateTeam(Integer id, Team teamUpdate) {

        if (id == null || teamUpdate == null) {
            return "É necessário informar os dados do profissional!";
        }

        if (buscarTeamPorId(id) == null) {
            return "Profissional não encontrado!";
        }

        String sql = """
                UPDATE team SET
                    matricula = ?,
                    nome = ?,
                    data_nascimento = ?,
                    cpf = ?,
                    status = ?,
                    tipo_vinculo = ?,
                    cargo = ?,
                    setor = ?,
                    data_admissao = ?,
                    jornada_semanal = ?,
                    telefone = ?,
                    email = ?,
                    endereco = ?,
                    tipo_acesso = ?,
                    acesso_ativo = ?,
                    foto_perfil = ?,
                    fim_contrato = ?,
                    ultimo_acesso = COALESCE(?, ultimo_acesso),
                    data_criacao_conta = COALESCE(?, data_criacao_conta),
                    data_alteracao_senha = COALESCE(?, data_alteracao_senha)
                WHERE id = ?
                """;

        jdbc.update(sql,
                teamUpdate.getMatricula(),
                teamUpdate.getNome(),
                teamUpdate.getDataNascimento(),
                teamUpdate.getCpf(),
                teamUpdate.getStatus(),
                teamUpdate.getTipoVinculo(),
                teamUpdate.getCargo(),
                teamUpdate.getSetor(),
                teamUpdate.getDataAdmissao(),
                teamUpdate.getJornadaSemanal(),
                teamUpdate.getTelefone(),
                teamUpdate.getEmail(),
                teamUpdate.getEndereco(),
                teamUpdate.getTipoAcesso() != null
                        ? teamUpdate.getTipoAcesso().name() : null,
                teamUpdate.isAcessoAtivo(),
                teamUpdate.getFotoPerfil(),
                teamUpdate.getFimContrato(),
                teamUpdate.getUltimoAcesso(),
                teamUpdate.getDataCriacaoConta(),
                teamUpdate.getDataAlteracaoSenha(),
                id
        );

        if (teamUpdate.getSenha() != null
                && !teamUpdate.getSenha().isBlank()) {

            atualizarSenha(id, teamUpdate.getSenha());
        }

        return "Profissional atualizado com sucesso!";
    }

    // ATUALIZAR SENHA

    public String atualizarSenha(Integer id, String senhaCriptografada) {

        Team team = buscarTeamPorId(id);

        if (team == null) {
            return "Profissional não encontrado!";
        }

        String sql = """
                UPDATE team
                SET senha = ?, data_alteracao_senha = ?
                WHERE id = ?
                """;

        jdbc.update(sql, senhaCriptografada, LocalDateTime.now(), id);

        return "Senha atualizada com sucesso!";
    }

    // REGISTRAR ÚLTIMO ACESSO (antes era só mudar o objeto em memória)

    public String registrarUltimoAcesso(Integer id) {

        int linhas = jdbc.update(
                "UPDATE team SET ultimo_acesso = ? WHERE id = ?",
                LocalDateTime.now(), id);

        return linhas > 0
                ? "Último acesso atualizado!"
                : "Profissional não encontrado!";
    }

    // ALTERAR ACESSO

    public String alterarAcesso(Integer id, boolean acessoAtivo) {

        Team team = buscarTeamPorId(id);

        if (team == null) {
            return "Profissional não encontrado!";
        }

        String sql = "UPDATE team SET acesso_ativo = ? WHERE id = ?";

        jdbc.update(sql, acessoAtivo, id);

        return acessoAtivo
                ? "Acesso ativado com sucesso!"
                : "Acesso desativado com sucesso!";
    }

    // DELETAR

    public String deleteTeam(Integer id) {

        if (id == null) {
            return "É necessário informar o ID do profissional!";
        }

        String sql = "DELETE FROM team WHERE id = ?";

        int linhasAfetadas = jdbc.update(sql, id);

        if (linhasAfetadas > 0) {
            return "Profissional deletado com sucesso!";
        }

        return "Profissional não encontrado!";
    }

    // ATUALIZAR DADOS DO PERFIL

    public String atualizarDadosPerfil(
            Integer id,
            String nome,
            String email,
            String telefone,
            String fotoPerfil
    ) {

        Team team = buscarTeamPorId(id);

        if (team == null) {
            return "Profissional não encontrado!";
        }

        String sql = """
                UPDATE team
                SET nome = ?, email = ?, telefone = ?, foto_perfil = ?
                WHERE id = ?
                """;

        jdbc.update(sql, nome, email, telefone, fotoPerfil, id);

        return "Perfil atualizado com sucesso!";
    }
}
