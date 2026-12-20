package biblioteca.testes;

import biblioteca.interfaceconsole.Entrada;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/**
 * Testes da leitura validada do console. Simulam o usuário digitando e
 * verificam que valores inválidos são recusados e a pergunta é repetida.
 *
 * <p>Execução: {@code java -cp out biblioteca.testes.TestesEntrada}.</p>
 */
public class TestesEntrada {

    private static int aprovados = 0;
    private static int reprovados = 0;

    /**
     * Executa todos os testes.
     *
     * @param args não utilizados
     */
    public static void main(String[] args) {
        textoObrigatorioRepeteAteDigitar();
        textoOpcionalAceitaVazio();
        inteiroRecusaLetrasEForaDoIntervalo();
        decimalAceitaVirgulaEPonto();
        decimalRecusaInvalidoEAbaixoDoMinimo();
        dataRecusaInvalidasEInexistentes();
        confirmarAceitaSimENao();
        fimDaEntradaLancaErroEmVezDeRepetirParaSempre();

        System.out.println();
        System.out.println("Resultado: " + aprovados + " aprovado(s), " + reprovados + " reprovado(s).");
        if (reprovados > 0) {
            System.exit(1);
        }
    }

    /** Cria uma Entrada que "digita" as linhas dadas; a tela fica no buffer. */
    private static Entrada simular(ByteArrayOutputStream tela, String... linhas) {
        String texto = String.join("\n", linhas) + (linhas.length > 0 ? "\n" : "");
        return new Entrada(new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(tela, true, StandardCharsets.UTF_8));
    }

    private static void textoObrigatorioRepeteAteDigitar() {
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        Entrada e = simular(tela, "", "   ", "  Maria  ");
        String r = e.lerTextoObrigatorio("Nome:");
        verificar("Texto obrigatório ignora vazios e remove espaços nas pontas", r.equals("Maria"));
        verificar("Texto obrigatório mostra erro a cada tentativa vazia",
                contar(tela.toString(StandardCharsets.UTF_8), "[ERRO]") == 2);
    }

    private static void textoOpcionalAceitaVazio() {
        Entrada e = simular(new ByteArrayOutputStream(), "");
        verificar("Texto opcional aceita ENTER vazio", e.lerTextoOpcional("Subtítulo:").isEmpty());
    }

    private static void inteiroRecusaLetrasEForaDoIntervalo() {
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        Entrada e = simular(tela, "abc", "", "9", "-1", "3");
        int r = e.lerInteiro("Opção:", 0, 5);
        verificar("Inteiro recusa letras, vazio e fora do intervalo, e aceita 3", r == 3);
        verificar("Inteiro mostrou 4 erros antes de aceitar",
                contar(tela.toString(StandardCharsets.UTF_8), "[ERRO]") == 4);
        Entrada limite = simular(new ByteArrayOutputStream(), "0");
        verificar("Inteiro aceita o limite inferior (0)", limite.lerInteiro("Opção:", 0, 5) == 0);
    }

    private static void decimalAceitaVirgulaEPonto() {
        Entrada e1 = simular(new ByteArrayOutputStream(), "1,50");
        Entrada e2 = simular(new ByteArrayOutputStream(), "2.75");
        verificar("Decimal aceita vírgula (1,50)", e1.lerDecimal("Multa:", 0) == 1.50);
        verificar("Decimal aceita ponto (2.75)", e2.lerDecimal("Multa:", 0) == 2.75);
    }

    private static void decimalRecusaInvalidoEAbaixoDoMinimo() {
        Entrada e = simular(new ByteArrayOutputStream(), "abc", "-2", "NaN", "Infinity", "0");
        verificar("Decimal recusa texto, negativo, NaN e infinito, e aceita 0",
                e.lerDecimal("Multa:", 0) == 0.0);
    }

    private static void dataRecusaInvalidasEInexistentes() {
        ByteArrayOutputStream tela = new ByteArrayOutputStream();
        Entrada e = simular(tela, "abc", "2026-12-25", "31/02/2026", "25/13/2026", "25/12/2026");
        LocalDate r = e.lerData("Data:");
        verificar("Data recusa formato errado e datas inexistentes, e aceita 25/12/2026",
                r.equals(LocalDate.of(2026, 12, 25)));
        verificar("Data mostrou 4 erros antes de aceitar",
                contar(tela.toString(StandardCharsets.UTF_8), "[ERRO]") == 4);
        Entrada bissexto = simular(new ByteArrayOutputStream(), "29/02/2028");
        verificar("Data aceita 29/02 em ano bissexto", bissexto.lerData("Data:").equals(LocalDate.of(2028, 2, 29)));
    }

    private static void confirmarAceitaSimENao() {
        Entrada e = simular(new ByteArrayOutputStream(), "talvez", "S", "nao", "SIM", "Não");
        verificar("Confirmar recusa 'talvez' e aceita S", e.confirmar("Continuar?"));
        verificar("Confirmar aceita 'nao' como não", !e.confirmar("Continuar?"));
        verificar("Confirmar aceita 'SIM' em maiúsculas", e.confirmar("Continuar?"));
        verificar("Confirmar aceita 'Não' com acento", !e.confirmar("Continuar?"));
    }

    private static void fimDaEntradaLancaErroEmVezDeRepetirParaSempre() {
        Entrada e = simular(new ByteArrayOutputStream(), "abc");
        boolean lancou = false;
        try {
            e.lerInteiro("Opção:", 0, 5);
        } catch (IllegalStateException ex) {
            lancou = true;
        }
        verificar("Fim da entrada lança IllegalStateException (não trava em laço infinito)", lancou);
    }

    // ------------------------------------------------------------ apoio

    private static int contar(String texto, String trecho) {
        int total = 0;
        int pos = 0;
        while ((pos = texto.indexOf(trecho, pos)) >= 0) {
            total++;
            pos += trecho.length();
        }
        return total;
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
