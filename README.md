# Simulador de Sistema de Arquivos com Journaling

> Trabalho AV3 — Sistemas Operacionais  
> Linguagem: Java (sem dependências externas)

---

## Parte 1 — Introdução ao Sistema de Arquivos com Journaling

### O que é um Sistema de Arquivos?

Um **sistema de arquivos** é a camada do sistema operacional responsável por organizar, armazenar e recuperar dados em um dispositivo de armazenamento. Ele define como os dados são estruturados em disco: como arquivos são nomeados, onde são fisicamente guardados, como diretórios agrupam arquivos e como os metadados (permissões, datas, tamanhos) são mantidos.

Sem um sistema de arquivos, os dados em disco seriam apenas uma sequência de bytes sem significado. Sistemas como FAT32, NTFS, ext4 e APFS são exemplos de implementações reais.

**Importância:**
- Organização hierárquica de dados (árvore de diretórios)
- Recuperação eficiente de arquivos por nome
- Controle de permissões e acesso
- Integridade dos dados em caso de falha

### O que é Journaling?

**Journaling** é uma técnica de tolerância a falhas usada em sistemas de arquivos modernos. Antes de executar qualquer operação que modifique o estado do sistema (criar, apagar, renomear um arquivo), o sistema registra a intenção da operação em um **log (journal)**.

Se o sistema travar no meio de uma operação (queda de energia, crash), ao ser reiniciado ele consulta o journal e:
- **Completa** operações que foram registradas mas não concluídas, ou
- **Desfaz** operações parciais que deixariam o sistema em estado inconsistente

#### Tipos de Journaling

| Tipo | Descrição |
|------|-----------|
| **Write-Ahead Logging (WAL)** | Registra a operação *antes* de executá-la. Usado neste simulador. |
| **Log-Structured** | Todo o sistema de arquivos é um log sequencial (ex: LFS). |
| **Copy-on-Write (CoW)** | Cria cópias dos dados antes de modificá-los (ex: ZFS, Btrfs). |
| **Journaling de Metadados** | Registra apenas mudanças de metadados, não dos dados em si (ex: ext3 padrão). |
| **Journaling Completo** | Registra tanto metadados quanto dados (máxima segurança, menor desempenho). |

Este simulador implementa **Write-Ahead Logging**: cada operação gera dois registros no `journal.log` — um `PENDENTE` antes da execução e um `CONCLUIDO` (ou `FALHOU`) após.

---

## Parte 2 — Arquitetura do Simulador

### Estrutura de Diretórios

```
trabalho-av3/
├── src/simulador/
│   ├── Main.java                          ← Ponto de entrada
│   ├── SimuladorSistemaArquivos.java      ← Núcleo do simulador
│   ├── modelo/
│   │   ├── EntradaSistemaArquivos.java    ← Classe abstrata base
│   │   ├── Arquivo.java                   ← Representação de arquivo
│   │   └── Diretorio.java                 ← Representação de diretório
│   ├── journal/
│   │   ├── TipoOperacao.java              ← Enum de operações
│   │   ├── EntradaJournal.java            ← Registro de uma operação
│   │   └── Journal.java                   ← Gerenciador do log WAL
│   └── shell/
│       └── Shell.java                     ← Interface interativa (REPL)
├── bin/                                   ← Classes compiladas
├── compilar.sh                            ← Script de build
└── README.md
```

**Arquivos gerados em tempo de execução:**
| Arquivo | Descrição |
|---------|-----------|
| `filesystem.dat` | Estado completo do sistema de arquivos (serialização Java) |
| `journal.log` | Log de todas as operações (texto, append-only) |

### Estruturas de Dados

A árvore do sistema de arquivos é construída com:

```
Diretorio (raiz "/")
 ├── Arquivo (nome, conteudo, datas)
 ├── Arquivo (...)
 └── Diretorio (nome, datas)
      ├── Arquivo (...)
      └── Diretorio (...)
```

Cada `Diretorio` usa um `LinkedHashMap<String, EntradaSistemaArquivos>` para mapear nomes para entradas, preservando a ordem de inserção.

### Journaling — Estrutura do Log

Cada operação gera dois registros no `journal.log`:

```
[ID]      TIMESTAMP           | STATUS     | OPERAÇÃO             | PARÂMETROS
[7C358AA3] 2026-06-01T21:01:59 | PENDENTE   | CRIAR_DIRETORIO      | /documentos
[7C358AA3] 2026-06-01T21:01:59 | CONCLUIDO  | CRIAR_DIRETORIO      | /documentos
```

**Campos:**
- `ID` — identificador único de 8 chars (UUID truncado) que correlaciona PENDENTE com CONCLUIDO
- `TIMESTAMP` — momento exato do registro
- `STATUS` — `PENDENTE`, `CONCLUIDO` ou `FALHOU`
- `OPERAÇÃO` — tipo da operação (enum `TipoOperacao`)
- `PARÂMETROS` — caminhos/valores envolvidos

---

## Parte 3 — Implementação em Java

### `EntradaSistemaArquivos` (classe abstrata)

Classe base `Serializable` para arquivos e diretórios. Mantém `nome`, `dataCriacao` e `dataModificacao`. Define os contratos abstratos `getTipo()` e `getTamanho()`.

### `Arquivo`

Estende `EntradaSistemaArquivos`. Armazena o conteúdo como `String`. `getTamanho()` retorna o comprimento do conteúdo em bytes.

### `Diretorio`

Estende `EntradaSistemaArquivos`. Mantém os filhos em `LinkedHashMap<String, EntradaSistemaArquivos>`. Suporta operações de adição, remoção e consulta de filhos.

### `TipoOperacao` (enum)

```java
CRIAR_ARQUIVO, APAGAR_ARQUIVO, RENOMEAR_ARQUIVO, COPIAR_ARQUIVO,
ESCREVER_ARQUIVO, CRIAR_DIRETORIO, APAGAR_DIRETORIO, RENOMEAR_DIRETORIO
```

### `EntradaJournal`

Representa um único registro no journal. Contém ID (UUID), timestamp, status mutável e tipo de operação. O método `paraLinha()` serializa o registro para a linha de texto gravada no log.

### `Journal`

Gerencia o arquivo `journal.log` em modo append. Expõe três métodos principais:

| Método | Ação |
|--------|------|
| `registrarInicio(tipo, params)` | Grava linha PENDENTE, retorna a entrada |
| `registrarConclusao(entrada)` | Grava linha CONCLUIDO |
| `registrarFalha(entrada)` | Grava linha FALHOU |
| `exibirLog()` | Lê e imprime todo o journal |

### `SimuladorSistemaArquivos`

Núcleo do sistema. Mantém referência à raiz (`Diretorio`) e ao `Journal`. Implementa todas as operações seguindo o protocolo WAL:

```
1. journal.registrarInicio(...)   ← WAL: registra ANTES
2. executa operação na árvore
3. salvarSistema()                ← persiste filesystem.dat
4. journal.registrarConclusao()   ← confirma sucesso
   (em erro: journal.registrarFalha())
```

**Operações implementadas:**

| Método | Descrição |
|--------|-----------|
| `criarArquivo(caminho)` | Cria arquivo vazio |
| `escreverArquivo(caminho, conteudo)` | Escreve/sobrescreve conteúdo |
| `lerArquivo(caminho)` | Retorna conteúdo como String |
| `copiarArquivo(origem, destino)` | Copia arquivo para novo caminho |
| `apagarArquivo(caminho)` | Remove arquivo |
| `renomearArquivo(caminho, novoNome)` | Renomeia arquivo |
| `criarDiretorio(caminho)` | Cria diretório |
| `apagarDiretorio(caminho)` | Remove diretório e conteúdo |
| `renomearDiretorio(caminho, novoNome)` | Renomeia diretório |
| `listarDiretorio(caminho)` | Lista entradas formatadas |
| `renomear(caminho, novoNome)` | Auto-detecta tipo e delega |

### `Shell`

Loop REPL (Read-Eval-Print Loop) que lê comandos do `stdin`, parseia e chama o `SimuladorSistemaArquivos`. Ao digitar `exit`, salva o sistema antes de encerrar.

**Comandos disponíveis no Shell:**

| Comando | Ação |
|---------|------|
| `ls [caminho]` | Lista diretório |
| `mkdir <caminho>` | Cria diretório |
| `rmdir <caminho>` | Remove diretório |
| `touch <caminho>` | Cria arquivo vazio |
| `write <caminho> <texto>` | Escreve no arquivo |
| `cat <caminho>` | Exibe conteúdo |
| `cp <origem> <destino>` | Copia arquivo |
| `rm <caminho>` | Remove arquivo |
| `mv <caminho> <novo-nome>` | Renomeia arquivo/diretório |
| `journal` | Exibe log de operações |
| `help` | Ajuda |
| `exit` | Salva e encerra |

---

## Parte 4 — Instalação e Funcionamento

### Pré-requisitos

- **Java JDK 11** ou superior  
  Verificar instalação: `java -version` e `javac -version`

### Passo a Passo

#### 1. Clonar ou baixar o projeto

```bash
git clone <url-do-repositorio>
cd trabalho-av3
```

#### 2. Compilar com o script

```bash
bash compilar.sh
```

O script compila todos os `.java` para o diretório `bin/` e pergunta se deseja executar imediatamente.

#### 3. Compilação manual (alternativa)

```bash
mkdir -p bin
find src -name "*.java" > fontes.txt
javac -encoding UTF-8 -d bin @fontes.txt
```

#### 4. Executar

```bash
java -cp bin simulador.Main
```

#### 5. Sessão de exemplo

```
╔══════════════════════════════════════════════════════════╗
║        Simulador de Sistema de Arquivos v1.0             ║
║              com Journaling (WAL)                        ║
╚══════════════════════════════════════════════════════════╝
Digite 'help' para ver os comandos disponíveis.

fs:/> mkdir /documentos
Diretório criado: /documentos

fs:/> touch /documentos/notas.txt
Arquivo criado: /documentos/notas.txt

fs:/> write /documentos/notas.txt Olá Mundo!
Escrito em /documentos/notas.txt (10 bytes).

fs:/> cat /documentos/notas.txt
┌── /documentos/notas.txt
Olá Mundo!
└──

fs:/> cp /documentos/notas.txt /documentos/backup.txt
Copiado: /documentos/notas.txt → /documentos/backup.txt

fs:/> ls /documentos
TIPO     NOME                           TAMANHO      MODIFICADO
────────────────────────────────────────────────────────────────────────
ARQUIVO  notas.txt                      10 bytes     01/06/2026 21:00:00
ARQUIVO  backup.txt                     10 bytes     01/06/2026 21:00:00

fs:/> mv /documentos/backup.txt copia-final.txt
Renomeado: backup.txt → copia-final.txt

fs:/> rm /documentos/copia-final.txt
Arquivo removido: /documentos/copia-final.txt

fs:/> rmdir /documentos
Diretório removido: /documentos

fs:/> journal
(exibe todos os registros WAL com status PENDENTE/CONCLUIDO)

fs:/> exit
Salvando sistema de arquivos...
Até logo!
```

#### 6. Verificar os arquivos gerados

```bash
ls -lh filesystem.dat journal.log
cat journal.log
```

#### 7. Testar persistência

Execute o simulador, crie arquivos, saia com `exit`. Execute novamente — o estado anterior será restaurado automaticamente.

### Estrutura dos Arquivos Gerados

| Arquivo | Formato | Descrição |
|---------|---------|-----------|
| `filesystem.dat` | Binário (Java Serialization) | Árvore completa do sistema de arquivos |
| `journal.log` | Texto (append-only) | Histórico de todas as operações WAL |

---

## Tecnologias Utilizadas

| Recurso | Uso |
|---------|-----|
| `java.io.Serializable` | Persistência da árvore de arquivos |
| `java.io.ObjectOutputStream/InputStream` | Serialização/deserialização |
| `java.nio.file.Files` | Escrita append-only no journal |
| `java.util.LinkedHashMap` | Mapa de filhos com ordem preservada |
| `java.util.UUID` | IDs únicos das entradas do journal |
| `java.util.Scanner` | Leitura de comandos no shell |
