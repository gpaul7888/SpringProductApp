# Instructions for Claude

## Isolation rule (most important)

This project uses **Java 25**. The rest of this computer uses **Java 8/7** for other, unrelated
projects. Nothing done for this project may affect those projects or the system Java 8 setup.

**Never, for this project's sake:**
- Create, edit, move or delete files outside this project folder. Temporary files in the session
  scratchpad, and the normal download caches in `~/.m2` and `~/.npm`, are fine.
- Install, remove or upgrade a system JDK, Maven or Node (`apt`, `snap`, `sdkman`, `npm -g`), or
  run `update-alternatives` / `update-java-alternatives`.
- Change `JAVA_HOME`, `PATH` or anything else in `~/.bashrc`, `~/.profile`, `~/.mavenrc`,
  `/etc/environment` or similar, or source `env.sh` from them.
- Edit `~/.m2/settings.xml`, `~/.m2/toolchains.xml`, global git/npm config, or the user's normal
  VS Code or Eclipse settings and workspaces.
- Delete or clean `~/.m2` or `~/.npm`; other projects share them.
- Stop or restart processes that are not this project's. Port 8080 is often another project's
  Tomcat. Never use broad kills such as `pkill java` or `killall java`.

If a task seems to need any of these, stop, explain why, and get the user's explicit approval first.
This also applies to system packages such as PostgreSQL or Docker.

## Which tools to use

- Build and run with `./mvnw`, never plain `mvn` (system Maven runs on Java 8). `mvnw` is customised
  to always use `.jdk/`; keep that block if the Maven Wrapper is regenerated.
- Before using `java`, `node`, `npm` or `npx` directly, run `source env.sh` from inside this folder,
  in the same command. It affects only that shell.
- `.jdk/` (JDK 25) and `.node/` (Node 24) are local to this project and not in git. Put any new
  toolchain inside this folder in the same way, and add it to `.gitignore`.
- npm commands run in `frontend/`.
- `./open-vscode.sh` opens an isolated VS Code for this project.

## Running

- `./start-all.sh` starts everything; Ctrl+C stops it. Logs are in `logs/`.
- Ports: 8761 discovery-server, 8081 product-service, 8082 auth-service, 8090 api-gateway,
  4200 frontend, 5432 PostgreSQL.
- `.env` (per machine, not committed) sets `DB_MODE=postgres` or `docker`. Never commit `.env`.
- This PC has 8 GB of RAM and is often short of it; avoid starting heavy processes unnecessarily.

## After changing the toolchain or environment

Check from a new shell outside this folder, without `env.sh`, that `java -version` and `mvn -v`
still report Java 1.8 (on machines where Java 8 is the system default).
