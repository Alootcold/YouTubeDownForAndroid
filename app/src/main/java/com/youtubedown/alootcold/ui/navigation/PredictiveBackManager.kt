package com.youtubedown.alootcold.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 预测性返回全局管理器（单例模式�?
 *
 * 管理整个应用的预测性返回功能开关状态，
 * 提供统一的启�?禁用接口和状态观察机制�?
 *
 * 主要职责�?
 * 1. 管理全局预测性返回功能的启用/禁用状�?
 * 2. 提供StateFlow供UI组件实时观察状态变�?
 * 3. 预留DataStore集成接口用于持久化用户偏好设�?
 * 4. 提供与设置页面集成的标准API
 *
 * 使用示例�?
 * ```kotlin
 * // 启用预测性返�?
 * PredictiveBackManager.enable()
 *
 * // 禁用预测性返�?
 * PredictiveBackManager.disable()
 *
 * // 在Compose中观察状�?
 * val isEnabled by PredictiveBackManager.isEnabled.collectAsState()
 *
 * // 在代码中检查状�?
 * if (PredictiveBackManager.currentIsEnabled) {
 *     // 应用预测性返回动�?
 * }
 * ```
 */
object PredictiveBackManager {

    /** 内部可变状态流，存储当前启用状�?*/
    private val _isEnabled = MutableStateFlow(true)

    /**
     * 公开只读状态流，供外部观察者订�?
     * UI组件可以通过collectAsState()实时响应状态变�?
     */
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    /**
     * 当前是否启用了预测性返回功能（同步访问�?
     * 适用于非协程场景的快速检�?
     */
    val currentIsEnabled: Boolean
        get() = _isEnabled.value

    /**
     * 启用预测性返回功�?
     * 更新内部状态并通知所有观察�?
     */
    fun enable() {
        _isEnabled.value = true
    }

    /**
     * 禁用预测性返回功�?
     * 更新内部状态并通知所有观察�?
     * 禁用后系统将使用传统的返回行�?
     */
    fun disable() {
        _isEnabled.value = false
    }

    /**
     * 设置预测性返回功能状�?
     * @param enabled true为启用，false为禁�?
     */
    fun setEnabled(enabled: Boolean) {
        _isEnabled.value = enabled
    }

    /**
     * 切换预测性返回功能状�?
     * @return 切换后的新状态�?
     */
    fun toggle(): Boolean {
        val newValue = !_isEnabled.value
        _isEnabled.value = newValue
        return newValue
    }
}
