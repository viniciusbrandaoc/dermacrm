#!/usr/bin/env python3
"""Guarda de escrita do DermaCRM (PreToolUse em Edit, Write e MultiEdit).

Bloqueia, com exit 2 e motivo em stderr (o Claude lê e corrige o rumo):
  1. docs/arquitetura/: o documento aprovado é só leitura; divergência vira ADR.
  2. .env e variantes: segredo nunca é escrito pelo agente (.env.example incluído:
     o dono mantém).
  3. Migration Flyway que já está na main: migration nova sempre, nunca editar antiga.
Rápido (só git local), bem abaixo de 1 s.
"""
import json
import os
import subprocess
import sys


def raiz_do_repo() -> str:
    return os.environ.get("CLAUDE_PROJECT_DIR") or os.getcwd()


def bloquear(motivo: str) -> None:
    print(f"Bloqueado pelo harness do DermaCRM: {motivo}", file=sys.stderr)
    sys.exit(2)


def migration_na_main(raiz: str, relativo: str) -> bool:
    for ref in ("origin/main", "main"):
        r = subprocess.run(
            ["git", "-C", raiz, "cat-file", "-e", f"{ref}:{relativo}"],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        if r.returncode == 0:
            return True
    return False


def main() -> None:
    try:
        dados = json.load(sys.stdin)
    except json.JSONDecodeError:
        return
    caminho = (dados.get("tool_input") or {}).get("file_path") or ""
    if not caminho:
        return
    raiz = os.path.realpath(raiz_do_repo())
    absoluto = os.path.realpath(os.path.join(raiz, caminho))
    relativo = os.path.relpath(absoluto, raiz)
    nome = os.path.basename(absoluto)

    if relativo.startswith("docs/arquitetura" + os.sep) or relativo == "docs/arquitetura":
        bloquear(
            "docs/arquitetura/ é só leitura. Se a implementação precisa divergir do "
            "documento, registre um ADR novo em docs/adr/."
        )
    if nome == ".env" or nome.startswith(".env."):
        bloquear("arquivos .env* não são escritos pelo agente. Peça ao dono.")
    if "/db/migration/" in absoluto and nome.endswith(".sql") and migration_na_main(raiz, relativo):
        bloquear(
            f"{relativo} já está na main. Nunca edite migration aplicada: "
            "crie uma nova (próximo número de versão)."
        )


if __name__ == "__main__":
    main()
