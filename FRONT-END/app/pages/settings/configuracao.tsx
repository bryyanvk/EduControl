
import {
  Users,
  Settings,
  BellRing,
  UserCircle,
  ShieldCheck,
  Bell,
  Lock,
  Save,
  CalendarDays,
  Radio,
  Clock,
  KeyRound,
  Check,
  ChevronRight,
} from "lucide-react";

import { Sidebar } from "~/components/Sidebar";
import { useUsuario } from "~/hooks/useUsuario";
import { nomeDoPerfil } from "~/auth/permissoes";

import {
  buscarRegrasEscola,
  salvarRegrasEscola,
  buscarConfiguracaoGeral,
  salvarConfiguracaoGeral,
  buscarNotificacoes,
  salvarNotificacoes,
  buscarConfiguracaoRFID,
  salvarConfiguracaoRFID,
} from "~/services/api";

import { fotoOuPadrao } from "~/utils/fotoPerfil";
import { useNavigate } from "react-router";
import { useState, useEffect } from "react";

const ABAS = [
  { nome: "Geral", editar: "configuracoes.pessoais" },
  { nome: "Notificações", editar: "configuracoes.notificacoesGlobais" },
  { nome: "Regras da escola", editar: "configuracoes.regrasEscola" },
  { nome: "Permissões", editar: "configuracoes.permissoes" },
  { nome: "Segurança", editar: "perfil.alterarSenha" },
  { nome: "RFID", editar: "configuracoes.rfid" },
];

export function Configuracao() {
  const navigate = useNavigate();

  const [mensagem, setMensagem] = useState("");
  const [aba, setAba] = useState("Geral");
  const [carregando, setCarregando] = useState(true);
  const [salvando, setSalvando] = useState(false);

  const { pode, usuario, perfil } = useUsuario();

  // O professor só mexe na aparência (aba Geral) e na própria senha.
  const abasVisiveis = ABAS.filter(
    (a) => perfil !== "professor" || a.nome === "Geral" || a.nome === "Segurança"
  );

  let permissaoDaAba = "configuracoes.pessoais";

  for (let i = 0; i < ABAS.length; i++) {
    if (ABAS[i].nome === aba) {
      permissaoDaAba = ABAS[i].editar;
    }
  }

  const podeEditarAba = pode(permissaoDaAba);
  const podeEditarNotificacoes = pode("configuracoes.notificacoesGlobais");
  const podeEditarRegras = pode("configuracoes.regrasEscola");
  const podeEditarRFID = pode("configuracoes.rfid");

  const [notificacoes, setNotificacoes] = useState(true);
  const [faltas, setFaltas] = useState(true);
  const [alunosRisco, setAlunosRisco] = useState(true);
  const [novosAlunos, setNovosAlunos] = useState(false);
  const [professoresAusentes, setProfessoresAusentes] = useState(true);
  const [emailRelatorios, setEmailRelatorios] = useState(false);

  const [horarioLimite, setHorarioLimite] = useState("07:10");
  const [anoLetivo, setAnoLetivo] = useState("2026");
  const [turno, setTurno] = useState("Matutino");

  const [aparencia, setAparencia] = useState("auto");

  const [rfidAtivo, setRfidAtivo] = useState(true);

  const [modalSenha, setModalSenha] = useState(false);
  const [senhaAtual, setSenhaAtual] = useState("");
  const [senhaNova, setSenhaNova] = useState("");
  const [confirmarSenha, setConfirmarSenha] = useState("");
  const [erroSenha, setErroSenha] = useState("");

  function alterarAparencia(valor: string) {
    setAparencia(valor);

    window.dispatchEvent(
      new CustomEvent("educontrol-tema-alterado", {
        detail: valor,
      })
    );
  }

  useEffect(() => {
    async function carregarConfiguracoes() {
      try {
        setCarregando(true);

        // Só a aparência vale para todos os perfis; as demais configurações
        // podem ser negadas pelo servidor (403) e não podem impedir a carga do tema.
        const [regras, geral, dadosNotificacoes, rfid] = await Promise.all([
          buscarRegrasEscola().catch(() => null),
          buscarConfiguracaoGeral(),
          buscarNotificacoes().catch(() => null),
          buscarConfiguracaoRFID().catch(() => null),
        ]);

        if (regras) {
          setHorarioLimite(
            String(regras.horarioLimite ?? "07:10").slice(0, 5)
          );

          setAnoLetivo(String(regras.anoLetivo ?? 2026));
          setTurno(regras.turno ?? "Matutino");
        }

        setAparencia(geral.aparencia ?? "auto");

        if (dadosNotificacoes) {
          setNotificacoes(dadosNotificacoes.notificacoesSistema ?? true);
          setFaltas(dadosNotificacoes.faltasAtrasos ?? true);
          setAlunosRisco(dadosNotificacoes.alunosEmRisco ?? true);
          setNovosAlunos(dadosNotificacoes.novosAlunos ?? false);
          setProfessoresAusentes(
            dadosNotificacoes.professoresAusentes ?? true
          );
          setEmailRelatorios(dadosNotificacoes.relatoriosEmail ?? false);
        }

        if (rfid) {
          setRfidAtivo(rfid.leitorAtivo ?? true);
        }
      } catch (erro) {
        console.error("Erro ao carregar configurações:", erro);
        setMensagem(
          "Não foi possível carregar as configurações do servidor."
        );
      } finally {
        setCarregando(false);
      }
    }

    carregarConfiguracoes();
  }, []);

  async function salvarConfiguracoes() {
    if (!podeEditarAba || salvando) return;

    try {
      setSalvando(true);
      setMensagem("");

      if (aba === "Geral") {
        await salvarConfiguracaoGeral({
          aparencia,
          idioma: "pt-BR",
        });
      } else if (aba === "Notificações") {
        if (!podeEditarNotificacoes) return;

        await salvarNotificacoes({
          notificacoesSistema: notificacoes,
          faltasAtrasos: faltas,
          alunosEmRisco: alunosRisco,
          novosAlunos,
          professoresAusentes,
          relatoriosEmail: emailRelatorios,
        });
      } else if (aba === "Regras da escola") {
        if (!podeEditarRegras) return;

        await salvarRegrasEscola({
          horarioLimite,
          anoLetivo: Number(anoLetivo),
          turno,
        });
      } else if (aba === "RFID") {
        if (!podeEditarRFID) return;

        await salvarConfiguracaoRFID({
          leitorAtivo: rfidAtivo,
        });
      } else {
        return;
      }

      setMensagem("Configurações salvas com sucesso!");
    } catch (erro) {
      console.error("Erro ao salvar configurações:", erro);

      setMensagem(
        erro instanceof Error
          ? erro.message
          : "Não foi possível salvar as configurações."
      );
    } finally {
      setSalvando(false);
    }
  }

  function alterarSenha(e: any) {
    e.preventDefault();

    if (!senhaAtual || !senhaNova || !confirmarSenha) {
      setErroSenha("Preencha todos os campos.");
    } else if (senhaNova.length < 8) {
      setErroSenha("A senha precisa ter pelo menos 8 caracteres.");
    } else if (senhaNova !== confirmarSenha) {
      setErroSenha("As senhas não são iguais.");
    } else {
      setErroSenha(
        "Campos validados! A alteração real precisa ser conectada à API."
      );
    }
  }

  const mostrarBotaoSalvar = [
    "Geral",
    "Notificações",
    "Regras da escola",
    "RFID",
  ].includes(aba);

  return (
    <main className="app-shell">
      <Sidebar ativo="/settings" />

      <div className="flex min-w-0 flex-1 flex-col overflow-hidden">
        <header className="app-header">
          <div>
            <h1 className="app-title">Configurações</h1>
            <p className="app-muted">
              Gerencie as configurações do EduControl
            </p>
          </div>

          <div className="flex items-center gap-4">
            <button
              type="button"
              onClick={() => {
                if (perfil !== "professor") setAba("Notificações");
              }}
              title="Notificações"
            >
              <BellRing
                size={20}
                className="text-gray-900 dark:text-[#f5fffc]"
              />
            </button>

            <button
              type="button"
              onClick={() => navigate("/perfil")}
              className="flex items-center gap-3"
            >
              <div className="app-avatar">
                <img
                  src={fotoOuPadrao(usuario?.fotoPerfil, usuario?.nome)}
                  alt={usuario?.nome ?? "Usuário"}
                  className="h-full w-full rounded-full object-cover"
                />
              </div>

              <span className="hidden text-lg font-semibold text-gray-900 sm:inline dark:text-[#f5fffc]">
                {usuario?.nome ?? ""}
              </span>
            </button>
          </div>
        </header>

        <div className="min-h-0 flex-1 overflow-y-auto">
          <div className="app-page-grid">
            {mensagem && (
              <div className="rounded-lg border border-green-500/30 bg-green-500/10 p-3 text-sm text-green-700 dark:text-green-300">
                {mensagem}
              </div>
            )}

            {carregando && (
              <div className="app-card p-4 text-sm app-muted">
                Carregando configurações do servidor...
              </div>
            )}

            <div className="app-card flex flex-wrap gap-2 p-4">
              {abasVisiveis.map(({ nome }) => (
                <button
                  key={nome}
                  type="button"
                  onClick={() => setAba(nome)}
                  className={`rounded-lg border px-3 py-2 text-sm font-semibold transition ${
                    aba === nome
                      ? "border-[#0d4c5c] bg-[#0d4c5c] text-white"
                      : "border-slate-300 text-gray-700 hover:border-[#0d4c5c] dark:border-white/10 dark:text-white"
                  }`}
                >
                  {nome}
                </button>
              ))}
            </div>

            {!podeEditarAba && (
              <div className="rounded-lg border border-amber-500/30 bg-amber-500/10 p-3 text-sm text-amber-700 dark:text-amber-300">
                Somente leitura: apenas o administrador pode alterar estas
                configurações.
              </div>
            )}

            {aba === "Geral" && (
              <>
                <section className="app-card p-5">
                  <div className="mb-5 flex items-center gap-3">
                    <UserCircle size={23} className="text-[#0d8f7b]" />
                    <div>
                      <h3 className="font-semibold">Minha conta</h3>
                      <p className="app-muted text-sm">
                        Informações da conta conectada
                      </p>
                    </div>
                  </div>

                  <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                    <div>
                      <label className="mb-2 block text-sm font-medium">
                        Nome
                      </label>
                      <input
                        value={usuario?.nome ?? ""}
                        readOnly
                        className="app-input w-full"
                      />
                    </div>

                    <div>
                      <label className="mb-2 block text-sm font-medium">
                        E-mail
                      </label>
                      <input
                        value={usuario?.email ?? ""}
                        readOnly
                        className="app-input w-full"
                      />
                    </div>

                    <div>
                      <label className="mb-2 block text-sm font-medium">
                        Cargo
                      </label>
                      <input
                        value={usuario ? nomeDoPerfil(usuario.perfil) : ""}
                        readOnly
                        className="app-input w-full"
                      />
                    </div>

                    <div>
                      <label className="mb-2 block text-sm font-medium">
                        Situação
                      </label>
                      <div className="flex h-10 items-center gap-2 rounded-lg border border-slate-200 px-3 dark:border-white/10">
                        <span className="h-2 w-2 rounded-full bg-green-500" />
                        Conta ativa
                      </div>
                    </div>
                  </div>
                </section>

                <section className="app-card p-5">
                  <div className="mb-4 flex items-center gap-3">
                    <Settings size={23} className="text-[#0d8f7b]" />
                    <div>
                      <h3 className="font-semibold">Preferências gerais</h3>
                      <p className="app-muted text-sm">
                        Personalize a aparência do EduControl
                      </p>
                    </div>
                  </div>

                  <div>
                    <label className="mb-2 block text-sm font-medium">
                      Tema do sistema
                    </label>

                    <select
                      value={aparencia}
                      onChange={(e) => alterarAparencia(e.target.value)}
                      disabled={!podeEditarAba || carregando}
                      className="app-input w-full max-w-md disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      <option value="claro">Claro</option>
                      <option value="escuro">Escuro</option>
                      <option value="auto">Automático (sistema)</option>
                    </select>

                    <p className="app-muted mt-2 text-sm">
                      A alteração é aplicada imediatamente em todas as páginas.
                    </p>
                  </div>
                </section>
              </>
            )}

            {aba === "Notificações" && (
              <section className="app-card p-5">
                <div className="mb-5 flex items-center gap-3">
                  <Bell size={23} className="text-[#0d8f7b]" />
                  <div>
                    <h3 className="font-semibold">Notificações</h3>
                    <p className="app-muted text-sm">
                      Escolha os alertas que deseja receber.
                    </p>
                  </div>
                </div>

                <div className="divide-y divide-gray-100 dark:divide-white/10">
                  {[
                    {
                      titulo: "Notificações do sistema",
                      descricao: "Ativar os avisos gerais.",
                      valor: notificacoes,
                      alterar: setNotificacoes,
                    },
                    {
                      titulo: "Faltas e atrasos",
                      descricao: "Avisos de frequência dos alunos.",
                      valor: faltas,
                      alterar: setFaltas,
                    },
                    {
                      titulo: "Alunos em risco",
                      descricao: "Alertas sobre alunos que precisam de atenção.",
                      valor: alunosRisco,
                      alterar: setAlunosRisco,
                    },
                    {
                      titulo: "Novos alunos",
                      descricao: "Avisos de novos cadastros.",
                      valor: novosAlunos,
                      alterar: setNovosAlunos,
                    },
                    {
                      titulo: "Professores ausentes",
                      descricao: "Avisos de ausências dos professores.",
                      valor: professoresAusentes,
                      alterar: setProfessoresAusentes,
                    },
                    {
                      titulo: "Relatórios por e-mail",
                      descricao: "Preferência para envio de relatórios.",
                      valor: emailRelatorios,
                      alterar: setEmailRelatorios,
                    },
                  ].map((item) => (
                    <div
                      key={item.titulo}
                      className="flex items-center justify-between gap-4 py-3"
                    >
                      <div>
                        <p className="font-medium">{item.titulo}</p>
                        <p className="app-muted text-sm">
                          {item.descricao}
                        </p>
                      </div>

                      <input
                        type="checkbox"
                        checked={item.valor}
                        onChange={(e) => item.alterar(e.target.checked)}
                        disabled={!podeEditarNotificacoes || carregando}
                        className="h-4 w-4 accent-[#0d8f7b] disabled:cursor-not-allowed disabled:opacity-50"
                      />
                    </div>
                  ))}
                </div>
              </section>
            )}

            {aba === "Regras da escola" && (
              <section className="app-card p-5">
                <div className="mb-5 flex items-center gap-3">
                  <CalendarDays size={23} className="text-[#0d8f7b]" />
                  <div>
                    <h3 className="font-semibold">Regras da escola</h3>
                    <p className="app-muted text-sm">
                      Defina os parâmetros de frequência.
                    </p>
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
                  <div>
                    <label className="mb-2 block text-sm font-medium">
                      Horário limite
                    </label>

                    <div className="relative">
                      <Clock
                        size={18}
                        className="absolute left-3 top-3 text-gray-400"
                      />

                      <input
                        type="time"
                        value={horarioLimite}
                        onChange={(e) => setHorarioLimite(e.target.value)}
                        disabled={!podeEditarRegras || carregando}
                        className="app-input w-full pl-10 disabled:cursor-not-allowed disabled:opacity-60"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="mb-2 block text-sm font-medium">
                      Ano letivo
                    </label>

                    <select
                      value={anoLetivo}
                      onChange={(e) => setAnoLetivo(e.target.value)}
                      disabled={!podeEditarRegras || carregando}
                      className="app-input w-full disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      <option value="2026">2026</option>
                      <option value="2027">2027</option>
                      <option value="2028">2028</option>
                    </select>
                  </div>

                  <div>
                    <label className="mb-2 block text-sm font-medium">
                      Turno
                    </label>

                    <select
                      value={turno}
                      onChange={(e) => setTurno(e.target.value)}
                      disabled={!podeEditarRegras || carregando}
                      className="app-input w-full disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      <option>Matutino</option>
                      <option>Vespertino</option>
                      <option>Noturno</option>
                    </select>
                  </div>
                </div>

                <p className="app-muted mt-4 text-sm">
                  As regras são carregadas e salvas pelo servidor Java.
                </p>
              </section>
            )}

            {aba === "Permissões" && (
              <section className="app-card p-5">
                <div className="mb-5 flex items-center gap-3">
                  <ShieldCheck size={23} className="text-[#0d8f7b]" />
                  <div>
                    <h3 className="font-semibold">Usuários e permissões</h3>
                    <p className="app-muted text-sm">
                      Tipos de conta do EduControl.
                    </p>
                  </div>
                </div>

                <div className="space-y-3">
                  <div className="rounded-lg border border-slate-200 p-4 dark:border-white/10">
                    <div className="flex items-center gap-3">
                      <ShieldCheck size={22} className="text-blue-500" />
                      <div>
                        <p className="font-medium">Administrador</p>
                        <p className="app-muted text-sm">
                          Acesso completo a todas as áreas.
                        </p>
                      </div>
                    </div>
                  </div>

                  <div className="rounded-lg border border-slate-200 p-4 dark:border-white/10">
                    <div className="flex items-center gap-3">
                      <Users size={22} className="text-purple-500" />
                      <div>
                        <p className="font-medium">Secretário</p>
                        <p className="app-muted text-sm">
                          Acesso limitado às funções da secretaria.
                        </p>
                      </div>
                    </div>
                  </div>
                </div>

                <p className="app-muted mt-4 text-sm">
                  As permissões reais precisam ser aplicadas na autenticação e
                  na API.
                </p>
              </section>
            )}

            {aba === "Segurança" && (
              <section className="app-card p-5">
                <div className="mb-5 flex items-center gap-3">
                  <Lock size={23} className="text-[#0d8f7b]" />
                  <div>
                    <h3 className="font-semibold">Segurança da conta</h3>
                    <p className="app-muted text-sm">
                      Gerencie a proteção da sua conta.
                    </p>
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => {
                    setModalSenha(true);
                    setErroSenha("");
                  }}
                  className="flex w-full items-center justify-between gap-3 rounded-lg border border-slate-200 p-4 text-left transition hover:bg-gray-50 dark:border-white/10 dark:hover:bg-white/5"
                >
                  <div className="flex items-center gap-3">
                    <KeyRound size={22} />
                    <div>
                      <p className="font-medium">Alterar senha</p>
                      <p className="app-muted text-sm">
                        Abrir formulário de senha.
                      </p>
                    </div>
                  </div>

                  <ChevronRight size={20} />
                </button>

                <div className="mt-3 flex items-center gap-3 rounded-lg border border-slate-200 p-4 dark:border-white/10">
                  <Lock size={22} />
                  <div>
                    <p className="font-medium">Proteção da conta</p>
                    <p className="app-muted text-sm">
                      Mantenha seus dados de acesso seguros.
                    </p>
                  </div>
                </div>
              </section>
            )}

            {aba === "RFID" && (
              <section className="app-card p-5">
                <div className="mb-5 flex items-center gap-3">
                  <Radio size={23} className="text-[#0d8f7b]" />
                  <div>
                    <h3 className="font-semibold">Sistema RFID</h3>
                    <p className="app-muted text-sm">
                      Integração com os leitores de cartões.
                    </p>
                  </div>
                </div>

                <div className="flex items-center justify-between gap-4 rounded-lg border border-slate-200 p-4 dark:border-white/10">
                  <div className="flex items-center gap-3">
                    <Radio size={22} />
                    <div>
                      <p className="font-medium">Leitor de cartões</p>
                      <p className="app-muted text-sm">
                        {rfidAtivo
                          ? "Leitor configurado como ativo."
                          : "Leitor configurado como inativo."}
                      </p>
                    </div>
                  </div>

                  <input
                    type="checkbox"
                    checked={rfidAtivo}
                    onChange={(e) => setRfidAtivo(e.target.checked)}
                    disabled={!podeEditarRFID || carregando}
                    className="h-4 w-4 accent-[#0d8f7b] disabled:cursor-not-allowed disabled:opacity-50"
                  />
                </div>

                <p className="app-muted mt-4 text-sm">
                  Este controle representa a configuração salva no Java.
                  Ele não confirma, sozinho, se o hardware está conectado.
                </p>
              </section>
            )}

            {mostrarBotaoSalvar && podeEditarAba && (
              <div className="flex justify-end pb-6">
                <button
                  type="button"
                  onClick={salvarConfiguracoes}
                  disabled={salvando || carregando}
                  className="flex items-center gap-2 rounded-lg bg-[#0d8f7b] px-5 py-3 font-semibold text-white transition hover:bg-[#0b7567] disabled:cursor-not-allowed disabled:opacity-60"
                >
                  <Save size={18} />
                  {salvando ? "Salvando..." : "Salvar configurações"}
                </button>
              </div>
            )}
          </div>
        </div>
      </div>

      {modalSenha && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
          onClick={() => setModalSenha(false)}
        >
          <div
            className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-4 sm:p-6 shadow-xl dark:border-white/10 dark:bg-[#0a141a]"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="mb-5 flex items-center justify-between">
              <div>
                <h2 className="app-title text-xl">Alterar senha</h2>
                <p className="app-muted mt-1 text-sm">
                  Preencha os campos abaixo.
                </p>
              </div>

              <button
                type="button"
                onClick={() => setModalSenha(false)}
                className="rounded-lg p-2 hover:bg-gray-100 dark:hover:bg-white/10"
              >
                ×
              </button>
            </div>

            <form onSubmit={alterarSenha} className="space-y-4">
              <div>
                <label className="mb-2 block text-sm font-medium">
                  Senha atual
                </label>

                <input
                  type="password"
                  value={senhaAtual}
                  onChange={(e) => setSenhaAtual(e.target.value)}
                  className="app-input w-full"
                  required
                />
              </div>

              <div>
                <label className="mb-2 block text-sm font-medium">
                  Nova senha
                </label>

                <input
                  type="password"
                  value={senhaNova}
                  onChange={(e) => setSenhaNova(e.target.value)}
                  className="app-input w-full"
                  minLength={8}
                  required
                />
              </div>

              <div>
                <label className="mb-2 block text-sm font-medium">
                  Confirmar nova senha
                </label>

                <input
                  type="password"
                  value={confirmarSenha}
                  onChange={(e) => setConfirmarSenha(e.target.value)}
                  className="app-input w-full"
                  required
                />
              </div>

              {erroSenha && (
                <p className="text-sm text-orange-600 dark:text-orange-400">
                  {erroSenha}
                </p>
              )}

              <button
                type="submit"
                className="flex w-full items-center justify-center gap-2 rounded-lg bg-[#0d8f7b] px-4 py-3 font-semibold text-white transition hover:bg-[#0b7567]"
              >
                <Check size={18} />
                Validar senha
              </button>

              <p className="app-muted text-xs">
                A validação funciona no front-end, mas a senha real ainda
                precisa ser alterada pela API.
              </p>
            </form>
          </div>
        </div>
      )}
    </main>
  );
}
