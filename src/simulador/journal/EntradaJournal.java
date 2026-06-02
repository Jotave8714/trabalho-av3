package simulador.journal;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class EntradaJournal {

    public enum Status {
        PENDENTE, CONCLUIDO, FALHOU
    }

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final String id;
    private final LocalDateTime timestamp;
    private Status status;
    private final TipoOperacao tipo;
    private final String[] parametros;

    public EntradaJournal(TipoOperacao tipo, String... parametros) {
        this.id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.timestamp = LocalDateTime.now();
        this.status = Status.PENDENTE;
        this.tipo = tipo;
        this.parametros = parametros;
    }

    public String getId() { return id; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public TipoOperacao getTipo() { return tipo; }

    public String paraLinha() {
        String params = String.join(", ", parametros);
        return String.format("[%s] %s | %-10s | %-20s | %s",
                id,
                timestamp.format(FORMATO),
                status.name(),
                tipo.name(),
                params);
    }

    @Override
    public String toString() {
        return paraLinha();
    }
}
