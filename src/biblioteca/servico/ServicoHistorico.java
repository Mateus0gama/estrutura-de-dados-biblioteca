package biblioteca.servico;

import biblioteca.estruturas.Pilha;
import biblioteca.modelo.Operacao;
import biblioteca.modelo.TipoOperacao;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Histórico (RF21) e desfazer (RF22). Usa duas pilhas: {@code historico} guarda todas as
 * operações e {@code pilhaDesfazer} só as reversíveis. Nada é apagado do histórico.
 */
public class ServicoHistorico {

    private static class AcaoReversivel {
        private final Operacao operacao;
        private final BooleanSupplier podeDesfazer;
        private final Runnable desfazer;

        private AcaoReversivel(Operacao operacao, BooleanSupplier podeDesfazer, Runnable desfazer) {
            this.operacao = operacao;
            this.podeDesfazer = podeDesfazer;
            this.desfazer = desfazer;
        }
    }

    private final Pilha<Operacao> historico = new Pilha<>();
    private final Pilha<AcaoReversivel> pilhaDesfazer = new Pilha<>();
    private final Relogio relogio;
    private long ultimoNumero;

    public ServicoHistorico(Relogio relogio) {
        this.relogio = Objects.requireNonNull(relogio);
    }

    /** Registra uma operação que não pode ser desfeita. O(1). */
    public Operacao registrar(TipoOperacao tipo, String chave, String descricao) {
        Operacao operacao = criar(tipo, chave, descricao, false);
        historico.empilhar(operacao);
        return operacao;
    }

    /**
     * Registra uma operação reversível. O(1).
     *
     * @param podeDesfazer verifica se o objeto ainda está como a operação deixou
     * @param desfazer     restaura o estado anterior
     */
    public Operacao registrarReversivel(TipoOperacao tipo, String chave, String descricao,
                                        BooleanSupplier podeDesfazer, Runnable desfazer) {
        Objects.requireNonNull(podeDesfazer);
        Objects.requireNonNull(desfazer);
        if (tipo == TipoOperacao.DESFAZER) {
            throw new IllegalArgumentException("Um desfazer não pode ser desfeito.");
        }
        Operacao operacao = criar(tipo, chave, descricao, true);
        historico.empilhar(operacao);
        pilhaDesfazer.empilhar(new AcaoReversivel(operacao, podeDesfazer, desfazer));
        return operacao;
    }

    /**
     * Desfaz a operação do topo da pilha de desfazer. Se o objeto foi alterado depois dela,
     * a operação é recusada e retirada da pilha. O(h), sendo h os registros feitos depois dela.
     *
     * @throws RegraNegocioException se não houver o que desfazer ou se não for mais possível
     */
    public Operacao desfazerUltimaOperacao() {
        if (pilhaDesfazer.estaVazia()) {
            throw new RegraNegocioException("Não há operação para desfazer.");
        }
        AcaoReversivel ultima = pilhaDesfazer.espiar();
        Operacao original = ultima.operacao;

        if (foiAlteradaDepois(original) || !ultima.podeDesfazer.getAsBoolean()) {
            pilhaDesfazer.desempilhar();
            throw new RegraNegocioException("A operação #" + original.getNumero() + " ("
                    + original.getTipo() + ") não pode mais ser desfeita, porque "
                    + original.getChave() + " foi alterado depois dela. Ela foi retirada da"
                    + " lista de desfazer.");
        }

        ultima.desfazer.run();
        pilhaDesfazer.desempilhar();
        return registrar(TipoOperacao.DESFAZER, original.getChave(),
                "Desfeita a operação #" + original.getNumero() + " (" + original.getTipo() + ").");
    }

    private boolean foiAlteradaDepois(Operacao original) {
        for (Operacao operacao : historico) {
            if (operacao == original) {
                return false;
            }
            if (operacao.getChave().equals(original.getChave())
                    && !operacao.isReversivel()
                    && operacao.getTipo() != TipoOperacao.DESFAZER) {
                return true;
            }
        }
        return false;
    }

    private Operacao criar(TipoOperacao tipo, String chave, String descricao, boolean reversivel) {
        Objects.requireNonNull(tipo);
        return new Operacao(++ultimoNumero, relogio.hoje(), tipo,
                Validacao.textoObrigatorio(chave, "Objeto da operação"),
                Validacao.textoObrigatorio(descricao, "Descrição da operação"),
                reversivel);
    }

    /** Histórico do mais recente para o mais antigo. O(n). */
    public Iterable<Operacao> listarHistorico() {
        return historico::iterator;
    }

    /** O(1). */
    public int quantidade() {
        return historico.tamanho();
    }

    /** O(1). */
    public boolean temOperacaoReversivel() {
        return !pilhaDesfazer.estaVazia();
    }
}
