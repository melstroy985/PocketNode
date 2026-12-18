package app.pocketnode.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pocketnode.data.Accounts

@Composable
fun LoginScreen(onDone: (String) -> Unit) {
    val ctx = LocalContext.current
    var register by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("PocketNode", fontSize = 34.sp, fontWeight = FontWeight.Bold)
        AnimatedContent(register, label = "subtitle") { r ->
            Text(
                if (r) "Создать аккаунт" else "Войти в аккаунт",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 28.dp)
            )
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it; error = null },
            label = { Text("Имя") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = pass,
            onValueChange = { pass = it; error = null },
            label = { Text("Пароль") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(error != null) {
            Text(
                error ?: "",
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                if (name.trim().length < 3) {
                    error = "Имя: минимум 3 символа"
                } else if (pass.length < 6) {
                    error = "Пароль: минимум 6 символов"
                } else if (register) {
                    if (Accounts.register(ctx, name, pass)) onDone(Accounts.current(ctx)!!)
                    else error = "Такое имя уже занято"
                } else {
                    if (Accounts.login(ctx, name, pass)) onDone(Accounts.current(ctx)!!)
                    else error = "Неверное имя или пароль"
                }
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) { Text(if (register) "Создать" else "Войти", fontSize = 16.sp) }

        TextButton(
            onClick = { register = !register; error = null },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (register) "Уже есть аккаунт? Войти" else "Нет аккаунта? Создать")
        }
    }
}
