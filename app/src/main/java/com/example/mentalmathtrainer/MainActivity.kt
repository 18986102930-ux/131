package com.example.mentalmathtrainer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mentalmathtrainer.ui.PracticeScreen
import com.example.mentalmathtrainer.ui.StatsScreen
import com.example.mentalmathtrainer.viewmodel.MentalMathViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MentalMathApp()
            }
        }
    }
}

@Composable
fun MentalMathApp(vm: MentalMathViewModel = viewModel()) {
    val state by vm.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Calculate, contentDescription = "练习") },
                    label = { Text("口算训练") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = "统计") },
                    label = { Text("统计分析") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (selectedTab == 0) {
                PracticeScreen(
                    state = state,
                    onToggleOperator = vm::toggleOperator,
                    onSetDelay = vm::setAutoAdvanceDelay,
                    onKeyPress = vm::appendKey,
                    onBackspace = vm::backspace,
                    onClear = vm::clearInput,
                    onSubmit = vm::submitAnswer,
                    onSkipWait = vm::moveToNextQuestion
                )
            } else {
                StatsScreen(
                    state = state,
                    onPracticeOperator = { op ->
                        vm.focusOnlyOperator(op)
                        selectedTab = 0
                    },
                    onClearRecords = vm::clearAllRecords
                )
            }
        }
    }
}
