package biblioteca.testes;

import biblioteca.dados.DadosCatalogo;
import biblioteca.estruturas.ListaDuplamenteEncadeada;
import biblioteca.modelo.DadosBibliograficos;
import biblioteca.modelo.Disponibilidade;
import biblioteca.modelo.EstadoConservacao;
import biblioteca.modelo.Exemplar;
import biblioteca.modelo.Titulo;
import biblioteca.servico.CampoBusca;
import biblioteca.servico.RegraNegocioException;
import biblioteca.servico.Relogio;
import biblioteca.servico.ServicoCatalogo;

import java.time.LocalDate;
import java.util.List;

/**
 * Testes da lista duplamente encadeada, dos exemplares e do serviço de catálogo.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesCatalogo}.</p>
 */
public class TestesCatalogo {

    private static int aprovados = 0;
    private static int reprovados = 0;

    /**
     * Executa todos os testes.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        lista();
        cursor();
        cadastros();
        edicaoEDesfazer();
        pesquisa();
        disponibilidadeESituacoes();
        transicoesDeSituacao();
        remocaoERestauracao();
        remocaoDeExemplar();

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.exit(1);
        }
    }

    private static void lista() {
        ListaDuplamenteEncadeada<String> l = new ListaDuplamenteEncadeada<>();
        verificar("Lista nova é vazia nos dois sentidos",
                l.estaVazia() && juntar(l).isEmpty() && juntar(l.doFimAoInicio()).isEmpty());
        verificar("Lista vazia não tem primeiro nem último",
                l.primeiro().isEmpty() && l.ultimo().isEmpty());
        for (String letra : List.of("A", "B", "C", "D")) {
            l.inserirNoFim(letra);
        }
        verificar("Primeiro e último elementos",
                l.primeiro().orElseThrow().equals("A") && l.ultimo().orElseThrow().equals("D"));
        verificar("Percurso do primeiro ao último", juntar(l).equals("ABCD"));
        verificar("Percurso do último ao primeiro", juntar(l.doFimAoInicio()).equals("DCBA"));

        l.removerLogicamente("B"::equals);
        verificar("Remoção lógica no meio", juntar(l).equals("ACD")
                && juntar(l.doFimAoInicio()).equals("DCA") && l.tamanho() == 3);
        verificar("Removido não aparece na busca", l.buscar("B"::equals).isEmpty());
        verificar("Remover de novo não faz nada",
                l.removerLogicamente("B"::equals).isEmpty() && l.tamanho() == 3);

        l.removerLogicamente("A"::equals);
        l.removerLogicamente("D"::equals);
        verificar("Remoção lógica nas duas pontas",
                juntar(l).equals("C") && juntar(l.doFimAoInicio()).equals("C"));
        verificar("Primeiro e último ignoram os removidos",
                l.primeiro().orElseThrow().equals("C") && l.ultimo().orElseThrow().equals("C"));

        l.inserirNoFim("E");
        l.restaurar("A"::equals);
        l.restaurar("B"::equals);
        l.restaurar("D"::equals);
        verificar("Restaurar devolve cada elemento à posição original", juntar(l).equals("ABCDE")
                && juntar(l.doFimAoInicio()).equals("EDCBA") && l.tamanho() == 5);
    }

    private static void cursor() {
        ListaDuplamenteEncadeada<String> l = new ListaDuplamenteEncadeada<>();
        for (String letra : List.of("A", "B", "C")) {
            l.inserirNoFim(letra);
        }
        l.removerLogicamente("B"::equals);
        ListaDuplamenteEncadeada<String>.Cursor c = l.cursor();
        verificar("Cursor não volta antes do primeiro", !c.voltar() && c.atual().equals("A"));
        verificar("Cursor avança pulando o removido", c.avancar() && c.atual().equals("C"));
        verificar("Cursor não avança depois do último", !c.avancar() && c.atual().equals("C"));
        verificar("Cursor volta pulando o removido", c.voltar() && c.atual().equals("A"));
    }

    private static void cadastros() {
        ServicoCatalogo s = catalogo();
        verificar("Carrega os 6 títulos do README", s.quantidade() == 6);
        verificar("PAT-0005 é a única cópia de Clean Code Fictício",
                s.consultarDisponibilidade("978-0003").total() == 1
                        && s.obterExemplar("PAT-0005").getTitulo().getIsbn().equals("978-0003"));
        verificar("Busca patrimonial aceita código sem traço e sem diferenciar maiúsculas",
            s.obterExemplar("pat0003").getCodigoPatrimonial().equals("PAT-0003"));
        verificar("Busca patrimonial aceita traço Unicode equivalente",
            s.obterExemplar("PAT–0003").getCodigoPatrimonial().equals("PAT-0003"));
        recusar("ISBN duplicado", () -> s.cadastrarTitulo("978-0001", dados("Outro", 2020)));
        recusar("ISBN duplicado sem o hífen", () -> s.cadastrarTitulo("9780001", dados("Outro", 2020)));
        recusar("ISBN vazio", () -> s.cadastrarTitulo(" - ", dados("Outro", 2020)));
        recusar("ISBN nulo", () -> s.cadastrarTitulo(null, dados("Outro", 2020)));
        recusar("título em branco", () -> dados("  ", 2020));
        recusar("ano além do próximo", () -> s.cadastrarTitulo("X1", dados("Outro", 2028)));
        recusar("código patrimonial duplicado em outro título",
                () -> s.cadastrarExemplar("978-0003", "pat-0001", EstadoConservacao.BOM));
        recusar("exemplar de título inexistente",
                () -> s.cadastrarExemplar("X1", "PAT-9", EstadoConservacao.BOM));
        verificar("Nada foi gravado nas recusas", s.quantidade() == 6
                && s.consultarDisponibilidade("978-0003").total() == 1);
        s.cadastrarTitulo("X1", dados("Lançamento", 2027));
        verificar("Ano seguinte ao do relógio é aceito", s.quantidade() == 7);
    }

    private static void edicaoEDesfazer() {
        ServicoCatalogo s = catalogo();
        Titulo t = s.obterPorIsbn("978-0002");
        DadosBibliograficos originais = t.getDados();

        DadosBibliograficos anteriores = s.editarTitulo("978-0002", dados("Novo nome", 2020));
        verificar("Edição altera os dados e preserva ISBN e exemplares",
                t.getDados().titulo().equals("Novo nome") && t.getIsbn().equals("978-0002")
                        && s.consultarDisponibilidade("978-0002").total() == 2);
        recusar("edição com ano inválido", () -> s.editarTitulo("978-0002", dados("Z", 1)));
        verificar("Edição recusada não altera nada", t.getDados().titulo().equals("Novo nome"));

        s.editarTitulo("978-0002", anteriores);
        verificar("Editar com os dados devolvidos desfaz a edição", t.getDados().equals(originais));
        recusar("edição de título inexistente", () -> s.editarTitulo("X", dados("Y", 2020)));
    }

    private static void pesquisa() {
        ServicoCatalogo s = catalogo();
        verificar("Pesquisa por ISBN", s.pesquisar(CampoBusca.ISBN, "9780003").tamanho() == 1);
        verificar("Pesquisa por parte do título", s.pesquisar(CampoBusca.TITULO, "DADOS").tamanho() == 1);
        verificar("Pesquisa por autor sem acento", s.pesquisar(CampoBusca.AUTOR, "alcantara").tamanho() == 2);
        verificar("Pesquisa por categoria", s.pesquisar(CampoBusca.CATEGORIA, "computacao").tamanho() == 3);
        verificar("Pesquisa por palavra-chave",
                s.pesquisar(CampoBusca.PALAVRA_CHAVE, "classico").tamanho() == 1);
        verificar("Pesquisa sem resultado", s.pesquisar(CampoBusca.TITULO, "zzz").estaVazia());
        recusar("pesquisa com termo vazio", () -> s.pesquisar(CampoBusca.TITULO, " "));
    }

    private static void disponibilidadeESituacoes() {
        ServicoCatalogo s = catalogo();
        Exemplar p6 = s.buscarExemplarDisponivel("978-0004").orElseThrow();
        Exemplar p7 = s.obterExemplar("PAT-0007");
        p6.setSituacao(Exemplar.Situacao.EMPRESTADO);
        p7.setSituacao(Exemplar.Situacao.EM_MANUTENCAO);
        verificar("Disponibilidade conta cada situação", s.consultarDisponibilidade("978-0004")
                .equals(new Disponibilidade(1, 1, 0, 1, 0, 0)));
        recusar("empréstimo de exemplar em manutenção",
                () -> p7.setSituacao(Exemplar.Situacao.EMPRESTADO));
        recusar("empréstimo de exemplar já emprestado",
                () -> p6.setSituacao(Exemplar.Situacao.EMPRESTADO));
        recusar("baixa de exemplar emprestado", () -> p6.setSituacao(Exemplar.Situacao.BAIXADO));
        recusar("manutenção de exemplar emprestado, que abriria caminho para a baixa",
                () -> p6.setSituacao(Exemplar.Situacao.EM_MANUTENCAO));
        recusar("situação nula", () -> p6.setSituacao(null));
        p6.setSituacao(Exemplar.Situacao.RESERVADO);
        recusar("baixa de exemplar separado para reserva",
                () -> p6.setSituacao(Exemplar.Situacao.BAIXADO));
        p6.setSituacao(Exemplar.Situacao.EMPRESTADO);
        verificar("Devolvido para reserva pode ser retirado",
                p6.getSituacao() == Exemplar.Situacao.EMPRESTADO);

        p7.setSituacao(Exemplar.Situacao.BAIXADO);
        verificar("Baixado sai do total", s.consultarDisponibilidade("978-0004").total() == 2);
        recusar("mudança depois da baixa", () -> p7.setSituacao(Exemplar.Situacao.DISPONIVEL));
        s.obterExemplar("PAT-0005").setSituacao(Exemplar.Situacao.PERDIDO);
        verificar("Título sem exemplar disponível", s.buscarExemplarDisponivel("978-0003").isEmpty());
    }

    /** Compara todas as combinações de situação com a máquina de estados do projeto. */
    private static void transicoesDeSituacao() {
        conferirTransicoes(Exemplar.Situacao.DISPONIVEL, "EMPRESTADO", "RESERVADO",
                "EM_MANUTENCAO", "PERDIDO", "DANIFICADO", "BAIXADO");
        conferirTransicoes(Exemplar.Situacao.EMPRESTADO, "DISPONIVEL", "RESERVADO");
        conferirTransicoes(Exemplar.Situacao.RESERVADO, "DISPONIVEL", "EMPRESTADO", "RESERVADO");
        conferirTransicoes(Exemplar.Situacao.EM_MANUTENCAO, "DISPONIVEL", "RESERVADO", "BAIXADO");
        conferirTransicoes(Exemplar.Situacao.PERDIDO, "DISPONIVEL", "RESERVADO", "BAIXADO");
        conferirTransicoes(Exemplar.Situacao.DANIFICADO, "DISPONIVEL", "RESERVADO", "BAIXADO");
        conferirTransicoes(Exemplar.Situacao.BAIXADO);
    }

    private static void conferirTransicoes(Exemplar.Situacao origem, String... permitidas) {
        boolean correto = true;
        for (Exemplar.Situacao destino : Exemplar.Situacao.values()) {
            boolean esperado = List.of(permitidas).contains(destino.name());
            correto = correto && origem.podeMudarPara(destino) == esperado;
        }
        verificar("Transições a partir de " + origem.getDescricao(), correto);
    }

    private static void remocaoERestauracao() {
        ServicoCatalogo s = catalogo();
        recusar("remoção de título com exemplares no acervo", () -> s.removerTitulo("978-0003"));

        s.obterExemplar("PAT-0005").setSituacao(Exemplar.Situacao.BAIXADO);
        recusar("remoção de título com exemplar baixado, que tem histórico",
                () -> s.removerTitulo("978-0003"));

        s.cadastrarTitulo("X1", dados("Sem exemplares", 2020));
        s.cadastrarTitulo("X2", dados("Último", 2020));
        s.removerTitulo("X1");
        verificar("Título removido sai do catálogo", s.quantidade() == 7
                && s.pesquisar(CampoBusca.ISBN, "X1").estaVazia());
        recusar("reuso do ISBN de título removido",
                () -> s.cadastrarTitulo("X1", dados("Outro", 2020)));

        s.restaurarTitulo("X1");
        ListaDuplamenteEncadeada<Titulo>.Cursor c = s.navegar();
        for (int i = 1; i < 7; i++) {
            c.avancar();
        }
        verificar("Título restaurado volta à sétima posição, antes do último",
                c.atual().getIsbn().equals("X1"));
        recusar("restauração de título que não foi removido", () -> s.restaurarTitulo("X1"));
    }

    private static void remocaoDeExemplar() {
        ServicoCatalogo s = catalogo();
        s.removerExemplar("PAT-0001");
        verificar("Exemplar removido sai do título", s.consultarDisponibilidade("978-0001").total() == 1);
        recusar("busca de exemplar removido", () -> s.obterExemplar("PAT-0001"));
        s.cadastrarExemplar("978-0002", "PAT-0001", EstadoConservacao.BOM);
        verificar("Código de exemplar removido pode ser cadastrado no título certo",
                s.obterExemplar("PAT-0001").getTitulo().getIsbn().equals("978-0002"));
        s.obterExemplar("PAT-0002").setSituacao(Exemplar.Situacao.EMPRESTADO);
        recusar("remoção de exemplar emprestado", () -> s.removerExemplar("PAT-0002"));
    }

    // -------------------------------------------------------------- apoio

    private static ServicoCatalogo catalogo() {
        ServicoCatalogo servico = new ServicoCatalogo(new Relogio(LocalDate.of(2026, 12, 1)));
        DadosCatalogo.carregar(servico);
        return servico;
    }

    private static DadosBibliograficos dados(String titulo, int ano) {
        return new DadosBibliograficos(titulo, "", "Autor", "Editora", ano, "Categoria", List.of());
    }

    private static String juntar(Iterable<String> percurso) {
        StringBuilder texto = new StringBuilder();
        for (String item : percurso) {
            texto.append(item);
        }
        return texto.toString();
    }

    private static void recusar(String descricao, Runnable operacao) {
        boolean recusou = false;
        try {
            operacao.run();
        } catch (RegraNegocioException e) {
            recusou = true;
        }
        verificar("Recusa: " + descricao, recusou);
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
