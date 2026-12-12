# Cleanup Plan

Because the repository was created fresh from Spring Initializr (`backend/`), only starter template boilerplate needs cleanup before writing application code.

| Item | Action | Evidence / Reason |
|---|---|---|
| `backend/HELP.md` | Remove | Auto-generated Spring Initializr reference links file; not referenced by build or application (`grep -rn "HELP.md" .` returns no references). Replaced by root `README.md`. |
| `backend/.gitignore` | Remove | Redundant nested `.gitignore`; superseded by comprehensive root `.gitignore` covering Maven, IDE, OS, logs, and `.env`. |
| `backend/.gitattributes` | Keep or Remove | Auto-generated line-ending config for `mvnw`; keep `backend/.gitattributes` if helpful for Windows `mvnw.cmd` CRLF/LF consistency, or fold into root `.gitattributes`. Keeping it in `backend/` preserves `mvnw.cmd` line endings cleanly. |
| `BriefreadyApplication.java` | Rename to `BriefReadyApplication.java` | Aligns exact casing with `BriefReady` brand and `docs/ARCHITECTURE.md`. |
| `target/`, `.idea/`, `.vscode/`, `.DS_Store`, `.env` | Ignore via root `.gitignore` | Prevents build artifacts, IDE metadata, OS clutter, and secrets from entering Git history. |
