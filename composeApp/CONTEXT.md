# Core Domain

The shared personal finance domain for MoneyWallet. Covers the language used across all features: transactions, accounts, categorisation, project tracking, and search.

## Language

**Transaction**:
A single financial event recorded by the user — an expense, income, or transfer between accounts. Has a date, amount, account, and optionally a receiver, category, project, memo, number, contact, and splits.
_Avoid_: entry, record, payment

**Split**:
A subdivision of a Transaction that assigns a portion of its amount to a different category or project. A Transaction with splits is one financial event divided across multiple purposes.
_Avoid_: sub-transaction, line item, detail

**Receiver**:
The counterparty in a Transaction — the person or organisation paid or received from. User-defined, hierarchical and reusable across transactions. The full path from root to leaf is its `FullName`.
_Avoid_: payee, merchant, vendor, contact

**Category**:
A hierarchical income/expense classification applied to a Transaction or Split. Carries an `isIncome` flag. The full path from root to leaf is its `FullName`.
_Avoid_: type, kind, tag (Tag is a separate concept)

**Project**:
A user-defined hierarchical grouping applied to a Transaction or Split for budgeting or tracking purposes. The full path from root to leaf is its `FullName`.
_Avoid_: budget, label, bucket, tag

**Account**:
A financial account (bank account, cash, digital wallet) that holds the funds involved in a Transaction.
_Avoid_: wallet, fund, balance

**Tag**:
A flat, free-form label applied to a Transaction for ad-hoc grouping. Unlike Category or Project, Tags have no hierarchy and multiple Tags can be applied to one Transaction.
_Avoid_: label (prefer Tag), keyword, category

**TransactionFts**:
A denormalized FTS5 shadow table that aggregates all searchable text from a Transaction and its related entities (Receiver, Category, Project, Account, Splits, Tags) into a single `text` column. Kept in sync with source tables via SQLite triggers.
_Avoid_: search index, search cache, search table
