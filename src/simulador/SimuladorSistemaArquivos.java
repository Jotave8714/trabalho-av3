package simulador;

import simulador.journal.EntradaJournal;
import simulador.journal.Journal;
import simulador.journal.TipoOperacao;
import simulador.modelo.Arquivo;
import simulador.modelo.Diretorio;
import simulador.modelo.EntradaSistemaArquivos;

import java.io.*;
import java.time.format.DateTimeFormatter;

public class SimuladorSistemaArquivos {

    private static final String ARQUIVO_SISTEMA = "filesystem.dat";
    private static final String ARQUIVO_JOURNAL  = "journal.log";
    private static final DateTimeFormatter FORMATO_DATA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private Diretorio raiz;
    private final Journal journal;

    public SimuladorSistemaArquivos() {
        this.journal = new Journal(ARQUIVO_JOURNAL);
        this.raiz    = new Diretorio("/");
        carregarSistema();
    }

    // ─────────────────── PERSISTÊNCIA ────────────────────────────────────────

    public void salvarSistema() {
        try (ObjectOutputStream oos =
                new ObjectOutputStream(new FileOutputStream(ARQUIVO_SISTEMA))) {
            oos.writeObject(raiz);
        } catch (IOException e) {
            System.err.println("Erro ao salvar sistema de arquivos: " + e.getMessage());
        }
    }

    private void carregarSistema() {
        File arquivo = new File(ARQUIVO_SISTEMA);
        if (!arquivo.exists()) return;
        try (ObjectInputStream ois =
                new ObjectInputStream(new FileInputStream(arquivo))) {
            raiz = (Diretorio) ois.readObject();
            System.out.println("Sistema de arquivos restaurado de '" + ARQUIVO_SISTEMA + "'.");
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Aviso: não foi possível carregar estado anterior. Iniciando limpo.");
            raiz = new Diretorio("/");
        }
    }

    // ─────────────────── RESOLUÇÃO DE CAMINHO ────────────────────────────────

    private String normalizarCaminho(String caminho) {
        if (caminho == null || caminho.isBlank()) return "/";
        if (!caminho.startsWith("/")) caminho = "/" + caminho;
        if (caminho.length() > 1 && caminho.endsWith("/"))
            caminho = caminho.substring(0, caminho.length() - 1);
        return caminho;
    }

    /** Retorna [caminhoPai, nomeEntrada]. */
    private String[] dividirCaminho(String caminho) {
        int ultimaBarra = caminho.lastIndexOf('/');
        if (ultimaBarra == 0) {
            return new String[]{"/", caminho.substring(1)};
        }
        return new String[]{
            caminho.substring(0, ultimaBarra),
            caminho.substring(ultimaBarra + 1)
        };
    }

    private Diretorio resolverDiretorio(String caminho) {
        if (caminho.equals("/") || caminho.isBlank()) return raiz;
        String[] segmentos = caminho.split("/");
        Diretorio atual = raiz;
        for (String seg : segmentos) {
            if (seg.isBlank()) continue;
            EntradaSistemaArquivos filho = atual.getFilho(seg);
            if (filho == null)
                throw new IllegalArgumentException("Caminho não encontrado: " + caminho);
            if (!(filho instanceof Diretorio))
                throw new IllegalArgumentException("'" + seg + "' não é um diretório.");
            atual = (Diretorio) filho;
        }
        return atual;
    }

    // ─────────────────── OPERAÇÕES DE ARQUIVO ────────────────────────────────

    public void criarArquivo(String caminho) {
        caminho = normalizarCaminho(caminho);
        EntradaJournal entrada = journal.registrarInicio(TipoOperacao.CRIAR_ARQUIVO, caminho);
        try {
            String[] partes = dividirCaminho(caminho);
            validarNome(partes[1]);
            Diretorio pai = resolverDiretorio(partes[0]);
            if (pai.contemFilho(partes[1]))
                throw new IllegalArgumentException("Já existe '" + partes[1] + "' neste diretório.");
            pai.adicionarFilho(new Arquivo(partes[1]));
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Arquivo criado: " + caminho);
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    public void escreverArquivo(String caminho, String conteudo) {
        caminho = normalizarCaminho(caminho);
        EntradaJournal entrada = journal.registrarInicio(
                TipoOperacao.ESCREVER_ARQUIVO, caminho, conteudo.length() + " bytes");
        try {
            String[] partes = dividirCaminho(caminho);
            Diretorio pai = resolverDiretorio(partes[0]);
            EntradaSistemaArquivos ent = pai.getFilho(partes[1]);
            if (ent == null) {
                pai.adicionarFilho(new Arquivo(partes[1], conteudo));
            } else if (ent instanceof Arquivo) {
                ((Arquivo) ent).setConteudo(conteudo);
            } else {
                throw new IllegalArgumentException("'" + partes[1] + "' é um diretório.");
            }
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Escrito em " + caminho + " (" + conteudo.length() + " bytes).");
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    public String lerArquivo(String caminho) {
        caminho = normalizarCaminho(caminho);
        try {
            String[] partes = dividirCaminho(caminho);
            Diretorio pai = resolverDiretorio(partes[0]);
            EntradaSistemaArquivos ent = pai.getFilho(partes[1]);
            if (ent == null)
                throw new IllegalArgumentException("Arquivo não encontrado: " + caminho);
            if (ent instanceof Diretorio)
                throw new IllegalArgumentException("'" + partes[1] + "' é um diretório.");
            return ((Arquivo) ent).getConteudo();
        } catch (Exception e) {
            System.err.println("Erro: " + e.getMessage());
            return null;
        }
    }

    public void copiarArquivo(String origem, String destino) {
        origem  = normalizarCaminho(origem);
        destino = normalizarCaminho(destino);
        EntradaJournal entrada = journal.registrarInicio(
                TipoOperacao.COPIAR_ARQUIVO, origem + " -> " + destino);
        try {
            String[] partesOrigem = dividirCaminho(origem);
            Diretorio paiOrigem = resolverDiretorio(partesOrigem[0]);
            EntradaSistemaArquivos ent = paiOrigem.getFilho(partesOrigem[1]);
            if (ent == null)
                throw new IllegalArgumentException("Origem não encontrada: " + origem);
            if (!(ent instanceof Arquivo))
                throw new IllegalArgumentException("Origem não é um arquivo.");

            String[] partesDestino = dividirCaminho(destino);
            Diretorio paiDestino = resolverDiretorio(partesDestino[0]);
            if (paiDestino.contemFilho(partesDestino[1]))
                throw new IllegalArgumentException("Destino já existe: " + destino);

            Arquivo copia = new Arquivo(partesDestino[1], ((Arquivo) ent).getConteudo());
            paiDestino.adicionarFilho(copia);
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Copiado: " + origem + " → " + destino);
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    public void apagarArquivo(String caminho) {
        caminho = normalizarCaminho(caminho);
        EntradaJournal entrada = journal.registrarInicio(TipoOperacao.APAGAR_ARQUIVO, caminho);
        try {
            String[] partes = dividirCaminho(caminho);
            Diretorio pai = resolverDiretorio(partes[0]);
            EntradaSistemaArquivos ent = pai.getFilho(partes[1]);
            if (ent == null)
                throw new IllegalArgumentException("Não encontrado: " + caminho);
            if (ent instanceof Diretorio)
                throw new IllegalArgumentException("'" + partes[1] + "' é diretório. Use rmdir.");
            pai.removerFilho(partes[1]);
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Arquivo removido: " + caminho);
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    public void renomearArquivo(String caminho, String novoNome) {
        caminho = normalizarCaminho(caminho);
        EntradaJournal entrada = journal.registrarInicio(
                TipoOperacao.RENOMEAR_ARQUIVO, caminho + " -> " + novoNome);
        try {
            validarNome(novoNome);
            String[] partes = dividirCaminho(caminho);
            Diretorio pai = resolverDiretorio(partes[0]);
            EntradaSistemaArquivos ent = pai.getFilho(partes[1]);
            if (ent == null)
                throw new IllegalArgumentException("Não encontrado: " + caminho);
            if (ent instanceof Diretorio)
                throw new IllegalArgumentException("Use mv para diretórios.");
            if (pai.contemFilho(novoNome))
                throw new IllegalArgumentException("Já existe '" + novoNome + "' neste diretório.");
            pai.removerFilho(partes[1]);
            ent.setNome(novoNome);
            ent.atualizarModificacao();
            pai.adicionarFilho(ent);
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Renomeado: " + partes[1] + " → " + novoNome);
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    // ─────────────────── OPERAÇÕES DE DIRETÓRIO ──────────────────────────────

    public void criarDiretorio(String caminho) {
        caminho = normalizarCaminho(caminho);
        EntradaJournal entrada = journal.registrarInicio(TipoOperacao.CRIAR_DIRETORIO, caminho);
        try {
            String[] partes = dividirCaminho(caminho);
            validarNome(partes[1]);
            Diretorio pai = resolverDiretorio(partes[0]);
            if (pai.contemFilho(partes[1]))
                throw new IllegalArgumentException("Já existe '" + partes[1] + "' neste diretório.");
            pai.adicionarFilho(new Diretorio(partes[1]));
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Diretório criado: " + caminho);
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    public void apagarDiretorio(String caminho) {
        caminho = normalizarCaminho(caminho);
        EntradaJournal entrada = journal.registrarInicio(TipoOperacao.APAGAR_DIRETORIO, caminho);
        try {
            String[] partes = dividirCaminho(caminho);
            Diretorio pai = resolverDiretorio(partes[0]);
            EntradaSistemaArquivos ent = pai.getFilho(partes[1]);
            if (ent == null)
                throw new IllegalArgumentException("Não encontrado: " + caminho);
            if (!(ent instanceof Diretorio))
                throw new IllegalArgumentException("'" + partes[1] + "' não é diretório. Use rm.");
            pai.removerFilho(partes[1]);
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Diretório removido: " + caminho);
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    public void renomearDiretorio(String caminho, String novoNome) {
        caminho = normalizarCaminho(caminho);
        EntradaJournal entrada = journal.registrarInicio(
                TipoOperacao.RENOMEAR_DIRETORIO, caminho + " -> " + novoNome);
        try {
            validarNome(novoNome);
            String[] partes = dividirCaminho(caminho);
            Diretorio pai = resolverDiretorio(partes[0]);
            EntradaSistemaArquivos ent = pai.getFilho(partes[1]);
            if (ent == null)
                throw new IllegalArgumentException("Não encontrado: " + caminho);
            if (!(ent instanceof Diretorio))
                throw new IllegalArgumentException("'" + partes[1] + "' não é diretório.");
            if (pai.contemFilho(novoNome))
                throw new IllegalArgumentException("Já existe '" + novoNome + "' neste diretório.");
            pai.removerFilho(partes[1]);
            ent.setNome(novoNome);
            ent.atualizarModificacao();
            pai.adicionarFilho(ent);
            salvarSistema();
            journal.registrarConclusao(entrada);
            System.out.println("Renomeado: " + partes[1] + " → " + novoNome);
        } catch (Exception e) {
            journal.registrarFalha(entrada);
            System.err.println("Erro: " + e.getMessage());
        }
    }

    public void listarDiretorio(String caminho) {
        caminho = normalizarCaminho(caminho);
        try {
            Diretorio dir = resolverDiretorio(caminho);
            System.out.println("Conteúdo de: " + caminho);
            System.out.printf("%-8s %-30s %-12s %-20s%n", "TIPO", "NOME", "TAMANHO", "MODIFICADO");
            System.out.println("─".repeat(72));
            if (dir.getFilhos().isEmpty()) {
                System.out.println("  (diretório vazio)");
                return;
            }
            for (EntradaSistemaArquivos ent : dir.getFilhos().values()) {
                boolean ehDir = ent instanceof Diretorio;
                String tamanho = ehDir
                        ? ent.getTamanho() + " itens"
                        : ent.getTamanho() + " bytes";
                System.out.printf("%-8s %-30s %-12s %-20s%n",
                        ehDir ? "DIR" : "ARQUIVO",
                        ent.getNome(),
                        tamanho,
                        ent.getDataModificacao().format(FORMATO_DATA));
            }
        } catch (Exception e) {
            System.err.println("Erro: " + e.getMessage());
        }
    }

    /** Renomeia arquivo ou diretório detectando o tipo automaticamente. */
    public void renomear(String caminho, String novoNome) {
        caminho = normalizarCaminho(caminho);
        try {
            String[] partes = dividirCaminho(caminho);
            Diretorio pai = resolverDiretorio(partes[0]);
            EntradaSistemaArquivos ent = pai.getFilho(partes[1]);
            if (ent == null)
                throw new IllegalArgumentException("Não encontrado: " + caminho);
            if (ent instanceof Diretorio) {
                renomearDiretorio(caminho, novoNome);
            } else {
                renomearArquivo(caminho, novoNome);
            }
        } catch (Exception e) {
            System.err.println("Erro: " + e.getMessage());
        }
    }

    // ─────────────────── VALIDAÇÃO ────────────────────────────────────────────

    private void validarNome(String nome) {
        if (nome == null || nome.isBlank())
            throw new IllegalArgumentException("Nome não pode ser vazio.");
        if (nome.contains("/"))
            throw new IllegalArgumentException("Nome não pode conter '/'.");
    }

    public Journal getJournal() { return journal; }
}
