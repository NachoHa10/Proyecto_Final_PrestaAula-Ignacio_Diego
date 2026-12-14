package cl.duoc.prestaaula.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.duoc.prestaaula.model.Favorito
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritoDao {
    // Flow: emite la lista nueva cada vez que se agrega o quita un favorito.
    @Query("SELECT * FROM favoritos")
    fun observarTodos(): Flow<List<Favorito>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertar(favorito: Favorito)

    @Query("DELETE FROM favoritos WHERE usuarioId = :usuarioId AND equipoId = :equipoId")
    suspend fun eliminar(usuarioId: Int, equipoId: String)
}