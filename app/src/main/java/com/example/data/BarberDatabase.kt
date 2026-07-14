package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "appointments")
data class Appointment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientName: String,
    val clientPhone: String,
    val serviceName: String,
    val price: Double,
    val date: String, // format: "YYYY-MM-DD"
    val timeSlot: String, // format: "HH:MM"
    val status: String, // "PENDING", "COMPLETED", "CANCELLED"
    val timestamp: Long = System.currentTimeMillis(),
    val rating: Int = 0, // 0 means unrated, otherwise 1-5
    val notes: String = ""
)

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey val phone: String,
    val name: String,
    val password: String
)

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM appointments ORDER BY date ASC, timeSlot ASC")
    fun getAllAppointments(): Flow<List<Appointment>>

    @Query("SELECT * FROM appointments WHERE clientPhone = :phone ORDER BY date DESC, timeSlot DESC")
    fun getAppointmentsForClient(phone: String): Flow<List<Appointment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppointment(appointment: Appointment): Long

    @Query("UPDATE appointments SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Int, status: String)

    @Query("UPDATE appointments SET rating = :rating WHERE id = :id")
    suspend fun updateRating(id: Int, rating: Int)

    @Query("DELETE FROM appointments WHERE id = :id")
    suspend fun deleteAppointment(id: Int)
}

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients WHERE phone = :phone LIMIT 1")
    suspend fun getClient(phone: String): Client?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: Client)

    @Query("SELECT * FROM clients")
    fun getAllClients(): Flow<List<Client>>

    @Query("DELETE FROM clients WHERE phone = :phone")
    suspend fun deleteClientByPhone(phone: String)
}

@Database(entities = [Appointment::class, Client::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appointmentDao(): AppointmentDao
    abstract fun clientDao(): ClientDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "van_barber_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class BarberRepository(
    private val appointmentDao: AppointmentDao,
    private val clientDao: ClientDao
) {
    val allAppointments: Flow<List<Appointment>> = appointmentDao.getAllAppointments()
    val allClients: Flow<List<Client>> = clientDao.getAllClients()

    fun getClientAppointments(phone: String): Flow<List<Appointment>> = 
        appointmentDao.getAppointmentsForClient(phone)

    suspend fun insert(appointment: Appointment): Long {
        return appointmentDao.insertAppointment(appointment)
    }

    suspend fun updateStatus(id: Int, status: String) {
        appointmentDao.updateStatus(id, status)
    }

    suspend fun updateRating(id: Int, rating: Int) {
        appointmentDao.updateRating(id, rating)
    }

    suspend fun delete(id: Int) {
        appointmentDao.deleteAppointment(id)
    }

    // Client operations
    suspend fun getClient(phone: String): Client? = clientDao.getClient(phone)
    suspend fun insertClient(client: Client) = clientDao.insertClient(client)
    suspend fun deleteClient(phone: String) = clientDao.deleteClientByPhone(phone)
}
