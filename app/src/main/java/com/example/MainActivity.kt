package com.example

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.Appointment
import com.example.data.Client
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.Gold
import com.example.ui.theme.GoldDark
import com.example.ui.theme.Charcoal
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceLightDark
import com.example.ui.theme.OffWhite
import com.example.ui.theme.SilverGray
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentRed
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.ThemeBorderColor
import com.example.ui.theme.ThemeDividerColor
import com.example.ui.viewmodel.BarberService
import com.example.ui.viewmodel.BarberViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val viewModel: BarberViewModel = viewModel()
                val context = LocalContext.current

                // Collect events (Toasts)
                LaunchedEffect(key1 = true) {
                    viewModel.eventFlow.collectLatest { message ->
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                }

                MainScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: BarberViewModel) {
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val isLoggedIn by viewModel.isLoggedIn.collectAsStateWithLifecycle()
    val notifications by viewModel.filteredNotifications.collectAsStateWithLifecycle()
    var showNotificationSheet by remember { mutableStateOf(false) }

    if (!isLoggedIn) {
        AuthScreen(viewModel = viewModel)
    } else {
        val context = LocalContext.current
        BackHandler {
            val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_HOME)
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_barber_logo),
                                contentDescription = "Logo Barbearia Van",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, Gold, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                text = "Van barbearia",
                                fontWeight = FontWeight.Bold,
                                color = OffWhite,
                                fontSize = 18.sp
                            )
                        }
                    },
                    actions = {
                        // Notification Bell (with badge)
                        IconButton(
                            onClick = { showNotificationSheet = true },
                            modifier = Modifier.testTag("notification_bell")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (notifications.isNotEmpty()) {
                                        Badge(
                                            containerColor = AccentOrange,
                                            contentColor = Color.White
                                        ) {
                                            Text("${notifications.size}")
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notificações",
                                    tint = OffWhite
                                )
                            }
                        }

                        // Logout Button
                        IconButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Sair",
                                tint = AccentRed
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = SurfaceDark
                    ),
                    modifier = Modifier.border(width = 1.dp, color = ThemeDividerColor).background(SurfaceDark)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Charcoal)
                    .padding(innerPadding)
            ) {
                if (currentRole == "CLIENTE") {
                    ClientPortal(viewModel = viewModel)
                } else {
                    AdminPortal(viewModel = viewModel)
                }

                // Notification bottom sheet list
                if (showNotificationSheet) {
                    ModalBottomSheet(
                        onDismissRequest = { showNotificationSheet = false },
                        containerColor = SurfaceDark,
                        contentColor = OffWhite
                    ) {
                        NotificationSheetContent(
                            viewModel = viewModel,
                            notifications = notifications,
                            onClear = { viewModel.clearNotifications() }
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// CLIENT PORTAL IMPLEMENTATION
// ==========================================

@Composable
fun ClientPortal(viewModel: BarberViewModel) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Agendar", "Assinatura", "Fidelidade & Histórico", "Meu Perfil")

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Charcoal,
            contentColor = Gold,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = Gold
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    },
                    modifier = Modifier.testTag("client_tab_$index")
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (selectedTab) {
                0 -> BookingTab(viewModel = viewModel)
                1 -> SubscriptionTab(viewModel = viewModel)
                2 -> LoyaltyAndHistoryTab(viewModel = viewModel)
                3 -> ProfileTab(viewModel = viewModel)
            }
        }
    }
}

data class SubscriptionPlan(
    val title: String,
    val price: Double,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val description: String,
    val benefits: List<String>
)

@Composable
fun SubscriptionTab(viewModel: BarberViewModel) {
    val plans = listOf(
        SubscriptionPlan(
            title = "Corte quando quiser",
            price = 99.0,
            icon = Icons.Default.ContentCut,
            description = "Corte seu cabelo ilimitadas vezes no mês para manter o visual sempre impecável.",
            benefits = listOf("Cortes ilimitados", "Apenas para você", "Agendamento simples no app", "Manutenção semanal inclusa")
        ),
        SubscriptionPlan(
            title = "Corte e barba quando quiser",
            price = 180.0,
            icon = Icons.Default.Star,
            description = "O combo definitivo de cabelo e barba sem limites de visitas mensais.",
            benefits = listOf("Cortes e barbas ilimitados", "Uso pessoal exclusivo", "Toalha quente inclusa", "Óleo e pós-barba premium")
        ),
        SubscriptionPlan(
            title = "Corte e sobrancelha quando quiser",
            price = 120.0,
            icon = Icons.Default.Face,
            description = "Seu cabelo e sobrancelhas sempre feitos, alinhados e perfeitos o mês todo.",
            benefits = listOf("Cortes ilimitados", "Sobrancelhas navalhadas ilimitadas", "Sempre alinhado", "Apenas para você")
        ),
        SubscriptionPlan(
            title = "Plano família para 2 membros",
            price = 150.0,
            icon = Icons.Default.People,
            description = "Corte garantido para 2 membros da família com preço fixo especial.",
            benefits = listOf("Válido para 2 pessoas", "Ideal para pai e filho ou irmãos", "Economia mensal garantida", "Até 4 cortes por membro")
        ),
        SubscriptionPlan(
            title = "Plano família para 3 membros",
            price = 199.0,
            icon = Icons.Default.Group,
            description = "A melhor opção para a família toda economizar e manter o visual alinhado.",
            benefits = listOf("Válido para 3 pessoas", "Super economia familiar", "Até 4 cortes por membro", "Agendamento conjunto permitido")
        ),
        SubscriptionPlan(
            title = "Barba quando quiser",
            price = 80.0,
            icon = Icons.Default.Face,
            description = "Para os barbudos exigentes manterem o desenho e a hidratação impecáveis toda semana.",
            benefits = listOf("Barba ilimitada", "Uso pessoal exclusivo", "Alinhamento com navalha", "Produtos especiais de hidratação")
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Charcoal),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Section
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ThemeBorderColor, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_barber_logo),
                        contentDescription = "Logo Barbearia Van",
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.dp, Gold, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    
                    Text(
                        text = "Corte por Assinatura",
                        color = Gold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    
                    Text(
                        text = "Economize muito mais e mantenha o seu visual sempre impecável com os nossos planos de assinatura mensal.",
                        color = OffWhite,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        // Notice / Alert Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Gold.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = Gold.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Informação",
                        tint = Gold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Aviso Importante",
                            color = Gold,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Esta tabela de preços é somente para consulta visual. Para fechar, ativar ou renovar sua assinatura, você deve tratar e finalizar pessoalmente com os nossos barbeiros diretamente na barbearia.",
                            color = OffWhite,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        // Render Plans
        items(plans) { plan ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ThemeBorderColor, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Gold.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = plan.icon,
                                    contentDescription = plan.title,
                                    tint = Gold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = plan.title,
                                color = OffWhite,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "R$ ${plan.price.toInt()}",
                                color = Gold,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "/mês",
                                color = SilverGray,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Text(
                        text = plan.description,
                        color = SilverGray,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    HorizontalDivider(color = SurfaceLightDark)

                    // Benefits List
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        plan.benefits.forEach { benefit ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Incluso",
                                    tint = AccentGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = benefit,
                                    color = OffWhite,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }


                }
            }
        }
        
        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun BookingTab(viewModel: BarberViewModel) {
    val clientName by viewModel.clientName.collectAsStateWithLifecycle()
    val clientAppointments by viewModel.clientAppointments.collectAsStateWithLifecycle()
    val pendingAppointment = clientAppointments.firstOrNull { it.status == "PENDING" || it.status == "CONFIRMED" }

    // Wizard States
    var selectedService by remember { mutableStateOf<BarberService?>(null) }
    var selectedDate by remember { mutableStateOf(viewModel.getCurrentDateString()) }
    var selectedTime by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()

    // Generate date options (Today + next 6 days)
    val dateOptions = remember { viewModel.getNextDaysStrings(7) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Hero Banner image
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_barbershop_banner),
                    contentDescription = "Barbearia Van Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Premium shadow overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Charcoal.copy(alpha = 0.9f))
                            )
                        )
                )
                // Welcome card with logo and text side-by-side
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_barber_logo),
                        contentDescription = "Logo Barbearia Van",
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.dp, Gold, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text(
                            text = "Olá, $clientName!",
                            color = OffWhite,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Seja bem-vindo à Van barbearia. Agende seu horário abaixo.",
                            color = SilverGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // UPCOMING / PENDING APPOINTMENT DISPLAY (From design HTML spec)
        pendingAppointment?.let { appt ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .border(1.dp, ThemeBorderColor, RoundedCornerShape(24.dp))
                        .testTag("upcoming_appointment_quick_card"),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLightDark),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (appt.status == "CONFIRMED") "PRÓXIMO CORTE • CONFIRMADO 💈" else "PRÓXIMO CORTE • PENDENTE",
                                color = if (appt.status == "CONFIRMED") AccentGreen else AccentAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = androidx.compose.ui.unit.TextUnit.Unspecified
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = appt.serviceName,
                                color = OffWhite,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val isToday = appt.date == viewModel.getCurrentDateString()
                            val dateLabel = if (isToday) "Hoje" else viewModel.formatDateStringBrazilian(appt.date)
                            val detailLabel = if (appt.status == "CONFIRMED") "$dateLabel às ${appt.timeSlot}" else "$dateLabel às ${appt.timeSlot} • Prof. Van"
                            Text(
                                text = detailLabel,
                                color = SilverGray,
                                fontSize = 13.sp
                            )
                        }
                        
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(Gold, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = "Próximo Corte Icon",
                                tint = Charcoal,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }

        // STEP 1: SELECT SERVICE
        item {
            SectionTitle(title = "1. Escolha o Serviço", icon = Icons.Default.DesignServices)
        }

        items(viewModel.availableServices) { service ->
            val isSelected = selectedService == service
            val borderCol = if (isSelected) Gold else ThemeBorderColor
            val bgCol = if (isSelected) SurfaceLightDark else SurfaceDark

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .border(1.dp, borderCol, RoundedCornerShape(16.dp))
                    .clickable { selectedService = service }
                    .testTag("service_card_${service.name.replace(" ", "_")}"),
                colors = CardDefaults.cardColors(containerColor = bgCol),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Service Icon background circle
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (isSelected) Gold.copy(alpha = 0.2f) else Charcoal,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val icon = when (service.iconName) {
                            "scissors" -> Icons.Default.ContentCut
                            "combo" -> Icons.Default.Star
                            "scissors_face" -> Icons.Default.Face
                            "scissors_hair" -> Icons.Default.Brush
                            "scissors_brush" -> Icons.Default.Palette
                            "beard" -> Icons.Default.Face
                            "beard_color" -> Icons.Default.Palette
                            "people" -> Icons.Default.People
                            "scissors_bolt" -> Icons.Default.FlashOn
                            "face" -> Icons.Default.RemoveRedEye
                            else -> Icons.Default.ContentCut
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = service.name,
                            tint = if (isSelected) Gold else SilverGray,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = service.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = if (isSelected) Gold else OffWhite
                        )
                        Text(
                            text = service.description,
                            color = SilverGray,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = "Duração",
                                tint = SilverGray,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${service.durationMin} min",
                                color = SilverGray,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "R$ %.2f".format(service.price),
                        fontWeight = FontWeight.Bold,
                        color = Gold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // STEP 2: SELECT DATE
        item {
            SectionTitle(title = "2. Escolha o Dia", icon = Icons.Default.CalendarToday)
            
            // Horizontal list of days
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dateOptions) { dateStr ->
                    val isSelected = selectedDate == dateStr
                    val dayLabel = viewModel.getDayOfWeekLabel(dateStr)
                    val formattedDate = viewModel.formatDateStringBrazilian(dateStr).substring(0, 5) // "dd/MM"

                    Card(
                        modifier = Modifier
                            .width(80.dp)
                            .height(85.dp)
                            .clickable { 
                                selectedDate = dateStr
                                selectedTime = "" // reset time when date changes
                            }
                            .testTag("date_chip_$dateStr"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Gold else SurfaceDark
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = dayLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Charcoal else SilverGray
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = formattedDate,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Charcoal else OffWhite
                            )
                        }
                    }
                }
            }
        }

        // STEP 3: SELECT TIME SLOT
        item {
            SectionTitle(title = "3. Escolha o Horário", icon = Icons.Default.AccessTime)
            
            if (selectedService == null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .border(1.dp, ThemeBorderColor, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Por favor, selecione um serviço na Etapa 1 para visualizar os horários disponíveis.",
                            color = SilverGray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    // We will implement custom grid layout manually using columns of rows to avoid crash in nested LazyColumn list
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val slots = viewModel.getTimeSlotsForService(selectedService)
                        val chunkedSlots = slots.chunked(4)
                        chunkedSlots.forEach { rowSlots ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowSlots.forEach { slot ->
                                    val isBooked = viewModel.isSlotOverlapping(selectedDate, slot, selectedService!!)
                                    val isSelected = selectedTime == slot
                                    val btnCol = when {
                                        isBooked -> SurfaceLightDark.copy(alpha = 0.5f)
                                        isSelected -> Gold
                                        else -> SurfaceDark
                                    }
                                    val txtCol = when {
                                        isBooked -> SilverGray.copy(alpha = 0.4f)
                                        isSelected -> Charcoal
                                        else -> OffWhite
                                    }

                                    Card(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(45.dp)
                                            .border(
                                                1.dp,
                                                if (isSelected) Gold else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable(enabled = !isBooked) { selectedTime = slot }
                                            .testTag("time_chip_$slot"),
                                        colors = CardDefaults.cardColors(containerColor = btnCol),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = slot,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = txtCol,
                                                style = if (isBooked) MaterialTheme.typography.bodyMedium.copy(
                                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                                ) else MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                                // Fill remaining space if last row is incomplete
                                if (rowSlots.size < 4) {
                                    repeat(4 - rowSlots.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // STEP 4: NOTES & SUBMIT
        item {
            SectionTitle(title = "Observações Adicionais", icon = Icons.Default.EditNote)
            
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Ex: Cabelo na tesoura, riscos na lateral, etc.") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("booking_notes"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = SurfaceLightDark,
                    focusedLabelColor = Gold,
                    unfocusedLabelColor = SilverGray,
                    focusedTextColor = OffWhite,
                    unfocusedTextColor = OffWhite
                ),
                maxLines = 2,
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Booking summary and confirm button
            val isReady = selectedService != null && selectedTime.isNotEmpty()
            
            Button(
                onClick = {
                    selectedService?.let { service ->
                        viewModel.scheduleAppointment(
                            service = service,
                            date = selectedDate,
                            timeSlot = selectedTime,
                            notes = noteText
                        )
                        // Reset selection wizard
                        selectedService = null
                        selectedTime = ""
                        noteText = ""
                    }
                },
                enabled = isReady,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp)
                    .padding(horizontal = 16.dp)
                    .testTag("confirm_booking_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Charcoal,
                    disabledContainerColor = SurfaceLightDark,
                    disabledContentColor = SilverGray
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = "Confirmar")
                    Text(
                        text = if (isReady) "Confirmar Agendamento" else "Selecione Serviço e Horário",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LoyaltyAndHistoryTab(viewModel: BarberViewModel) {
    val clientAppointments by viewModel.clientAppointments.collectAsStateWithLifecycle()
    val points by viewModel.clientFidelityPoints.collectAsStateWithLifecycle()
    val rewardsRedeemed by viewModel.clientRewardsRedeemed.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Loyalty Card Stamp Widget
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ThemeDividerColor, RoundedCornerShape(24.dp))
                    .testTag("loyalty_card"),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Cartão Fidelidade",
                                fontWeight = FontWeight.Bold,
                                color = Gold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "A cada 10 cortes, ganhe 1 totalmente grátis!",
                                color = SilverGray,
                                fontSize = 11.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(Gold.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "$points/10",
                                color = Gold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 10 Stamps Grid (Custom layout to avoid inner grids nesting)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Stamp row 1 (1 to 5)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (i in 1..5) {
                                StampItem(stampIndex = i, activePoints = points)
                            }
                        }

                        // Stamp row 2 (6 to 10)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (i in 6..10) {
                                StampItem(stampIndex = i, activePoints = points)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (points == 0 && rewardsRedeemed > 0) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AccentGreen.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CardGiftcard, contentDescription = "Prêmio", tint = AccentGreen)
                                Text(
                                    text = "PARABÉNS! Você conquistou um corte grátis! Informe o barbeiro na sua próxima visita.",
                                    color = OffWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Você já resgatou $rewardsRedeemed corte(s) grátis no total!",
                            fontSize = 11.sp,
                            color = SilverGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Active / Previous Appointments History
        item {
            Text(
                text = "Meus Agendamentos e Histórico",
                fontWeight = FontWeight.Bold,
                color = OffWhite,
                fontSize = 18.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        if (clientAppointments.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = "Sem agendamentos",
                            tint = SilverGray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Nenhum agendamento encontrado.",
                            color = SilverGray,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        } else {
            items(clientAppointments) { appointment ->
                ClientAppointmentCard(appointment = appointment, viewModel = viewModel)
            }
        }
    }
}

@Composable
fun StampItem(stampIndex: Int, activePoints: Int) {
    val isStamped = stampIndex <= activePoints
    val bgColor = if (isStamped) Gold else Color.Transparent
    val iconTint = if (isStamped) Charcoal else SilverGray.copy(alpha = 0.3f)

    Box(
        modifier = Modifier
            .size(46.dp)
            .background(bgColor, CircleShape)
            .border(1.dp, if (isStamped) Gold else ThemeBorderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (stampIndex == 10) {
            Icon(
                imageVector = Icons.Default.CardGiftcard,
                contentDescription = "Gift",
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = if (isStamped) Icons.Default.Check else Icons.Default.ContentCut,
                contentDescription = if (isStamped) "Check" else "Cut",
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun ClientAppointmentCard(appointment: Appointment, viewModel: BarberViewModel) {
    var ratingState by remember { mutableStateOf(appointment.rating) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .border(1.dp, ThemeDividerColor, RoundedCornerShape(16.dp))
            .testTag("client_appointment_card_${appointment.id}"),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = appointment.serviceName,
                        fontWeight = FontWeight.Bold,
                        color = OffWhite,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "${viewModel.formatDateStringBrazilian(appointment.date)} às ${appointment.timeSlot}",
                        color = SilverGray,
                        fontSize = 13.sp
                    )
                }

                // Status chip
                val (statusText, statusBg, statusTxtColor) = when (appointment.status) {
                    "PENDING" -> Triple("Pendente", AccentAmber.copy(alpha = 0.15f), AccentAmber)
                    "CONFIRMED" -> Triple("Confirmado", Gold.copy(alpha = 0.15f), Gold)
                    "COMPLETED" -> Triple("Concluído", AccentGreen.copy(alpha = 0.15f), AccentGreen)
                    "CANCELLED" -> Triple("Cancelado", AccentRed.copy(alpha = 0.15f), AccentRed)
                    else -> Triple(appointment.status, SurfaceLightDark, OffWhite)
                }

                Box(
                    modifier = Modifier
                        .background(statusBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusText,
                        color = statusTxtColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            if (appointment.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Obs: ${appointment.notes}",
                    color = SilverGray,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SurfaceLightDark, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Valor: R$ %.2f".format(appointment.price),
                    fontWeight = FontWeight.Bold,
                    color = Gold,
                    fontSize = 14.sp
                )

                // Interactions based on status
                if (appointment.status == "PENDING" || appointment.status == "CONFIRMED") {
                    TextButton(
                        onClick = { viewModel.cancelAppointment(appointment.id, isByAdmin = false) },
                        colors = ButtonDefaults.textButtonColors(contentColor = AccentRed),
                        modifier = Modifier.testTag("cancel_client_btn_${appointment.id}")
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = "Cancelar", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cancelar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                } else if (appointment.status == "COMPLETED") {
                    // Rating interactive block
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (ratingState > 0) "Sua Avaliação:" else "Avalie o Atendimento:",
                            fontSize = 11.sp,
                            color = SilverGray
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (star in 1..5) {
                                Icon(
                                    imageVector = if (star <= ratingState) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "Estrela $star",
                                    tint = AccentAmber,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            ratingState = star
                                            viewModel.rateAppointment(appointment.id, star)
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileTab(viewModel: BarberViewModel) {
    val clientName by viewModel.clientName.collectAsStateWithLifecycle()
    val clientPhone by viewModel.clientPhone.collectAsStateWithLifecycle()

    var nameInput by remember { mutableStateOf(clientName) }
    var phoneInput by remember { mutableStateOf(clientPhone) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .background(Gold.copy(alpha = 0.15f), CircleShape)
                .border(2.dp, Gold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Avatar",
                tint = Gold,
                modifier = Modifier.size(50.dp)
            )
        }

        Text(
            text = "Perfil do Cliente",
            fontWeight = FontWeight.Bold,
            color = OffWhite,
            fontSize = 20.sp
        )

        Text(
            text = "Edite seus dados abaixo para testar o sistema de fidelidade dinâmico e o disparo real de lembretes via WhatsApp.",
            color = SilverGray,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("Seu Nome") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Gold) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_name_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold,
                unfocusedBorderColor = SurfaceLightDark,
                focusedLabelColor = Gold,
                unfocusedLabelColor = SilverGray,
                focusedTextColor = OffWhite,
                unfocusedTextColor = OffWhite
            ),
            shape = RoundedCornerShape(10.dp)
        )

        OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it },
            label = { Text("Seu WhatsApp (Ex: 11999999999)") },
            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = Gold) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_phone_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold,
                unfocusedBorderColor = SurfaceLightDark,
                focusedLabelColor = Gold,
                unfocusedLabelColor = SilverGray,
                focusedTextColor = OffWhite,
                unfocusedTextColor = OffWhite
            ),
            shape = RoundedCornerShape(10.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (nameInput.isNotBlank() && phoneInput.isNotBlank()) {
                    viewModel.setClientProfile(nameInput, phoneInput)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_profile_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold,
                contentColor = Charcoal
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Salvar Perfil", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

// =========================================
@Composable
fun AdminPortal(viewModel: BarberViewModel) {
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    
    // Sub-tab selection: APPOINTMENTS or CLIENTS
    var adminSubTab by remember { mutableStateOf("APPOINTMENTS") }
    var clientSearchQuery by remember { mutableStateOf("") }

    var editingClient by remember { mutableStateOf<Client?>(null) }
    var deletingClient by remember { mutableStateOf<Client?>(null) }

    if (editingClient != null) {
        val client = editingClient!!
        var editName by remember { mutableStateOf(client.name) }
        var editPhone by remember { mutableStateOf(client.phone) }
        var editPassword by remember { mutableStateOf(client.password) }

        AlertDialog(
            onDismissRequest = { editingClient = null },
            title = { Text("Editar Cliente", color = Gold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Nome Completo") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OffWhite,
                            unfocusedTextColor = OffWhite,
                            focusedBorderColor = Gold,
                            unfocusedBorderColor = SurfaceLightDark,
                            focusedLabelColor = Gold,
                            unfocusedLabelColor = SilverGray
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_client_name_field")
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it },
                        label = { Text("Telefone") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OffWhite,
                            unfocusedTextColor = OffWhite,
                            focusedBorderColor = Gold,
                            unfocusedBorderColor = SurfaceLightDark,
                            focusedLabelColor = Gold,
                            unfocusedLabelColor = SilverGray
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_client_phone_field")
                    )
                    OutlinedTextField(
                        value = editPassword,
                        onValueChange = { editPassword = it },
                        label = { Text("Senha / PIN de acesso") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OffWhite,
                            unfocusedTextColor = OffWhite,
                            focusedBorderColor = Gold,
                            unfocusedBorderColor = SurfaceLightDark,
                            focusedLabelColor = Gold,
                            unfocusedLabelColor = SilverGray
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_client_password_field")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editName.isNotBlank() && editPhone.isNotBlank() && editPassword.isNotBlank()) {
                            viewModel.updateClient(
                                oldPhone = client.phone,
                                newPhone = editPhone,
                                newName = editName,
                                newPin = editPassword
                            )
                            editingClient = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Charcoal),
                    modifier = Modifier.testTag("save_client_button")
                ) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingClient = null },
                    modifier = Modifier.testTag("dismiss_edit_client_button")
                ) {
                    Text("Cancelar", color = SilverGray)
                }
            },
            containerColor = SurfaceDark,
            textContentColor = OffWhite,
            titleContentColor = Gold
        )
    }

    if (deletingClient != null) {
        val client = deletingClient!!
        AlertDialog(
            onDismissRequest = { deletingClient = null },
            title = { Text("Excluir Cliente", color = AccentRed, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Tem certeza de que deseja excluir o cliente ${client.name} (${client.phone})?\nEsta ação é irreversível e removerá permanentemente a conta do usuário.",
                    color = OffWhite
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClient(client.phone)
                        deletingClient = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = OffWhite),
                    modifier = Modifier.testTag("confirm_delete_client_button")
                ) {
                    Text("Excluir")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingClient = null },
                    modifier = Modifier.testTag("dismiss_delete_client_button")
                ) {
                    Text("Cancelar", color = SilverGray)
                }
            },
            containerColor = SurfaceDark,
            textContentColor = OffWhite,
            titleContentColor = AccentRed
        )
    }
    
    // Advanced dashboard filters
    var selectedPeriod by remember { mutableStateOf("ALL_TIME") } // "TODAY", "WEEK", "ALL_TIME"
    var selectedStatus by remember { mutableStateOf("ALL") } // "ALL", "COMPLETED", "PENDING", "CONFIRMED", "CANCELLED"
    var selectedService by remember { mutableStateOf("ALL") } // "ALL" or specific service name

    val todayDate = viewModel.getCurrentDateString()
    val dateOptions = remember { viewModel.getNextDaysStrings(7) }

    // Filter appointments dynamically for the dashboard
    val dashboardFilteredAppointments = allAppointments.filter { appt ->
        // 1. Period filter
        val matchesPeriod = when (selectedPeriod) {
            "TODAY" -> appt.date == todayDate
            "WEEK" -> dateOptions.contains(appt.date)
            "ALL_TIME" -> true
            else -> true
        }
        
        // 2. Status filter
        val matchesStatus = when (selectedStatus) {
            "ALL" -> true
            else -> appt.status == selectedStatus
        }
        
        // 3. Service filter
        val matchesService = when (selectedService) {
            "ALL" -> true
            else -> appt.serviceName.equals(selectedService, ignoreCase = true)
        }
        
        matchesPeriod && matchesStatus && matchesService
    }

    // Statistics calculations based on active filters
    val totalBooked = dashboardFilteredAppointments.size
    val completedCount = dashboardFilteredAppointments.count { it.status == "COMPLETED" }
    val pendingCount = dashboardFilteredAppointments.count { it.status == "PENDING" }
    val confirmedCount = dashboardFilteredAppointments.count { it.status == "CONFIRMED" }
    val cancelledCount = dashboardFilteredAppointments.count { it.status == "CANCELLED" }
    val totalEarnings = dashboardFilteredAppointments.filter { it.status == "COMPLETED" }.sumOf { it.price }

    // Filter clients based on search query
    val filteredClients = allClients.filter { client ->
        clientSearchQuery.isBlank() || 
        client.phone.contains(clientSearchQuery, ignoreCase = true) ||
        client.name.contains(clientSearchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Title & Navigation sub-tabs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Painel de Controle - Van barbearia",
                    fontWeight = FontWeight.Bold,
                    color = Gold,
                    fontSize = 20.sp
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { adminSubTab = "APPOINTMENTS" },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("admin_subtab_appointments"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (adminSubTab == "APPOINTMENTS") Gold else SurfaceDark,
                            contentColor = if (adminSubTab == "APPOINTMENTS") Charcoal else OffWhite
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Agendamentos", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = { adminSubTab = "CLIENTS" },
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("admin_subtab_clients"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (adminSubTab == "CLIENTS") Gold else SurfaceDark,
                            contentColor = if (adminSubTab == "CLIENTS") Charcoal else OffWhite
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Clientes (${allClients.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (adminSubTab == "APPOINTMENTS") {
            // Dashboard Metrics Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Total slots booked card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, ThemeDividerColor, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = Gold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Atendimentos", fontSize = 11.sp, color = SilverGray)
                            Text("$totalBooked", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = OffWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Concluídos: $completedCount\nCancelados: $cancelledCount",
                                fontSize = 10.sp,
                                color = SilverGray,
                                lineHeight = 12.sp
                            )
                        }
                    }

                    // Total earnings today card
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, ThemeDividerColor, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = AccentGreen)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Faturamento", fontSize = 11.sp, color = SilverGray)
                            Text("R$ %.2f".format(totalEarnings), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = OffWhite)
                            Spacer(modifier = Modifier.height(4.dp))
                            val ticket = if (completedCount > 0) totalEarnings / completedCount else 0.0
                            Text(
                                text = "Ticket Médio:\nR$ %.2f".format(ticket),
                                fontSize = 10.sp,
                                color = SilverGray,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
            }

            // Advanced Filters Section
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ThemeDividerColor, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Filtros do Painel",
                            fontWeight = FontWeight.Bold,
                            color = Gold,
                            fontSize = 14.sp
                        )

                        // 1. Period filter
                        Column {
                            Text("Período:", color = SilverGray, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val periods = listOf(
                                    "ALL_TIME" to "Histórico Completo",
                                    "TODAY" to "Hoje",
                                    "WEEK" to "Próximos 7 Dias"
                                )
                                items(periods) { (key, label) ->
                                    val isSelected = selectedPeriod == key
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedPeriod = key },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Gold,
                                            selectedLabelColor = Charcoal,
                                            containerColor = SurfaceDark,
                                            labelColor = SilverGray
                                        )
                                    )
                                }
                            }
                        }

                        // 2. Status filter
                        Column {
                            Text("Status:", color = SilverGray, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val statuses = listOf(
                                    "ALL" to "Todos",
                                    "COMPLETED" to "Efetuados ✅",
                                    "CONFIRMED" to "Confirmados 💈",
                                    "PENDING" to "Pendentes ⏳",
                                    "CANCELLED" to "Cancelados ❌"
                                )
                                items(statuses) { (key, label) ->
                                    val isSelected = selectedStatus == key
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedStatus = key },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Gold,
                                            selectedLabelColor = Charcoal,
                                            containerColor = SurfaceDark,
                                            labelColor = SilverGray
                                        )
                                    )
                                }
                            }
                        }

                        // 3. Service filter
                        Column {
                            Text("Serviço:", color = SilverGray, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                item {
                                    val isSelected = selectedService == "ALL"
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedService = "ALL" },
                                        label = { Text("Todos", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Gold,
                                            selectedLabelColor = Charcoal,
                                            containerColor = SurfaceDark,
                                            labelColor = SilverGray
                                        )
                                    )
                                }
                                items(viewModel.availableServices) { service ->
                                    val isSelected = selectedService == service.name
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { selectedService = service.name },
                                        label = { Text(service.name, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Gold,
                                            selectedLabelColor = Charcoal,
                                            containerColor = SurfaceDark,
                                            labelColor = SilverGray
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val periodLabel = when (selectedPeriod) {
                        "TODAY" -> "Hoje"
                        "WEEK" -> "Próximos 7 Dias"
                        else -> "Histórico Completo"
                    }
                    Text(
                        text = "Agendamentos ($periodLabel)",
                        fontWeight = FontWeight.Bold,
                        color = OffWhite,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Total: $totalBooked",
                        color = Gold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            if (dashboardFilteredAppointments.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nenhum cliente atende aos filtros selecionados.",
                                color = SilverGray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else {
                items(dashboardFilteredAppointments) { appointment ->
                    AdminAppointmentCard(appointment = appointment, viewModel = viewModel)
                }
            }
        } else {
            // CLIENTS SUB-TAB VIEW
            item {
                OutlinedTextField(
                    value = clientSearchQuery,
                    onValueChange = { clientSearchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_client_search_field"),
                    label = { Text("Pesquisar por número ou nome") },
                    placeholder = { Text("Ex: 11999999999 ou João") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Gold) },
                    trailingIcon = {
                        if (clientSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { clientSearchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpar", tint = SilverGray)
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OffWhite,
                        unfocusedTextColor = OffWhite,
                        focusedBorderColor = Gold,
                        unfocusedBorderColor = SurfaceLightDark,
                        focusedLabelColor = Gold,
                        unfocusedLabelColor = SilverGray
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            if (filteredClients.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(24.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nenhum usuário cadastrado encontrado.",
                                color = SilverGray,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredClients) { client ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ThemeDividerColor, RoundedCornerShape(16.dp))
                            .testTag("admin_client_card_${client.phone}"),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = client.name,
                                        fontWeight = FontWeight.Bold,
                                        color = OffWhite,
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = Gold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = client.phone,
                                            color = SilverGray,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .background(Gold.copy(alpha = 0.15f), CircleShape)
                                        .size(36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = SurfaceLightDark)
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = AccentOrange,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Senha / PIN de acesso:",
                                        color = SilverGray,
                                        fontSize = 12.sp
                                    )
                                }
                                
                                Text(
                                    text = client.password,
                                    color = OffWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    modifier = Modifier
                                        .background(SurfaceLightDark, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(10.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                val context = LocalContext.current
                                Button(
                                    onClick = {
                                        val formattedPhone = client.phone.filter { it.isDigit() }
                                        val url = "https://api.whatsapp.com/send?phone=55$formattedPhone"
                                        try {
                                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            // Fallback
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AccentGreen.copy(alpha = 0.15f),
                                        contentColor = AccentGreen
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp).testTag("admin_client_chat_btn_${client.phone}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = "WhatsApp",
                                            tint = AccentGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text("Conversar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Button(
                                    onClick = {
                                        editingClient = client
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Gold.copy(alpha = 0.15f),
                                        contentColor = Gold
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp).testTag("admin_client_edit_btn_${client.phone}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "Editar",
                                            tint = Gold,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text("Editar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Button(
                                    onClick = {
                                        deletingClient = client
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AccentRed.copy(alpha = 0.15f),
                                        contentColor = AccentRed
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp).testTag("admin_client_delete_btn_${client.phone}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Excluir",
                                            tint = AccentRed,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text("Excluir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAppointmentCard(appointment: Appointment, viewModel: BarberViewModel) {
    val context = LocalContext.current
    var showWhatsAppOptions by remember { mutableStateOf(false) }
    var showPixConfirmDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ThemeDividerColor, RoundedCornerShape(16.dp))
            .testTag("admin_appointment_card_${appointment.id}"),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Gold.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = appointment.timeSlot,
                            fontWeight = FontWeight.Bold,
                            color = Gold,
                            fontSize = 13.sp
                        )
                    }
                    Column {
                        Text(
                            text = appointment.clientName,
                            fontWeight = FontWeight.Bold,
                            color = OffWhite,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Data: ${viewModel.formatDateStringBrazilian(appointment.date)} • Horário: ${appointment.timeSlot}",
                            color = Gold,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "WhatsApp: ${appointment.clientPhone}",
                            color = SilverGray,
                            fontSize = 12.sp
                        )
                    }
                }

                // Status tag
                val (statusText, statusBg, statusTxtColor) = when (appointment.status) {
                    "PENDING" -> Triple("Pendente", AccentAmber.copy(alpha = 0.15f), AccentAmber)
                    "CONFIRMED" -> Triple("Confirmado", Gold.copy(alpha = 0.15f), Gold)
                    "COMPLETED" -> Triple("Concluído", AccentGreen.copy(alpha = 0.15f), AccentGreen)
                    "CANCELLED" -> Triple("Cancelado", AccentRed.copy(alpha = 0.15f), AccentRed)
                    else -> Triple(appointment.status, SurfaceLightDark, OffWhite)
                }

                Box(
                    modifier = Modifier
                        .background(statusBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = statusText,
                        color = statusTxtColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = SurfaceLightDark)
            Spacer(modifier = Modifier.height(10.dp))

            // Body Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = appointment.serviceName, color = OffWhite, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(text = "R$ %.2f".format(appointment.price), color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                // Rating check
                if (appointment.status == "COMPLETED" && appointment.rating > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("${appointment.rating}/5", color = OffWhite, fontSize = 13.sp)
                    }
                }
            }

            if (appointment.notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Nota do cliente: ${appointment.notes}",
                    color = SilverGray,
                    fontSize = 12.sp,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Control Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. WhatsApp Actions Trigger
                Button(
                    onClick = { showWhatsAppOptions = !showWhatsAppOptions },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceLightDark,
                        contentColor = AccentGreen
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("whatsapp_btn_${appointment.id}"),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "WhatsApp", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (appointment.status == "PENDING" || appointment.status == "CONFIRMED") {
                    if (appointment.status == "PENDING") {
                        // Confirmar Button
                        Button(
                            onClick = { viewModel.confirmAppointment(appointment.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold,
                                contentColor = Charcoal
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_btn_${appointment.id}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Confirmar", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Confirmar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        // Concluir Button
                        Button(
                            onClick = { showPixConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentGreen,
                                contentColor = Charcoal
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("complete_btn_${appointment.id}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Icon(Icons.Default.Done, contentDescription = "Concluir", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Concluir", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Cancel Button
                    Button(
                        onClick = { viewModel.cancelAppointment(appointment.id, isByAdmin = true) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentRed,
                            contentColor = OffWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_btn_${appointment.id}"),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Cancelar", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cancelar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    // Completed or Cancelled status
                    Row(
                        modifier = Modifier.weight(2f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (appointment.status == "COMPLETED") {
                            // Enviar PIX button
                            Button(
                                onClick = { viewModel.triggerWhatsAppMessage(context, appointment, "PIX") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SurfaceLightDark,
                                    contentColor = Gold
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pix_btn_${appointment.id}"),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar PIX", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Enviar PIX", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Delete Button (History cleanup)
                        Button(
                            onClick = { viewModel.deleteAppointment(appointment.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SurfaceLightDark,
                                contentColor = SilverGray
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delete_btn_${appointment.id}"),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Deletar", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remover", fontSize = 11.sp)
                        }
                    }
                }
            }

            if (showPixConfirmDialog) {
                AlertDialog(
                    onDismissRequest = { showPixConfirmDialog = false },
                    title = { Text("Atendimento Concluído!", color = Gold, fontWeight = FontWeight.Bold) },
                    text = { 
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "O atendimento de ${appointment.clientName} (${appointment.serviceName}) foi concluído com sucesso.",
                                color = OffWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Chave PIX celular: 11952966098",
                                color = Gold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Para me transferir R$ %.2f pela conta do Nubank ou de outros bancos pelo Pix, entre em:\nhttps://nubank.com.br/cobrar/ibno4/6a51c08a-c1cf-4f1b-99e9-681cdc6b8176".format(appointment.price),
                                color = SilverGray,
                                fontSize = 12.sp
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.completeAppointment(appointment.id)
                                viewModel.triggerWhatsAppMessage(context, appointment, "PIX")
                                showPixConfirmDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Charcoal)
                        ) {
                            Text("Sim, Enviar PIX", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.completeAppointment(appointment.id)
                                showPixConfirmDialog = false
                            }
                        ) {
                            Text("Apenas Concluir", color = SilverGray)
                        }
                    },
                    containerColor = SurfaceDark,
                    titleContentColor = Gold,
                    textContentColor = OffWhite
                )
            }

            // WhatsApp messages menu drawer simulation
            AnimatedVisibility(visible = showWhatsAppOptions) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceLightDark)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Selecione o tipo de notificação WhatsApp a enviar:",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = SilverGray
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { 
                                    viewModel.triggerWhatsAppMessage(context, appointment, "CONFIRM")
                                    showWhatsAppOptions = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Charcoal, contentColor = OffWhite),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Confirmação", fontSize = 10.sp)
                            }

                            Button(
                                onClick = { 
                                    viewModel.triggerWhatsAppMessage(context, appointment, "REMIND")
                                    showWhatsAppOptions = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Charcoal, contentColor = OffWhite),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Lembrete", fontSize = 10.sp)
                            }

                            Button(
                                onClick = { 
                                    viewModel.triggerWhatsAppMessage(context, appointment, "CANCEL")
                                    showWhatsAppOptions = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Charcoal, contentColor = OffWhite),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Cancelamento", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// SYSTEM ALERTS & SHEETS
// ==========================================

@Composable
fun NotificationSheetContent(
    viewModel: BarberViewModel,
    notifications: List<com.example.ui.viewmodel.PushNotification>,
    onClear: () -> Unit
) {
    val currentRole by viewModel.currentRole.collectAsStateWithLifecycle()
    val allAppointments by viewModel.allAppointments.collectAsStateWithLifecycle()
    var activeAppointmentForDialog by remember { mutableStateOf<com.example.data.Appointment?>(null) }

    // Dialog for managing or responding to the specific clicked appointment
    if (activeAppointmentForDialog != null) {
        val appt = activeAppointmentForDialog!!
        AlertDialog(
            onDismissRequest = { activeAppointmentForDialog = null },
            title = { Text("Gerenciar Agendamento", color = Gold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Cliente: ${appt.clientName}", color = OffWhite, fontWeight = FontWeight.Bold)
                    Text(text = "Telefone: ${appt.clientPhone}", color = OffWhite)
                    Text(text = "Serviço: ${appt.serviceName} - R$ ${"%.2f".format(appt.price)}", color = OffWhite)
                    Text(text = "Data: ${viewModel.formatDateStringBrazilian(appt.date)} às ${appt.timeSlot}", color = OffWhite)
                    Text(text = "Status Atual: ${appt.status}", color = when(appt.status) {
                        "PENDING" -> Gold
                        "CONFIRMED" -> AccentGreen
                        "COMPLETED" -> AccentGreen
                        else -> AccentRed
                    }, fontWeight = FontWeight.Bold)
                    if (appt.notes.isNotBlank()) {
                        Text(text = "Observações: ${appt.notes}", color = SilverGray, fontStyle = FontStyle.Italic)
                    }
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (currentRole == "ADMIN") {
                        if (appt.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.confirmAppointment(appt.id)
                                        activeAppointmentForDialog = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Charcoal),
                                    modifier = Modifier.weight(1f).testTag("notif_dialog_confirm_${appt.id}")
                                ) {
                                    Text("Confirmar")
                                }
                                Button(
                                    onClick = {
                                        viewModel.cancelAppointment(appt.id, isByAdmin = true)
                                        activeAppointmentForDialog = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = OffWhite),
                                    modifier = Modifier.weight(1f).testTag("notif_dialog_reject_${appt.id}")
                                ) {
                                    Text("Rejeitar")
                                }
                            }
                        } else if (appt.status == "CONFIRMED") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.completeAppointment(appt.id)
                                        activeAppointmentForDialog = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentGreen, contentColor = Charcoal),
                                    modifier = Modifier.weight(1f).testTag("notif_dialog_complete_${appt.id}")
                                ) {
                                    Text("Concluir")
                                }
                                Button(
                                    onClick = {
                                        viewModel.cancelAppointment(appt.id, isByAdmin = true)
                                        activeAppointmentForDialog = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = OffWhite),
                                    modifier = Modifier.weight(1f).testTag("notif_dialog_cancel_${appt.id}")
                                ) {
                                    Text("Cancelar")
                                }
                            }
                        }
                    } else { // CLIENTE
                        if (appt.status == "PENDING" || appt.status == "CONFIRMED") {
                            Button(
                                onClick = {
                                    viewModel.cancelAppointment(appt.id, isByAdmin = false)
                                    activeAppointmentForDialog = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentRed, contentColor = OffWhite),
                                modifier = Modifier.fillMaxWidth().testTag("notif_dialog_client_cancel_${appt.id}")
                            ) {
                                Text("Cancelar Agendamento")
                            }
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { activeAppointmentForDialog = null },
                    modifier = Modifier.testTag("notif_dialog_close")
                ) {
                    Text("Fechar", color = SilverGray)
                }
            },
            containerColor = SurfaceDark,
            textContentColor = OffWhite,
            titleContentColor = Gold
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(450.dp)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Gold)
                Text(
                    text = "Avisos e Notificações Push",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = OffWhite
                )
            }
            TextButton(onClick = onClear) {
                Text("Limpar", color = SilverGray)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = SurfaceLightDark)
        Spacer(modifier = Modifier.height(8.dp))

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhuma notificação nova no momento.",
                    color = SilverGray,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications) { item ->
                    val appt = if (item.appointmentId != null) allAppointments.find { it.id == item.appointmentId } else null
                    val isClickable = appt != null

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isClickable) Modifier.clickable { activeAppointmentForDialog = appt } else Modifier
                            ),
                        colors = CardDefaults.cardColors(containerColor = SurfaceLightDark)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = item.timestamp,
                                    color = SilverGray,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.message,
                                color = OffWhite,
                                fontSize = 12.sp
                            )
                            if (isClickable) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TouchApp,
                                        contentDescription = null,
                                        tint = Gold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (currentRole == "ADMIN") "Clique para responder solicitação" else "Clique para ver detalhes do agendamento",
                                        color = Gold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Gold, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            color = OffWhite,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(viewModel: BarberViewModel) {
    var isLoginTab by remember { mutableStateOf(true) }
    
    // Login form fields
    var loginUsername by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPasswordVisible by remember { mutableStateOf(false) }
    
    // Register form fields
    var regName by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Charcoal)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Header Logo
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_barber_logo),
                    contentDescription = "Logo Barbearia Van",
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .border(3.dp, Gold, CircleShape),
                    contentScale = ContentScale.Crop
                )
                
                Text(
                    text = "Van barbearia desde 2017",
                    fontFamily = FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)),
                    fontWeight = FontWeight.Black,
                    color = Gold,
                    fontSize = 22.sp,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center
                )
            }
            
            // Tab Buttons Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ThemeBorderColor, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { isLoginTab = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("auth_tab_login"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLoginTab) Gold else Color.Transparent,
                            contentColor = if (isLoginTab) Charcoal else SilverGray
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("ENTRAR", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    
                    Button(
                        onClick = { isLoginTab = false },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("auth_tab_register"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isLoginTab) Gold else Color.Transparent,
                            contentColor = if (!isLoginTab) Charcoal else SilverGray
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("CADASTRAR", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
            
            // Form Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ThemeBorderColor, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isLoginTab) {
                        Text(
                            text = "Acesse sua conta",
                            color = OffWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        OutlinedTextField(
                            value = loginUsername,
                            onValueChange = { loginUsername = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_username_field"),
                            label = { Text("Telefone") },
                            placeholder = { Text("Ex: 11999999999") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = Gold) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite,
                                focusedBorderColor = Gold,
                                unfocusedBorderColor = ThemeBorderColor,
                                focusedLabelColor = Gold,
                                unfocusedLabelColor = SilverGray,
                                cursorColor = Gold
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        
                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_field"),
                            label = { Text("Senha") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Gold) },
                            trailingIcon = {
                                IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                    Icon(
                                        imageVector = if (loginPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle password visibility",
                                        tint = SilverGray
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite,
                                focusedBorderColor = Gold,
                                unfocusedBorderColor = ThemeBorderColor,
                                focusedLabelColor = Gold,
                                unfocusedLabelColor = SilverGray,
                                cursorColor = Gold
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        
                        Button(
                            onClick = {
                                viewModel.loginClientOrAdmin(
                                    loginUsername, 
                                    loginPassword,
                                    onSuccess = {
                                        // login successful
                                    },
                                    onError = { errorMsg ->
                                        // Error handled by toast through viewmodel event flow
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("login_submit_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold,
                                contentColor = Charcoal
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Acessar Barbearia", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    } else {
                        Text(
                            text = "Crie sua conta de cliente",
                            color = OffWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        OutlinedTextField(
                            value = regName,
                            onValueChange = { regName = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_name_field"),
                            label = { Text("Nome Completo") },
                            placeholder = { Text("Ex: João Silva") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Gold) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite,
                                focusedBorderColor = Gold,
                                unfocusedBorderColor = ThemeBorderColor,
                                focusedLabelColor = Gold,
                                unfocusedLabelColor = SilverGray,
                                cursorColor = Gold
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        
                        OutlinedTextField(
                            value = regPhone,
                            onValueChange = { regPhone = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_phone_field"),
                            label = { Text("Telefone (WhatsApp)") },
                            placeholder = { Text("Ex: 11999999999") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = Gold) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite,
                                focusedBorderColor = Gold,
                                unfocusedBorderColor = ThemeBorderColor,
                                focusedLabelColor = Gold,
                                unfocusedLabelColor = SilverGray,
                                cursorColor = Gold
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        
                        OutlinedTextField(
                            value = regPassword,
                            onValueChange = { regPassword = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_password_field"),
                            label = { Text("Senha") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Gold) },
                            trailingIcon = {
                                IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                                    Icon(
                                        imageVector = if (regPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Toggle password visibility",
                                        tint = SilverGray
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = OffWhite,
                                unfocusedTextColor = OffWhite,
                                focusedBorderColor = Gold,
                                unfocusedBorderColor = ThemeBorderColor,
                                focusedLabelColor = Gold,
                                unfocusedLabelColor = SilverGray,
                                cursorColor = Gold
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        
                        Button(
                            onClick = {
                                viewModel.registerClient(
                                    name = regName, 
                                    phone = regPhone, 
                                    pin = regPassword,
                                    onSuccess = {
                                        // registration successful, switch to login
                                        isLoginTab = true
                                        loginUsername = regPhone
                                        loginPassword = regPassword
                                    },
                                    onError = {
                                        // handled by viewmodel event flow
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("register_submit_btn"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentGreen,
                                contentColor = Charcoal
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Registrar e Entrar", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }
            }
            
            // Helpful Hint
            Text(
                text = "Para testar, use o usuário admin: adminvan / adminvan2017 ou crie uma conta de cliente.",
                color = SilverGray,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
