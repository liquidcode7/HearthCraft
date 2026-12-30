package com.liquidcode7.hearthcraft.data.repository

import com.liquidcode7.hearthcraft.data.db.InventoryItem
import com.liquidcode7.hearthcraft.data.db.PackedMeal
import com.liquidcode7.hearthcraft.data.db.PreparedFood
import com.liquidcode7.hearthcraft.data.db.SeedStock
import com.liquidcode7.hearthcraft.data.db.dao.InventoryDao
import com.liquidcode7.hearthcraft.data.db.dao.PackedMealDao
import com.liquidcode7.hearthcraft.data.db.dao.PreparedFoodDao
import com.liquidcode7.hearthcraft.data.db.dao.SeedStockDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** One exact plate of food: which dish, how good, and what else went in the pot. */
data class Serving(val recipeId: String, val grade: Int, val extras: String = "")

@Singleton
class InventoryRepository @Inject constructor(
    private val inventoryDao: InventoryDao,
    private val preparedFoodDao: PreparedFoodDao,
    private val seedDao: SeedStockDao,
    private val packedDao: PackedMealDao
) {
    fun observeIngredients(): Flow<List<InventoryItem>> = inventoryDao.observeAll()
    fun observePreparedFood(): Flow<List<PreparedFood>> = preparedFoodDao.observeAll()

    suspend fun addIngredient(id: String, qty: Int) {
        if (inventoryDao.get(id) == null) inventoryDao.upsert(InventoryItem(id, qty))
        else inventoryDao.addQuantity(id, qty)
    }

    suspend fun removeIngredient(id: String, qty: Int) {
        inventoryDao.removeQuantity(id, qty)
        inventoryDao.deleteIfEmpty(id)
    }

    suspend fun allIngredients(): List<InventoryItem> = inventoryDao.getAll()

    suspend fun ingredientQty(id: String): Int = inventoryDao.get(id)?.quantity ?: 0

    // ── Prepared food ─────────────────────────────────────────────────────────

    suspend fun addPreparedFood(recipeId: String, grade: Int = 0, extras: String = "") {
        val existing = preparedFoodDao.get(recipeId, grade, extras)
        if (existing == null) {
            preparedFoodDao.upsert(PreparedFood(recipeId = recipeId, grade = grade, quantity = 1, extras = extras))
        } else {
            preparedFoodDao.addOne(recipeId, grade, extras)
        }
    }

    /**
     * Takes exactly these plates, or none of them if the pantry is short. Returns whether
     * they were taken. Call it inside a transaction, along with whatever they're used for.
     */
    suspend fun takeServings(servings: List<Serving>): Boolean {
        val needed = servings.groupingBy { it }.eachCount()
        val hasEnough = needed.all { (plate, count) ->
            (preparedFoodDao.get(plate.recipeId, plate.grade, plate.extras)?.quantity ?: 0) >= count
        }
        if (!hasEnough) return false
        servings.forEach { removePreparedFood(it.recipeId, it.grade, it.extras) }
        return true
    }

    // ── Meals picked for the next mission ─────────────────────────────────────

    fun observePacked(): Flow<List<PackedMeal>> = packedDao.observeAll()

    suspend fun pack(memberId: String, meal: Serving) = packedDao.upsert(PackedMeal(memberId, meal.recipeId, meal.grade, meal.extras))

    suspend fun unpack(memberIds: Collection<String>) = memberIds.forEach { packedDao.remove(it) }

    /** Removes one serving of [recipeId] at the explicit [grade], with exactly [extras] in it. */
    suspend fun removePreparedFood(recipeId: String, grade: Int, extras: String = "") {
        preparedFoodDao.removeOne(recipeId, grade, extras)
        preparedFoodDao.deleteIfEmpty(recipeId, grade, extras)
    }

    /** Total quantity of [recipeId] across all grades. */
    suspend fun preparedFoodQty(recipeId: String): Int = preparedFoodDao.totalQuantity(recipeId)

    // ── Seeds (unchanged) ─────────────────────────────────────────────────────

    fun observeSeeds(): Flow<List<SeedStock>> = seedDao.observeAll()

    suspend fun addSeed(seedId: String, qty: Int) {
        if (seedDao.get(seedId) == null) {
            seedDao.upsert(SeedStock(seedId = seedId, quantity = qty))
        } else {
            seedDao.addQuantity(seedId, qty)
        }
    }

    suspend fun removeSeed(seedId: String, qty: Int) = seedDao.removeQuantity(seedId, qty)
    suspend fun seedQty(seedId: String): Int = seedDao.get(seedId)?.quantity ?: 0
}
