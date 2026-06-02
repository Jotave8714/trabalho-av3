package simulador.modelo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public abstract class EntradaSistemaArquivos implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    protected String nome;
    protected LocalDateTime dataCriacao;
    protected LocalDateTime dataModificacao;

    public EntradaSistemaArquivos(String nome) {
        this.nome = nome;
        this.dataCriacao = LocalDateTime.now();
        this.dataModificacao = LocalDateTime.now();
    }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public LocalDateTime getDataModificacao() { return dataModificacao; }

    public void atualizarModificacao() {
        this.dataModificacao = LocalDateTime.now();
    }

    public abstract String getTipo();
    public abstract long getTamanho();

    @Override
    public String toString() {
        return String.format("[%s] %-30s %8d bytes  criado: %s",
                getTipo(), nome, getTamanho(), dataCriacao.format(FORMATO));
    }
}
