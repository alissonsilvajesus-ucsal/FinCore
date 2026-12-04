package fincore.modelo;

import java.math.BigDecimal;

/** Representa uma linha da tabela conta. Valores em dinheiro usam BigDecimal. */
public class Conta {

    private int idConta;
    private String numeroConta;
    private String agencia;
    private BigDecimal saldoDisponivel;
    private BigDecimal limiteChequeEspecial;
    private String statusConta;
    private int idCliente;
    private int idTipoConta;

    // preenchidos so nas consultas com JOIN
    private String nomeCliente;
    private String nomeTipoConta;

    public Conta() {
    }

    public Conta(String numeroConta, String agencia, BigDecimal saldoDisponivel,
                 BigDecimal limiteChequeEspecial, int idCliente, int idTipoConta) {
        this.numeroConta = numeroConta;
        this.agencia = agencia;
        this.saldoDisponivel = saldoDisponivel;
        this.limiteChequeEspecial = limiteChequeEspecial;
        this.statusConta = "ATIVA";
        this.idCliente = idCliente;
        this.idTipoConta = idTipoConta;
    }

    public int getIdConta() { return idConta; }
    public void setIdConta(int idConta) { this.idConta = idConta; }

    public String getNumeroConta() { return numeroConta; }
    public void setNumeroConta(String numeroConta) { this.numeroConta = numeroConta; }

    public String getAgencia() { return agencia; }
    public void setAgencia(String agencia) { this.agencia = agencia; }

    public BigDecimal getSaldoDisponivel() { return saldoDisponivel; }
    public void setSaldoDisponivel(BigDecimal saldoDisponivel) { this.saldoDisponivel = saldoDisponivel; }

    public BigDecimal getLimiteChequeEspecial() { return limiteChequeEspecial; }
    public void setLimiteChequeEspecial(BigDecimal limite) { this.limiteChequeEspecial = limite; }

    public String getStatusConta() { return statusConta; }
    public void setStatusConta(String statusConta) { this.statusConta = statusConta; }

    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

    public int getIdTipoConta() { return idTipoConta; }
    public void setIdTipoConta(int idTipoConta) { this.idTipoConta = idTipoConta; }

    public String getNomeCliente() { return nomeCliente; }
    public void setNomeCliente(String nomeCliente) { this.nomeCliente = nomeCliente; }

    public String getNomeTipoConta() { return nomeTipoConta; }
    public void setNomeTipoConta(String nomeTipoConta) { this.nomeTipoConta = nomeTipoConta; }

    @Override
    public String toString() {
        return String.format("%-3d %-9s ag.%-5s %-19s %-16s saldo %10s  limite %9s  %s",
                idConta, numeroConta, agencia, nomeTipoConta, nomeCliente,
                saldoDisponivel, limiteChequeEspecial, statusConta);
    }
}
