package fincore.dao;

import conectaBD.ConectaPostgres;

import java.sql.SQLException;

public class ObjetosBancoDAO {

    private final ConectaPostgres banco;

    public ObjetosBancoDAO(ConectaPostgres banco) {
        this.banco = banco;
    }


    private static final String SQL_VIEW =
            "CREATE OR REPLACE VIEW vw_saldo_clientes AS\n" +
            "SELECT\n" +
            "    c.id_cliente,\n" +
            "    c.cpf_cnpj,\n" +
            "    c.nome AS nome_cliente,\n" +
            "    c.email,\n" +
            "    COUNT(ct.id_conta) AS qtd_contas,\n" +
            "    COALESCE(SUM(ct.saldo_disponivel), 0.00) AS saldo_total,\n" +
            "    COALESCE(SUM(ct.limite_cheque_especial), 0.00) AS cheque_especial_total,\n" +
            "    COALESCE(SUM(ct.saldo_disponivel + ct.limite_cheque_especial), 0.00) AS poder_compra_total\n" +
            "FROM cliente c\n" +
            "LEFT JOIN conta ct ON ct.id_cliente = c.id_cliente AND ct.status_conta = 'ATIVA'\n" +
            "GROUP BY c.id_cliente, c.cpf_cnpj, c.nome, c.email\n";

    private static final String SQL_FUNCTION =
            "CREATE OR REPLACE FUNCTION fn_rendimento_aplicacao(\n" +
            "    p_id_aplicacao INT,\n" +
            "    p_dias_simulacao INT DEFAULT NULL\n" +
            ")\n" +
            "RETURNS NUMERIC(15,2)\n" +
            "LANGUAGE plpgsql\n" +
            "AS $$\n" +
            "DECLARE\n" +
            "    v_valor_aplicado DECIMAL(15,2);\n" +
            "    v_data_aplicacao DATE;\n" +
            "    v_taxa_anual DECIMAL(5,2);\n" +
            "    v_dias INT;\n" +
            "    v_rendimento NUMERIC(15,2);\n" +
            "BEGIN\n" +
            "    SELECT af.valor_aplicado, af.data_aplicacao, i.taxa_anual\n" +
            "    INTO v_valor_aplicado, v_data_aplicacao, v_taxa_anual\n" +
            "    FROM aplicacao_financeira af\n" +
            "    JOIN investimento i ON i.id_investimento = af.id_investimento\n" +
            "    WHERE af.id_aplicacao = p_id_aplicacao;\n" +
            "\n" +
            "    IF NOT FOUND THEN\n" +
            "        RAISE EXCEPTION 'Aplica\u00e7\u00e3o financeira ID % n\u00e3o encontrada.', p_id_aplicacao;\n" +
            "    END IF;\n" +
            "\n" +
            "    v_dias := COALESCE(p_dias_simulacao, GREATEST(CURRENT_DATE - v_data_aplicacao, 1));\n" +
            "    v_rendimento := ROUND(\n" +
            "        v_valor_aplicado * (POWER(1 + (v_taxa_anual / 100.0), v_dias / 365.0) - 1),\n" +
            "        2\n" +
            "    );\n" +
            "\n" +
            "    RETURN v_rendimento;\n" +
            "END;\n" +
            "$$\n";

    private static final String SQL_PROCEDURE =
            "CREATE OR REPLACE PROCEDURE sp_realizar_transferencia(\n" +
            "    p_numero_conta_origem VARCHAR(12),\n" +
            "    p_numero_conta_destino VARCHAR(12),\n" +
            "    p_valor DECIMAL(15,2),\n" +
            "    p_id_meio_pagamento INT,\n" +
            "    p_descricao VARCHAR(150)\n" +
            ")\n" +
            "LANGUAGE plpgsql\n" +
            "AS $$\n" +
            "DECLARE\n" +
            "    v_id_conta_origem INT;\n" +
            "    v_id_conta_destino INT;\n" +
            "    v_saldo_origem DECIMAL(15,2);\n" +
            "    v_limite_origem DECIMAL(15,2);\n" +
            "    v_status_origem VARCHAR(10);\n" +
            "    v_status_destino VARCHAR(10);\n" +
            "BEGIN\n" +
            "    IF p_valor <= 0 THEN\n" +
            "        RAISE EXCEPTION 'O valor deve ser maior que zero';\n" +
            "    END IF;\n" +
            "\n" +
            "    IF p_numero_conta_origem = p_numero_conta_destino THEN\n" +
            "        RAISE EXCEPTION 'A conta de origem e de destino devem ser diferentes';\n" +
            "    END IF;\n" +
            "\n" +
            "    SELECT id_conta, saldo_disponivel, limite_cheque_especial, status_conta\n" +
            "    INTO v_id_conta_origem, v_saldo_origem, v_limite_origem, v_status_origem\n" +
            "    FROM conta\n" +
            "    WHERE numero_conta = p_numero_conta_origem\n" +
            "    FOR UPDATE;\n" +
            "\n" +
            "    IF NOT FOUND THEN\n" +
            "        RAISE EXCEPTION 'Conta de origem % n\u00e3o encontrada.', p_numero_conta_origem;\n" +
            "    END IF;\n" +
            "\n" +
            "    SELECT id_conta, status_conta\n" +
            "    INTO v_id_conta_destino, v_status_destino\n" +
            "    FROM conta\n" +
            "    WHERE numero_conta = p_numero_conta_destino\n" +
            "    FOR UPDATE;\n" +
            "\n" +
            "    IF NOT FOUND THEN\n" +
            "        RAISE EXCEPTION 'Conta de destino % n\u00e3o encontrada.', p_numero_conta_destino;\n" +
            "    END IF;\n" +
            "\n" +
            "    IF v_status_origem <> 'ATIVA' OR v_status_destino <> 'ATIVA' THEN\n" +
            "        RAISE EXCEPTION 'Ambas as contas devem estar ativas';\n" +
            "    END IF;\n" +
            "\n" +
            "    IF p_valor > (v_saldo_origem + v_limite_origem) THEN\n" +
            "        RAISE EXCEPTION 'RN1 violada: Saldo insuficiente na conta %.', p_numero_conta_origem;\n" +
            "    END IF;\n" +
            "\n" +
            "    UPDATE conta SET saldo_disponivel = saldo_disponivel - p_valor\n" +
            "    WHERE id_conta = v_id_conta_origem;\n" +
            "\n" +
            "    UPDATE conta SET saldo_disponivel = saldo_disponivel + p_valor\n" +
            "    WHERE id_conta = v_id_conta_destino;\n" +
            "\n" +
            "    INSERT INTO transacao (\n" +
            "        valor, natureza, descricao, status, id_conta, id_conta_destino, id_meio_pagamento\n" +
            "    ) VALUES (\n" +
            "        p_valor, 'TRANSFERENCIA', p_descricao, 'ATIVA', v_id_conta_origem, v_id_conta_destino, p_id_meio_pagamento\n" +
            "    );\n" +
            "END;\n" +
            "$$\n";

    public void criarView() throws SQLException {
        executar(SQL_VIEW);
    }

    public void criarFunction() throws SQLException {
        executar(SQL_FUNCTION);
    }

    public void criarProcedure() throws SQLException {
        executar(SQL_PROCEDURE);
    }

    private void executar(String sql) throws SQLException {
        banco.stmt.execute(sql);
    }
}
