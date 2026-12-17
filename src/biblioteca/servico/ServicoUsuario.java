package biblioteca.servico;

import biblioteca.modelo.Usuario;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Serviço de usuários: cadastro, edição, consulta, situação e bloqueio
 * (RF03 e RF04, parte de usuários).
 *
 * <p><b>Invariante:</b> não existem dois usuários com a mesma matrícula.
 * Isso é garantido em {@link #cadastrar}, único ponto de entrada de novos
 * usuários.</p>
 *
 * <p><b>Decisão de implementação:</b> os usuários ficam em um
 * {@link LinkedHashMap} indexado pela matrícula. Isso dá busca e verificação
 * de unicidade em O(1) em média, e a listagem preserva a ordem de cadastro.
 * As estruturas obrigatórias do projeto (lista duplamente encadeada, fila e
 * pilha) são usadas nos módulos de catálogo, reservas e histórico.</p>
 *
 * <p>Usuários nunca são removidos, apenas inativados, para preservar o
 * histórico de empréstimos.</p>
 */
public class ServicoUsuario {

    /** Usuários cadastrados, indexados pela matrícula (já sem espaços nas pontas). */
    private final Map<String, Usuario> usuarios = new LinkedHashMap<>();

    /**
     * Cadastra um novo usuário (RF03). Ele nasce ativo e sem bloqueio.
     *
     * <p>Complexidade: O(1) em média.</p>
     *
     * @param matricula  matrícula única (letras e números, 3 a 20 caracteres)
     * @param nome       nome completo
     * @param cursoSetor curso ou setor
     * @param contato    contato fictício
     * @return o usuário cadastrado
     * @throws RegraNegocioException se algum dado for inválido ou se já existir
     *                               usuário com a mesma matrícula
     */
    public Usuario cadastrar(String matricula, String nome, String cursoSetor, String contato) {
        Usuario novo = new Usuario(matricula, nome, cursoSetor, contato);
        if (usuarios.containsKey(novo.getMatricula())) {
            throw new RegraNegocioException(
                    "Já existe um usuário com a matrícula " + novo.getMatricula() + ".");
        }
        usuarios.put(novo.getMatricula(), novo);
        return novo;
    }

    /**
     * Edita os dados de um usuário (RF04). A matrícula não muda.
     *
     * <p>Complexidade: O(1) em média.</p>
     *
     * @param matricula  matrícula do usuário a editar
     * @param nome       novo nome
     * @param cursoSetor novo curso ou setor
     * @param contato    novo contato
     * @return o usuário já atualizado
     * @throws RegraNegocioException se o usuário não existir ou se algum dado
     *                               for inválido (nesse caso nada é alterado)
     */
    public Usuario editar(String matricula, String nome, String cursoSetor, String contato) {
        Usuario usuario = obterPorMatricula(matricula);
        usuario.editarDados(nome, cursoSetor, contato);
        return usuario;
    }

    /**
     * Busca um usuário sem lançar erro quando ele não existe.
     *
     * <p>Complexidade: O(1) em média.</p>
     *
     * @param matricula matrícula procurada (espaços nas pontas são ignorados)
     * @return o usuário, ou vazio se não houver cadastro com essa matrícula
     */
    public Optional<Usuario> buscarPorMatricula(String matricula) {
        if (matricula == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(usuarios.get(matricula.trim()));
    }

    /**
     * Obtém um usuário que deve existir. É o método que os demais módulos
     * (empréstimos, reservas) devem usar para validar a matrícula informada.
     *
     * <p>Complexidade: O(1) em média.</p>
     *
     * @param matricula matrícula procurada
     * @return o usuário encontrado
     * @throws RegraNegocioException se não houver usuário com essa matrícula
     */
    public Usuario obterPorMatricula(String matricula) {
        return buscarPorMatricula(matricula).orElseThrow(() ->
                new RegraNegocioException("Usuário não encontrado: matrícula "
                        + (matricula == null ? "(vazia)" : matricula.trim()) + "."));
    }

    /**
     * Informa se há usuário com a matrícula dada.
     *
     * @param matricula matrícula procurada
     * @return {@code true} se existir
     */
    public boolean existe(String matricula) {
        return buscarPorMatricula(matricula).isPresent();
    }

    /**
     * Lista todos os usuários, na ordem de cadastro.
     *
     * <p>Complexidade: O(n). Retorna uma cópia somente leitura, para que quem
     * chama não consiga alterar o cadastro por fora do serviço.</p>
     *
     * @return lista não modificável dos usuários
     */
    public List<Usuario> listar() {
        return Collections.unmodifiableList(new ArrayList<>(usuarios.values()));
    }

    /** @return quantidade de usuários cadastrados */
    public int quantidade() {
        return usuarios.size();
    }

    // ------------------------------------------------ situação e bloqueio

    /**
     * Ativa um usuário.
     *
     * @param matricula matrícula do usuário
     * @throws RegraNegocioException se o usuário não existir
     */
    public void ativar(String matricula) {
        obterPorMatricula(matricula).ativar();
    }

    /**
     * Inativa um usuário. O cadastro é mantido para preservar o histórico, mas
     * ele não poderá emprestar nem retirar reservas.
     *
     * @param matricula matrícula do usuário
     * @throws RegraNegocioException se o usuário não existir
     */
    public void inativar(String matricula) {
        obterPorMatricula(matricula).inativar();
    }

    /**
     * Bloqueia um usuário (por exemplo, por multa pendente).
     *
     * @param matricula matrícula do usuário
     * @throws RegraNegocioException se o usuário não existir
     */
    public void bloquear(String matricula) {
        obterPorMatricula(matricula).bloquear();
    }

    /**
     * Remove o bloqueio de um usuário.
     *
     * @param matricula matrícula do usuário
     * @throws RegraNegocioException se o usuário não existir
     */
    public void desbloquear(String matricula) {
        obterPorMatricula(matricula).desbloquear();
    }
}
