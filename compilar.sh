#!/usr/bin/env bash
# Recompila o projeto do zero e confere se a versão nova do Main foi gerada.
# Uso: ./compilar.sh      (depois rode: java -Dstdout.encoding=UTF-8 -cp out biblioteca.Main)
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir out
javac -encoding UTF-8 -d out $(find src test -name "*.java")
if javap -p -c -cp out biblioteca.Main | grep -q "MenuEmprestimos"; then
    echo "OK: Main atualizado (inclui MenuEmprestimos)."
else
    echo "ERRO: o Main compilado não é a versão nova. Verifique a branch com: git branch --show-current" >&2
    exit 1
fi
