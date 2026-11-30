
package com.tcc.back_end.Repository;

import com.tcc.back_end.Model.ConfiguracaoGeral;
import com.tcc.back_end.Model.ConfiguracaoRFID;
import com.tcc.back_end.Model.ConfNotificacao;
import com.tcc.back_end.Model.RegrasEscola;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Time;
import java.time.LocalTime;

@Repository
public class ConfiguracaoRepository {

    private final JdbcTemplate jdbcTemplate;

    public ConfiguracaoRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public RegrasEscola getRegrasEscola() {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT horario_limite, ano_letivo, turno FROM configuracao WHERE id = 1",
                    (rs, rowNum) -> new RegrasEscola(
                            rs.getTime("horario_limite").toLocalTime(),
                            rs.getInt("ano_letivo"),
                            rs.getString("turno")
                    )
            );
        } catch (EmptyResultDataAccessException e) {
            // Linha id = 1 ainda não existe na tabela: usa o padrão.
            return new RegrasEscola(LocalTime.of(7, 10), 2026, "Matutino");
        }
    }

    public void salvarRegrasEscola(RegrasEscola regrasEscola) {
        jdbcTemplate.update(
                "UPDATE configuracao SET horario_limite = ?, ano_letivo = ?, turno = ? WHERE id = 1",
                Time.valueOf(regrasEscola.getHorarioLimite()),
                regrasEscola.getAnoLetivo(),
                regrasEscola.getTurno()
        );
    }

    public ConfiguracaoGeral getConfiguracaoGeral() {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT aparencia, idioma FROM configuracao WHERE id = 1",
                    (rs, rowNum) -> new ConfiguracaoGeral(
                            rs.getString("aparencia"),
                            rs.getString("idioma")
                    )
            );
        } catch (EmptyResultDataAccessException e) {
            // Linha id = 1 ainda não existe na tabela: usa o padrão.
            return new ConfiguracaoGeral("auto", "pt-BR");
        }
    }

    public void salvarConfiguracaoGeral(ConfiguracaoGeral configuracaoGeral) {
        jdbcTemplate.update(
                "UPDATE configuracao SET aparencia = ?, idioma = ? WHERE id = 1",
                configuracaoGeral.getAparencia(),
                configuracaoGeral.getIdioma()
        );
    }

    public ConfNotificacao getNotificacao() {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT notificacoes_sistema, faltas_atrasos, alunos_em_risco, novos_alunos, professores_ausentes, relatorios_email FROM configuracao WHERE id = 1",
                    (rs, rowNum) -> new ConfNotificacao(
                            rs.getBoolean("notificacoes_sistema"),
                            rs.getBoolean("faltas_atrasos"),
                            rs.getBoolean("alunos_em_risco"),
                            rs.getBoolean("novos_alunos"),
                            rs.getBoolean("professores_ausentes"),
                            rs.getBoolean("relatorios_email")
                    )
            );
        } catch (EmptyResultDataAccessException e) {
            // Linha id = 1 ainda não existe na tabela: usa o padrão.
            return new ConfNotificacao(true, true, true, false, true, false);
        }
    }

    public void salvarNotificacao(ConfNotificacao notificacao) {
        jdbcTemplate.update(
                "UPDATE configuracao SET notificacoes_sistema = ?, faltas_atrasos = ?, alunos_em_risco = ?, novos_alunos = ?, professores_ausentes = ?, relatorios_email = ? WHERE id = 1",
                notificacao.isNotificacoesSistema(),
                notificacao.isFaltasAtrasos(),
                notificacao.isAlunosEmRisco(),
                notificacao.isNovosAlunos(),
                notificacao.isProfessoresAusentes(),
                notificacao.isRelatoriosEmail()
        );
    }

    public ConfiguracaoRFID getConfiguracaoRFID() {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT leitor_ativo FROM configuracao WHERE id = 1",
                    (rs, rowNum) -> new ConfiguracaoRFID(
                            rs.getBoolean("leitor_ativo")
                    )
            );
        } catch (EmptyResultDataAccessException e) {
            // Linha id = 1 ainda não existe na tabela: usa o padrão.
            return new ConfiguracaoRFID(true);
        }
    }

    public void salvarConfiguracaoRFID(ConfiguracaoRFID configuracaoRFID) {
        jdbcTemplate.update(
                "UPDATE configuracao SET leitor_ativo = ? WHERE id = 1",
                configuracaoRFID.isLeitorAtivo()
        );
    }
}
