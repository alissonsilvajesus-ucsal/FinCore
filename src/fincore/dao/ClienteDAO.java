package fincore.dao;

import conectaBD.ConectaPostgres;
import fincore.modelo.Cliente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ClienteDAO {
    private final ConectaPostgres banco;
    public ClienteDAO(ConectaPostgres banco) {
        this.banco = banco;
    }
    public int inserir(Cliente c) throws SQLException {
        String sql = "INSERT INTO cliente (cpf_cnpj, nome, email, telefone) VALUES (?, ?, ?, ?)";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql, new String[] {"id_cliente"})) {
            ps.setString(1, c.getCpfCnpj());
            ps.setString(2, c.getNome());
            ps.setString(3, c.getEmail());
            ps.setString(4, c.getTelefone());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                int id = rs.getInt(1);
                c.setIdCliente(id);
                return id;
            }
        }
    }

    public List<Cliente> listar() throws SQLException {
        String sql = "SELECT id_cliente, cpf_cnpj, nome, email, telefone, data_cadastro "
                   + "FROM cliente ORDER BY id_cliente";
        List<Cliente> lista = new ArrayList<>();
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(montar(rs));
            }
        }
        return lista;
    }

    public Cliente buscarPorId(int id) throws SQLException {
        String sql = "SELECT id_cliente, cpf_cnpj, nome, email, telefone, data_cadastro "
                   + "FROM cliente WHERE id_cliente = ?";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? montar(rs) : null;
            }
        }
    }

    public int atualizar(Cliente c) throws SQLException {
        String sql = "UPDATE cliente SET nome = ?, email = ?, telefone = ? WHERE id_cliente = ?";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getNome());
            ps.setString(2, c.getEmail());
            ps.setString(3, c.getTelefone());
            ps.setInt(4, c.getIdCliente());
            return ps.executeUpdate();
        }
    }

    public int excluir(int id) throws SQLException {
        String sql = "DELETE FROM cliente WHERE id_cliente = ?";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    /** Converte a linha atual do ResultSet em um objeto Cliente. */
    private Cliente montar(ResultSet rs) throws SQLException {
        Cliente c = new Cliente();
        c.setIdCliente(rs.getInt("id_cliente"));
        c.setCpfCnpj(rs.getString("cpf_cnpj"));
        c.setNome(rs.getString("nome"));
        c.setEmail(rs.getString("email"));
        c.setTelefone(rs.getString("telefone"));
        c.setDataCadastro(rs.getDate("data_cadastro").toLocalDate());
        return c;
    }
}
