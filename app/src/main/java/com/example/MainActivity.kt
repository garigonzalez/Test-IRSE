package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Modern view model handling all web navigation and hub states
class WebViewModel : ViewModel() {
    val homepageUrl = "https://informatica.irsearaba.eus"

    private val _currentUrl = MutableStateFlow(homepageUrl)
    val currentUrl: StateFlow<String> = _currentUrl.asStateFlow()

    private val _pageTitle = MutableStateFlow("IRSE Informática")
    val pageTitle: StateFlow<String> = _pageTitle.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _loadingProgress = MutableStateFlow(0)
    val loadingProgress: StateFlow<Int> = _loadingProgress.asStateFlow()

    private val _hasError = MutableStateFlow(false)
    val hasError: StateFlow<Boolean> = _hasError.asStateFlow()

    private val _canGoBack = MutableStateFlow(false)
    val canGoBack: StateFlow<Boolean> = _canGoBack.asStateFlow()

    private val _canGoForward = MutableStateFlow(false)
    val canGoForward: StateFlow<Boolean> = _canGoForward.asStateFlow()

    private val _isViewingPortal = MutableStateFlow(false)
    val isViewingPortal: StateFlow<Boolean> = _isViewingPortal.asStateFlow()

    fun updateUrl(url: String) {
        _currentUrl.value = url
    }

    fun updateTitle(title: String) {
        _pageTitle.value = if (title.isNullOrBlank() || title.contains("irsearaba", ignoreCase = true) || title.contains("informatica", ignoreCase = true)) {
            "IRSE Informática"
        } else {
            title
        }
    }

    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }

    fun setProgress(progress: Int) {
        _loadingProgress.value = progress
    }

    fun setError(error: Boolean) {
        _hasError.value = error
    }

    fun updateNavigationState(canGoBack: Boolean, canGoForward: Boolean) {
        _canGoBack.value = canGoBack
        _canGoForward.value = canGoForward
    }

    fun setViewingPortal(viewing: Boolean) {
        _isViewingPortal.value = viewing
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(webViewModel: WebViewModel = viewModel()) {
    val context = LocalContext.current
    val currentUrl by webViewModel.currentUrl.collectAsState()
    val pageTitle by webViewModel.pageTitle.collectAsState()
    val isLoading by webViewModel.isLoading.collectAsState()
    val loadingProgress by webViewModel.loadingProgress.collectAsState()
    val hasError by webViewModel.hasError.collectAsState()
    val canGoBack by webViewModel.canGoBack.collectAsState()
    val canGoForward by webViewModel.canGoForward.collectAsState()
    val isViewingPortal by webViewModel.isViewingPortal.collectAsState()

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    // Smart Android back handler
    BackHandler(enabled = isViewingPortal) {
        if (hasError) {
            webViewModel.setViewingPortal(false)
        } else if (canGoBack) {
            webViewInstance?.goBack()
        } else {
            webViewModel.setViewingPortal(false)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isViewingPortal) pageTitle else "IRSE Informática",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = Color(0xFF21005D)
                            )
                            Text(
                                text = "Portal de Soporte Técnico",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    color = Color(0xFF49454F),
                                    letterSpacing = 1.sp
                                ),
                                maxLines = 1
                            )
                        }
                    },
                    navigationIcon = {
                        if (isViewingPortal) {
                            IconButton(
                                onClick = { webViewModel.setViewingPortal(false) },
                                modifier = Modifier.testTag("nav_to_menu")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowBack,
                                    contentDescription = "Volver al Menú",
                                    tint = Color(0xFF21005D)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color(0xFFFEF7FF)
                    ),
                    modifier = Modifier.testTag("app_top_bar")
                )
                // Elegant purple loading progress bar
                AnimatedVisibility(
                    visible = isViewingPortal && isLoading && !hasError,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    LinearProgressIndicator(
                        progress = { loadingProgress / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .testTag("loading_bar"),
                        color = Color(0xFF6750A4),
                        trackColor = Color(0xFFE8DEF8)
                    )
                }
            }
        },
        bottomBar = {
            if (isViewingPortal) {
                // Highly refined, clean navigation bar (No bloated share or extra stuff, purely web navigation)
                NavigationBar(
                    containerColor = Color(0xFFF3EDF7),
                    contentColor = Color(0xFF21005D),
                    tonalElevation = 8.dp,
                    modifier = Modifier.testTag("app_navigation_bar")
                ) {
                    val itemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF21005D),
                        selectedTextColor = Color(0xFF21005D),
                        unselectedIconColor = Color(0xFF49454F),
                        unselectedTextColor = Color(0xFF49454F),
                        indicatorColor = Color(0xFFEADDFF),
                        disabledIconColor = Color(0xFF49454F).copy(alpha = 0.38f),
                        disabledTextColor = Color(0xFF49454F).copy(alpha = 0.38f)
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = {
                            if (webViewInstance?.canGoBack() == true) {
                                webViewInstance?.goBack()
                            }
                        },
                        enabled = canGoBack && !hasError,
                        icon = { Icon(Icons.Default.ArrowBack, contentDescription = "Atrás") },
                        label = { Text("Atrás", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_back")
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = {
                            if (webViewInstance?.canGoForward() == true) {
                                webViewInstance?.goForward()
                            }
                        },
                        enabled = canGoForward && !hasError,
                        icon = { Icon(Icons.Default.ArrowForward, contentDescription = "Adelante") },
                        label = { Text("Adelante", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_forward")
                    )

                    NavigationBarItem(
                        selected = true,
                        onClick = {
                            if (!hasError) {
                                webViewInstance?.loadUrl(webViewModel.homepageUrl)
                            } else {
                                webViewModel.setError(false)
                                webViewInstance?.loadUrl(webViewModel.homepageUrl)
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Portal") },
                        label = { Text("Portal", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_home")
                    )

                    NavigationBarItem(
                        selected = false,
                        onClick = {
                            webViewInstance?.reload()
                        },
                        icon = { Icon(Icons.Default.Refresh, contentDescription = "Recargar") },
                        label = { Text("Recargar", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                        colors = itemColors,
                        modifier = Modifier.testTag("nav_reload")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFEF7FF))
        ) {
            if (!isViewingPortal) {
                // Beautiful informational landing initial screen matching "Vibrant Palette"
                WelcomeLandingScreen(
                    onEnterPortal = { webViewModel.setViewingPortal(true) },
                    onMailContact = { triggerSupportEmail(context) }
                )
            } else {
                if (hasError) {
                    ConnectionErrorView(
                        onRetry = {
                            webViewModel.setError(false)
                            webViewInstance?.loadUrl(currentUrl)
                        }
                    )
                } else {
                    CustomWebView(
                        url = currentUrl,
                        viewModel = webViewModel,
                        onCreated = { webView ->
                            webViewInstance = webView
                        }
                    )
                }
            }
        }
    }
}

// Gorgeous informational welcome landing screen before loading the URL
@Composable
fun WelcomeLandingScreen(
    onEnterPortal: () -> Unit,
    onMailContact: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // stylized app profile icon container
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(Color(0xFFEADDFF), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = "Language portal",
                tint = Color(0xFF21005D),
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Soporte e Informática",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = Color(0xFF21005D),
                textAlign = TextAlign.Center
            )
        )
        Text(
            text = "Asociación IRSE Araba",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = Color(0xFF49454F),
                textAlign = TextAlign.Center
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Main access direct card (matches vibrant tailwind class "#D0BCFF" card visual styling)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEnterPortal() }
                .testTag("portal_main_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFD0BCFF)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFF21005D), shape = RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "PORTAL WEB",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Acceso Directo",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF21005D)
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Carga el portal web oficial de soporte técnico educativo e informático. Accede a manuales, guías y recursos de inmediato.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFF21005D).copy(alpha = 0.85f),
                        lineHeight = 20.sp
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onEnterPortal,
                    shape = RoundedCornerShape(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF21005D)
                    ),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = "Cargar Web",
                        color = Color(0xFFD0BCFF),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Info item grid & help actions
        Text(
            text = "¿Qué permite la aplicación?",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color(0xFF21005D)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        )

        // Column of clean features
        FeatureInfoCard(
            title = "Manuales y Documentación",
            description = "Consulta guías paso a paso de configuración de red, antivirus, sistemas y solución de dudas recurrentes.",
            icon = Icons.Default.Info
        )

        Spacer(modifier = Modifier.height(10.dp))

        FeatureInfoCard(
            title = "Pedir Ayuda y Soporte",
            description = "Consiga asistencia remota o presencial del departamento técnico ingresando incidencias en el portal oficial.",
            icon = Icons.Default.Build
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Contact email section matching style "#E7E0EB"
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onMailContact() },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFE7E0EB)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color.White, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = "Soporte Mail",
                        tint = Color(0xFF49454F),
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SOPORTE POR CORREO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF49454F),
                            letterSpacing = 0.5.sp
                        )
                    )
                    Text(
                        text = "soporte@irsearaba.eus",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF21005D)
                        )
                    )
                    Text(
                        text = "Pulsa aquí para escribirnos directamente.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF49454F).copy(alpha = 0.8f)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun FeatureInfoCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFF3EDF7)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFFE8DEF8), shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = Color(0xFF6750A4),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1D1B20)
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF49454F),
                        lineHeight = 16.sp
                    )
                )
            }
        }
    }
}

// Mail intent trigger helper
fun triggerSupportEmail(context: Context) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:soporte@irsearaba.eus")
            putExtra(Intent.EXTRA_SUBJECT, "Incidencia / Solicitud de Ayuda - App Informática")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        // Fallback or alert if no email app
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CustomWebView(
    url: String,
    viewModel: WebViewModel,
    onCreated: (WebView) -> Unit
) {
    val context = LocalContext.current

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .testTag("main_webview"),
        factory = { ctx ->
            WebView(ctx).apply {
                // Standard optimal web configuration
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    setSupportZoom(true)
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }

                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        viewModel.setLoading(true)
                        viewModel.setError(false)
                        url?.let { viewModel.updateUrl(it) }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        viewModel.setLoading(false)
                        url?.let { viewModel.updateUrl(it) }
                        viewModel.updateNavigationState(
                            canGoBack = view?.canGoBack() == true,
                            canGoForward = view?.canGoForward() == true
                        )
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)
                        // Trigger error view only for main page frame load errors
                        if (request?.isForMainFrame == true) {
                            viewModel.setError(true)
                            viewModel.setLoading(false)
                        }
                    }

                    override fun onReceivedSslError(
                        view: WebView?,
                        handler: android.webkit.SslErrorHandler?,
                        error: android.net.http.SslError?
                    ) {
                        val host = error?.url?.let { Uri.parse(it).host }
                        if (host != null && (host.endsWith("irsearaba.eus") || host.contains("irsearaba"))) {
                            // Safe bypass for root certificate compatibility issues on older device versions
                            handler?.proceed()
                        } else {
                            super.onReceivedSslError(view, handler, error)
                        }
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val urlStr = request?.url?.toString() ?: return false
                        if (urlStr.startsWith("mailto:") || urlStr.startsWith("tel:") || urlStr.startsWith("sms:") || urlStr.startsWith("whatsapp:")) {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlStr))
                                context.startActivity(intent)
                                return true
                            } catch (e: Exception) {
                                return true
                            }
                        }
                        return false
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        super.onProgressChanged(view, newProgress)
                        viewModel.setProgress(newProgress)
                    }

                    override fun onReceivedTitle(view: WebView?, title: String?) {
                        super.onReceivedTitle(view, title)
                        title?.let { viewModel.updateTitle(it) }
                    }
                }

                // Load URL directly; WebViewClient will catch any connection errors
                loadUrl(url)

                onCreated(this)
            }
        },
        update = { webView ->
            // In case we want to trigger external loads
        }
    )
}

// Check network connection state helper
fun isNetworkAvailable(context: Context): Boolean {
    return try {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (e: Exception) {
        // Fallback to true to let the WebView attempt to load and handle any failures gracefully
        true
    }
}

// Gorgeous offline error component matching Material 3 specifications
@Composable
fun ConnectionErrorView(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("error_card"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = 4.dp
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Warning badge icon stylized to vibrant purple
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color(0xFFF3EDF7), shape = RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        tint = Color(0xFF6750A4),
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Sin conexión a Internet",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF21005D)
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "No es posible acceder al portal de informática de IRSE Araba en este momento. Por favor comprueba tu red.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFF49454F)
                    ),
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF6750A4)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry Icon")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Intentar de nuevo",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}
