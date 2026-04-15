package com.example.studyhealth.ui.screens.auth

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.studyhealth.ui.navigation.Screen
import com.example.studyhealth.viewmodel.AuthViewModel
import com.example.studyhealth.viewmodel.UserViewModel

/**
 * 个人资料界面 Composable
 * 
 * 显示和编辑用户的个人信息：
 * - 头像（暂时使用默认图标）
 * - 昵称（可编辑）
 * - 邮箱（只读）
 * - 退出登录按钮
 * 
 * @param navController 用于处理屏幕导航的 NavController
 * @param userViewModel 用户信息 ViewModel，管理用户数据
 * @param authViewModel 认证 ViewModel，管理登录状态
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    userViewModel: UserViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel()
) {
    // 获取当前上下文，用于显示 Toast 消息
    val context = LocalContext.current
    
    // 从 ViewModel 收集状态
    val currentUser by userViewModel.currentUser.collectAsState()
    val isLoading by userViewModel.isLoading.collectAsState()
    val updateNicknameState by userViewModel.updateNicknameState.collectAsState()
    val errorMessage by userViewModel.errorMessage.collectAsState()
    
    // 本地 UI 状态
    var isEditing by remember { mutableStateOf(false) }
    var editedNickname by remember { mutableStateOf("") }
    
    // 在组件首次加载时获取用户信息
    LaunchedEffect(Unit) {
        userViewModel.loadCurrentUser()
    }
    
    // 监听用户信息变化，更新编辑框的值
    LaunchedEffect(currentUser) {
        currentUser?.let { user ->
            editedNickname = user.nickname
        }
    }
    
    // 监听更新昵称的状态
    LaunchedEffect(updateNicknameState) {
        when (updateNicknameState) {
            is UserViewModel.UpdateState.Success -> {
                val message = (updateNicknameState as UserViewModel.UpdateState.Success).message
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                isEditing = false
                userViewModel.resetUpdateNicknameState()
            }
            is UserViewModel.UpdateState.Error -> {
                val message = (updateNicknameState as UserViewModel.UpdateState.Error).message
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                userViewModel.resetUpdateNicknameState()
            }
            else -> {}
        }
    }
    
    // 监听错误消息
    LaunchedEffect(errorMessage) {
        errorMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            userViewModel.clearErrorMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        // 显示加载状态
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (currentUser == null) {
            // 用户信息不存在或未登录
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "User information not found",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = {
                        // 返回登录页
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }) {
                        Text("Back to Login")
                    }
                }
            }
        } else {
            // 显示用户信息
            val user = currentUser!!
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(32.dp))
                
                // 头像（暂时使用默认图标）
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Avatar",
                            modifier = Modifier.size(60.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    
                    // 编辑按钮（暂时禁用）
                    FloatingActionButton(
                        onClick = { 
                            Toast.makeText(context, "Avatar upload feature in development", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.BottomEnd),
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit avatar",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // 昵称卡片
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Nickname",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        if (isEditing) {
                            OutlinedTextField(
                                value = editedNickname,
                                onValueChange = { editedNickname = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                placeholder = { Text("Please enter nickname") }
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { 
                                        isEditing = false
                                        editedNickname = user.nickname
                                    }
                                ) {
                                    Text("Cancel")
                                }
                                
                                Spacer(modifier = Modifier.width(8.dp))
                                
                                Button(
                                    onClick = {
                                        // 调用 ViewModel 更新昵称
                                        userViewModel.updateNickname(editedNickname)
                                    },
                                    enabled = updateNicknameState !is UserViewModel.UpdateState.Loading
                                ) {
                                    if (updateNicknameState is UserViewModel.UpdateState.Loading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Text("Save")
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (user.nickname.isNotBlank()) user.nickname else "Nickname not set",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (user.nickname.isNotBlank()) 
                                        MaterialTheme.colorScheme.onSurface 
                                    else 
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                
                                TextButton(
                                    onClick = { 
                                        isEditing = true 
                                        editedNickname = user.nickname
                                    }
                                ) {
                                    Text("Edit")
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 邮箱卡片
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Email",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                
                // 退出登录按钮
                OutlinedButton(
                    onClick = {
                        // 调用 AuthViewModel 退出登录
                        authViewModel.signOut()
                        // 导航回登录页，清除所有导航栈
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                        Toast.makeText(context, "Signed out", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Sign out", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

