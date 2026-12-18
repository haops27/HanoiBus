package com.hanoibus.app.data.repository

import androidx.room.withTransaction
import com.hanoibus.app.data.local.HanoiBusDatabase
import com.hanoibus.app.data.local.dao.TransactionDao
import com.hanoibus.app.data.local.dao.TransitCardDao
import com.hanoibus.app.data.local.dao.UserDao
import com.hanoibus.app.data.local.entity.TransactionEntity
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.local.entity.UserEntity
import com.hanoibus.app.util.PasswordHasher
import kotlinx.coroutines.flow.Flow
import java.util.UUID

sealed interface AuthResult {
    data class Success(val user: UserEntity) : AuthResult
    data class Failure(val message: String) : AuthResult
}

class AuthRepository(
    private val database: HanoiBusDatabase,
    private val userDao: UserDao,
    private val transitCardDao: TransitCardDao,
    private val transactionDao: TransactionDao
) {
    suspend fun register(fullName: String, emailOrPhone: String, password: String): AuthResult {
        val cleanName = fullName.trim()
        val cleanIdentifier = emailOrPhone.trim()
        if (cleanName.isEmpty()) {
            return AuthResult.Failure("Vui lòng nhập họ và tên")
        }
        if (cleanIdentifier.isEmpty()) {
            return AuthResult.Failure("Vui lòng nhập email hoặc số điện thoại")
        }
        if (password.length < 6) {
            return AuthResult.Failure("Mật khẩu phải có ít nhất 6 ký tự")
        }
        if (userDao.getByEmailOrPhone(cleanIdentifier) != null) {
            return AuthResult.Failure("Email hoặc số điện thoại đã được đăng ký")
        }

        val now = System.currentTimeMillis()
        val userId = "user_${UUID.randomUUID()}"
        val cardId = "card_${UUID.randomUUID()}"
        val cardNumber = "HN-2026-${(1000..9999).random()}"

        val user = UserEntity(
            userId = userId,
            fullName = cleanName,
            emailOrPhone = cleanIdentifier,
            passwordHash = PasswordHasher.hash(password),
            createdAt = now
        )
        val card = TransitCardEntity(
            cardId = cardId,
            userId = userId,
            cardNumber = cardNumber,
            balanceVnd = TransitCardEntity.DEFAULT_INITIAL_BALANCE_VND,
            status = TransitCardEntity.STATUS_ACTIVE,
            updatedAt = now
        )
        val initTx = TransactionEntity(
            txId = "tx_${UUID.randomUUID()}",
            cardId = cardId,
            type = TransactionEntity.TYPE_INIT,
            amountVnd = TransitCardEntity.DEFAULT_INITIAL_BALANCE_VND,
            status = TransactionEntity.STATUS_SUCCESS,
            description = "Khởi tạo thẻ giao thông HANOI",
            createdAt = now
        )

        database.withTransaction {
            userDao.insert(user)
            transitCardDao.insert(card)
            transactionDao.insert(initTx)
        }
        return AuthResult.Success(user)
    }

    suspend fun login(emailOrPhone: String, password: String): AuthResult {
        val cleanIdentifier = emailOrPhone.trim()
        if (cleanIdentifier.isEmpty() || password.isEmpty()) {
            return AuthResult.Failure("Vui lòng nhập đầy đủ thông tin đăng nhập")
        }
        val user = userDao.getByEmailOrPhone(cleanIdentifier)
            ?: return AuthResult.Failure("Tài khoản không tồn tại")

        if (!PasswordHasher.verify(password, user.passwordHash)) {
            return AuthResult.Failure("Mật khẩu không chính xác")
        }
        return AuthResult.Success(user)
    }

    suspend fun getUserById(userId: String): UserEntity? = userDao.getById(userId)

    fun observeUser(userId: String): Flow<UserEntity?> = userDao.observeById(userId)

    suspend fun getDemoUser(): UserEntity? = userDao.getByEmailOrPhone(DEMO_EMAIL)

    companion object {
        const val DEMO_EMAIL = "demo@hanoibus.vn"
    }
}
