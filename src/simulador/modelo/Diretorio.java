package simulador.modelo;

import java.util.LinkedHashMap;

public class Diretorio extends EntradaSistemaArquivos {

    private static final long serialVersionUID = 1L;

    private LinkedHashMap<String, EntradaSistemaArquivos> filhos;

    public Diretorio(String nome) {
        super(nome);
        this.filhos = new LinkedHashMap<>();
    }

    public LinkedHashMap<String, EntradaSistemaArquivos> getFilhos() { return filhos; }

    public void adicionarFilho(EntradaSistemaArquivos entrada) {
        filhos.put(entrada.getNome(), entrada);
        atualizarModificacao();
    }

    public void removerFilho(String nome) {
        filhos.remove(nome);
        atualizarModificacao();
    }

    public EntradaSistemaArquivos getFilho(String nome) {
        return filhos.get(nome);
    }

    public boolean contemFilho(String nome) {
        return filhos.containsKey(nome);
    }

    @Override
    public String getTipo() { return "DIR    "; }

    @Override
    public long getTamanho() { return filhos.size(); }
}
