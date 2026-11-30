export function semAcento(texto: string) {
  return texto.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();
}

function contemBusca(texto: string, busca: string) {
  const buscaLimpa = semAcento(busca.trim());
  if (buscaLimpa === "") {
    return true;
  }
  return semAcento(texto).includes(buscaLimpa);
}

// Aluno sem média ("—") devolve null para ficar sempre no fim da ordenação.
function numeroMedia(aluno: any) {
  const numero = parseFloat(String(aluno.media ?? "").replace(",", "."));
  if (isNaN(numero)) {
    return null;
  }
  return numero;
}

function compararMedia(a: any, b: any, crescente: boolean) {
  const ma = numeroMedia(a);
  const mb = numeroMedia(b);
  if (ma === null && mb === null) {
    return 0;
  }
  if (ma === null) {
    return 1;
  }
  if (mb === null) {
    return -1;
  }
  return crescente ? ma - mb : mb - ma;
}

export function filtrarAlunos(lista: any[], busca: string, turma: string, status: string, ordem: string) {
  const resultado = [];

  for (let i = 0; i < lista.length; i++) {
    const aluno = lista[i];
    let passa = true;

    const textoBusca = [aluno.nome, aluno.turma, aluno.cartao, aluno.detalhes?.matricula].join(" ");
    if (contemBusca(textoBusca, busca) === false) {
      passa = false;
    }
    if (turma !== "Todas as turmas" && aluno.turma !== turma) {
      passa = false;
    }
    if (status !== "Todos" && aluno.situacao !== status) {
      passa = false;
    }

    if (passa) {
      resultado.push(aluno);
    }
  }

  if (ordem === "Ordem alfabética") {
    resultado.sort((a, b) => a.nome.localeCompare(b.nome, "pt-BR"));
  }
  if (ordem === "Média crescente") {
    resultado.sort((a, b) => compararMedia(a, b, true));
  }
  if (ordem === "Média decrescente") {
    resultado.sort((a, b) => compararMedia(a, b, false));
  }

  return resultado;
}

export function textoDaData(data: Date) {
  const mes = String(data.getMonth() + 1).padStart(2, "0");
  const dia = String(data.getDate()).padStart(2, "0");
  return data.getFullYear() + "-" + mes + "-" + dia;
}

export function filtrarPresencas(lista: any[], busca: string, periodo: string, turma: string, status: string) {
  const resultado = [];

  const hoje = new Date();
  const textoHoje = textoDaData(hoje);
  const inicioSemana = new Date();
  inicioSemana.setDate(hoje.getDate() - ((hoje.getDay() + 6) % 7));
  const textoInicioSemana = textoDaData(inicioSemana);
  const textoMes = textoHoje.slice(0, 7);

  for (let i = 0; i < lista.length; i++) {
    const registro = lista[i];
    let passa = true;

    if (contemBusca(registro.nome ?? "", busca) === false) {
      passa = false;
    }
    if (periodo === "Hoje" && registro.data !== textoHoje) {
      passa = false;
    }
    if (periodo === "Esta semana" && (registro.data < textoInicioSemana || registro.data > textoHoje)) {
      passa = false;
    }
    if (periodo === "Este mês" && registro.data.slice(0, 7) !== textoMes) {
      passa = false;
    }
    if (turma !== "Todas as turmas" && (registro.turma || "Sem turma") !== turma) {
      passa = false;
    }
    if (status !== "Todos os status" && registro.status !== status) {
      passa = false;
    }

    if (passa) {
      resultado.push(registro);
    }
  }

  return resultado;
}

export function filtrarSalas(lista: any[], busca: string, andar: string, status: string, turma: string) {
  const resultado = [];

  for (let i = 0; i < lista.length; i++) {
    const sala = lista[i];
    let passa = true;

    if (contemBusca([sala.nome, sala.turma, sala.andar].join(" "), busca) === false) {
      passa = false;
    }
    if (andar !== "Todos os andares" && sala.andar !== andar) {
      passa = false;
    }
    if (status !== "Todos os status" && sala.cor !== status) {
      passa = false;
    }
    // A sala pode ter várias turmas ("6º A, 7º B"): compara com cada nome inteiro.
    if (turma !== "Todas as turmas") {
      const turmasDaSala = String(sala.turma ?? "").split(",").map((t: string) => t.trim());
      if (turmasDaSala.includes(turma) === false) {
        passa = false;
      }
    }

    if (passa) {
      resultado.push(sala);
    }
  }

  return resultado;
}

// Ordena as turmas pelo nome em ordem natural: 6º Ano A, 6º Ano B, 7º Ano A... 9º Ano, 1º Ano EM.
export function ordenarTurmas(lista: any[]) {
  return [...lista].sort((a, b) =>
    String(a.nome).localeCompare(String(b.nome), "pt-BR", { numeric: true })
  );
}
