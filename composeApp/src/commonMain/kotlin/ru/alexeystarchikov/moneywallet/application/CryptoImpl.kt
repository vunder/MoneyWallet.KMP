package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.Crypto

expect class CryptoImpl : Crypto

expect fun getCrypto(): Crypto