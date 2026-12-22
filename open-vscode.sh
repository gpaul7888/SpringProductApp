#!/bin/bash
# ==============================================================================
# FILE ROLE: Isolated VS Code launcher for this project.
# WHY IT EXISTS: Points VS Code at .jdk/ (Java 25) and stores settings/extensions
# under .vscode-isolated/ so the user's normal Java 8 VS Code stays untouched.
# CONNECTIONS: Reads .jdk/jdk-25* inside this repo root and opens the repo.
# ==============================================================================
# Opens this project in an ISOLATED VS Code (own settings + extensions, stored in .vscode-isolated/).
# Your normal VS Code and other projects are not touched.
# Resolve repo root path even when invoked from another working directory.
P="$(cd "$(dirname "$0")" && pwd)"
# Point JAVA_HOME/PATH at project-local JDK 25 only for the launched VS Code process.
export JAVA_HOME="$(ls -d "$P"/.jdk/jdk-25* | head -1)"; export PATH="$JAVA_HOME/bin:$PATH"
# Replace shell with VS Code using isolated user-data and extensions directories.
exec code --user-data-dir "$P/.vscode-isolated/data" --extensions-dir "$P/.vscode-isolated/ext" "$P"
