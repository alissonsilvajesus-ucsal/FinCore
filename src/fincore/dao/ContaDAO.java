package fincore.dao;

import conectaBD.ConectaPostgres;
import fincore.modelo.Conta;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ContaDAO {
    private final ConectaPostgres banco;

    public ContaDAO(ConectaPostgres banco) {
        this.banco = banco;
    }

    public int inserir(Conta c) throws SQLException {
        String sql = "INSERT INTO conta (numero_conta, agencia, saldo_disponivel, limite_cheque_especial, "
                   + "status_conta, id_cliente, id_tipo_conta) VALUES (?, ?, ?, ?, ?, ?, ?)";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql, new String[] {"id_conta"})) {
            ps.setString(1, c.getNumeroConta());
            ps.setString(2, c.getAgencia());
            ps.setBigDecimal(3, c.getSaldoDisponivel());
            ps.setBigDecimal(4, c.getLimiteChequeEspecial());
            ps.setString(5, c.getStatusConta());
            ps.setInt(6, c.getIdCliente());
            ps.setInt(7, c.getIdTipoConta());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                int id = rs.getInt(1);
                c.setIdConta(id);
                return id;
            }
        }
    }

    public List<Conta> listar() throws SQLException {
        String sql =
            "SELECT ct.id_conta, ct.numero_conta, ct.agencia, ct.saldo_disponivel,\n" +
            "       ct.limite_cheque_especial, ct.status_conta, ct.id_cliente, ct.id_tipo_conta,\n" +
            "       c.nome AS nome_cliente, tc.nome AS nome_tipo\n" +
            "FROM conta ct\n" +
            "JOIN cliente c     ON c.id_cliente     = ct.id_cliente\n" +
            "JOIN tipo_conta tc ON tc.id_tipo_conta = ct.id_tipo_conta\n" +
            "ORDER BY ct.id_conta\n";
        List<Conta> lista = new ArrayList<>();
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Conta c = new Conta();
                c.setIdConta(rs.getInt("id_conta"));
                c.setNumeroConta(rs.getString("numero_conta"));
                c.setAgencia(rs.getString("agencia"));
                c.setSaldoDisponivel(rs.getBigDecimal("saldo_disponivel"));
                c.setLimiteChequeEspecial(rs.getBigDecimal("limite_cheque_especial"));
                c.setStatusConta(rs.getString("status_conta"));
                c.setIdCliente(rs.getInt("id_cliente"));
                c.setIdTipoConta(rs.getInt("id_tipo_conta"));
                c.setNomeCliente(rs.getString("nome_cliente"));
                c.setNomeTipoConta(rs.getString("nome_tipo"));
                lista.add(c);
            }
        }
        return lista;
    }

    public int atualizarLimite(int idConta, BigDecimal novoLimite) throws SQLException {
        String sql = "UPDATE conta SET limite_cheque_especial = ? WHERE id_conta = ?";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, novoLimite);
            ps.setInt(2, idConta);
            return ps.executeUpdate();
        }
    }

    public int atualizarStatus(int idConta, String status) throws SQLException {
        String sql = "UPDATE conta SET status_conta = ? WHERE id_conta = ?";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.toUpperCase());
            ps.setInt(2, idConta);
            return ps.executeUpdate();
        }
    }

    public int excluir(int idConta) throws SQLException {
        String sql = "DELETE FROM conta WHERE id_conta = ?";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idConta);
            return ps.executeUpdate();
        }
    }
}
