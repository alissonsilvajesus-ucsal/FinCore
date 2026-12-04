package fincore;

import conectaBD.ConectaPostgres;
import fincore.dao.ClienteDAO;
import fincore.dao.ConsultaDAO;
import fincore.dao.ContaDAO;
import fincore.dao.ObjetosBancoDAO;
import fincore.dao.RecursosAvancadosDAO;
import fincore.modelo.Cliente;
import fincore.modelo.Conta;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Scanner;

public class Main {

    private static final Scanner sc = new Scanner(System.in);
    private static final String URL = "jdbc:postgresql://localhost:5432/fincore";
    private static final String USUARIO = "postgres";
    private static final String SENHA = "1234";

    private static ClienteDAO clienteDAO;
    private static ContaDAO contaDAO;
    private static ConsultaDAO consultaDAO;
    private static ObjetosBancoDAO objetosDAO;
    private static RecursosAvancadosDAO recursosDAO;

    public static void main(String[] args) {
        ConectaPostgres banco = new ConectaPostgres();
        banco.Conectar(URL, USUARIO, SENHA);
        if (banco.getConexao() == null) {
            System.out.println("Sem conexao com o banco. Confira URL, usuario e senha no Main.");
            return;
        }

        clienteDAO = new ClienteDAO(banco);
        contaDAO = new ContaDAO(banco);
        consultaDAO = new ConsultaDAO(banco);
        objetosDAO = new ObjetosBancoDAO(banco);
        recursosDAO = new RecursosAvancadosDAO(banco);

        int opcao;
        do {
            mostrarMenu();
            opcao = lerInt("Opcao: ");
            System.out.println();
            try {
                executar(opcao);
            } catch (SQLException e) {
                System.out.println("Erro do banco: " + primeiraLinha(e.getMessage()));
            }
            System.out.println();
        } while (opcao != 0);
        banco.Desconectar();
    }

    private static void mostrarMenu() {
        System.out.println("============ FinCore ============");
        System.out.println(" CLIENTES");
        System.out.println("  1 - Listar clientes");
        System.out.println("  2 - Inserir cliente");
        System.out.println("  3 - Atualizar cliente");
        System.out.println("  4 - Excluir cliente");
        System.out.println(" CONTAS");
        System.out.println("  5 - Listar contas");
        System.out.println("  6 - Abrir conta");
        System.out.println("  7 - Alterar limite do cheque especial");
        System.out.println("  8 - Alterar status da conta");
        System.out.println("  9 - Excluir conta");
        System.out.println(" CONSULTAS");
        System.out.println(" 10 - Extrato detalhado");
        System.out.println(" 11 - Limite dos cartoes de credito");
        System.out.println(" 12 - Volume por meio de pagamento ");
        System.out.println(" 13 - Investidores acima de um valor ");
        System.out.println(" VIEW / FUNCTION / PROCEDURE");
        System.out.println(" 14 - Saldo consolidado por cliente ");
        System.out.println(" 15 - Calcular rendimento de uma aplicacao ");
        System.out.println(" 16 - Carteira de investimentos ");
        System.out.println(" 17 - Transferencia entre contas ");
        System.out.println(" 18 - Criar/recriar view, function e procedure");
        System.out.println("  0 - Sair");
    }

    private static void executar(int opcao) throws SQLException {
        switch (opcao) {
            case 1 -> clienteDAO.listar().forEach(System.out::println);
            case 2 -> inserirCliente();
            case 3 -> atualizarCliente();
            case 4 -> excluirCliente();
            case 5 -> contaDAO.listar().forEach(System.out::println);
            case 6 -> abrirConta();
            case 7 -> {
                int id = lerInt("Id da conta: ");
                BigDecimal limite = lerValor("Novo limite: ");
                informar(contaDAO.atualizarLimite(id, limite), "Limite atualizado.");
            }
            case 8 -> {
                int id = lerInt("Id da conta: ");
                String status = lerTexto("Novo status (ATIVA, BLOQUEADA, ENCERRADA): ");
                informar(contaDAO.atualizarStatus(id, status), "Status atualizado.");
            }
            case 9 -> informar(contaDAO.excluir(lerInt("Id da conta: ")), "Conta excluida.");
            case 10 -> consultaDAO.extrato();
            case 11 -> consultaDAO.limiteCartoes();
            case 12 -> consultaDAO.volumePorMeioPagamento();
            case 13 -> consultaDAO.investidoresAcimaDe(lerValor("Total minimo investido: "));
            case 14 -> recursosDAO.listarSaldoClientes();
            case 15 -> calcularRendimento();
            case 16 -> recursosDAO.carteiraInvestimentos();
            case 17 -> transferir();
            case 18 -> {
                objetosDAO.criarView();
                objetosDAO.criarFunction();
                objetosDAO.criarProcedure();
                System.out.println("View, function e procedure criadas no banco.");
            }
            case 0 -> System.out.println("Ate logo!");
            default -> System.out.println("Opcao invalida.");
        }
    }

    private static void inserirCliente() throws SQLException {
        Cliente c = new Cliente(
                lerTexto("CPF/CNPJ (so numeros): "),
                lerTexto("Nome: "),
                lerTexto("E-mail: "),
                lerTexto("Telefone: "));
        int id = clienteDAO.inserir(c);
        System.out.println("Cliente cadastrado com id " + id + ".");
    }

    private static void atualizarCliente() throws SQLException {
        int id = lerInt("Id do cliente: ");
        Cliente c = clienteDAO.buscarPorId(id);
        if (c == null) {
            System.out.println("Cliente nao encontrado.");
            return;
        }
        System.out.println("Atual: " + c);
        System.out.println("(deixe em branco para manter o valor atual)");
        String nome = lerTexto("Nome: ");
        String email = lerTexto("E-mail: ");
        String telefone = lerTexto("Telefone: ");
        if (!nome.isBlank()) c.setNome(nome);
        if (!email.isBlank()) c.setEmail(email);
        if (!telefone.isBlank()) c.setTelefone(telefone);
        informar(clienteDAO.atualizar(c), "Cliente atualizado.");
    }

    private static void excluirCliente() throws SQLException {
        int id = lerInt("Id do cliente: ");
        informar(clienteDAO.excluir(id), "Cliente excluido.");
    }

    private static void abrirConta() throws SQLException {
        Conta c = new Conta(
                lerTexto("Numero da conta (ex.: 10006-6): "),
                lerTexto("Agencia: "),
                lerValor("Saldo inicial: "),
                lerValor("Limite do cheque especial: "),
                lerInt("Id do cliente: "),
                lerInt("Tipo (1 Corrente, 2 Poupanca, 3 Universitaria): "));
        int id = contaDAO.inserir(c);
        System.out.println("Conta aberta com id " + id + ".");
    }

    private static void calcularRendimento() throws SQLException {
        int id = lerInt("Id da aplicacao: ");
        String dias = lerTexto("Dias para simular (em branco = ate hoje): ");
        Integer d = dias.isBlank() ? null : Integer.parseInt(dias.trim());
        BigDecimal r = recursosDAO.calcularRendimento(id, d);
        System.out.println("Rendimento: R$ " + r);
    }

    private static void transferir() throws SQLException {
        String origem = lerTexto("Conta de origem (ex.: 10001-1): ");
        String destino = lerTexto("Conta de destino: ");
        BigDecimal valor = lerValor("Valor: ");
        int meio = lerInt("Meio (1 PIX, 2 TED): ");
        String descricao = lerTexto("Descricao: ");
        recursosDAO.realizarTransferencia(origem, destino, valor, meio, descricao);
        System.out.println("Transferencia realizada.");
    }

    // ---------- utilitarios de leitura ----------

    private static void informar(int linhas, String mensagemOk) {
        System.out.println(linhas > 0 ? mensagemOk : "Nenhum registro encontrado com esse id.");
    }

    private static String primeiraLinha(String msg) {
        return msg == null ? "" : msg.split("\n")[0];
    }

    private static String lerTexto(String rotulo) {
        System.out.print(rotulo);
        return sc.hasNextLine() ? sc.nextLine().trim() : "";
    }

    private static int lerInt(String rotulo) {
        while (true) {
            String s = lerTexto(rotulo);
            if (s.isEmpty() && !sc.hasNextLine()) return 0;
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Digite um numero inteiro.");
            }
        }
    }

    private static BigDecimal lerValor(String rotulo) {
        while (true) {
            String s = lerTexto(rotulo).replace(',', '.');
            try {
                return new BigDecimal(s);
            } catch (NumberFormatException e) {
                System.out.println("Digite um valor, ex.: 150.00");
            }
        }
    }
}
