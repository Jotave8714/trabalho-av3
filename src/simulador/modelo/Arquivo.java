package simulador.modelo;

public class Arquivo extends EntradaSistemaArquivos {

    private static final long serialVersionUID = 1L;

    private String conteudo;

    public Arquivo(String nome) {
        super(nome);
        this.conteudo = "";
    }

    public Arquivo(String nome, String conteudo) {
        super(nome);
        this.conteudo = conteudo != null ? conteudo : "";
    }

    public String getConteudo() { return conteudo; }

    public void setConteudo(String conteudo) {
        this.conteudo = conteudo != null ? conteudo : "";
        atualizarModificacao();
    }

    @Override
    public String getTipo() { return "ARQUIVO"; }

    @Override
    public long getTamanho() { return conteudo.length(); }
}
