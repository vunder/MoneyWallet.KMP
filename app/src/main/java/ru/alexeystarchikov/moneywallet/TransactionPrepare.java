package ru.alexeystarchikov.moneywallet;

import io.reactivex.Single;

public interface TransactionPrepare {
    Single<Boolean> prepare();
}
