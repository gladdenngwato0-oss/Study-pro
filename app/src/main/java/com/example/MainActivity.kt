package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ui.screens.admin.AdminVaultShell
import com.example.ui.screens.auth.AuthPortalHost
import com.example.ui.screens.student.StudentPortalShell
import com.example.ui.theme.StudyProTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.StudentViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as StudyProApplication).container

        setContent {
            StudyProRoot(container = container)
        }
    }
}

@Composable
private fun StudyProRoot(container: AppContainer) {
    val authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AuthViewModel(container.repository) }
        }
    )
    val session by authViewModel.session.collectAsStateWithLifecycle()

    StudyProTheme(darkTheme = session.darkMode) {
        when {
            session.role == "STUDENT" && session.userId > 0L -> {
                key("student_${session.userId}") {
                    val studentVm: StudentViewModel = viewModel(
                        key = "student_vm_${session.userId}",
                        factory = viewModelFactory {
                            initializer { StudentViewModel(container.repository, session.userId) }
                        }
                    )
                    StudentPortalShell(
                        viewModel = studentVm,
                        onLogout = { authViewModel.logout() }
                    )
                }
            }
            session.role == "ADMIN" && session.userId > 0L -> {
                key("admin_${session.userId}") {
                    val adminVm: AdminViewModel = viewModel(
                        key = "admin_vm_${session.userId}",
                        factory = viewModelFactory {
                            initializer { AdminViewModel(container.repository, session.userId) }
                        }
                    )
                    AdminVaultShell(
                        viewModel = adminVm,
                        onLogout = { authViewModel.logout() }
                    )
                }
            }
            else -> {
                AuthPortalHost(
                    viewModel = authViewModel,
                    darkMode = session.darkMode,
                    onToggleDarkMode = { authViewModel.toggleDarkMode(it) }
                )
            }
        }
    }
}
