/* criacao */

CREATE DATABASE fincore;

/* tabelas dominantes */

CREATE TABLE tipo_conta (
    id_tipo_conta INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(50) NOT NULL,
    taxa_manutencao DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    rendimento_mensal DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    descricao VARCHAR(150),
    CONSTRAINT uq_tipo_conta_nome UNIQUE (nome),
    CONSTRAINT chk_tipo_conta_valores CHECK (taxa_manutencao >= 0 AND rendimento_mensal >= 0)
);

CREATE TABLE tipo_cartao (
    id_tipo_cartao INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(50) NOT NULL,
    permite_credito BOOLEAN NOT NULL,
    permite_debito BOOLEAN NOT NULL,
    anuidade DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT uq_tipo_cartao_nome UNIQUE (nome),
    CONSTRAINT chk_tipo_cartao_anuidade CHECK (anuidade >= 0)
);

CREATE TABLE tipo_rentabilidade (
    id_tipo_rentabilidade INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(50) NOT NULL,
    indexador VARCHAR(30) NOT NULL,
    descricao VARCHAR(150),
    CONSTRAINT uq_tipo_rentabilidade_nome UNIQUE (nome)
);

CREATE TABLE meio_pagamento (
    id_meio_pagamento INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome VARCHAR(50) NOT NULL,
    taxa_operacao DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    tempo_compensacao_horas INT NOT NULL DEFAULT 0,
    exige_conta_destino BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_meio_pagamento_nome UNIQUE (nome),
    CONSTRAINT chk_meio_pagto_valores CHECK (taxa_operacao >= 0 AND tempo_compensacao_horas >= 0)
);

/* entidades */

CREATE TABLE cliente (
    id_cliente INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cpf_cnpj VARCHAR(14) NOT NULL,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    telefone VARCHAR(15) NOT NULL,
    data_cadastro DATE NOT NULL DEFAULT CURRENT_DATE,
    CONSTRAINT uq_cliente_cpf_cnpj UNIQUE (cpf_cnpj),
    CONSTRAINT uq_cliente_email UNIQUE (email)
);

CREATE TABLE conta (
    id_conta INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero_conta VARCHAR(12) NOT NULL,
    agencia VARCHAR(6) NOT NULL,
    saldo_disponivel DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    limite_cheque_especial DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    status_conta VARCHAR(10) NOT NULL DEFAULT 'ATIVA',
    id_cliente INT NOT NULL,
    id_tipo_conta INT NOT NULL,
    CONSTRAINT uq_conta_numero UNIQUE (numero_conta),
    CONSTRAINT chk_conta_status CHECK (status_conta IN ('ATIVA', 'BLOQUEADA', 'ENCERRADA')),
    CONSTRAINT chk_conta_limite CHECK (limite_cheque_especial >= 0),
    CONSTRAINT chk_conta_saldo_minimo CHECK (saldo_disponivel >= -limite_cheque_especial),
    CONSTRAINT fk_conta_cliente FOREIGN KEY (id_cliente)
        REFERENCES cliente (id_cliente) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT fk_conta_tipo_conta FOREIGN KEY (id_tipo_conta)
        REFERENCES tipo_conta (id_tipo_conta) ON DELETE RESTRICT ON UPDATE NO ACTION
);

CREATE TABLE cartao (
    id_cartao INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero_cartao VARCHAR(16) NOT NULL,
    nome_impresso VARCHAR(60) NOT NULL,
    data_validade DATE NOT NULL,
    limite_aprovado DECIMAL(15,2) NULL,
    id_conta INT NOT NULL,
    id_tipo_cartao INT NOT NULL,
    CONSTRAINT uq_cartao_numero UNIQUE (numero_cartao),
    CONSTRAINT chk_cartao_limite CHECK (limite_aprovado IS NULL OR limite_aprovado >= 0),
    CONSTRAINT fk_cartao_conta FOREIGN KEY (id_conta)
        REFERENCES conta (id_conta) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT fk_cartao_tipo_cartao FOREIGN KEY (id_tipo_cartao)
        REFERENCES tipo_cartao (id_tipo_cartao) ON DELETE RESTRICT ON UPDATE NO ACTION
);

CREATE TABLE investimento (
    id_investimento INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome_produto VARCHAR(60) NOT NULL,
    taxa_anual DECIMAL(5,2) NOT NULL,
    aporte_minimo DECIMAL(15,2) NOT NULL,
    prazo_resgate_dias INT NOT NULL,
    id_tipo_rentabilidade INT NOT NULL,
    CONSTRAINT chk_investimento_valores CHECK (taxa_anual > 0 AND aporte_minimo > 0 AND prazo_resgate_dias >= 0),
    CONSTRAINT fk_investimento_tipo_rent FOREIGN KEY (id_tipo_rentabilidade)
        REFERENCES tipo_rentabilidade (id_tipo_rentabilidade) ON DELETE RESTRICT ON UPDATE NO ACTION
);

/* associativa n:n e tabela de movimentacao */

CREATE TABLE aplicacao_financeira (
    id_aplicacao INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    valor_aplicado DECIMAL(15,2) NOT NULL,
    data_aplicacao DATE NOT NULL DEFAULT CURRENT_DATE,
    id_conta INT NOT NULL,
    id_investimento INT NOT NULL,
    CONSTRAINT chk_aplicacao_valor CHECK (valor_aplicado > 0),
    CONSTRAINT fk_aplicacao_conta FOREIGN KEY (id_conta)
        REFERENCES conta (id_conta) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT fk_aplicacao_investimento FOREIGN KEY (id_investimento)
        REFERENCES investimento (id_investimento) ON DELETE RESTRICT ON UPDATE NO ACTION
);

CREATE TABLE transacao (
    id_transacao INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    data_hora TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    valor DECIMAL(15,2) NOT NULL,
    natureza VARCHAR(15) NOT NULL,
    descricao VARCHAR(150),
    status VARCHAR(15) NOT NULL DEFAULT 'ATIVA',
    id_conta INT NOT NULL,
    id_conta_destino INT NULL,
    id_cartao INT NULL,
    id_meio_pagamento INT NOT NULL,
    CONSTRAINT chk_transacao_valor CHECK (valor > 0),
    CONSTRAINT chk_transacao_natureza CHECK (natureza IN ('DEBITO', 'CREDITO', 'TRANSFERENCIA')),
    CONSTRAINT chk_transacao_status CHECK (status IN ('ATIVA', 'ESTORNADA', 'PENDENTE')),
    CONSTRAINT chk_transacao_contas_distintas CHECK (id_conta_destino IS NULL OR id_conta <> id_conta_destino),
    CONSTRAINT fk_transacao_conta_origem FOREIGN KEY (id_conta)
        REFERENCES conta (id_conta) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT fk_transacao_conta_destino FOREIGN KEY (id_conta_destino)
        REFERENCES conta (id_conta) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT fk_transacao_cartao FOREIGN KEY (id_cartao)
        REFERENCES cartao (id_cartao) ON DELETE RESTRICT ON UPDATE NO ACTION,
    CONSTRAINT fk_transacao_meio_pagamento FOREIGN KEY (id_meio_pagamento)
        REFERENCES meio_pagamento (id_meio_pagamento) ON DELETE RESTRICT ON UPDATE NO ACTION
);

/* view */

CREATE OR REPLACE VIEW vw_saldo_clientes AS
SELECT
    c.id_cliente,
    c.cpf_cnpj,
    c.nome AS nome_cliente,
    c.email,
    COUNT(ct.id_conta) AS qtd_contas,
    COALESCE(SUM(ct.saldo_disponivel), 0.00) AS saldo_total,
    COALESCE(SUM(ct.limite_cheque_especial), 0.00) AS cheque_especial_total,
    COALESCE(SUM(ct.saldo_disponivel + ct.limite_cheque_especial), 0.00) AS poder_compra_total
FROM cliente c
LEFT JOIN conta ct ON ct.id_cliente = c.id_cliente AND ct.status_conta = 'ATIVA'
GROUP BY c.id_cliente, c.cpf_cnpj, c.nome, c.email;

/* function com calculo de juros */

CREATE OR REPLACE FUNCTION fn_rendimento_aplicacao(
    p_id_aplicacao INT,
    p_dias_simulacao INT DEFAULT NULL
)
RETURNS NUMERIC(15,2)
LANGUAGE plpgsql
AS $$
DECLARE
    v_valor_aplicado DECIMAL(15,2);
    v_data_aplicacao DATE;
    v_taxa_anual DECIMAL(5,2);
    v_dias INT;
    v_rendimento NUMERIC(15,2);
BEGIN
    SELECT af.valor_aplicado, af.data_aplicacao, i.taxa_anual
    INTO v_valor_aplicado, v_data_aplicacao, v_taxa_anual
    FROM aplicacao_financeira af
    JOIN investimento i ON i.id_investimento = af.id_investimento
    WHERE af.id_aplicacao = p_id_aplicacao;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Aplicação financeira ID % não encontrada.', p_id_aplicacao;
    END IF;

    v_dias := COALESCE(p_dias_simulacao, GREATEST(CURRENT_DATE - v_data_aplicacao, 1));
	v_rendimento := ROUND(
        v_valor_aplicado * (POWER(1 + (v_taxa_anual / 100.0), v_dias / 365.0) - 1),
        2
    );

    RETURN v_rendimento;
END;
$$;

/* procedure transferencia */ 

CREATE OR REPLACE PROCEDURE sp_realizar_transferencia(
    p_numero_conta_origem VARCHAR(12),
    p_numero_conta_destino VARCHAR(12),
    p_valor DECIMAL(15,2),
    p_id_meio_pagamento INT,
    p_descricao VARCHAR(150)
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_id_conta_origem INT;
    v_id_conta_destino INT;
    v_saldo_origem DECIMAL(15,2);
    v_limite_origem DECIMAL(15,2);
    v_status_origem VARCHAR(10);
    v_status_destino VARCHAR(10);
BEGIN
    IF p_valor <= 0 THEN
        RAISE EXCEPTION 'O valor deve ser maior que zero';
    END IF;

    IF p_numero_conta_origem = p_numero_conta_destino THEN
        RAISE EXCEPTION 'A conta de origem e de destino devem ser diferentes';
    END IF;
	
/* valida conta origem */

    SELECT id_conta, saldo_disponivel, limite_cheque_especial, status_conta
    INTO v_id_conta_origem, v_saldo_origem, v_limite_origem, v_status_origem
    FROM conta
    WHERE numero_conta = p_numero_conta_origem
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Conta de origem % não encontrada.', p_numero_conta_origem;
    END IF;

/* valida destino */

    SELECT id_conta, status_conta
    INTO v_id_conta_destino, v_status_destino
    FROM conta
    WHERE numero_conta = p_numero_conta_destino
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Conta de destino % não encontrada.', p_numero_conta_destino;
    END IF;

    IF v_status_origem <> 'ATIVA' OR v_status_destino <> 'ATIVA' THEN
        RAISE EXCEPTION 'Ambas as contas devem estar ativas';
    END IF;

    /* valida RN01. saldo disponível e cheque especial */
    IF p_valor > (v_saldo_origem + v_limite_origem) THEN
        RAISE EXCEPTION 'RN1 violada: Saldo insuficiente na conta %.', p_numero_conta_origem;
    END IF;

    /* processo de debito origem + credito destino */
	
    UPDATE conta
    SET saldo_disponivel = saldo_disponivel - p_valor
    WHERE id_conta = v_id_conta_origem;

    UPDATE conta
    SET saldo_disponivel = saldo_disponivel + p_valor
    WHERE id_conta = v_id_conta_destino;

    /* audit da transacao */
	
    INSERT INTO transacao (
        valor, natureza, descricao, status, id_conta, id_conta_destino, id_meio_pagamento
    ) VALUES (
        p_valor, 'TRANSFERENCIA', p_descricao, 'ATIVA', v_id_conta_origem, v_id_conta_destino, p_id_meio_pagamento
    );
END;
$$;
