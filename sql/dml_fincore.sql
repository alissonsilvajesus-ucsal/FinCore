/* inserts obrigatórios */

INSERT INTO tipo_conta (nome, taxa_manutencao, rendimento_mensal, descricao) VALUES
    ('Conta Corrente', 19.90, 0.00, 'Conta para movimentacao diaria com cheque especial'),
    ('Conta Poupanca', 0.00, 0.50, 'Conta voltada para reserva financeira com rendimento mensal'),
    ('Conta Universitaria', 0.00, 0.00, 'Conta isenta de tarifa para estudantes');

INSERT INTO tipo_cartao (nome, permite_credito, permite_debito, anuidade) VALUES
    ('Debito', FALSE, TRUE, 0.00),
    ('Credito', TRUE, FALSE, 180.00),
    ('Multiplo', TRUE, TRUE, 360.00);

INSERT INTO tipo_rentabilidade (nome, indexador, descricao) VALUES
    ('Prefixado', 'Taxa Fixa', 'Rentabilidade definida no momento da aplicacao'),
    ('Pos-fixado CDI', 'CDI', 'Acompanha a variacao diaria da taxa DI'),
    ('Hibrido Inflacao', 'IPCA + Taxa', 'Protecao contra inflacao acrescida de juros reais');

INSERT INTO meio_pagamento (nome, taxa_operacao, tempo_compensacao_horas, exige_conta_destino) VALUES
    ('PIX', 0.00, 0, TRUE),
    ('TED', 8.50, 2, TRUE),
    ('Cartao de Credito', 0.00, 0, FALSE),
    ('Cartao de Debito', 0.00, 0, FALSE);

INSERT INTO investimento (nome_produto, taxa_anual, aporte_minimo, prazo_resgate_dias, id_tipo_rentabilidade) VALUES
    ('CDB Liquidez Diaria 110%', 12.15, 500.00, 1, 2),
    ('LCI Habitacao 2028', 10.80, 2000.00, 365, 1),
    ('Tesouro IPCA+ 2030', 13.40, 1000.00, 730, 3);
	
/* clientes teste */

INSERT INTO cliente (cpf_cnpj, nome, email, telefone, data_cadastro) VALUES
    ('11122233344', 'Lucas Caldeira', 'lucas.caldeira@email.com', '71999110001', '2026-01-10'),
    ('22233344455', 'Alisson Silva', 'alisson.silva@email.com', '71999110002', '2026-02-15'),
    ('33344455566', 'Clotilde Carmo', 'clotilde.carmo@email.com', '71999110003', '2026-03-20'),
    ('44455566677', 'Roberto Mendes', 'roberto.mendes@email.com', '11988220004', '2026-05-05');

INSERT INTO conta (numero_conta, agencia, saldo_disponivel, limite_cheque_especial, status_conta, id_cliente, id_tipo_conta) VALUES
    ('10001-1', '0001', 12500.00, 3000.00, 'ATIVA', 1, 1),
    ('10002-2', '0001', 8400.00, 2000.00, 'ATIVA', 2, 1),
    ('10003-3', '0002', 6700.00, 5000.00, 'ATIVA', 3, 1),
    ('10004-4', '0001', 3200.00, 0.00, 'ATIVA', 1, 2),
    ('10005-5', '0003', 420.00, 500.00, 'BLOQUEADA', 4, 3);

INSERT INTO cartao (numero_cartao, nome_impresso, data_validade, limite_aprovado, id_conta, id_tipo_cartao) VALUES
    ('4111222233334444', 'LUCAS CALDEIRA', '2029-08-01', 5000.00, 1, 3),
    ('5222333344445555', 'ALISSON SILVA', '2028-11-01', 3500.00, 2, 2),
    ('4333444455556666', 'CLOTILDE CARMO', '2030-05-01', 12000.00, 3, 3),
    ('4444555566667777', 'LUCAS CALDEIRA', '2028-04-01', NULL, 4, 1);

/* aplicacao e transacao teste */

INSERT INTO aplicacao_financeira (valor_aplicado, data_aplicacao, id_conta, id_investimento) VALUES
    (6000.00, '2026-06-01', 1, 1),
    (4000.00, '2026-09-15', 1, 2),
    (15000.00, '2026-04-10', 3, 3),
    (2500.00, '2026-01-10', 2, 1);

/* teste insert transacao */

INSERT INTO transacao (data_hora, valor, natureza, descricao, status, id_conta, id_conta_destino, id_cartao, id_meio_pagamento) VALUES
    ('2026-11-10 10:15:00', 850.00, 'DEBITO', 'Compra Notebook', 'ATIVA', 1, NULL, 1, 3),
    ('2026-11-11 14:30:00', 1200.00, 'TRANSFERENCIA', 'Pagamento Consultoria', 'ATIVA', 1, 2, NULL, 1),
    ('2026-11-12 09:00:00', 2300.00, 'DEBITO', 'Passagem Aviao', 'ATIVA', 3, NULL, 3, 3),
    ('2026-11-13 16:45:00', 450.00, 'DEBITO', 'Supermercado', 'ATIVA', 2, NULL, 2, 3),
    ('2026-11-14 11:20:00', 199.90, 'DEBITO', 'Compra duplicada TESTE', 'PENDENTE', 1, NULL, 1, 3);

/* teste updates */

UPDATE conta
SET limite_cheque_especial = 4500.00
WHERE id_conta = 1;

UPDATE cliente
SET telefone = '71988887777'
WHERE id_cliente = 1;

DELETE FROM transacao
WHERE id_transacao = 5 AND status = 'PENDENTE';

/* consultas join */

--extrato detalhado
SELECT
    t.id_transacao,
    t.data_hora,
    c.nome AS titular_origem,
    cto.numero_conta AS conta_origem,
    COALESCE(ctd.numero_conta, 'N/A') AS conta_destino,
    mp.nome AS meio_pagamento,
    t.natureza,
    t.valor,
    t.status
FROM transacao t
JOIN conta cto ON cto.id_conta = t.id_conta
JOIN cliente c ON c.id_cliente = cto.id_cliente
JOIN meio_pagamento mp ON mp.id_meio_pagamento = t.id_meio_pagamento
LEFT JOIN conta ctd ON ctd.id_conta = t.id_conta_destino
ORDER BY t.data_hora DESC;

--checagem de limite de cartoes ativos
SELECT
    c.nome AS titular,
    ca.numero_cartao,
    tc.nome AS modalidade_cartao,
    ca.limite_aprovado,
    COALESCE(SUM(t.valor), 0.00) AS total_gasto_ativo,
    (ca.limite_aprovado - COALESCE(SUM(t.valor), 0.00)) AS limite_disponivel
FROM cartao ca
JOIN tipo_cartao tc ON tc.id_tipo_cartao = ca.id_tipo_cartao
JOIN conta ct ON ct.id_conta = ca.id_conta
JOIN cliente c ON c.id_cliente = ct.id_cliente
LEFT JOIN transacao t ON t.id_cartao = ca.id_cartao AND t.status = 'ATIVA'
WHERE tc.permite_credito = TRUE
GROUP BY ca.id_cartao, c.nome, ca.numero_cartao, tc.nome, ca.limite_aprovado;

--carteira de investimentos
SELECT
    c.nome AS investidor,
    ct.numero_conta,
    i.nome_produto,
    tr.nome AS rentabilidade,
    tr.indexador,
    af.valor_aplicado,
    fn_rendimento_aplicacao(af.id_aplicacao) AS rendimento_acumulado
FROM aplicacao_financeira af
JOIN conta ct ON ct.id_conta = af.id_conta
JOIN cliente c ON c.id_cliente = ct.id_cliente
JOIN investimento i ON i.id_investimento = af.id_investimento
JOIN tipo_rentabilidade tr ON tr.id_tipo_rentabilidade = i.id_tipo_rentabilidade
ORDER BY af.valor_aplicado DESC;

/* group by, order by */

SELECT
    mp.nome AS meio_pagamento,
    COUNT(t.id_transacao) AS qtd_operacoes,
    SUM(t.valor) AS volume_total,
    ROUND(AVG(t.valor), 2) AS ticket_medio
FROM meio_pagamento mp
JOIN transacao t ON t.id_meio_pagamento = mp.id_meio_pagamento
WHERE t.status = 'ATIVA'
GROUP BY mp.id_meio_pagamento, mp.nome
ORDER BY volume_total DESC;

/* consulta integrada (join, where, group by, having, order by)*/

SELECT
    c.id_cliente,
    c.cpf_cnpj,
    c.nome AS cliente,
    COUNT(af.id_aplicacao) AS qtd_aplicacoes,
    SUM(af.valor_aplicado) AS total_investido,
    ROUND(AVG(af.valor_aplicado), 2) AS media_por_aporte
FROM cliente c
JOIN conta ct ON ct.id_cliente = c.id_cliente
JOIN aplicacao_financeira af ON af.id_conta = ct.id_conta
WHERE ct.status_conta = 'ATIVA'
GROUP BY c.id_cliente, c.cpf_cnpj, c.nome
HAVING SUM(af.valor_aplicado) >= 5000.00
ORDER BY total_investido DESC;

/* testes da view, function e procedure (rodam depois dos inserts) */

SELECT * FROM vw_saldo_clientes;

SELECT fn_rendimento_aplicacao(1, 30) AS rendimento_30_dias;

CALL sp_realizar_transferencia('10001-1', '10002-2', 100.00, 1, 'Teste');
