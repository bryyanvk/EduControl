package com.tcc.back_end.Repository;

import com.tcc.back_end.Model.Notificacao;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/**
 * Notificações gravadas na tabela "notificacao" (PostgreSQL).
 * Os nomes dos métodos são os mesmos da versão em memória.
 */
@Repository
public class NotificacaoStore {

    private static final String SELECT_BASE = """
            SELECT id, tipo, titulo, mensagem, data_hora, lida, aluno_id, rota
            FROM notificacao
            """;

    private static final RowMapper<Notificacao> MAPPER = (rs, i) -> {
        Notificacao n = new Notificacao();
        n.setId(rs.getString("id"));
        n.setTipo(rs.getString("tipo"));
        n.setTitulo(rs.getString("titulo"));
        n.setMensagem(rs.getString("mensagem"));
        Timestamp dataHora = rs.getTimestamp("data_hora");
        n.setDataHora(dataHora != null ? dataHora.toLocalDateTime() : null);
        n.setLida(rs.getBoolean("lida"));
        int alunoId = rs.getInt("aluno_id");
        n.setAlunoId(rs.wasNull() ? null : alunoId);
        n.setRota(rs.getString("rota"));
        return n;
    };

    private final JdbcTemplate jdbc;

    public NotificacaoStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Notificacao> listarTodas() {
        return jdbc.query(SELECT_BASE + " ORDER BY data_hora, id", MAPPER);
    }

    public Optional<Notificacao> buscarPorId(String id) {
        return jdbc.query(SELECT_BASE + " WHERE id = ?", MAPPER, id)
                .stream()
                .findFirst();
    }

    // Insere ou atualiza; ao atualizar, mantém o estado "lida" já gravado.
    public void salvar(Notificacao n) {
        jdbc.update("""
                INSERT INTO notificacao
                    (id, tipo, titulo, mensagem, data_hora, lida, aluno_id, rota)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET
                    tipo = EXCLUDED.tipo,
                    titulo = EXCLUDED.titulo,
                    mensagem = EXCLUDED.mensagem,
                    data_hora = EXCLUDED.data_hora,
                    aluno_id = EXCLUDED.aluno_id,
                    rota = EXCLUDED.rota
                """,
                n.getId(),
                n.getTipo(),
                n.getTitulo(),
                n.getMensagem(),
                Timestamp.valueOf(n.getDataHora()),
                n.isLida(),
                n.getAlunoId(),
                n.getRota()
        );
    }

    public void marcarComoLida(String id) {
        jdbc.update("UPDATE notificacao SET lida = TRUE WHERE id = ?", id);
    }

    public void marcarTodasComoLidas() {
        jdbc.update("UPDATE notificacao SET lida = TRUE WHERE lida = FALSE");
    }

    public long contarNaoLidas() {
        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM notificacao WHERE lida = FALSE", Long.class);
        return total != null ? total : 0;
    }

    public void excluir(String id) {
        jdbc.update("DELETE FROM notificacao WHERE id = ?", id);
    }

    public void limpar() {
        jdbc.update("DELETE FROM notificacao");
    }

    public void removerPorPrefixo(String prefixo) {
        jdbc.update("DELETE FROM notificacao WHERE id LIKE ?",
                prefixo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
    }
}
