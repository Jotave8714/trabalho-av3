#!/bin/bash
# Script de compilação e execução do Simulador de Sistema de Arquivos

echo "=== Simulador de Sistema de Arquivos ==="
echo ""

# Cria diretório de saída
mkdir -p bin

# Coleta todos os arquivos .java
find src -name "*.java" > fontes.txt

echo "Compilando..."
javac -encoding UTF-8 -d bin @fontes.txt
STATUS=$?
rm -f fontes.txt

if [ $STATUS -ne 0 ]; then
    echo "Falha na compilação."
    exit 1
fi

echo "Compilação concluída com sucesso!"
echo ""
echo "Para executar:"
echo "  java -cp bin simulador.Main"
echo ""

# Pergunta se deseja executar agora
read -r -p "Executar agora? [s/N] " resposta
case "$resposta" in
    [sS])
        echo ""
        java -cp bin simulador.Main
        ;;
    *)
        echo "Execute manualmente com: java -cp bin simulador.Main"
        ;;
esac
