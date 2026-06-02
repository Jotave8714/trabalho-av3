package simulador.shell;

import simulador.SimuladorSistemaArquivos;

import java.util.Scanner;

public class Shell {

    private static final String PROMPT = "fs:/> ";

    private final SimuladorSistemaArquivos simulador;
    private final Scanner leitor;

    public Shell(SimuladorSistemaArquivos simulador) {
        this.simulador = simulador;
        this.leitor    = new Scanner(System.in);
    }

    public void iniciar() {
        exibirBanner();
        System.out.println("Digite 'help' para ver os comandos disponíveis.\n");

        while (true) {
            System.out.print(PROMPT);
            if (!leitor.hasNextLine()) break;
            String linha = leitor.nextLine().trim();
            if (linha.isEmpty()) continue;

            // Divide em no máximo 3 partes: comando, arg1, resto (permite espaços no conteúdo)
            String[] partes = linha.split("\\s+", 3);
            String comando = partes[0].toLowerCase();

            switch (comando) {
                case "ls":
                    String alvoLs = partes.length > 1 ? partes[1] : "/";
                    simulador.listarDiretorio(alvoLs);
                    break;

                case "mkdir":
                    if (validarArgs(partes, 2, "mkdir <caminho>")) break;
                    simulador.criarDiretorio(partes[1]);
                    break;

                case "rmdir":
                    if (validarArgs(partes, 2, "rmdir <caminho>")) break;
                    simulador.apagarDiretorio(partes[1]);
                    break;

                case "touch":
                    if (validarArgs(partes, 2, "touch <caminho>")) break;
                    simulador.criarArquivo(partes[1]);
                    break;

                case "write":
                    if (validarArgs(partes, 3, "write <caminho> <conteudo>")) break;
                    simulador.escreverArquivo(partes[1], partes[2]);
                    break;

                case "cat":
                    if (validarArgs(partes, 2, "cat <caminho>")) break;
                    String conteudo = simulador.lerArquivo(partes[1]);
                    if (conteudo != null) {
                        System.out.println("┌── " + partes[1]);
                        System.out.println(conteudo.isEmpty() ? "│  (arquivo vazio)" : conteudo);
                        System.out.println("└──");
                    }
                    break;

                case "cp":
                    if (validarArgs(partes, 3, "cp <origem> <destino>")) break;
                    simulador.copiarArquivo(partes[1], partes[2]);
                    break;

                case "rm":
                    if (validarArgs(partes, 2, "rm <caminho>")) break;
                    simulador.apagarArquivo(partes[1]);
                    break;

                case "mv":
                    if (validarArgs(partes, 3, "mv <caminho> <novo-nome>")) break;
                    simulador.renomear(partes[1], partes[2]);
                    break;

                case "journal":
                    simulador.getJournal().exibirLog();
                    break;

                case "help":
                    exibirAjuda();
                    break;

                case "exit":
                case "quit":
                case "sair":
                    System.out.println("Salvando sistema de arquivos...");
                    simulador.salvarSistema();
                    System.out.println("Até logo!");
                    leitor.close();
                    return;

                default:
                    System.out.println("Comando desconhecido: '" + comando + "'. Digite 'help'.");
            }
            System.out.println();
        }
    }

    /** Retorna true se validação falhou (para uso em break). */
    private boolean validarArgs(String[] partes, int minArgs, String uso) {
        if (partes.length < minArgs) {
            System.out.println("Uso: " + uso);
            return true;
        }
        return false;
    }

    private void exibirBanner() {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║        Simulador de Sistema de Arquivos v1.0             ║");
        System.out.println("║              com Journaling (WAL)                        ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
    }

    private void exibirAjuda() {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║                  COMANDOS DISPONÍVEIS                   ║");
        System.out.println("╠══════════════════════════════════════════════════════════╣");
        System.out.println("║  ls [caminho]               Lista conteúdo do diretório ║");
        System.out.println("║  mkdir <caminho>            Cria um diretório           ║");
        System.out.println("║  rmdir <caminho>            Remove um diretório         ║");
        System.out.println("║  touch <caminho>            Cria um arquivo vazio       ║");
        System.out.println("║  write <caminho> <texto>    Escreve em um arquivo       ║");
        System.out.println("║  cat <caminho>              Exibe conteúdo do arquivo   ║");
        System.out.println("║  cp <origem> <destino>      Copia um arquivo            ║");
        System.out.println("║  rm <caminho>               Remove um arquivo           ║");
        System.out.println("║  mv <caminho> <novo-nome>   Renomeia arquivo/diretório  ║");
        System.out.println("║  journal                    Exibe o log de operações    ║");
        System.out.println("║  help                       Esta ajuda                  ║");
        System.out.println("║  exit                       Salva e sai                 ║");
        System.out.println("╠══════════════════════════════════════════════════════════╣");
        System.out.println("║  Exemplos:                                               ║");
        System.out.println("║    mkdir /documentos                                     ║");
        System.out.println("║    touch /documentos/notas.txt                           ║");
        System.out.println("║    write /documentos/notas.txt Olá Mundo                 ║");
        System.out.println("║    cat /documentos/notas.txt                             ║");
        System.out.println("║    cp /documentos/notas.txt /documentos/backup.txt       ║");
        System.out.println("║    mv /documentos/backup.txt copia-backup.txt            ║");
        System.out.println("║    rm /documentos/copia-backup.txt                       ║");
        System.out.println("║    rmdir /documentos                                     ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
    }
}
