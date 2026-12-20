package biblioteca.interfaceconsole;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Leitura validada de dados pelo console, usada por todos os menus.
 *
 * <p>Cada método {@code ler...} <b>repete a pergunta</b> até receber um valor
 * válido, mostrando uma mensagem compreensível a cada tentativa inválida.
 * Assim, uma digitação errada nunca derruba o programa (recuperação de erros
 * previsíveis).</p>
 *
 * <p>Esta classe só trata do <b>formato</b> do dado (é um número? é uma data
 * real?). As <b>regras de negócio</b> (matrícula duplicada, exemplar
 * indisponível...) ficam nos serviços, que lançam
 * {@code RegraNegocioException}.</p>
 *
 * <p>Decisão de implementação: a entrada e a saída são recebidas no
 * construtor, em vez de usar {@code System.in} e {@code System.out}
 * diretamente. Isso permite testar a classe automaticamente, simulando a
 * digitação do usuário.</p>
 */
public class Entrada {

    /** Formato de data aceito e exibido no sistema: dia/mês/ano. */
    public static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final BufferedReader leitor;
    private final PrintStream saida;

    /** Cria uma entrada ligada ao teclado ({@code System.in}) e à tela ({@code System.out}). */
    public Entrada() {
        this(System.in, System.out);
    }

    /**
     * Cria uma entrada com fontes personalizadas (útil em testes).
     *
     * @param origem fonte dos dados digitados
     * @param saida  destino das mensagens e perguntas
     */
    public Entrada(InputStream origem, PrintStream saida) {
        this.leitor = new BufferedReader(new InputStreamReader(origem, StandardCharsets.UTF_8));
        this.saida = saida;
    }

    // ------------------------------------------------------------ textos

    /**
     * Lê um texto que não pode ficar vazio.
     *
     * @param pergunta texto exibido antes da leitura
     * @return o texto digitado, sem espaços nas pontas
     * @throws IllegalStateException se a entrada for encerrada
     */
    public String lerTextoObrigatorio(String pergunta) {
        while (true) {
            String texto = lerLinha(pergunta);
            if (!texto.isEmpty()) {
                return texto;
            }
            erro("Este campo é obrigatório. Tente novamente.");
        }
    }

    /**
     * Lê um texto que pode ficar vazio (campo opcional, como o subtítulo).
     *
     * @param pergunta texto exibido antes da leitura
     * @return o texto digitado, ou string vazia se o usuário só apertou ENTER
     * @throws IllegalStateException se a entrada for encerrada
     */
    public String lerTextoOpcional(String pergunta) {
        return lerLinha(pergunta);
    }

    // ----------------------------------------------------------- números

    /**
     * Lê um número inteiro dentro de um intervalo. Também serve para ler a
     * opção escolhida em um menu.
     *
     * @param pergunta texto exibido antes da leitura
     * @param minimo   menor valor aceito (inclusive)
     * @param maximo   maior valor aceito (inclusive)
     * @return o inteiro digitado, dentro do intervalo
     * @throws IllegalStateException se a entrada for encerrada
     */
    public int lerInteiro(String pergunta, int minimo, int maximo) {
        while (true) {
            String texto = lerLinha(pergunta);
            try {
                int valor = Integer.parseInt(texto);
                if (valor >= minimo && valor <= maximo) {
                    return valor;
                }
                erro("Digite um valor entre " + minimo + " e " + maximo + ".");
            } catch (NumberFormatException e) {
                erro("Valor inválido. Digite um número inteiro.");
            }
        }
    }

    /**
     * Lê um número decimal (aceita vírgula ou ponto, como em 1,50 ou 1.50).
     *
     * @param pergunta texto exibido antes da leitura
     * @param minimo   menor valor aceito (inclusive)
     * @return o número digitado, maior ou igual a {@code minimo}
     * @throws IllegalStateException se a entrada for encerrada
     */
    public double lerDecimal(String pergunta, double minimo) {
        while (true) {
            String texto = lerLinha(pergunta).replace(',', '.');
            try {
                double valor = Double.parseDouble(texto);
                if (Double.isNaN(valor) || Double.isInfinite(valor)) {
                    erro("Valor inválido. Digite um número, por exemplo 1,50.");
                } else if (valor >= minimo) {
                    return valor;
                } else {
                    erro("Digite um valor maior ou igual a " + minimo + ".");
                }
            } catch (NumberFormatException e) {
                erro("Valor inválido. Digite um número, por exemplo 1,50.");
            }
        }
    }

    // ------------------------------------------------------------- datas

    /**
     * Lê uma data no formato dd/MM/aaaa. Datas inexistentes (como 31/02/2026)
     * são recusadas.
     *
     * @param pergunta texto exibido antes da leitura
     * @return a data digitada
     * @throws IllegalStateException se a entrada for encerrada
     */
    public LocalDate lerData(String pergunta) {
        while (true) {
            String texto = lerLinha(pergunta);
            try {
                return LocalDate.parse(texto, FORMATO_DATA);
            } catch (DateTimeParseException e) {
                erro("Data inválida. Use o formato dd/mm/aaaa, por exemplo 25/12/2026.");
            }
        }
    }

    // --------------------------------------------------------- confirmação

    /**
     * Faz uma pergunta de sim ou não.
     *
     * @param pergunta texto exibido (o sufixo "(S/N)" é acrescentado)
     * @return {@code true} para S/SIM, {@code false} para N/NAO/NÃO
     * @throws IllegalStateException se a entrada for encerrada
     */
    public boolean confirmar(String pergunta) {
        while (true) {
            String resposta = lerLinha(pergunta + " (S/N):").toLowerCase();
            if (resposta.equals("s") || resposta.equals("sim")) {
                return true;
            }
            if (resposta.equals("n") || resposta.equals("nao") || resposta.equals("não")) {
                return false;
            }
            erro("Responda com S ou N.");
        }
    }

    /**
     * Pausa até o usuário apertar ENTER, para dar tempo de ler uma tela.
     *
     * @throws IllegalStateException se a entrada for encerrada
     */
    public void pausar() {
        lerLinha("Pressione ENTER para continuar...");
    }

    // ------------------------------------------------------------- saída

    /**
     * Exibe uma mensagem informativa.
     *
     * @param mensagem texto a exibir
     */
    public void info(String mensagem) {
        saida.println(mensagem);
    }

    /**
     * Exibe uma mensagem de erro de forma padronizada. Os menus usam este
     * método ao capturar uma {@code RegraNegocioException}.
     *
     * @param mensagem texto do erro
     */
    public void erro(String mensagem) {
        saida.println("[ERRO] " + mensagem);
    }

    // ------------------------------------------------------------ apoio

    /**
     * Mostra a pergunta e lê uma linha.
     *
     * @param pergunta texto exibido antes da leitura
     * @return a linha digitada, sem espaços nas pontas
     * @throws IllegalStateException se não houver mais entrada (fim do
     *                               arquivo ou janela fechada) ou se ocorrer
     *                               erro de leitura
     */
    private String lerLinha(String pergunta) {
        saida.print(pergunta + " ");
        saida.flush();
        try {
            String linha = leitor.readLine();
            if (linha == null) {
                throw new IllegalStateException("Entrada encerrada.");
            }
            return linha.trim();
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler a entrada: " + e.getMessage(), e);
        }
    }
}
