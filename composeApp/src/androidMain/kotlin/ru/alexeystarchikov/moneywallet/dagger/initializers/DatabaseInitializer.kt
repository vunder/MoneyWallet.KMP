package ru.alexeystarchikov.moneywallet.dagger.initializers

//import ru.alexeystarchikov.moneywallet.dagger.InitializerEntryPoint

//class DatabaseInitializer : Initializer<MoneyWalletDatabase> {
//    override fun create(context: Context): MoneyWalletDatabase {
//        Log.d("initializer", "DatabaseInitializer ctor")
////        InitializerEntryPoint.resolve(context).inject(this)
////        runBlocking {
////            database.currencyRepo.observeAll.first()
////            database.accountRepo.allWithCurrency.first()
//////            database.budgetRepo.all.first()
////        }
//if (context is KoinDefinition) {
//    val appModules = context.modules()
//    val appLazyModules = context.lazyModules()
//    startKoin {
//        androidContext(context)
//        modules(appModules)
//        lazyModules(appLazyModules)
//    }
//} else {
//    startKoin {
//        androidContext(context)
//    }
//}
//        return database
//    }
//
//    override fun dependencies(): MutableList<Class<out Initializer<*>>> {
//        return mutableListOf()
//    }
//}
