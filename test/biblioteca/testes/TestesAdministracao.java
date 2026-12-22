package biblioteca.testes;

import biblioteca.dados.DadosCatalogo;
import biblioteca.estruturas.Pilha;
import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Exemplar.Situacao;
import biblioteca.modelo.IdentificacaoExemplar;
import biblioteca.modelo.Operacao;
import biblioteca.modelo.TipoOperacao;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoAdministracao;
import biblioteca.servico.ServicoCatalogo;
import biblioteca.servico.ServicoHistorico;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/** Testes da pilha, do histórico, do desfazer e da administração de exemplares. */
public class TestesAdministracao {

    private static int aprovados = 0;
    private static int reprovados = 0;

    private static ServicoCatalogo catalogo;
    private static ServicoHistorico historico;
    private static ServicoAdministracao adm;

    public static void main(String[] args) {
        pilha();
        identificacaoExemplar();
        marcacoes();
        retornoAoAcervo();
        baixa();
        historicoLifo();
        desfazerMarcacoes();
        desfazerEdicao();
        desfazerCadastros();
        desfazerBloqueadoPorOperacaoPosterior();
        desfazerComCirculacao();

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.exit(1);
        }
    }

    private static void pilha() {
        Pilha<Integer> p = new Pilha<>();
        verificar("Pilha nova é vazia", p.estaVazia() && p.tamanho() == 0);
        recusar("Espiar pilha vazia", NoSuchElementException.class, p::espiar);
        recusar("Desempilhar pilha vazia", NoSuchElementException.class, p::desempilhar);
        recusar("Empilhar nulo", IllegalArgumentException.class, () -> p.empilhar(null));

        p.empilhar(10);
        p.empilhar(20);
        p.empilhar(30);
        verificar("Espiar mostra o último sem retirar", p.espiar() == 30 && p.tamanho() == 3);
        StringBuilder ordem = new StringBuilder();
        for (int n : p) {
            ordem.append(n).append(' ');
        }
        verificar("Percurso vai do topo à base sem alterar a pilha",
                ordem.toString().equals("30 20 10 ") && p.tamanho() == 3);
        verificar("Desempilhar segue LIFO",
                p.desempilhar() == 30 && p.desempilhar() == 20 && p.desempilhar() == 10 && p.estaVazia());
    }

    private static void identificacaoExemplar() {
        novoAmbiente();
        IdentificacaoExemplar identificacao = adm.identificarExemplar("pat0003");
        verificar("Identificação associa patrimônio do exemplar e ISBN do título",
                identificacao.codigoPatrimonial().equals("PAT-0003")
                        && identificacao.isbn().equals("978-0002"));
    }

    private static void marcacoes() {
        novoAmbiente();
        adm.registrarPerda("PAT-0007");
        adm.registrarDano("PAT-0008");
        adm.registrarManutencao("pat-0006");
        verificar("RF19: exemplares marcados como perdido, danificado e em manutenção",
                situacao("PAT-0007") == Situacao.PERDIDO
                        && situacao("PAT-0008") == Situacao.DANIFICADO
                        && situacao("PAT-0006") == Situacao.EM_MANUTENCAO);
        verificar("RF19: título sem exemplar disponível para empréstimo",
                catalogo.buscarExemplarDisponivel("978-0004").isEmpty());

        novoAmbiente();
        catalogo.obterExemplar("PAT-0001").setSituacao(Situacao.EMPRESTADO);
        catalogo.obterExemplar("PAT-0002").setSituacao(Situacao.RESERVADO);
        recusar("RF19: marcar exemplar emprestado", RegraNegocioException.class,
                () -> adm.registrarDano("PAT-0001"));
        recusar("RF19: marcar exemplar reservado", RegraNegocioException.class,
                () -> adm.registrarManutencao("PAT-0002"));
        verificar("Operações recusadas não entram no histórico", historico.quantidade() == 0);
    }

    private static void retornoAoAcervo() {
        novoAmbiente();
        adm.registrarManutencao("PAT-0001");
        adm.registrarRetornoAoAcervo("PAT-0001");
        verificar("Exemplar volta da manutenção para o acervo", situacao("PAT-0001") == Situacao.DISPONIVEL);
        recusar("Retorno ao acervo de exemplar já disponível", RegraNegocioException.class,
                () -> adm.registrarRetornoAoAcervo("PAT-0001"));
    }

    private static void baixa() {
        novoAmbiente();
        Exemplar exemplar = catalogo.obterExemplar("PAT-0001");
        int total = catalogo.consultarDisponibilidade("978-0001").total();
        adm.registrarBaixa("pat-0001");
        verificar("RF20: exemplar baixado continua cadastrado",
                catalogo.obterExemplar("PAT-0001") == exemplar && exemplar.getSituacao() == Situacao.BAIXADO);
        verificar("RF20: exemplar baixado sai do total do título",
                catalogo.consultarDisponibilidade("978-0001").total() == total - 1);
        recusar("RF20: baixa repetida", RegraNegocioException.class, () -> adm.registrarBaixa("PAT-0001"));
        recusar("RF20: baixa não entra no desfazer", RegraNegocioException.class,
                historico::desfazerUltimaOperacao);

        novoAmbiente();
        catalogo.obterExemplar("PAT-0001").setSituacao(Situacao.EMPRESTADO);
        catalogo.obterExemplar("PAT-0002").setSituacao(Situacao.RESERVADO);
        recusar("RF20: baixa de exemplar emprestado", RegraNegocioException.class,
                () -> adm.registrarBaixa("PAT-0001"));
        recusar("RF20: baixa de exemplar reservado", RegraNegocioException.class,
                () -> adm.registrarBaixa("PAT-0002"));
    }

    private static void historicoLifo() {
        novoAmbiente();
        adm.registrarDano("PAT-0001");
        adm.registrarPerda("PAT-0002");
        adm.registrarBaixa("PAT-0003");
        StringBuilder numeros = new StringBuilder();
        for (Operacao op : historico.listarHistorico()) {
            numeros.append(op.getNumero()).append(' ');
        }
        verificar("RF21: histórico do mais recente ao mais antigo", numeros.toString().equals("3 2 1 "));
        verificar("RF21: listar não apaga o histórico", historico.quantidade() == 3);
    }

    private static void desfazerMarcacoes() {
        novoAmbiente();
        adm.registrarPerda("PAT-0001");
        adm.registrarDano("PAT-0002");
        adm.registrarManutencao("PAT-0003");
        historico.desfazerUltimaOperacao();
        boolean primeiro = situacao("PAT-0003") == Situacao.DISPONIVEL
                && situacao("PAT-0002") == Situacao.DANIFICADO;
        historico.desfazerUltimaOperacao();
        historico.desfazerUltimaOperacao();
        verificar("RF22: desfaz as marcações em ordem LIFO", primeiro
                && situacao("PAT-0002") == Situacao.DISPONIVEL
                && situacao("PAT-0001") == Situacao.DISPONIVEL);
        verificar("RF22: desfazer registra no histórico sem apagar nada",
                historico.quantidade() == 6 && !historico.temOperacaoReversivel());
    }

    private static void desfazerEdicao() {
        novoAmbiente();
        DadosBibliograficos antes = catalogo.obterPorIsbn("978-0001").getDados();
        adm.editarTitulo("978-0001", dados("Título temporário"));
        historico.desfazerUltimaOperacao();
        verificar("RF22: desfazer edição restaura os dados anteriores",
                catalogo.obterPorIsbn("978-0001").getDados().equals(antes));

        novoAmbiente();
        adm.editarTitulo("978-0001", catalogo.obterPorIsbn("978-0001").getDados());
        verificar("Edição sem mudança não entra no histórico", historico.quantidade() == 0);
    }

    private static void desfazerCadastros() {
        novoAmbiente();
        adm.cadastrarTitulo("NOVO-001", dados("Novo"));
        adm.cadastrarExemplar("NOVO-001", "PAT-NOVO", EstadoConservacao.BOM);
        historico.desfazerUltimaOperacao();
        recusar("RF22: desfazer cadastro remove o exemplar", RegraNegocioException.class,
                () -> catalogo.obterExemplar("PAT-NOVO"));
        historico.desfazerUltimaOperacao();
        recusar("RF22: desfazer cadastro remove o título", RegraNegocioException.class,
                () -> catalogo.obterPorIsbn("NOVO-001"));
        adm.cadastrarExemplar("978-0001", "PAT-NOVO", EstadoConservacao.BOM);
        verificar("Código de exemplar desfeito pode ser cadastrado de novo",
                catalogo.obterExemplar("PAT-NOVO").getTitulo().getIsbn().equals("978-0001"));
    }

    private static void desfazerBloqueadoPorOperacaoPosterior() {
        novoAmbiente();
        adm.registrarManutencao("PAT-0002");
        adm.registrarDano("PAT-0001");
        adm.registrarBaixa("PAT-0001");
        recusar("RF22: baixa posterior impede desfazer o dano", RegraNegocioException.class,
                historico::desfazerUltimaOperacao);
        verificar("Exemplar baixado continua baixado", situacao("PAT-0001") == Situacao.BAIXADO);
        historico.desfazerUltimaOperacao();
        verificar("Operação bloqueada sai da pilha e o desfazer passa para a anterior",
                situacao("PAT-0002") == Situacao.DISPONIVEL);
    }

    private static void desfazerComCirculacao() {
        novoAmbiente();
        Exemplar e = adm.cadastrarExemplar("978-0001", "PAT-NOVO", EstadoConservacao.BOM);
        e.setSituacao(Situacao.EMPRESTADO);
        historico.registrar(TipoOperacao.EMPRESTIMO, ServicoAdministracao.chaveExemplar("PAT-NOVO"), "Empréstimo");
        e.setSituacao(Situacao.DISPONIVEL);
        historico.registrar(TipoOperacao.DEVOLUCAO, ServicoAdministracao.chaveExemplar("PAT-NOVO"), "Devolução");
        recusar("RF22: exemplar que já circulou não pode ter o cadastro desfeito",
                RegraNegocioException.class, historico::desfazerUltimaOperacao);
        verificar("Exemplar continua no catálogo", catalogo.obterExemplar("PAT-NOVO") == e);

        novoAmbiente();
        adm.registrarDano("PAT-0001");
        historico.registrar(TipoOperacao.EMPRESTIMO, ServicoAdministracao.chaveExemplar("PAT-0002"), "Empréstimo");
        historico.desfazerUltimaOperacao();
        verificar("Empréstimo de outro exemplar não impede o desfazer",
                situacao("PAT-0001") == Situacao.DISPONIVEL);
    }

    private static void novoAmbiente() {
        Relogio relogio = new Relogio(LocalDate.of(2026, 12, 20));
        catalogo = new ServicoCatalogo(relogio);
        DadosCatalogo.carregar(catalogo);
        historico = new ServicoHistorico(relogio);
        adm = new ServicoAdministracao(catalogo, historico);
    }

    private static Situacao situacao(String codigo) {
        return catalogo.obterExemplar(codigo).getSituacao();
    }

    private static DadosBibliograficos dados(String titulo) {
        return new DadosBibliograficos(titulo, "", "Autor", "Editora", 2025, "Teste", List.of());
    }

    private static void recusar(String descricao, Class<? extends Exception> esperada, Runnable operacao) {
        try {
            operacao.run();
            verificar(descricao + " (deveria ser recusado)", false);
        } catch (Exception e) {
            verificar(descricao + " é recusado", esperada.isInstance(e));
        }
    }

    private static void verificar(String descricao, boolean condicao) {
        if (condicao) {
            aprovados++;
            System.out.println("[OK]    " + descricao);
        } else {
            reprovados++;
            System.out.println("[FALHA] " + descricao);
        }
    }
}
