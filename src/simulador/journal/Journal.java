package simulador.journal;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class Journal {

    private final Path arquivoLog;

    public Journal(String caminhoLog) {
        this.arquivoLog = Paths.get(caminhoLog);
    }

    /**
     * Registra início de operação (WAL: write before execute).
     * Retorna a entrada para posterior conclusão ou falha.
     */
    public EntradaJournal registrarInicio(TipoOperacao tipo, String... parametros) {
        EntradaJournal entrada = new EntradaJournal(tipo, parametros);
        escreverLinha(entrada.paraLinha());
        return entrada;
    }

    public void registrarConclusao(EntradaJournal entrada) {
        entrada.setStatus(EntradaJournal.Status.CONCLUIDO);
        escreverLinha(entrada.paraLinha());
    }

    public void registrarFalha(EntradaJournal entrada) {
        entrada.setStatus(EntradaJournal.Status.FALHOU);
        escreverLinha(entrada.paraLinha());
    }

    public void exibirLog() {
        if (!Files.exists(arquivoLog)) {
            System.out.println("Journal vazio. Nenhuma operação registrada.");
            return;
        }
        try {
            List<String> linhas = Files.readAllLines(arquivoLog);
            System.out.println("╔══════════════════════════════════════════════════════════════════════════════╗");
            System.out.println("║                        JOURNAL DE OPERAÇÕES                                 ║");
            System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
            if (linhas.isEmpty()) {
                System.out.println("║  (sem registros)                                                             ║");
            } else {
                linhas.forEach(linha -> System.out.println("  " + linha));
            }
            System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
            System.out.printf("║  Total de entradas: %-56d║%n", linhas.size());
            System.out.println("╚══════════════════════════════════════════════════════════════════════════════╝");
        } catch (IOException e) {
            System.err.println("Erro ao ler journal: " + e.getMessage());
        }
    }

    private void escreverLinha(String linha) {
        try (BufferedWriter escritor = Files.newBufferedWriter(
                arquivoLog, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            escritor.write(linha);
            escritor.newLine();
        } catch (IOException e) {
            System.err.println("Erro ao escrever no journal: " + e.getMessage());
        }
    }
}
