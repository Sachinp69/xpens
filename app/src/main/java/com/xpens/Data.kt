package com.xpens

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "txn",
    indices = [Index(value = ["ref"], unique = true), Index(value = ["ts", "amount", "payee"], unique = true)]
)
data class Txn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val payee: String,
    val category: String,
    val ts: Long,
    val ref: String? = null
)

@Dao
interface TxnDao {
    @Query("SELECT * FROM txn WHERE ts>=:a AND ts<:b ORDER BY ts DESC")
    fun range(a: Long, b: Long): Flow<List<Txn>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(t: Txn): Long

    @Update suspend fun upd(t: Txn)

    @Query("UPDATE txn SET category=:c WHERE id=:id")
    suspend fun setCat(id: Long, c: String)

    @Query("DELETE FROM txn WHERE id=:id")
    suspend fun del(id: Long)

    @Query("SELECT category FROM txn WHERE payee=:p AND category!='Uncategorized' ORDER BY ts DESC LIMIT 1")
    suspend fun lastCat(p: String): String?

    @Query("SELECT category FROM txn WHERE category!='Uncategorized' GROUP BY category ORDER BY COUNT(*) DESC LIMIT :n")
    suspend fun topCats(n: Int): List<String>
}

@Database(entities = [Txn::class], version = 1, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun dao(): TxnDao

    companion object {
        @Volatile private var i: Db? = null
        fun get(c: Context): Db = i ?: synchronized(this) {
            i ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "xpens.db").build().also { i = it }
        }
    }
}

object Categorizer {
    const val NONE = "Uncategorized"
    private val rules = mapOf(
        "Food" to listOf("swiggy", "zomato", "dominos", "mcdonald", "kfc", "cafe", "restaurant", "bakery", "starbucks", "chai"),
        "Groceries" to listOf("bigbasket", "blinkit", "zepto", "dmart", "instamart", "grocery", "kirana", "mart"),
        "Transport" to listOf("uber", "ola", "rapido", "irctc", "redbus", "metro", "petrol", "fuel", "hpcl", "bpcl", "iocl"),
        "Utility" to listOf("electric", "msedcl", "bescom", "mseb", "water", "gas", "airtel", "jio", "vodafone", "bsnl", "recharge", "broadband", "fastag"),
        "Shopping" to listOf("amazon", "flipkart", "myntra", "ajio", "meesho")
    )

    // 1) learn from your past tag for this payee, 2) keyword rules, 3) untagged
    suspend fun pick(d: TxnDao, payee: String): String {
        d.lastCat(payee)?.let { return it }
        val p = payee.lowercase()
        return rules.entries.firstOrNull { (_, ks) -> ks.any { it in p } }?.key ?: NONE
    }
}
