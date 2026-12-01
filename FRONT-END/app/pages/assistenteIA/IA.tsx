import {
  Send,
  Bot,
  Trash2,
  User,
} from "lucide-react";
import { Notificacoes } from "~/components/Notificacoes";
import { Sidebar } from "~/components/Sidebar";
import { useUsuario } from "~/hooks/useUsuario";

import { fotoOuPadrao } from "~/utils/fotoPerfil";

import { useEffect, useRef, useState } from "react";
import {
  aplicarAcaoExecutada,
  cancelarAcaoIA,
  confirmarAcaoIA,
  perguntarIA,
  type AcaoIA,
  type RespostaIA,
} from "../../services/iaService";

export function IA() {
  const { perfil, usuario } = useUsuario();


  const [mostrarConfirmacao, setMostrarConfirmacao] = useState(false);
  const [mensagem, setMensagem] = useState("");
  const [carregando, setCarregando] = useState(false);

  const [autoScroll, setAutoScroll] = useState(true);

  const [mensagens, setMensagens] = useState<
    { tipo: string; texto: string; acao?: AcaoIA | null }[]
  >([
    {
      tipo: "ia",
      texto: "Olá! 👋 Sou o assistente do EduControl. Como posso ajudar?"
    }
  ]);
  const [decidindo, setDecidindo] = useState(false);

  const fimDoChat = useRef<HTMLDivElement>(null);

  useEffect(() => {

    if (autoScroll) {

      fimDoChat.current?.scrollIntoView({
        behavior: "smooth"
      });

    }

  }, [mensagens, autoScroll]);
async function enviarMensagem() {
  if (carregando || mensagem.trim() === "") {
    return;
  }

  const pergunta = mensagem.trim();

  setMensagens((atuais) => [
    ...atuais,
    { tipo: "usuario", texto: pergunta },
    { tipo: "ia", texto: "..." },
  ]);

  setMensagem("");
  setCarregando(true);

  try {
    const retorno = await perguntarIA(pergunta);

    // Digitar "sim" no chat também confirma: o back já devolve a ação executada.
    aplicarAcaoExecutada(retorno.acaoExecutada);

    setMensagens((atuais) => {
      const novasMensagens = semAcoesPendentes(atuais);

      novasMensagens[novasMensagens.length - 1] = {
        tipo: "ia",
        texto: retorno.resposta,
        acao: retorno.acaoPendente ?? null,
      };

      return novasMensagens;
    });
  } catch (erro) {
    console.error("Erro ao conectar com o backend:", erro);

    const detalhe = erro instanceof Error && !(erro instanceof TypeError) ? erro.message : "";

    setMensagens((atuais) => {
      const novasMensagens = [...atuais];

      novasMensagens[novasMensagens.length - 1] = {
        tipo: "ia",
        texto:
          detalhe ||
          "Não consegui me conectar ao EduControl. Verifique se o backend está funcionando e tente novamente.",
      };

      return novasMensagens;
    });
  } finally {
    setCarregando(false);
  }
}

// Só a proposta mais recente pode ser decidida (o back mantém uma por usuário).
function semAcoesPendentes(lista: { tipo: string; texto: string; acao?: AcaoIA | null }[]) {
  return lista.map((m) => (m.acao ? { ...m, acao: null } : m));
}

async function decidirAcao(acao: AcaoIA, confirmar: boolean) {
  if (decidindo) {
    return;
  }
  setDecidindo(true);

  let retorno: RespostaIA;
  try {
    retorno = confirmar ? await confirmarAcaoIA(acao.id) : await cancelarAcaoIA(acao.id);
    if (confirmar) {
      aplicarAcaoExecutada(retorno.acaoExecutada ?? acao);
    }
  } catch (erro) {
    const texto = erro instanceof Error ? erro.message : "Não foi possível concluir a ação.";
    setMensagens((atuais) => [...semAcoesPendentes(atuais), { tipo: "ia", texto }]);
    setDecidindo(false);
    return;
  }

  setMensagens((atuais) => [...semAcoesPendentes(atuais), { tipo: "ia", texto: retorno.resposta }]);
  setDecidindo(false);
}

function limparConversa() {
  setMostrarConfirmacao(true);
}

  function usarSugestao(pergunta: string) {
  setMensagem(pergunta);
}
function confirmarLimpeza() {
  setMensagens([
    {
      tipo: "ia",
      texto: "Olá! 👋 Sou o assistente do EduControl. Como posso ajudar?"
    }
  ]);

  setMensagem("");
  setAutoScroll(true);
  setMostrarConfirmacao(false);
}

  return (

    <main className="app-shell h-screen overflow-hidden">

      <Sidebar ativo="/ia" />

      <div className="flex min-h-0 min-w-0 flex-1 flex-col overflow-hidden">

        <div className="app-header">

          <div>

            <h1 className="text-2xl font-bold">
              Assistente de IA
            </h1>

            <p className="app-muted">
              Receba análises e sugestões para melhorar o acompanhamento escolar
            </p>

          </div>

          <div className="app-header-actions">

            <Notificacoes />

            <div className="app-avatar">

              <img
                src={fotoOuPadrao(usuario?.fotoPerfil, usuario?.nome)}
                alt="Profile"
                className="h-full w-full rounded-full object-cover"
              />

            </div>

            <span className="hidden text-lg font-semibold text-gray-900 sm:inline dark:text-[#f5fffc]">
              {usuario?.nome ?? ""}
            </span>

          </div>

        </div>

        <div className="flex-1 min-h-0 p-2 sm:p-6">

          <div className="flex h-full  min-h-0  flex-col rounded-xl border border-gray-700 bg-[#0d1519]">
             <div className="flex flex-wrap items-center justify-between gap-2 border-b border-gray-700 p-4">

              <div>

                <h2 className="font-semibold">
                  EduControl IA
                </h2>

                <p className="text-sm text-gray-500">
                  Assistente inteligente
                </p>

              </div>

              <button
                onClick={limparConversa}
                disabled={carregando}
                className="flex items-center gap-2 rounded-lg px-3 py-2 text-sm text-gray-400 hover:bg-gray-800 hover:text-white disabled:cursor-not-allowed disabled:opacity-50">
                <Trash2 size={18} />
                Limpar conversa
              </button>

            </div>
            <div
              className="min-h-0    flex-1 overflow-y-auto p-3 sm:p-6"
              onScroll={(e) => {

                const elemento = e.currentTarget;

                const estaNoFinal =
                  elemento.scrollHeight - elemento.scrollTop <=
                  elemento.clientHeight + 50;

                setAutoScroll(estaNoFinal);

              }}
            >

              {mensagens.map((msg, index) => (

                <div
                  key={index}
                  className={`flex items-start gap-3 mb-5 ${
                    msg.tipo === "usuario"
                      ? "justify-end"
                      : "justify-start"
                  }`}
                >

                  {msg.tipo === "ia" && (
                    <Bot size={24} />
                  )}

                  <div
                    className={`max-w-[85%] sm:max-w-[70%] ${
                      msg.tipo === "usuario"
                        ? "text-right"
                        : "text-left"
                    }`}
                  >

                    <p className="font-semibold">

                      {msg.tipo === "ia"
                        ? "EduControl IA"
                        : "Você"}

                    </p>

                    <p className="text-gray-400">
                     {msg.texto === "..." ? (
                      <span className="animate-pulse">
                        ● ● ●
                      </span>
                      ) : (
                         msg.texto
                      )}
                    </p>

                    {msg.acao && (
                      <div className="mt-3 flex flex-wrap gap-2">
                        <button
                          type="button"
                          disabled={decidindo}
                          onClick={() => decidirAcao(msg.acao as AcaoIA, true)}
                          className="rounded-lg bg-[#0d4c5c] px-4 py-2 text-sm text-white hover:bg-[#0b3f4d] disabled:opacity-50"
                        >
                          Confirmar
                        </button>
                        <button
                          type="button"
                          disabled={decidindo}
                          onClick={() => decidirAcao(msg.acao as AcaoIA, false)}
                          className="rounded-lg border border-gray-600 px-4 py-2 text-sm text-gray-300 hover:bg-gray-800 disabled:opacity-50"
                        >
                          Cancelar
                        </button>
                      </div>
                    )}

                  </div>

                  {msg.tipo === "usuario" && (
                    <User size={24} />
                  )}

                </div>

              ))}

              {mensagens.length === 1 &&  !carregando && (
              
                <div className="mt-8">
                
                  <p className="mb-3 text-sm text-gray-500">
                    Sugestões rápidas
                  </p>
              
                  <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              
                    <button
                      onClick={() =>
                        usarSugestao("Como funciona o EduControl?")
                      }
                      className="rounded-lg border border-gray-700 bg-[#111c21] p-4 text-left text-sm text-gray-300 hover:bg-[#16252b]"
                    >
                      Como funciona o EduControl?
                    </button>
                                        
                    <button
                      onClick={() =>
                        usarSugestao("Como funciona o controle de presença?")
                      }
                      className="rounded-lg border border-gray-700 bg-[#111c21] p-4 text-left text-sm text-gray-300 hover:bg-[#16252b]"
                    >
                      Como funciona o controle de presença?
                    </button>
                    
                    <button
                      onClick={() =>
                        usarSugestao("Como gerar um relatório?")
                      }
                      className="rounded-lg border border-gray-700 bg-[#111c21] p-4 text-left text-sm text-gray-300 hover:bg-[#16252b]"
                    >
                      Como gerar um relatório?
                    </button>
                                        
                    <button
                      onClick={() =>
                        usarSugestao("O que posso perguntar para você?")
                      }
                      className="rounded-lg border border-gray-700 bg-[#111c21] p-4 text-left text-sm text-gray-300 hover:bg-[#16252b]"
                    >
                      O que posso perguntar para você?
                    </button>
                    
                  </div>
                </div>

              )}

              <div ref={fimDoChat}></div>

            </div>

            <div className="flex gap-3 border-t border-gray-700 p-4">

              <input
                type="text"
                placeholder="Digite sua mensagem..."
                value={mensagem}
                onChange={(e) => setMensagem(e.target.value)}
                onKeyDown={(e) => {

                  // Enter envia; ignora Enter usado para confirmar composição (IME).
                  if (e.key === "Enter" && !e.nativeEvent.isComposing && !e.shiftKey) {
                    e.preventDefault();
                    enviarMensagem();
                  }

                }}
                disabled={carregando}
                className="flex-1 rounded-lg border border-gray-700 bg-[#050b0e] px-4 py-3 outline-none disabled:cursor-not-allowed disabled:opacity-50"
              />

              <button
                onClick={enviarMensagem}
                disabled={carregando}
                className="rounded-lg bg-[#0d4c5c] px-4"
              >

                <Send size={20} />

              </button>

            </div>

          </div>

        </div>

      </div>

          {mostrarConfirmacao && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4">
          
            <div className="w-full max-w-md rounded-xl border border-gray-700 bg-[#0d1519] p-4 sm:p-6 shadow-2xl">
            
              <h2 className="text-lg font-semibold text-white">
                Limpar conversa?
              </h2>
            
              <p className="mt-2 text-sm text-gray-400">
                Tem certeza que deseja apagar toda a conversa?
              </p>
            
              <p className="mt-1 text-sm text-gray-500">
                Essa ação não poderá ser desfeita.
              </p>
            
              <div className="mt-6 flex justify-end gap-3">
            
                <button
                  onClick={() => setMostrarConfirmacao(false)}
                  className="rounded-lg px-4 py-2 text-sm text-gray-400 hover:bg-gray-800 hover:text-white"
                >
                  Cancelar
                </button>
            
                <button
                  onClick={confirmarLimpeza}
                  className="rounded-lg bg-red-600 px-4 py-2 text-sm text-white hover:bg-red-700"
                >
                  Limpar conversa
                </button>
            
              </div>
            
            </div>

    </div>
  )}


    </main>

  );

}