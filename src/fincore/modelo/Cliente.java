package fincore.modelo;

import java.time.LocalDate;

/** Representa uma linha da tabela cliente. */
public class Cliente {

    private int idCliente;
    private String cpfCnpj;
    private String nome;
    private String email;
    private String telefone;
    private LocalDate dataCadastro;

    public Cliente() {
    }

    public Cliente(String cpfCnpj, String nome, String email, String telefone) {
        this.cpfCnpj = cpfCnpj;
        this.nome = nome;
        this.email = email;
        this.telefone = telefone;
    }

    public int getIdCliente() { return idCliente; }
    public void setIdCliente(int idCliente) { this.idCliente = idCliente; }

    public String getCpfCnpj() { return cpfCnpj; }
    public void setCpfCnpj(String cpfCnpj) { this.cpfCnpj = cpfCnpj; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }

    public LocalDate getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDate dataCadastro) { this.dataCadastro = dataCadastro; }

    @Override
    public String toString() {
        return String.format("%-3d %-14s %-20s %-28s %-12s %s",
                idCliente, cpfCnpj, nome, email, telefone, dataCadastro);
    }
}
