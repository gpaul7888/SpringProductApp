# ==============================================================================
# FILE ROLE: Project-local shell environment activator (JDK 25 + Node 24).
# WHY IT EXISTS: Isolates this project's toolchain from the system Java 8 setup
# so sourcing it activates .jdk/ and .node/ only in the current terminal.
# CONNECTIONS:
#   - Sourced by start-all.sh (and manually before running java/node/npm/npx).
#   - Does not affect mvnw directly (mvnw has its own .jdk/ selector block).
# ==============================================================================
# Usage: cd into this project, then: source env.sh   (current terminal only)
# Safety: does nothing if sourced from outside this project (e.g. from ~/.bashrc).
# Uses project-local .jdk/ and .node/ if present; otherwise the system java/node.
# Resolve the absolute directory containing this env.sh file.
_proj="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# Only modify PATH/JAVA_HOME when the shell's current folder is inside this project.
case "$PWD/" in
  "$_proj"/*)
    # Find the project-local JDK 25 folder under .jdk/, if installed.
    _jdk="$(ls -d "$_proj"/.jdk/jdk-25* 2>/dev/null | head -1)"
    # Export JAVA_HOME and prepend its bin/ to PATH for this terminal session only.
    if [ -n "$_jdk" ]; then export JAVA_HOME="$_jdk"; export PATH="$JAVA_HOME/bin:$PATH"; fi
    # Prepend project-local Node/npm binaries to PATH if .node/bin exists.
    if [ -d "$_proj/.node/bin" ]; then export PATH="$_proj/.node/bin:$PATH"; fi
    # Confirm activation to the developer.
    echo "Project env enabled for this terminal only." ;;
  *)
    # Refuse to alter shells opened outside this repo (protects system Java 8).
    echo "env.sh: skipped (only works inside $_proj). Other projects keep system Java." ;;
esac
# Clean up temporary helper variables from the caller's shell environment.
unset _proj _jdk
