package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Database(entities = [BudgetItem::class, BudgetConfig::class], version = 1, exportSchema = false)
abstract class BudgetDatabase : RoomDatabase() {
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var INSTANCE: BudgetDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): BudgetDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BudgetDatabase::class.java,
                    "budget_database"
                )
                .fallbackToDestructiveMigration()
                .addCallback(BudgetDatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class BudgetDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch {
                    val dao = database.budgetDao()
                    // Initialize configuration
                    dao.insertConfig(
                        BudgetConfig(
                            id = 1,
                            totalIncome = 10000.0,
                            monthName = "May/June",
                            currencySymbol = "GH¢"
                        )
                    )

                    // Seed starting standard budget items
                    // Savings (from manual budget)
                    dao.insertItem(BudgetItem(category = "Savings", name = "SC Savings", amount = 1000.0, isPaid = false, detail = "Part of 30% S&I allocation"))
                    // Investments
                    dao.insertItem(BudgetItem(category = "Investment", name = "SG (TB) Investment", amount = 500.0, isPaid = false, detail = "Ghana Treasury Bill"))
                    dao.insertItem(BudgetItem(category = "Investment", name = "SC (PruLife) Investment", amount = 1500.0, isPaid = true, detail = "Prudential Life policy"))

                    // Debits / Bills (GHS 2,000 allowance)
                    dao.insertItem(BudgetItem(category = "Debit", name = "Rent Payment", amount = 672.0, isPaid = true))
                    dao.insertItem(BudgetItem(category = "Debit", name = "MTN Internet Data Bundle", amount = 399.0, isPaid = true))
                    dao.insertItem(BudgetItem(category = "Debit", name = "MTN Momo Tx Drawer", amount = 770.0, isPaid = true))
                    dao.insertItem(BudgetItem(category = "Debit", name = "Fido Financial Service", amount = 335.0, isPaid = true))

                    // Subscriptions
                    dao.insertItem(BudgetItem(category = "Subscription", name = "Adobe Cloud Creative Suite", amount = 122.0, isPaid = true))
                    dao.insertItem(BudgetItem(category = "Subscription", name = "Google 1 Drive Storage", amount = 25.0, isPaid = true))
                    dao.insertItem(BudgetItem(category = "Subscription", name = "Netflix Ultra Subscription", amount = 85.0, isPaid = false))
                    dao.insertItem(BudgetItem(category = "Subscription", name = "Spotify Premium Core Duo", amount = 45.0, isPaid = false))
                    dao.insertItem(BudgetItem(category = "Subscription", name = "YouTube Premium Family", amount = 65.0, isPaid = false))
                    dao.insertItem(BudgetItem(category = "Subscription", name = "Snapchat Plus Core", amount = 15.0, isPaid = false))
                    dao.insertItem(BudgetItem(category = "Subscription", name = "OpenArtAI Generative Credit", amount = 162.0, isPaid = true))
                    dao.insertItem(BudgetItem(category = "Subscription", name = "Meshy AI Generative Mesh", amount = 220.0, isPaid = true))
                }
            }
        }
    }
}
