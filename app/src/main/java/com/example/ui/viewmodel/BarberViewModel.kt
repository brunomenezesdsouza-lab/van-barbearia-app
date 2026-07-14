package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Appointment
import com.example.data.BarberRepository
import com.example.data.Client
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class BarberService(
    val name: String,
    val price: Double,
    val durationMin: Int,
    val description: String,
    val iconName: String // "scissors", "beard", "combo", "face", "hair"
)

data class PushNotification(
    val id: Long = System.currentTimeMillis() + (0..1000).random(),
    val title: String,
    val message: String,
    val timestamp: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
    val targetPhone: String? = null,
    val targetRole: String? = null,
    val appointmentId: Int? = null
)

class BarberViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: BarberRepository
    private val prefs = application.getSharedPreferences("barber_van_prefs", Context.MODE_PRIVATE)
    
    // Login State
    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()
    
    // Role state: "CLIENTE" or "ADMIN"
    private val _currentRole = MutableStateFlow("CLIENTE")
    val currentRole: StateFlow<String> = _currentRole.asStateFlow()

    // Client user state (Simulated login profile)
    private val _clientName = MutableStateFlow("")
    val clientName: StateFlow<String> = _clientName.asStateFlow()

    private val _clientPhone = MutableStateFlow("")
    val clientPhone: StateFlow<String> = _clientPhone.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application)
        repository = BarberRepository(database.appointmentDao(), database.clientDao())
        
        // Restore login state from SharedPreferences to prevent logout when minimized/recreated
        val savedIsLoggedIn = prefs.getBoolean("is_logged_in", false)
        if (savedIsLoggedIn) {
            _isLoggedIn.value = true
            _currentRole.value = prefs.getString("current_role", "CLIENTE") ?: "CLIENTE"
            _clientName.value = prefs.getString("client_name", "") ?: ""
            _clientPhone.value = prefs.getString("client_phone", "") ?: ""
        }
        
        // Pre-populate default client for seamless testing
        viewModelScope.launch {
            if (repository.getClient("11999999999") == null) {
                repository.insertClient(Client("11999999999", "João Silva", "1234"))
            }
        }
    }

    // Login logic
    fun loginClientOrAdmin(usernameOrPhone: String, pin: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            if (usernameOrPhone == "adminvan" && pin == "adminvan2017") {
                _currentRole.value = "ADMIN"
                _isLoggedIn.value = true
                
                prefs.edit().apply {
                    putBoolean("is_logged_in", true)
                    putString("current_role", "ADMIN")
                    putString("client_name", "")
                    putString("client_phone", "")
                    apply()
                }

                _eventFlow.emit("Acesso concedido. Bem-vindo, Administrador!")
                onSuccess()
            } else {
                val client = repository.getClient(usernameOrPhone)
                if (client != null && client.password == pin) {
                    _clientName.value = client.name
                    _clientPhone.value = client.phone
                    _currentRole.value = "CLIENTE"
                    _isLoggedIn.value = true
                    
                    prefs.edit().apply {
                        putBoolean("is_logged_in", true)
                        putString("current_role", "CLIENTE")
                        putString("client_name", client.name)
                        putString("client_phone", client.phone)
                        apply()
                    }

                    _eventFlow.emit("Bem-vindo de volta, ${client.name}!")
                    onSuccess()
                } else {
                    val errMsg = "Telefone ou senha incorretos."
                    _eventFlow.emit(errMsg)
                    onError(errMsg)
                }
            }
        }
    }

    // Register logic
    fun registerClient(name: String, phone: String, pin: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            if (name.isBlank() || phone.isBlank() || pin.isBlank()) {
                val errMsg = "Preencha todos os campos corretamente."
                _eventFlow.emit(errMsg)
                onError(errMsg)
                return@launch
            }
            val existing = repository.getClient(phone)
            if (existing != null) {
                val errMsg = "CÓDIGO DE ERRO: ERR_PHONE_REGISTERED\nEste número de telefone já está cadastrado!"
                _eventFlow.emit(errMsg)
                onError(errMsg)
                return@launch
            }
            val newClient = Client(phone = phone, name = name, password = pin)
            repository.insertClient(newClient)
            _eventFlow.emit("Cadastro realizado com sucesso!")
            onSuccess()
        }
    }

    // Logout logic
    fun logout() {
        _isLoggedIn.value = false
        _currentRole.value = "CLIENTE"
        _clientName.value = ""
        _clientPhone.value = ""
        
        prefs.edit().apply {
            putBoolean("is_logged_in", false)
            putString("current_role", "CLIENTE")
            putString("client_name", "")
            putString("client_phone", "")
            apply()
        }
    }

    // Filter appointments for Admin dashboard (e.g. by date)
    private val _selectedFilterDate = MutableStateFlow(getCurrentDateString())
    val selectedFilterDate: StateFlow<String> = _selectedFilterDate.asStateFlow()

    // List of available services
    val availableServices = listOf(
        BarberService("Corte", 35.0, 30, "Corte clássico ou moderno feito na tesoura e máquina.", "scissors"),
        BarberService("Corte e Barba", 60.0, 60, "O visual completo: corte de cabelo e tratamento completo da barba.", "combo"),
        BarberService("Corte e Sobrancelha", 40.0, 45, "Corte de cabelo e alinhamento perfeito de sobrancelha.", "scissors_face"),
        BarberService("Corte e Alisamento", 50.0, 60, "Corte de cabelo seguido de alisamento capilar profissional.", "scissors_hair"),
        BarberService("Corte e Desenho", 50.0, 45, "Corte de cabelo com design artístico ou risca personalizada.", "scissors_brush"),
        BarberService("Barba", 25.0, 30, "Barba completa feita com navalha e produtos de cuidado.", "beard"),
        BarberService("Barba Pigmentada", 35.0, 40, "Tratamento de barba com pigmentação para preenchimento de falhas.", "beard_color"),
        BarberService("Corte Pai & Filho", 60.0, 80, "Corte especial para pai e filho desfrutarem juntos.", "people"),
        BarberService("Corte e Progressiva Express", 50.0, 75, "Corte de cabelo com aplicação de progressiva capilar rápida.", "scissors_bolt"),
        BarberService("Sobrancelha", 10.0, 15, "Alinhamento e design perfeito de sobrancelha na navalha.", "face")
    )

    // Standard business hours (Time slots) - fallback list
    val timeSlots = listOf(
        "09:00", "09:30", "10:00", "10:30", "11:00", "11:30", "13:00", 
        "13:30", "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", 
        "17:00", "17:30", "18:00", "18:30"
    )

    // All database appointments
    val allAppointments: StateFlow<List<Appointment>> = repository.allAppointments
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Appointments filtered for Admin (specific day)
    val adminFilteredAppointments: StateFlow<List<Appointment>> = combine(
        allAppointments,
        _selectedFilterDate
    ) { list, date ->
        list.filter { it.date == date }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Appointments for active client
    val clientAppointments: StateFlow<List<Appointment>> = combine(
        allAppointments,
        _clientPhone
    ) { list, phone ->
        list.filter { it.clientPhone == phone }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // All registered clients for Admin access
    val allClients: StateFlow<List<Client>> = repository.allClients
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Fidelity points calculation (Completed appointments count for this client modulo 10)
    val clientFidelityPoints: StateFlow<Int> = clientAppointments.map { list ->
        val completedCount = list.count { it.status == "COMPLETED" }
        completedCount % 10
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    // Total completed haircuts across history to show rewards redeemed
    val clientRewardsRedeemed: StateFlow<Int> = clientAppointments.map { list ->
        val completedCount = list.count { it.status == "COMPLETED" }
        completedCount / 10
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    // In-app notifications/alerts flow to mimic push alerts
    private val _notifications = MutableStateFlow<List<PushNotification>>(emptyList())
    val notifications: StateFlow<List<PushNotification>> = _notifications.asStateFlow()

    // Filtered notifications to avoid mixing between client and admin
    val filteredNotifications: StateFlow<List<PushNotification>> = combine(
        _notifications,
        _currentRole,
        _clientPhone
    ) { list, role, phone ->
        list.filter { item ->
            if (role == "ADMIN") {
                item.targetRole == "ADMIN" || (item.targetRole == null && item.targetPhone == null)
            } else {
                item.targetPhone == phone || item.targetRole == "CLIENTE" || (item.targetRole == null && item.targetPhone == null)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Trigger toast or system alert event
    private val _eventFlow = MutableSharedFlow<String>()
    val eventFlow: SharedFlow<String> = _eventFlow.asSharedFlow()

    fun switchRole(role: String) {
        _currentRole.value = role
        prefs.edit().putString("current_role", role).apply()
        addNotification(
            "Perfil alterado",
            "Você agora está visualizando o app como ${if (role == "ADMIN") "Administrador (Van)" else "Cliente (João)"}",
            targetRole = role
        )
    }

    fun setClientProfile(name: String, phone: String) {
        _clientName.value = name
        _clientPhone.value = phone
        prefs.edit().apply {
            putString("client_name", name)
            putString("client_phone", phone)
            apply()
        }
        addNotification(
            "Perfil Atualizado",
            "Seus dados de cliente foram salvos localmente.",
            targetPhone = phone
        )
    }

    fun setFilterDate(date: String) {
        _selectedFilterDate.value = date
    }

    fun addNotification(title: String, message: String, targetPhone: String? = null, targetRole: String? = null, appointmentId: Int? = null) {
        val newNotification = PushNotification(title = title, message = message, targetPhone = targetPhone, targetRole = targetRole, appointmentId = appointmentId)
        _notifications.value = listOf(newNotification) + _notifications.value
        viewModelScope.launch {
            val role = _currentRole.value
            val phone = _clientPhone.value
            
            val isForCurrentUser = if (role == "ADMIN") {
                targetRole == "ADMIN" || (targetRole == null && targetPhone == null)
            } else {
                targetPhone == phone || targetRole == "CLIENTE" || (targetRole == null && targetPhone == null)
            }
            
            if (isForCurrentUser) {
                _eventFlow.emit("$title: $message")
            }
        }
    }

    fun clearNotifications() {
        val role = _currentRole.value
        val phone = _clientPhone.value
        _notifications.value = _notifications.value.filter { item ->
            val isVisible = if (role == "ADMIN") {
                item.targetRole == "ADMIN" || (item.targetRole == null && item.targetPhone == null)
            } else {
                item.targetPhone == phone || item.targetRole == "CLIENTE" || (item.targetRole == null && item.targetPhone == null)
            }
            !isVisible
        }
    }

    // Dynamic slots & overlap check helpers
    fun timeToMinutes(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return 0
        return (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 0)
    }

    fun getServiceDuration(serviceName: String): Int {
        return availableServices.find { it.name.equals(serviceName, ignoreCase = true) }?.durationMin ?: 30
    }

    fun isSlotOverlapping(date: String, slot: String, service: BarberService, excludeAppointmentId: Int = -1): Boolean {
        val slotStart = timeToMinutes(slot)
        val slotEnd = slotStart + service.durationMin

        return allAppointments.value.any { appt ->
            if (appt.id == excludeAppointmentId || appt.date != date || appt.status == "CANCELLED") {
                false
            } else {
                val apptStart = timeToMinutes(appt.timeSlot)
                val apptEnd = apptStart + getServiceDuration(appt.serviceName)
                apptStart < slotEnd && slotStart < apptEnd
            }
        }
    }

    fun getTimeSlotsForService(service: BarberService?): List<String> {
        if (service == null) {
            return listOf(
                "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
                "13:00", "13:30", "14:00", "14:30", "15:00", "15:30",
                "16:00", "16:30", "17:00", "17:30", "18:00", "18:30"
            )
        }
        val stepMinutes = 30
        val slots = mutableListOf<String>()
        
        // Morning: 09:00 to 12:00
        var currentMinutes = 9 * 60
        val morningEnd = 12 * 60
        while (currentMinutes + service.durationMin <= morningEnd) {
            val hour = currentMinutes / 60
            val min = currentMinutes % 60
            slots.add(String.format("%02d:%02d", hour, min))
            currentMinutes += stepMinutes
        }
        
        // Afternoon: 13:00 to 19:00
        currentMinutes = 13 * 60
        val afternoonEnd = 19 * 60
        while (currentMinutes + service.durationMin <= afternoonEnd) {
            val hour = currentMinutes / 60
            val min = currentMinutes % 60
            slots.add(String.format("%02d:%02d", hour, min))
            currentMinutes += stepMinutes
        }
        return slots
    }

    // Schedule action
    fun scheduleAppointment(
        service: BarberService,
        date: String,
        timeSlot: String,
        notes: String = ""
    ) {
        viewModelScope.launch {
            // Check if slot overlaps with other bookings
            val isOverlapping = isSlotOverlapping(date, timeSlot, service)
            if (isOverlapping) {
                _eventFlow.emit("ERRO: Este horário possui conflito/sobreposição com outro agendamento!")
                return@launch
            }

            val appointment = Appointment(
                clientName = _clientName.value,
                clientPhone = _clientPhone.value,
                serviceName = service.name,
                price = service.price,
                date = date,
                timeSlot = timeSlot,
                status = "PENDING",
                notes = notes
            )
            val rowId = repository.insert(appointment)
            val appointmentId = rowId.toInt()
            
            val formattedDate = formatDateStringBrazilian(date)
            addNotification(
                "Solicitação de Agendamento Enviada! ⏳",
                "Sua solicitação de agendamento para ${service.name} no dia $formattedDate às $timeSlot foi enviada e está aguardando confirmação da barbearia.",
                targetPhone = _clientPhone.value,
                appointmentId = appointmentId
            )
            addNotification(
                "Nova Solicitação de Agendamento! 📅",
                "O cliente ${_clientName.value} enviou uma solicitação para ${service.name} no dia $formattedDate às $timeSlot.",
                targetRole = "ADMIN",
                appointmentId = appointmentId
            )
        }
    }

    // Cancel action
    fun cancelAppointment(id: Int, isByAdmin: Boolean = false) {
        viewModelScope.launch {
            repository.updateStatus(id, "CANCELLED")
            val appointment = allAppointments.value.find { it.id == id }
            if (appointment != null) {
                val formattedDate = formatDateStringBrazilian(appointment.date)
                val target = if (isByAdmin) "pela Barbearia" else "por você"
                addNotification(
                    "Agendamento Cancelado ❌",
                    "O serviço de ${appointment.serviceName} do dia $formattedDate às ${appointment.timeSlot} foi cancelado $target.",
                    targetPhone = appointment.clientPhone,
                    appointmentId = id
                )
                addNotification(
                    "Agendamento Cancelado ❌",
                    "O agendamento de ${appointment.clientName} para ${appointment.serviceName} no dia $formattedDate às ${appointment.timeSlot} foi cancelado.",
                    targetRole = "ADMIN",
                    appointmentId = id
                )
            }
        }
    }

    // Confirm action (Admin)
    fun confirmAppointment(id: Int) {
        viewModelScope.launch {
            repository.updateStatus(id, "CONFIRMED")
            val appointment = allAppointments.value.find { it.id == id }
            if (appointment != null) {
                val formattedDate = formatDateStringBrazilian(appointment.date)
                addNotification(
                    "Agendamento Confimado! 💈",
                    "Seu agendamento para ${appointment.serviceName} no dia $formattedDate às ${appointment.timeSlot} foi confirmado pela barbearia!",
                    targetPhone = appointment.clientPhone,
                    appointmentId = id
                )
            }
        }
    }

    // Complete action (Admin)
    fun completeAppointment(id: Int) {
        viewModelScope.launch {
            repository.updateStatus(id, "COMPLETED")
            val appointment = allAppointments.value.find { it.id == id }
            if (appointment != null) {
                val clientMsg = "Obrigado pela preferência, ${appointment.clientName}! Seu atendimento foi concluído e você ganhou 1 ponto de fidelidade."
                addNotification(
                    "Atendimento Concluído! ✅",
                    clientMsg,
                    targetPhone = appointment.clientPhone,
                    appointmentId = id
                )
                // If they completed modulo 10
                val clientPoints = clientAppointments.value.filter { it.clientPhone == appointment.clientPhone && it.status == "COMPLETED" }.size + 1
                if (clientPoints % 10 == 0) {
                    addNotification(
                        "Corte Grátis Conquistado! 🎁",
                        "Parabéns ${appointment.clientName}! Você atingiu 10 pontos de fidelidade e ganhou seu próximo corte de cabelo inteiramente grátis!",
                        targetPhone = appointment.clientPhone,
                        appointmentId = id
                    )
                }
            }
        }
    }

    // Delete appointment (from history, etc.)
    fun deleteAppointment(id: Int) {
        viewModelScope.launch {
            repository.delete(id)
            _eventFlow.emit("Registro removido do banco de dados.")
        }
    }

    // Delete a client and their appointments
    fun deleteClient(phone: String) {
        viewModelScope.launch {
            repository.deleteClient(phone)
            _eventFlow.emit("Cliente removido com sucesso!")
        }
    }

    // Update a client's details (or insert/overwrite)
    // If the phone number changed, we delete the old one and insert the new one
    fun updateClient(oldPhone: String, newPhone: String, newName: String, newPin: String) {
        viewModelScope.launch {
            if (oldPhone != newPhone) {
                // Check if new phone is already registered by someone else
                val existing = repository.getClient(newPhone)
                if (existing != null) {
                    _eventFlow.emit("Erro: O novo número de telefone já está cadastrado!")
                    return@launch
                }
                repository.deleteClient(oldPhone)
            }
            repository.insertClient(Client(phone = newPhone, name = newName, password = newPin))
            _eventFlow.emit("Dados do cliente atualizados com sucesso!")
        }
    }

    // Rate action (Client feedback)
    fun rateAppointment(id: Int, rating: Int) {
        viewModelScope.launch {
            repository.updateRating(id, rating)
            _eventFlow.emit("Obrigado pela sua avaliação de $rating estrelas!")
        }
    }

    // Integration helper: Send message via actual WhatsApp intent
    fun triggerWhatsAppMessage(context: Context, appointment: Appointment, type: String) {
        // type can be "CONFIRM", "CANCEL", "REMIND", "PIX"
        val formattedDate = formatDateStringBrazilian(appointment.date)
        val text = when (type) {
            "CONFIRM" -> "Olá, ${appointment.clientName}! Aqui é da Van barbearia. Confirmamos o seu agendamento de *${appointment.serviceName}* no dia *$formattedDate* às *${appointment.timeSlot}*. Até lá! ✂️💈"
            "CANCEL" -> "Olá, ${appointment.clientName}! Informamos que seu agendamento de *${appointment.serviceName}* no dia *$formattedDate* às *${appointment.timeSlot}* foi cancelado. Se desejar, você pode reagendar um novo horário pelo aplicativo da Van barbearia. Obrigado!"
            "REMIND" -> "Fala, ${appointment.clientName}! Passando para lembrar do seu agendamento de *${appointment.serviceName}* hoje às *${appointment.timeSlot}* na Van barbearia. Te aguardamos! 💈🔥"
            "PIX" -> "Olá, ${appointment.clientName}! Seu atendimento de *${appointment.serviceName}* na Van barbearia foi concluído com sucesso. O valor total é de *R$ %.2f*. Caso opte pelo pagamento via PIX, segue a nossa chave celular:\n\n11952966098\n\nMuito obrigado pela preferência e volte sempre! ✂️💈".format(appointment.price)
            else -> ""
        }

        val phoneWithCode = if (appointment.clientPhone.startsWith("55")) appointment.clientPhone else "55${appointment.clientPhone}"
        
        try {
            val uri = Uri.parse("https://api.whatsapp.com/send?phone=$phoneWithCode&text=${Uri.encode(text)}")
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "WhatsApp não instalado ou link inválido.", Toast.LENGTH_SHORT).show()
        }
    }

    // Helper functions for dates
    fun getCurrentDateString(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return dateFormat.format(Date())
    }

    fun getNextDaysStrings(count: Int): List<String> {
        val list = mutableListOf<String>()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val calendar = Calendar.getInstance()
        for (i in 0 until count) {
            list.add(dateFormat.format(calendar.time))
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }
        return list
    }

    fun formatDateStringBrazilian(dateStr: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val formatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = parser.parse(dateStr)
            if (date != null) formatter.format(date) else dateStr
        } catch (e: Exception) {
            dateStr
        }
    }

    fun getDayOfWeekLabel(dateStr: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = parser.parse(dateStr) ?: return ""
            val calendar = Calendar.getInstance()
            calendar.time = date
            
            val today = Calendar.getInstance()
            val tomorrow = Calendar.getInstance()
            tomorrow.add(Calendar.DAY_OF_YEAR, 1)

            if (isSameDay(calendar, today)) {
                "Hoje"
            } else if (isSameDay(calendar, tomorrow)) {
                "Amanhã"
            } else {
                val dayOfWeek = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale("pt", "BR")) ?: ""
                dayOfWeek.uppercase()
            }
        } catch (e: Exception) {
            ""
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
