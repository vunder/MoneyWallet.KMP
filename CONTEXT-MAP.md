# Context Map

## Contexts

- [Core Domain](./composeApp/CONTEXT.md) — the shared personal finance domain: transactions, accounts, categories, projects, budgets, receivers, and tags

## Notes

All domain logic currently lives in `composeApp/` and `database/`. Platform-specific shells (`androidApp/`, `iosApp/`) contain no domain logic. Feature modules (`transactions-kit/`, `projection/`, `loanCalculator/`, `currencies/`) are candidates for their own contexts as they grow.
