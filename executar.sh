#!/usr/bin/env bash
# Compila (se necessário) e executa o sistema.
cd "$(dirname "$0")"
./compilar.sh && java -Dstdout.encoding=UTF-8 -cp out biblioteca.Main
