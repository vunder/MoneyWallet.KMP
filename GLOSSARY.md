# Glossary

**Line tag** — git tag `MAJOR.MINOR` (e.g. `1.2`) marking the commit where a version line starts. Never moves.

**Build tag** — legacy git tag `MAJOR.MINOR.BUILD` (e.g. `1.2.57`); old CI made one per Beta. Ignored by versioning.

**Short version** — `MAJOR.MINOR` (e.g. `3.12`); taken from the nearest Line tag.
_Avoid_: tag version, marketing version

**Build number** — commits since the nearest Line tag (e.g. `131`). Keeps growing across re-publishes on the same line.

**Full version** — mobile display form `<Short version>-<Build number>` (e.g. `3.12-131`).

**Semantic version** — desktop/iOS form `<Short version>.<Build number>` (e.g. `3.12.131`).

**Version code** — store-facing monotonically increasing integer; total commit count on the branch.

**Beta** — one build published by CI to every Target's Test track. Any Beta may later become a Release.

**Release** — promotion of an existing Beta to production. Never a fresh build.
_Avoid_: using "release" for a CI publish

**Hotfix** — a Beta deliberately kept on an already-released line instead of starting the next one.

**Target** — one distribution destination: Google Play, Huawei AppGallery, RuStore, App Store (iOS), Mac App Store, Desktop macOS, Desktop Windows.

**Test track** — a Target's pre-production lane (Play internal, TestFlight, store drafts, desktop `beta` channel). Releases land here; promotion to production is manual.

**Automatic backup** — a backup the app starts on its own on the user's chosen period, without user action.
_Avoid_: periodic backup, scheduled backup

**Manual backup** — a backup the user starts explicitly from the app.

**Backup attempt** — one all-or-nothing try at a backup. An interrupted attempt is discarded, never resumed.

**Backup retry** — a new Backup attempt started shortly after a failed or interrupted one. After 3 failed Backup attempts in a row the app gives up until the next regular Automatic backup.

**Interest tier** — a lower balance bound and the annual rate charged on the part of the balance from that bound up to the next tier's bound. The first tier always starts at 0.

**Tiered rate** — an interest rate made of several Interest tiers, applied marginally (like tax brackets). A fixed rate is a Tiered rate with a single tier from 0.
_Avoid_: progressive rate, stepped rate

**Effective rate** — annual rate actually earned over a period: interest ÷ average daily balance × 365 ÷ days in the period. Shown on automatic interest transactions instead of the Tiered rate.

**Dashboard period** — the whole calendar day, week, month or year containing today, including future-dated transactions in it. A week starts on the locale's first day of week; a year starts on the user's chosen month.
_Avoid_: rolling window, last 30 days, period to date

**KPI drill-down** — what opens when the user taps a number in the Dashboard KPI header: all transactions (total balance) or the income / expense of the current Dashboard period.
_Avoid_: review type

**Savings rate** — (income − expense) ÷ income over a monthly or yearly Dashboard period, transfers excluded, counting only accounts included in the balance. Can be negative (overspending). Undefined when income is zero or less.
**Transfer** — money moved between two of the user's own accounts. Neither income nor expense; shown with its sign in the transfer colour, together with the other account.

**Receiver** — the payee or payer of a transaction. Receivers form a parent–child hierarchy; deleting one moves its children and transactions to its parent.

**Full name** — the names of a Receiver, Category or Project and all its ancestors joined by `:`, e.g. `Mall:Shop`. Shown in lists, search and exports instead of the short name.
_Avoid_: display name, path

**Budget weekday** — first or last day of a weekly budget's period. Always the same day of week in every region; the locale only sets the order in selectors and the default for a new budget. A weekly budget with the same first and last day covers one day.
_Avoid_: day number of the week, locale day

**Current budget period** — for a weekly budget, the last period that has started. On days between two periods it is still the finished one, until the next one starts.

**Weekday of month** — repeat rule of a scheduled transaction: the first to fourth, or the last, occurrence of a weekday in the month. The second Tuesday is the second Tuesday of the month in every region.
_Avoid_: weekday of the Nth week

**Projection** — expected future operations and balance of one account or all accounts, derived from scheduled transactions and budgets.

**What's new** — the user-facing notes of one Short version, shown once after an update and kept in the full history.
_Avoid_: changelog, release notes (in the UI)
