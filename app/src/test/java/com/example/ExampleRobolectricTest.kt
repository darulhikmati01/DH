package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PasswordHasher
import com.example.data.model.FeeType
import com.example.data.model.SchoolConfigEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("DH 01", appName)
  }

  @Test
  fun `official five tier fee policy and bank notice defaults`() {
    val config = SchoolConfigEntity()
    assertEquals(5000, config.admissionFeeNgn)
    assertEquals(1000, config.monthlyFeeNgn)
    assertEquals(1000, config.walimaSaukaFeeNgn)
    assertEquals(1000, config.annualFeeNgn)
    assertEquals(50000, config.khatmulFeeNgn)
    assertFalse(config.khatmulFeePolicyApproved)
    assertEquals("Ibrahim Abubakar", config.bankAccountName)
    assertEquals("7046627557", config.bankAccountNumber)
    assertEquals("OPay", config.bankName)
    assertEquals("+234 704 662 7557", config.paymentWhatsappNumber)
    assertEquals(6, FeeType.entries.size)
  }

  @Test
  fun `password hasher produces verifiable salted pbkdf2 hash`() {
    val salt = PasswordHasher.generateSalt()
    val hash = PasswordHasher.hashPassword("DarulHikam#Secure99", salt)
    assertTrue(PasswordHasher.verifyPassword("DarulHikam#Secure99", salt, hash))
    assertFalse(PasswordHasher.verifyPassword("WrongPassword", salt, hash))
  }
}
