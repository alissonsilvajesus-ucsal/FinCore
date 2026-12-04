package fincore.dao;

import conectaBD.ConectaPostgres;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

public class RecursosAvancadosDAO {
    private final ConectaPostgres banco;

    public RecursosAvancadosDAO(ConectaPostgres banco) {
        this.banco = banco;
    }

    public void listarSaldoClientes() throws SQLException {
        String sql = "SELECT * FROM vw_saldo_clientes ORDER BY poder_compra_total DESC";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.printf("%-3s %-16s %6s %12s %12s %14s%n",
                    "ID", "Cliente", "Contas", "Saldo", "Cheque esp.", "Poder compra");
            while (rs.next()) {
                System.out.printf("%-3d %-16s %6d %12s %12s %14s%n",
                        rs.getInt("id_cliente"), rs.getString("nome_cliente"),
                        rs.getInt("qtd_contas"), rs.getBigDecimal("saldo_total"),
                        rs.getBigDecimal("cheque_especial_total"),
                        rs.getBigDecimal("poder_compra_total"));
            }
        }
    }

    public BigDecimal calcularRendimento(int idAplicacao, Integer dias) throws SQLException {
        String sql = "SELECT fn_rendimento_aplicacao(?, ?)";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAplicacao);
            if (dias == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, dias);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    public void carteiraInvestimentos() throws SQLException {
        String sql =
            "SELECT af.id_aplicacao, c.nome AS investidor, ct.numero_conta, i.nome_produto,\n" +
            "       tr.nome AS rentabilidade, af.valor_aplicado, af.data_aplicacao,\n" +
            "       fn_rendimento_aplicacao(af.id_aplicacao) AS rendimento_acumulado\n" +
            "FROM aplicacao_financeira af\n" +
            "JOIN conta ct              ON ct.id_conta = af.id_conta\n" +
            "JOIN cliente c             ON c.id_cliente = ct.id_cliente\n" +
            "JOIN investimento i        ON i.id_investimento = af.id_investimento\n" +
            "JOIN tipo_rentabilidade tr ON tr.id_tipo_rentabilidade = i.id_tipo_rentabilidade\n" +
            "ORDER BY af.valor_aplicado DESC\n";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.printf("%-3s %-16s %-9s %-26s %-16s %10s %-10s %11s%n",
                    "ID", "Investidor", "Conta", "Produto", "Rentabilidade", "Aplicado", "Data", "Rendimento");
            while (rs.next()) {
                System.out.printf("%-3d %-16s %-9s %-26s %-16s %10s %-10s %11s%n",
                        rs.getInt("id_aplicacao"), rs.getString("investidor"),
                        rs.getString("numero_conta"), rs.getString("nome_produto"),
                        rs.getString("rentabilidade"), rs.getBigDecimal("valor_aplicado"),
                        rs.getDate("data_aplicacao"), rs.getBigDecimal("rendimento_acumulado"));
            }
        }
    }

    public void realizarTransferencia(String contaOrigem, String contaDestino, BigDecimal valor,
                                      int idMeioPagamento, String descricao) throws SQLException {
        String sql = "CALL sp_realizar_transferencia(?, ?, ?, ?, ?)";
        Connection conn = banco.getConexao();
        try (CallableStatement cs = conn.prepareCall(sql)) {
            cs.setString(1, contaOrigem);
            cs.setString(2, contaDestino);
            cs.setBigDecimal(3, valor);
            cs.setInt(4, idMeioPagamento);
            cs.setString(5, descricao);
            cs.execute();
        }
    }
}
