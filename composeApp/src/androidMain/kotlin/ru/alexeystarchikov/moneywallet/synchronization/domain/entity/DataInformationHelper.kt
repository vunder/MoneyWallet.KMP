package ru.alexeystarchikov.moneywallet.synchronization.domain.entity

fun DataInformation.hasAnyData(): Boolean =
        this.account > 0 ||
                this.budget > 0 ||
                this.budgetAccount > 0 ||
                this.budgetCategory > 0 ||
                this.budgetProject > 0 ||
                this.budgetReceiver > 0 ||
                this.category > 0 ||
                this.currency > 0 ||
                this.currencyRate > 0 ||
                this.historyScheduledSplit > 0 ||
                this.historyScheduledTransaction > 0 ||
                this.option > 0 ||
                this.project > 0 ||
                this.receiver > 0 ||
                this.scheduledSplit > 0 ||
                this.scheduledTransaction > 0 ||
                this.split > 0 ||
                this.tagTransaction > 0 ||
                this.tags > 0 ||
                this.transaction > 0 ||
                this.transactionImage > 0 ||
                this.transactionLocation > 0

