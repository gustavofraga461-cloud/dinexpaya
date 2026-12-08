package com.dinex.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF090A0D)
private val SurfaceDark = Color(0xFF17191F)
private val Red = Color(0xFFE53945)
private val Muted = Color(0xFF92949E)
private val Green = Color(0xFF4ADE80)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Red,
                    background = Background,
                    surface = SurfaceDark
                )
            ) {
                Dashboard()
            }
        }
    }
}

@Composable
fun Dashboard() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var balanceVisible by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(39.dp)
                            .background(Red, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("D", color = Color.White,
                            fontSize = 24.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("DINEX", color = Color.White,
                        fontSize = 23.sp, fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp)
                }
                Text("♧", color = Color.White, fontSize = 25.sp)
            }

            Spacer(Modifier.height(28.dp))
            Text("TERÇA-FEIRA, 08 DE DEZEMBRO",
                color = Muted, fontSize = 10.sp, letterSpacing = 1.4.sp)
            Spacer(Modifier.height(8.dp))
            Text("Olá! 👋", color = Color.White,
                fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Vamos cuidar do seu dinheiro?",
                color = Muted, fontSize = 14.sp)

            Spacer(Modifier.height(23.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(23.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(19.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("PATRIMÔNIO DISPONÍVEL",
                            color = Muted, fontSize = 10.sp,
                            letterSpacing = 1.sp)
                        TextButton(onClick = {
                            balanceVisible = !balanceVisible
                        }) {
                            Text(if (balanceVisible) "◉" else "◎",
                                color = Muted, fontSize = 18.sp)
                        }
                    }

                    Text(
                        if (balanceVisible) "R$ 0,00" else "••••••",
                        color = Color.White, fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(7.dp))
                    Text("Seu controle financeiro começa aqui",
                        color = Muted, fontSize = 11.sp)

                    Spacer(Modifier.height(15.dp))
                    FinanceChart()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("INÍCIO", color = Muted, fontSize = 9.sp)
                        Text("HOJE", color = Muted, fontSize = 9.sp)
                    }
                }
            }

            Spacer(Modifier.height(17.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = "↙",
                    title = "Receitas",
                    value = "R$ 0,00",
                    color = Green
                )
                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = "↗",
                    title = "Despesas",
                    value = "R$ 0,00",
                    color = Red
                )
            }

            Spacer(Modifier.height(23.dp))

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Movimentações recentes",
                    color = Color.White, fontSize = 17.sp,
                    fontWeight = FontWeight.Bold)
                Text("Ver tudo →", color = Red, fontSize = 12.sp)
            }

            Spacer(Modifier.height(12.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("◎", color = Muted, fontSize = 29.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Tudo tranquilo por aqui",
                        color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Suas movimentações aparecerão aqui.",
                        color = Muted, fontSize = 11.sp)
                }
            }
        }

        NavigationBar(
            containerColor = Color(0xFF111217),
            contentColor = Color.White
        ) {
            val tabs = listOf("⌂" to "Início", "▥" to "Análises",
                "+" to "Adicionar", "▣" to "Contas", "○" to "Perfil")

            tabs.forEachIndexed { index, item ->
                NavigationBarItem(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    icon = {
                        Text(item.first, fontSize = 20.sp,
                            fontWeight = FontWeight.Bold)
                    },
                    label = { Text(item.second, fontSize = 9.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Red,
                        selectedTextColor = Red,
                        unselectedIconColor = Muted,
                        unselectedTextColor = Muted,
                        indicatorColor = Color(0xFF302025)
                    )
                )
            }
        }
    }
}

@Composable
fun SummaryCard(
    modifier: Modifier,
    icon: String,
    title: String,
    value: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(19.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(Modifier.padding(15.dp)) {
            Text(icon, color = color, fontSize = 23.sp)
            Spacer(Modifier.height(10.dp))
            Text(title, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = Color.White,
                fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FinanceChart() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(75.dp)
    ) {
        val values = listOf(0.78f, 0.60f, 0.68f, 0.40f,
            0.52f, 0.29f, 0.39f, 0.18f, 0.27f, 0.08f)

        val path = Path()
        values.forEachIndexed { index, value ->
            val x = size.width * index / (values.size - 1)
            val y = size.height * value
            if (index == 0) path.moveTo(x, y)
            else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = Red,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        values.forEachIndexed { index, value ->
            drawCircle(
                color = Red,
                radius = 2.dp.toPx(),
                center = Offset(
                    size.width * index / (values.size - 1),
                    size.height * value
                )
            )
        }
    }
}
