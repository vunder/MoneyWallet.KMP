# 02 — Wire error handling into catalog searches (Account, Category, Project, Receiver, Tag)

**What to build:** Searching accounts, categories, projects, receivers, or tags no longer crashes the app when the underlying query throws. Each of these five catalog searches applies the shared mechanism from ticket 01 to its search `Flow`, with its own descriptive `source` label (e.g. `"AccountDao.query"`, `"CategoryDao.getAll"`) for `CrashLogger.logError`. On failure, the affected list shows empty results and a generic snackbar appears, exactly as ticket 01 specifies.

**Blocked by:** 01 — Build the shared search-error-handling mechanism.

**Status:** ready-for-agent

- [ ] Account catalog search applies the shared mechanism, with a source label identifying it
- [ ] Category catalog search applies the shared mechanism, with a source label identifying it
- [ ] Project catalog search applies the shared mechanism, with a source label identifying it
- [ ] Receiver catalog search applies the shared mechanism, with a source label identifying it
- [ ] Tag catalog search applies the shared mechanism, with a source label identifying it
- [ ] A search query that throws on any of the five surfaces above results in an empty list and a snackbar, not a crash
