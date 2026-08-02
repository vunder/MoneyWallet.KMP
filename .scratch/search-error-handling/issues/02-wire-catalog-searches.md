# 02 — Wire error handling into catalog searches (Category, Project, Receiver, Tag)

**What to build:** Searching categories, projects, receivers, or tags no longer crashes the app when the underlying query throws. Each of these four catalog searches applies the shared mechanism from ticket 01 to its search `Flow`, with its own descriptive `source` label (e.g. `"CategoryDao.getAll"`, `"ProjectDao.query"`) for `CrashLogger.logError`. On failure, the affected list shows empty results and a generic snackbar appears, exactly as ticket 01 specifies.

**Blocked by:** 01 — Build the shared search-error-handling mechanism.

**Status:** ready-for-agent

**Scope correction:** the original ticket also listed "Account catalog search," but no such feature exists — `AccountDao.query(...)` is only called from `DatabaseMaintenanceProcessor.checkAccount()`, a background maintenance job using a fixed, hardcoded SQL string with no user search input and no `buildFtsQuery` involvement. It is unrelated to this ticket's scope and has been dropped. Confirmed with the user before implementing.

- [x] Category catalog search applies the shared mechanism, with a source label identifying it
- [x] Project catalog search applies the shared mechanism, with a source label identifying it
- [x] Receiver catalog search applies the shared mechanism, with a source label identifying it
- [x] Tag catalog search applies the shared mechanism, with a source label identifying it
- [x] A search query that throws on any of the four surfaces above results in an empty list and a snackbar, not a crash
