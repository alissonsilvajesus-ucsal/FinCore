package fincore.dao;

import conectaBD.ConectaPostgres;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;


public class ConsultaDAO {
    private final ConectaPostgres banco;
    public ConsultaDAO(ConectaPostgres banco) {
        this.banco = banco;
    }

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");


    public void extrato() throws SQLException {
        String sql =
            "SELECT t.id_transacao, t.data_hora, c.nome AS titular_origem,\n" +
            "       cto.numero_conta AS conta_origem,\n" +
            "       COALESCE(ctd.numero_conta, 'N/A') AS conta_destino,\n" +
            "       mp.nome AS meio_pagamento, t.natureza, t.valor, t.status\n" +
            "FROM transacao t\n" +
            "JOIN conta cto          ON cto.id_conta = t.id_conta\n" +
            "JOIN cliente c          ON c.id_cliente = cto.id_cliente\n" +
            "JOIN meio_pagamento mp  ON mp.id_meio_pagamento = t.id_meio_pagamento\n" +
            "LEFT JOIN conta ctd     ON ctd.id_conta = t.id_conta_destino\n" +
            "ORDER BY t.data_hora DESC\n";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.printf("%-4s %-16s %-16s %-9s %-9s %-18s %-14s %10s %s%n",
                    "ID", "Data/hora", "Titular", "Origem", "Destino", "Meio", "Natureza", "Valor", "Status");
            while (rs.next()) {
                System.out.printf("%-4d %-16s %-16s %-9s %-9s %-18s %-14s %10s %s%n",
                        rs.getInt("id_transacao"),
                        rs.getTimestamp("data_hora").toLocalDateTime().format(FORMATO_DATA),
                        rs.getString("titular_origem"),
                        rs.getString("conta_origem"),
                        rs.getString("conta_destino"),
                        rs.getString("meio_pagamento"),
                        rs.getString("natureza"),
                        rs.getBigDecimal("valor"),
                        rs.getString("status"));
            }
        }
    }

    public void limiteCartoes() throws SQLException {
        String sql =
            "SELECT c.nome AS titular, ca.numero_cartao, tc.nome AS modalidade,\n" +
            "       ca.limite_aprovado,\n" +
            "       COALESCE(SUM(t.valor), 0.00) AS total_gasto,\n" +
            "       ca.limite_aprovado - COALESCE(SUM(t.valor), 0.00) AS disponivel\n" +
            "FROM cartao ca\n" +
            "JOIN tipo_cartao tc ON tc.id_tipo_cartao = ca.id_tipo_cartao\n" +
            "JOIN conta ct       ON ct.id_conta = ca.id_conta\n" +
            "JOIN cliente c      ON c.id_cliente = ct.id_cliente\n" +
            "LEFT JOIN transacao t ON t.id_cartao = ca.id_cartao AND t.status = 'ATIVA'\n" +
            "WHERE tc.permite_credito = TRUE\n" +
            "GROUP BY ca.id_cartao, c.nome, ca.numero_cartao, tc.nome, ca.limite_aprovado\n" +
            "ORDER BY disponivel\n";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.printf("%-16s %-17s %-10s %10s %10s %11s%n",
                    "Titular", "Cartao", "Tipo", "Limite", "Gasto", "Disponivel");
            while (rs.next()) {
                System.out.printf("%-16s %-17s %-10s %10s %10s %11s%n",
                        rs.getString("titular"), rs.getString("numero_cartao"),
                        rs.getString("modalidade"), rs.getBigDecimal("limite_aprovado"),
                        rs.getBigDecimal("total_gasto"), rs.getBigDecimal("disponivel"));
            }
        }
    }

    public void volumePorMeioPagamento() throws SQLException {
        String sql =
            "SELECT mp.nome AS meio_pagamento,\n" +
            "       COUNT(t.id_transacao)  AS qtd_operacoes,\n" +
            "       SUM(t.valor)           AS volume_total,\n" +
            "       ROUND(AVG(t.valor), 2) AS ticket_medio\n" +
            "FROM meio_pagamento mp\n" +
            "JOIN transacao t ON t.id_meio_pagamento = mp.id_meio_pagamento\n" +
            "WHERE t.status = 'ATIVA'\n" +
            "GROUP BY mp.id_meio_pagamento, mp.nome\n" +
            "ORDER BY volume_total DESC\n";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.printf("%-18s %5s %12s %12s%n", "Meio", "Qtd", "Volume", "Ticket medio");
            while (rs.next()) {
                System.out.printf("%-18s %5d %12s %12s%n",
                        rs.getString("meio_pagamento"), rs.getInt("qtd_operacoes"),
                        rs.getBigDecimal("volume_total"), rs.getBigDecimal("ticket_medio"));
            }
        }
    }

    public void investidoresAcimaDe(BigDecimal minimo) throws SQLException {
        String sql =
            "SELECT c.id_cliente, c.cpf_cnpj, c.nome AS cliente,\n" +
            "       COUNT(af.id_aplicacao)          AS qtd_aplicacoes,\n" +
            "       SUM(af.valor_aplicado)          AS total_investido,\n" +
            "       ROUND(AVG(af.valor_aplicado), 2) AS media_por_aporte\n" +
            "FROM cliente c\n" +
            "JOIN conta ct               ON ct.id_cliente = c.id_cliente\n" +
            "JOIN aplicacao_financeira af ON af.id_conta = ct.id_conta\n" +
            "WHERE ct.status_conta = 'ATIVA'\n" +
            "GROUP BY c.id_cliente, c.cpf_cnpj, c.nome\n" +
            "HAVING SUM(af.valor_aplicado) >= ?\n" +
            "ORDER BY total_investido DESC\n";
        Connection conn = banco.getConexao();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, minimo);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.printf("%-3s %-12s %-16s %5s %12s %12s%n",
                        "ID", "CPF/CNPJ", "Cliente", "Qtd", "Total", "Media");
                while (rs.next()) {
                    System.out.printf("%-3d %-12s %-16s %5d %12s %12s%n",
                            rs.getInt("id_cliente"), rs.getString("cpf_cnpj"),
                            rs.getString("cliente"), rs.getInt("qtd_aplicacoes"),
                            rs.getBigDecimal("total_investido"), rs.getBigDecimal("media_por_aporte"));
                }
            }
        }
    }
}
