package simulador;

import simulador.shell.Shell;

public class Main {

    public static void main(String[] args) {
        SimuladorSistemaArquivos simulador = new SimuladorSistemaArquivos();
        Shell shell = new Shell(simulador);
        shell.iniciar();
    }
}
